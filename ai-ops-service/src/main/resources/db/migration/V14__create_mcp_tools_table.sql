CREATE TABLE mcp_tools (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                           name VARCHAR(255) NOT NULL UNIQUE,
                           description TEXT,
                           input_schema JSONB NOT NULL,
                           annotations JSONB,

                           enabled BOOLEAN NOT NULL DEFAULT FALSE,
                           available BOOLEAN NOT NULL DEFAULT TRUE,

                           last_synced_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           created_by VARCHAR(100) NOT NULL DEFAULT 'SYSTEM',

                           updated_at TIMESTAMPTZ,
                           updated_by VARCHAR(100)
);