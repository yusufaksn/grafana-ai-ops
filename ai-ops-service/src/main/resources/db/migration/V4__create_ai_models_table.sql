CREATE TABLE ai_models (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                           provider_id UUID NOT NULL REFERENCES ai_providers(id),

                           name VARCHAR(150) NOT NULL,
                           display_name VARCHAR(150) NOT NULL,

                           enabled BOOLEAN NOT NULL DEFAULT TRUE,
                           is_default BOOLEAN NOT NULL DEFAULT FALSE,

                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           created_by UUID REFERENCES users(id),

                           updated_at TIMESTAMPTZ,
                           updated_by UUID REFERENCES users(id),

                           deleted_at TIMESTAMPTZ,
                           deleted_by UUID REFERENCES users(id),

                           CHECK (NOT is_default OR enabled)
);

CREATE UNIQUE INDEX uq_ai_models_provider_name
    ON ai_models (provider_id, name)
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX uq_ai_models_default
    ON ai_models (is_default)
    WHERE is_default = TRUE
      AND deleted_at IS NULL;