# 25 interview questions about this code

Paths start at `src/main/java/com/clienthub`.

**1. Why no Spring Boot?** To see what Boot normally hides: the servlet start, the data source, the entity manager and security. `config/`. The Boot BOM in `pom.xml` only picks library versions that fit together.

**2. How does the app start without a servlet in web.xml?** Tomcat calls every `WebApplicationInitializer`. `config/WebAppInitializer.java` registers the `DispatcherServlet`, which gets every request, calls the right controller method and picks the JSP.

**3. How did you make a slow page fast?** With 100,000 tickets, the list query read and sorted all of them. I split it: first the 15 ids from an index, then only these 15 rows. The page went from 228 ms to 28 ms. `docs/PERFORMANCE.md`, `ticket/TicketRepository.java`, method `search`.

**4. What is dependency injection here?** Classes ask for what they need in the constructor, and Spring passes it. `ticket/TicketService.java`. The tests pass a clock that stands still, `support/TestClock.java`.

**5. Why inject a Clock?** So a test can decide what time it is. `config/AppConfig.java`, and `ticket/TicketIT.java` for its use.

**6. What does @Transactional do?** It makes one method one unit of work. `ticket/TicketService.java`.

**7. When does @Transactional not work?** When a method calls another method of the same object, because the call does not pass the proxy. Also for private methods.

**8. How do you stop two engineers from claiming one ticket?** Optimistic locking with `@Version`. The second update changes no row and fails with 409. `ticket/Ticket.java`. `TicketIT` proves it with 20 threads.

**9. Optimistic or pessimistic locking, and when?** Optimistic when conflicts are rare and failing is fine, such as claiming. Pessimistic when the second request should wait, such as the daily limit. `user/UserRepository.java`, method `lock`.

**10. How is time billed only once?** Three layers: the query skips billed time, `FOR UPDATE` locks the rows, and the unique `time_entry_id` is the final protection. `invoice/InvoiceService.java`, `V1__schema.sql`.

**11. Why BigDecimal for money?** `double` can't store 0.1 exactly, so sums drift. Each line is rounded before adding, so the total equals the lines that the client can read. `common/Money.java`.

**12. How do you test code that depends on the database?** On a real MySQL that Testcontainers starts, because H2 locks rows and checks types in another way. `support/TestDatabase.java`, `invoice/InvoiceIT.java`.

**13. What is the N+1 problem?** One query for a list and one more per row. Lists here select records in one query. `ticket/TicketRepository.java`, method `search`.

**14. What is a LazyInitializationException?** Using a lazy field after the transaction has ended. It can't happen in the JSPs, because they get records only. `ticket/TicketView.java`.

**15. Why validate and not update for the Hibernate schema setting?** Flyway changes the database with files that can be reviewed. Hibernate only checks that the entities fit. `config/PersistenceConfig.java`.

**16. How do you calculate working-hour deadlines?** Walk through the opening windows and use up the time. `sla/BusinessClock.java`.

**17. What happens to the deadline while you wait for the client?** It pauses. The working time that was left starts again when work continues. `Ticket.resume`.

**18. How are time zones handled?** Moments are `Instant` and are stored in UTC. Deadlines use the zone of the calendar. Pages show Asia/Kolkata. `common/AppTime.java`.

**19. Authentication and authorisation, what is the difference?** Who you are, and what you may do. Login uses `user/LoginService.java`. Roles are in `config/SecurityConfig.java` and `@PreAuthorize`.

**20. Why 404 and not 403 for another company's ticket?** 403 would confirm that the ticket exists. `TicketService.checkVisible`.

**21. What is CSRF?** Another website makes your browser send a request with your login. The secret token in each form stops it. `WEB-INF/tags/csrf.tag`.

**22. How do you prevent XSS and SQL injection?** `<c:out>` escapes user text, and every query uses parameters. `TicketRepository.where` builds only the conditions and never puts a value in the text.

**23. How are passwords stored?** As a bcrypt hash through Spring's delegating encoder. The stored text names its method, so it can change later. `SecurityConfig.passwordEncoder`.

**24. What is the outbox pattern?** Emails are saved in the same transaction as the change and sent later. No email is lost when the mail server is down, and none is sent for a change that failed. `notification/OutboxService.java`.

**25. Which design pattern did you use on purpose?** Strategy. `assignment/AssignmentStrategy.java` has two versions, and a setting chooses one without changing `AssignmentService`.
