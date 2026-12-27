package com.clienthub.support;

import com.clienthub.config.AppConfig;
import com.clienthub.ticket.TicketService;
import com.clienthub.timesheet.TimesheetService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntConsumer;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** The real application on a real MySQL. Only the clock is replaced, and the background jobs don't start. */
@SpringJUnitWebConfig(classes = {AppConfig.class, DatabaseTest.Beans.class})
@ActiveProfiles("test")
public abstract class DatabaseTest {

    static class Beans {

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }

        @Bean
        JdbcTemplate jdbcTemplate(DataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }

        @Bean
        TransactionTemplate transactionTemplate(PlatformTransactionManager manager) {
            return new TransactionTemplate(manager);
        }

        @Bean
        Fixtures fixtures(TransactionTemplate transaction, TicketService tickets, TimesheetService timesheets,
                          JdbcTemplate jdbc) {
            return new Fixtures(transaction, tickets, timesheets, jdbc);
        }
    }

    @Autowired
    protected TestClock clock;

    @Autowired
    protected Fixtures fixtures;

    @Autowired
    protected JdbcTemplate jdbc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("db.url", () -> TestDatabase.URL);
        registry.add("db.user", () -> TestDatabase.USER);
        registry.add("db.password", () -> TestDatabase.PASSWORD);
    }

    @BeforeEach
    void resetClock() {
        clock.reset();
    }

    /** Runs the action in many threads that start at the same moment. Returns the errors. */
    protected static List<Throwable> together(int threads, IntConsumer action) throws Exception {
        List<Throwable> errors = new ArrayList<>();
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Future<?>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                int number = i;
                results.add(pool.submit(() -> {
                    start.await();
                    action.accept(number);
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> result : results) {
                try {
                    result.get();
                } catch (ExecutionException e) {
                    errors.add(e.getCause());
                }
            }
        }
        return errors;
    }
}
