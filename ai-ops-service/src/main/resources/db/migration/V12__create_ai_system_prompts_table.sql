CREATE TABLE ai_system_prompts (
                                   id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                   name VARCHAR(150) NOT NULL,
                                   description TEXT,
                                   content TEXT NOT NULL,

                                   enabled BOOLEAN NOT NULL DEFAULT TRUE,
                                   is_default BOOLEAN NOT NULL DEFAULT FALSE,

                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   created_by UUID REFERENCES users(id),

                                   updated_at TIMESTAMPTZ,
                                   updated_by UUID REFERENCES users(id),

                                   deleted_at TIMESTAMPTZ,
                                   deleted_by UUID REFERENCES users(id),

                                   CONSTRAINT chk_ai_system_prompts_default_enabled
                                       CHECK (NOT is_default OR enabled)
);

CREATE UNIQUE INDEX uq_ai_system_prompts_name
    ON ai_system_prompts (name)
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX uq_ai_system_prompts_default
    ON ai_system_prompts (is_default)
    WHERE is_default = TRUE
      AND deleted_at IS NULL;