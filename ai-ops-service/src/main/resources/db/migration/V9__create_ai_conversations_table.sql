CREATE TABLE ai_conversations (
                                  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                  user_id UUID NOT NULL REFERENCES users(id),

                                  title VARCHAR(255) NOT NULL,

                                  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  created_by UUID REFERENCES users(id),

                                  updated_at TIMESTAMPTZ,
                                  updated_by UUID REFERENCES users(id),

                                  deleted_at TIMESTAMPTZ,
                                  deleted_by UUID REFERENCES users(id)
);

CREATE INDEX idx_ai_conversations_user_updated
    ON ai_conversations (
                         user_id,
                         COALESCE(updated_at, created_at) DESC
        )
    WHERE deleted_at IS NULL;