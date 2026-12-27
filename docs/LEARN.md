# Learn the code

Paths start at `src/main/java/com/clienthub`.

## Follow one ticket

**1. The browser asks for the form.** `GET /tickets/new` first passes the Spring Security filters. `config/SecurityConfig.java` says that `/tickets/**` is for clients, engineers and managers. The `DispatcherServlet`, which `config/WebAppInitializer.java` starts, finds the method `create` in `ticket/TicketController.java`. Its `@PreAuthorize("hasRole('CLIENT')")` checks the role again.

**2. The page is drawn.** The controller puts a `TicketForm`, the categories and the promised times in the model and returns `"tickets/new"`. `config/WebConfig.java` turns this into `/WEB-INF/views/tickets/new.jsp`. The tag `WEB-INF/tags/field.tag` draws each field with its label and errors. `<form:form>` adds the hidden CSRF token.

**3. The form comes back.** `POST /tickets` fills a new `TicketForm`. `@Valid` checks its annotations. If something is wrong, the same page shows again with the errors. The form has no client field, because the client comes from the logged-in user.

**4. The service does the work.** `TicketService.create` runs in one transaction:

- `ContractRepository.findActive` finds the contract that is active today and covers the priority.
- The constructor of `ticket/Ticket.java` calculates both deadlines with `BusinessClock`.
- `tickets.save` calls `em.persist`. The id column is auto-increment, so Hibernate sends the `INSERT` at once to learn the id.
- A `TicketEvent` and an email for each manager are saved in the same transaction.

**5. MySQL keeps it.** When the method ends, Spring commits. If anything failed, nothing is saved: no ticket, no history and no email.

**6. The browser goes to the new page.** The controller answers with a redirect to `/tickets/{id}`. Pressing refresh therefore never creates a second ticket. `TicketService.view` loads the ticket with `join fetch`, builds a `TicketView`, and `tickets/view.jsp` shows it. All user text goes through `<c:out>`, so typed HTML is shown as text and never runs.

## Transactions

`@Transactional` on a service class means that each public method is one unit: everything is saved, or nothing. Spring puts a proxy around the service. The proxy opens the transaction, calls the method, then commits, or rolls back on a `RuntimeException`. Reading methods use `readOnly = true`, so Hibernate does not check for changes.

A saved object needs no `update` call. `ticket.start(engineer)` changes the entity, and Hibernate writes the change at commit. This is called dirty checking.

See `ticket/TicketService.java` and `config/PersistenceConfig.java`.

## Optimistic locking: claiming a ticket

`Ticket` has a `@Version` field. Two engineers press **Claim** at the same moment, and both read version 0. Hibernate writes:

```sql
UPDATE ticket SET assignee_id = ?, status = 'IN_PROGRESS', version = 1 WHERE id = ? AND version = 0
```

The first one changes one row. The second one finds no row with version 0, so Hibernate throws an exception. `web/ErrorAdvice.java` turns it into a friendly page with status 409. Nobody has to wait, which is good because two claims at the same moment are rare.

See `TicketService.claim` and `Ticket.start`.

## Row locks: the daily limit and invoices

Sometimes waiting is better than failing.

- `TimesheetService.save` first calls `UserRepository.lock`, which runs `SELECT ... FOR UPDATE` on the user row. A second request of the same person waits there. Then it counts the minutes of the first request too, so the limit of 1,440 holds.
- `TimeEntryRepository.lockUnbilled` locks all time entries that will be on an invoice.

## Lazy loading

`@ManyToOne(fetch = LAZY)` means that `ticket.getClient()` is loaded only when it is used. After the transaction has ended, this fails. In a loop, it runs one query per row, which is called the N+1 problem. The project avoids both:

- Lists select records directly, such as `TicketRow` in `TicketRepository.search`. One query finds the 15 ids of the page and one more reads these tickets with all their names. There is never a query per row. `docs/PERFORMANCE.md` explains why there are two.
- Single pages use `join fetch`, as in `TicketRepository.requireWithDetails`.
- JSPs get records only and never an entity.

## How deadlines work

`sla/BusinessClock.java` is plain Java. `add(start, work)` walks through the days. For each opening window it takes the time that is available, until no work is left. Closed days have no windows, so weekends and holidays pass without using time. After ten years it stops with an error, so a calendar without hours can't loop forever.

Example: 4 hours from Friday 17:00, open from 9:00 to 18:00. Friday gives 1 hour. Saturday and Sunday give nothing. Monday gives 3 hours, so the answer is Monday 12:00.

`Ticket.moveTo` pauses the clock. In **Waiting for client**, `pausedAt` is set. When work continues, `resume` calculates what was left with `between(pausedAt, resolutionDueAt)` and adds it from now. If nothing was left, the old deadline stays, because it was already missed.

`notification/NotificationJobs.java` checks the deadlines every minute. `EscalationService.check` saves an escalation and its emails in one transaction. The unique key on ticket, kind and deadline makes a double impossible.

## How an invoice is made

`InvoiceService.create` is one transaction:

1. `lockUnbilled` finds approved, billable time without an invoice line and locks it.
2. If there is none, a `RuleException` stops everything.
3. `Invoice.addLine` calculates each amount with `Money.forMinutes`, rounds it, adds it up, and then calculates the tax.
4. `invoices.save` stores the invoice and its lines.

If two managers do this together, the second one waits for the lock. After that it still doesn't see the lines of the first invoice, because MySQL shows a transaction the data from its first read (REPEATABLE READ). So the unique `time_entry_id` in `invoice_line` refuses the second invoice, and `InvoiceController` explains what happened. `InvoiceIT` proves this with two threads. Voiding sets `time_entry_id` to `NULL`, so the time is free again while the old text and amounts stay.

## How the tests work

- `*Test` classes are plain Java. They run in a second, so run them after each change.
- `*IT` classes use the real app on a real MySQL. `support/DatabaseTest` starts it once, `support/TestClock` decides what time it is, and `support/Fixtures` makes new records for each test.
- `ticket/TicketIT` lets 20 threads claim one ticket. Remove `@Version` from `Ticket` and run it: the test fails. This is the best way to see what the line is for.

They are in `src/test/java/com/clienthub`.

## Read these five files first

1. `ticket/Ticket.java`
2. `ticket/TicketService.java`
3. `sla/BusinessClock.java`
4. `invoice/InvoiceService.java`
5. `config/SecurityConfig.java`
