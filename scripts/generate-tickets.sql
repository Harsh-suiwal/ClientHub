-- Adds 100,000 tickets for performance tests. Use it only on a local database that already has the demo data.
-- PowerShell:
--   Get-Content scripts/generate-tickets.sql | docker compose exec -T mysql mysql -uclienthub -pclienthub clienthub
-- 1% of the tickets are still open, 1% are resolved and 98% are closed, spread over two years.
-- "docker compose down -v" removes the whole local database again.

SET SESSION cte_max_recursion_depth = 100000;

INSERT INTO ticket (client_id, contract_id, category_id, requester_id, assignee_id, title, description, priority,
                    status, created_at, response_due_at, resolution_due_at, first_responded_at, paused_at,
                    resolved_at, closed_at)
WITH RECURSIVE
    numbers (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM numbers WHERE n < 100000),
    contracts AS (SELECT k.id, k.client_id, MIN(u.id) AS requester_id, ROW_NUMBER() OVER (ORDER BY k.id) - 1 AS pos
                  FROM contract k JOIN app_user u ON u.client_id = k.client_id GROUP BY k.id, k.client_id),
    categories AS (SELECT id, ROW_NUMBER() OVER (ORDER BY id) - 1 AS pos FROM ticket_category),
    engineers AS (SELECT id, ROW_NUMBER() OVER (ORDER BY id) - 1 AS pos FROM app_user WHERE role = 'ENGINEER'),
    drafts AS (
        SELECT n,
               CASE WHEN n % 1000 < 3 THEN 'OPEN' WHEN n % 1000 < 7 THEN 'IN_PROGRESS'
                    WHEN n % 1000 < 10 THEN 'WAITING_CLIENT' WHEN n % 1000 < 20 THEN 'RESOLVED'
                    ELSE 'CLOSED' END AS status,
               -- Open tickets are at most 5 days old, the others up to 730 days
               UTC_TIMESTAMP(6) - INTERVAL IF(n % 1000 < 10, n % 7200, 7200 + (n * 7919) % 1044000) MINUTE AS created_at
        FROM numbers)
SELECT k.client_id, k.id, g.id, k.requester_id, IF(d.status = 'OPEN', NULL, e.id),
       CONCAT('Load test ticket ', d.n), 'Created by generate-tickets.sql',
       ELT(1 + d.n % 4, 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL'), d.status, d.created_at,
       d.created_at + INTERVAL 1 DAY, d.created_at + INTERVAL 5 DAY,
       IF(d.status = 'OPEN', NULL, d.created_at + INTERVAL 2 + d.n % 30 HOUR),
       IF(d.status IN ('WAITING_CLIENT', 'RESOLVED', 'CLOSED'), d.created_at + INTERVAL 1 + d.n % 6 DAY, NULL),
       IF(d.status IN ('RESOLVED', 'CLOSED'), d.created_at + INTERVAL 1 + d.n % 6 DAY, NULL),
       IF(d.status = 'CLOSED', d.created_at + INTERVAL 7 DAY, NULL)
FROM drafts d
         JOIN contracts k ON k.pos = d.n % (SELECT COUNT(*) FROM contracts)
         JOIN categories g ON g.pos = d.n % (SELECT COUNT(*) FROM categories)
         JOIN engineers e ON e.pos = d.n % (SELECT COUNT(*) FROM engineers);

ANALYZE TABLE ticket;

SELECT status, COUNT(*) AS tickets FROM ticket GROUP BY status;
