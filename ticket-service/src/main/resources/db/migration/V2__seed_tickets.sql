INSERT INTO tickets (id, title, status, customer_id, created_at)
SELECT
    md5('ticket-' || g::text)::uuid,
    'Ticket #' || g,
    (ARRAY['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'])[1 + floor(random() * 4)::int],
    md5('customer-' || (1 + floor(random() * 50000))::int::text)::uuid,
    now() - random() * interval '365 days'
FROM generate_series(1, 5000000) AS g;