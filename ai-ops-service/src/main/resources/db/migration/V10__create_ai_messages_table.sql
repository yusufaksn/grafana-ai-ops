CREATE TABLE ai_messages (
                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                             conversation_id UUID NOT NULL REFERENCES ai_conversations(id),
                             model_id UUID NOT NULL REFERENCES ai_models(id),

                             role VARCHAR(20) NOT NULL,
                             content TEXT NOT NULL,

                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                             CHECK (role IN ('USER', 'ASSISTANT'))
);

CREATE INDEX idx_ai_messages_conversation_created
    ON ai_messages (conversation_id, created_at DESC, id DESC);