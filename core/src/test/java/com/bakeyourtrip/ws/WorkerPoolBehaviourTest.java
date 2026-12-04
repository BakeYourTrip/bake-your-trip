package com.bakeyourtrip.ws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.bakeyourtrip.supplier.HubResult;
import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

/** SOAP calls queue behind a small worker pool and wait on the hub; REST has its own threads. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"byt.clock-date=2026-12-01", "byt.ws.pool-size=2", "byt.ws.queue-capacity=3"})
class WorkerPoolBehaviourTest extends AbstractSoapTest {

    private static final int CALLS = 20;
    private static final long HUB_DELAY_MS = 1000;

    @Test
    void callsQueueBehindTheWorkersAndOverflowGetsAnHtmlPage() throws Exception {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        LocalDateTime dep = LocalDateTime.of(2026, 12, 10, 10, 0);
        fixture.booking(900001, "ZT6001", "KSTL", "HK", 900000, 0);
        fixture.segment(900101, 900001, 1, "Z1", "Z1 412", dep, dep.plusHours(2), "ZTA", 800000, 100000, "HK", "9010000900101");
        when(hub.refund(anyString(), anyString(), anyLong())).thenAnswer(call -> {
            Thread.sleep(HUB_DELAY_MS);
            return new HubResult("RF1", "refunded");
        });

        ExecutorService callers = Executors.newFixedThreadPool(CALLS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<long[]>> started = new ArrayList<>();
        List<Answer> answers = new ArrayList<>();
        for (int i = 0; i < CALLS; i++) {
            started.add(callers.submit(() -> {
                go.await();
                long begin = System.nanoTime();
                Answer answer = soap.call("<b:RequestRefundRq><b:Pnr>ZT6001</b:Pnr><b:SegIds>900101</b:SegIds><b:RsnCd>VOL</b:RsnCd>"
                        + "<b:ReqBy>desk</b:ReqBy></b:RequestRefundRq>");
                synchronized (answers) {
                    answers.add(answer);
                }
                return new long[] {answer.status(), (System.nanoTime() - begin) / 1_000_000};
            }));
        }
        go.countDown();
        Thread.sleep(300);
        long healthStart = System.nanoTime();
        Answer health = soap.get("/actuator/health");
        long healthMillis = (System.nanoTime() - healthStart) / 1_000_000;

        long served = 0;
        long overflow = 0;
        long slowest = 0;
        for (Future<long[]> call : started) {
            long[] result = call.get();
            if (result[0] == 200) {
                served++;
                slowest = Math.max(slowest, result[1]);
            } else {
                assertThat(result[0]).isEqualTo(503);
                overflow++;
            }
        }
        callers.shutdownNow();

        assertThat(served).isEqualTo(5);
        assertThat(overflow).isEqualTo(CALLS - 5);
        assertThat(slowest).as("the last admitted call waited for two earlier ones").isGreaterThanOrEqualTo(2 * HUB_DELAY_MS);
        for (Answer answer : answers) {
            if (answer.status() == 503) {
                assertThat(answer.body()).contains("<html").doesNotContain("Envelope").doesNotContain("Fault");
            } else {
                assertThat(answer.text("ResultCd")).isEqualTo("S");
            }
        }
        assertThat(health.status()).isEqualTo(200);
        assertThat(healthMillis).as("REST is not held up by the SOAP queue").isLessThan(HUB_DELAY_MS);
    }

    @Test
    void thePoolRejectsWorkOnceItsQueueIsFull() throws Exception {
        SoapWorkerPool pool = new SoapWorkerPool(4, 50);
        CountDownLatch release = new CountDownLatch(1);
        try {
            for (int i = 0; i < 54; i++) {
                pool.submit(() -> {
                    try {
                        release.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            assertThatThrownBy(() -> pool.submit(() -> {
            })).isInstanceOf(RejectedExecutionException.class);
        } finally {
            release.countDown();
            pool.destroy();
        }
    }
}
