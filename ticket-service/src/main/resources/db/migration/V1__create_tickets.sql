CREATE TABLE tickets (
                         id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         title       VARCHAR(255) NOT NULL,
                         status      VARCHAR(20) NOT NULL,
                         customer_id UUID NOT NULL,
                         created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);