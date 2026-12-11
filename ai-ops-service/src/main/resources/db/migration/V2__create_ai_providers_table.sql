CREATE TABLE ai_providers (
                              id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                              name VARCHAR(100) NOT NULL,
                              code VARCHAR(50) NOT NULL,
                              enabled BOOLEAN NOT NULL DEFAULT TRUE,

                              api_key_ref VARCHAR(100),
                              base_url_ref VARCHAR(100),

                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              created_by UUID REFERENCES users(id),

                              updated_at TIMESTAMPTZ,
                              updated_by UUID REFERENCES users(id),

                              deleted_at TIMESTAMPTZ,
                              deleted_by UUID REFERENCES users(id)
);

CREATE UNIQUE INDEX uq_ai_providers_code
    ON ai_providers (code)
    WHERE deleted_at IS NULL;