# CV points

Use these after you have run the project and can explain each line. They name only features that are in the code. The numbers come from the tests and from `docs/PERFORMANCE.md`.

**ClientHub, service management platform** | Java 21, Spring MVC, Spring Security, Hibernate, JSP, MySQL, Flyway, Tomcat

- Built a full-stack web app for an IT services company that covers client tickets, projects, timesheets and PDF invoices for four user roles, with a responsive JSP interface.
- Wrote a working-hours engine that calculates ticket deadlines across time zones, weekends, holidays and lunch breaks, checked with 4,000 random inputs.
- Prevented double work and double billing with optimistic locking, `SELECT ... FOR UPDATE` and unique constraints, proven by a test in which 20 engineers claim one ticket at once.
- Secured every page with role checks, ownership checks, CSRF tokens and escaped output, so a client can never see another company's records.
- Cut the ticket list from 228 ms to 28 ms with 100,000 tickets by reading query plans and changing one query, and covered the app with 119 automated tests, 44 of them on a real MySQL.

Run `.\mvnw.cmd verify` and the speed test on your own computer before you use the numbers. If yours are different, write yours.
