# Performance with 100,000 tickets

These numbers were measured on 27 December 2026 on a Linux computer with 4 processor cores. MySQL 8.4 ran in Docker with its default settings, on the same computer as the app. Your numbers will be different, but the size of the improvement should be similar.

`scripts/generate-tickets.sql` added 100,000 tickets to the demo data: 1% are open, 1% are resolved and 98% are closed, like in a company that has worked for two years.

## Finding the slowest query

Each page was opened 10 times. MySQL counted the time of every query in `performance_schema.events_statements_summary_by_digest`. The slowest one filled the ticket list (`TicketRepository.search`), with an average of 226 ms.

## Before

One query joined the client, the category and the engineer, then sorted, then took the first 15 rows:

```sql
SELECT t.id, t.title, ..., c.name, g.name, a.full_name, ...
FROM ticket t
JOIN client c ON c.id = t.client_id
JOIN ticket_category g ON g.id = t.category_id
LEFT JOIN app_user a ON a.id = t.assignee_id
ORDER BY t.created_at DESC, t.id DESC LIMIT 15
```

`EXPLAIN ANALYZE`:

```
-> Limit: 15 row(s)  (actual time=269..269 rows=15 loops=1)
    -> Sort: t.created_at DESC, t.id DESC, limit input to 15 row(s) per chunk  (actual time=269..269 rows=15 loops=1)
        -> Stream results  (cost=99255 rows=98831) (actual time=41.8..253 rows=100021 loops=1)
            -> Nested loop left join  (cost=99255 rows=98831) (actual time=41.7..204 rows=100021 loops=1)
                -> Nested loop inner join  (cost=64664 rows=98831) (actual time=41.7..135 rows=100021 loops=1)
                    -> Inner hash join (c.id = t.client_id)  (cost=30073 rows=98831) (actual time=41.7..69.4 rows=100021 loops=1)
                        -> Table scan on c  (cost=802e-6 rows=2) (actual time=0.00931..0.0108 rows=2 loops=1)
                        -> Hash
                            -> Table scan on t  (cost=10228 rows=98831) (actual time=0.0167..27.2 rows=100021 loops=1)
                    -> Single-row index lookup on g using PRIMARY (id=t.category_id)  (cost=0.25 rows=1) (actual time=491e-6..517e-6 rows=1 loops=100021)
                -> Single-row index lookup on a using PRIMARY (id=t.assignee_id)  (cost=0.25 rows=1) (actual time=517e-6..545e-6 rows=0.997 loops=100021)
```

MySQL read all 100,021 tickets, joined each one with its names, and sorted everything to show 15 rows. The index on `created_at` was not used, because MySQL started with the joins and sorted at the end.

## The change

`TicketRepository.search` now works in two steps. The first query finds only the 15 ids, and the index `ix_ticket_created` already has them in the right order. The second query reads these 15 tickets with their names.

`EXPLAIN ANALYZE` of step 1:

```
-> Limit: 15 row(s)  (cost=0.0526 rows=15) (actual time=0.0218..0.0271 rows=15 loops=1)
    -> Covering index scan on t using ix_ticket_created (reverse)  (cost=0.0526 rows=15) (actual time=0.0209..0.0255 rows=15 loops=1)
```

`EXPLAIN ANALYZE` of step 2 (the list of ids is shortened):

```
-> Sort: t.created_at DESC, t.id DESC  (actual time=0.164..0.166 rows=15 loops=1)
    -> Stream results  (cost=20.5 rows=15) (actual time=0.123..0.151 rows=15 loops=1)
        -> Nested loop left join  (cost=20.5 rows=15) (actual time=0.117..0.138 rows=15 loops=1)
            -> Nested loop inner join  (cost=15.3 rows=15) (actual time=0.112..0.127 rows=15 loops=1)
                -> Inner hash join (c.id = t.client_id)  (cost=10 rows=15) (actual time=0.106..0.111 rows=15 loops=1)
                    -> Table scan on c  (cost=0.0241 rows=2) (actual time=0.00694..0.00933 rows=2 loops=1)
                    -> Hash
                        -> Filter: (t.id in (...))  (cost=6.78 rows=15) (actual time=0.0329..0.0826 rows=15 loops=1)
                            -> Index range scan on t using PRIMARY over (id = 22) OR (id = 23) OR (13 more)  (cost=6.78 rows=15) (actual time=0.0307..0.0788 rows=15 loops=1)
                -> Single-row index lookup on g using PRIMARY (id=t.category_id)  (cost=0.257 rows=1) (actual time=814e-6..841e-6 rows=1 loops=15)
            -> Single-row index lookup on a using PRIMARY (id=t.assignee_id)  (cost=0.257 rows=1) (actual time=502e-6..518e-6 rows=0.467 loops=15)
```

| | Before | After |
|---|---|---|
| The query, middle value of 5 runs before and 3 runs after | 269 ms | 0.2 ms for both steps |
| Tickets that MySQL reads for one page | 100,021 | 15 |
| Whole page `/tickets`, middle value of 7 requests | 228 ms | 28 ms |

## A second change: one client and one status

After that, the slowest query counted the tickets of one client with one status, for the page numbers. It read every ticket of the client to look at its status. The migration `V2__ticket_client_status_index.sql` adds an index on `(client_id, status)`, so MySQL answers from the index alone.

| | Before | After |
|---|---|---|
| The count, `EXPLAIN ANALYZE`, middle value of 3 runs | 79.5 ms | 17.9 ms |
| Whole page `/tickets?status=CLOSED` as a client, middle value of 7 requests | 78 ms | 27 ms |

The price is one more index to update for each new ticket and each status change.

## All pages after both changes

Middle value of 7 requests each, from `curl` on the same computer.

| Page | Before | After |
|---|---|---|
| Dashboard | 74 ms | 84 ms |
| Ticket list | 228 ms | 36 ms |
| Ticket list, page 5002 | 284 ms | 44 ms |
| Closed tickets | 315 ms | 37 ms |
| High priority | 102 ms | 33 ms |
| Overdue | 19 ms | 24 ms |
| Search for text in the title | 88 ms | 50 ms |
| Board | 26 ms | 25 ms |

The dashboard, the overdue list and the board did not change in the code. Their differences show how much the numbers move between two runs.

## What is still slow

- The text search uses `LIKE '%text%'`, which can't use a normal index. It reads all titles to count the matches, about 28 ms here. With millions of tickets, a `FULLTEXT` index would be the next step.
- A page far down the list still walks over the index entries before it. This took about 20 ms for the last pages.

## Do it yourself

Start the app once so the demo data exists, then add the tickets:

```powershell
Get-Content scripts/generate-tickets.sql | docker compose exec -T mysql mysql -uclienthub -pclienthub clienthub
```

Look at one query:

```powershell
docker compose exec mysql mysql -uclienthub -pclienthub clienthub -e "EXPLAIN ANALYZE SELECT id FROM ticket ORDER BY created_at DESC, id DESC LIMIT 15"
```

`docker compose down -v` removes the local database with all these tickets.
