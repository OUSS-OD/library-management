package com.project.library;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class LibraryManagementApplicationTests {

    @Autowired
    private DataSource dataSource;

    @Test
    void contextLoads() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String databaseUrl = connection
                    .getMetaData()
                    .getURL();

            assertTrue(
                    databaseUrl.startsWith("jdbc:h2:mem:"),
                    "Tests must use the isolated H2 database"
            );
        }
    }
}