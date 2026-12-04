package com.bakeyourtrip.rest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.testsupport.AbstractDbTest;

/** REST tests run against the development seed, loaded inside a transaction that is rolled back after each test. */
@Transactional
public abstract class RestApiTestBase extends AbstractDbTest {

    @Autowired
    protected MockMvc mvc;

    @BeforeEach
    void loadSeed() throws Exception {
        String sql = Files.readAllLines(Path.of("..", "db", "dev-seed", "dev-seed.sql")).stream()
                .filter(line -> !line.trim().equals("BEGIN;") && !line.trim().equals("COMMIT;"))
                .reduce("", (a, b) -> a + b + "\n");
        jdbc.execute((java.sql.Connection c) -> {
            ScriptUtils.executeSqlScript(c, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
            return null;
        });
    }
}
