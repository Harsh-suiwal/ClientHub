package com.clienthub.config;

import com.clienthub.assignment.AssignmentStrategy;
import com.clienthub.assignment.LeastWorkloadStrategy;
import com.clienthub.assignment.RoundRobinStrategy;
import com.clienthub.notification.LogMailGateway;
import com.clienthub.notification.MailGateway;
import com.clienthub.notification.SmtpMailGateway;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
@ComponentScan("com.clienthub")
@PropertySource("classpath:application.properties")
public class AppConfig {

    @Bean
    public static PropertySourcesPlaceholderConfigurer properties() {
        return new PropertySourcesPlaceholderConfigurer();
    }

    /** All code asks this clock for the time, so the time can be controlled. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public AssignmentStrategy assignmentStrategy(@Value("${app.assignment.strategy}") String name) {
        return switch (name) {
            case "least-workload" -> new LeastWorkloadStrategy();
            case "round-robin" -> new RoundRobinStrategy();
            default -> throw new IllegalArgumentException("Unknown assignment strategy: " + name);
        };
    }

    @Bean
    public MailGateway mailGateway(@Value("${smtp.host}") String host, @Value("${smtp.port}") int port,
                                   @Value("${smtp.user}") String user, @Value("${smtp.password}") String password,
                                   @Value("${smtp.from}") String from) {
        if (host.isBlank()) {
            return new LogMailGateway();
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.getJavaMailProperties().put("mail.smtp.starttls.enable", "true");
        sender.getJavaMailProperties().put("mail.smtp.connectiontimeout", "10000");
        sender.getJavaMailProperties().put("mail.smtp.timeout", "10000");
        if (!user.isBlank()) {
            sender.setUsername(user);
            sender.setPassword(password);
            sender.getJavaMailProperties().put("mail.smtp.auth", "true");
        }
        return new SmtpMailGateway(sender, from);
    }
}
