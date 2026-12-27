package com.clienthub.support;

import org.testcontainers.mysql.MySQLContainer;

/**
 * One MySQL for the whole test run. Testcontainers starts it, or TEST_DB_URL, TEST_DB_USER and
 * TEST_DB_PASSWORD point to an empty database when Docker is not available.
 */
public final class TestDatabase {

    public static final String URL;
    public static final String USER;
    public static final String PASSWORD;

    static {
        String url = System.getenv("TEST_DB_URL");
        if (url == null || url.isBlank()) {
            // Testcontainers removes the container when the tests end
            MySQLContainer mysql = new MySQLContainer("mysql:8.4");
            mysql.start();
            URL = mysql.getJdbcUrl();
            USER = mysql.getUsername();
            PASSWORD = mysql.getPassword();
        } else {
            URL = url;
            USER = System.getenv("TEST_DB_USER");
            PASSWORD = System.getenv("TEST_DB_PASSWORD");
        }
    }

    private TestDatabase() {
    }
}
