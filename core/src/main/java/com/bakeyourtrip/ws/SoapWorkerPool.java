package com.bakeyourtrip.ws;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.DisposableBean;

/** The dedicated worker pool for SOAP requests: a fixed number of threads behind a bounded queue. */
public class SoapWorkerPool implements DisposableBean {

    private final ThreadPoolExecutor executor;

    public SoapWorkerPool(int poolSize, int queueCapacity) {
        AtomicInteger counter = new AtomicInteger();
        this.executor = new ThreadPoolExecutor(poolSize, poolSize, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueCapacity), runnable -> {
                    Thread thread = new Thread(runnable, "soap-worker-" + counter.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                }, new ThreadPoolExecutor.AbortPolicy());
    }

    /** @throws RejectedExecutionException when every worker is busy and the queue is full */
    public Future<?> submit(Runnable task) {
        return executor.submit(task);
    }

    public int queued() {
        return executor.getQueue().size();
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }
}
