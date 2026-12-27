# Decisions

| Decision | Reason |
|---|---|
| One Spring application context instead of a root and a servlet context | `@PreAuthorize` and `@Transactional` work the same way in every bean, and there is less to explain |
| JSPs read Java records | A record is a plain value. It can't load anything lazily, so no page can start a hidden query. Tomcat 11 reads record components in JSP expressions. |
| Forms are classes with getters and setters | Spring needs a changeable object to show wrong input again next to its error |
| `calendar_hours` and `calendar_holiday` are element collections | They have no life of their own. They are always changed together with their calendar. |
| Status changes that break a rule show a 409 page, but form problems show the form again | A form has text the user must not lose. A button has nothing to lose. |
| An invoice number comes from the database id, such as INV-2026-00012 | The id is unique, so two managers can never get the same number. Numbers can have gaps. |
| The daily limit locks the user row first | There may be no time entry to lock yet, but the user always exists |
| All time of a day counts towards the 1,440 minutes, also drafts and rejected time | The rule is about how long a day is, not about approval |
| Time can be logged only on active projects and on tickets that are not closed | Finished work should not grow |
| Only engineers have a timesheet | The role table gives time logging to engineers. The check that nobody reviews their own time is still in `TimeEntry`. |
| Engineers see only projects where they are a member | Another project answers 404 |
| The invoice text does not include the engineer's note | The client reads the invoice, and notes are written for the team |
| Escalations go to all managers and to the assigned engineer | Someone always gets the message, also for a ticket without an engineer |
| A ticket is "due soon" in lists when less than 4 hours are left on the clock | The list stays one query. The ticket page shows the exact working time. |
| Demo data is created only when there are no users | Running it twice is safe |
| Saving a user logs that person out | A new role or a switched-off account counts at once, not after the next login |
| The ticket list finds the ids first and the details second | It was the slowest page with 100,000 tickets. See `PERFORMANCE.md`. |
| The tests share one MySQL and make new records instead of cleaning up | The threads in the locking tests need saved data, and this is faster than a new database per test |
| The Maven wrapper is in the project | JDK 21 and Docker are enough to start it |
| IBM Plex fonts and Lucide icons are copied into the project | The pages work without internet |
