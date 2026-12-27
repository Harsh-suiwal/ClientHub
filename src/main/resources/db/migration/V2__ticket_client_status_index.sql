-- Counting the tickets of one client with one status read every ticket of that client.
-- With this index MySQL answers from the index alone. Measured in docs/PERFORMANCE.md.
CREATE INDEX ix_ticket_client_status ON ticket (client_id, status);
