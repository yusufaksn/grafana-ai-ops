CREATE TABLE ai_token_usages (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                 user_id UUID NOT NULL REFERENCES users(id),
                                 model_id UUID NOT NULL REFERENCES ai_models(id),

                                 input_tokens BIGINT NOT NULL,
                                 output_tokens BIGINT NOT NULL,
                                 total_tokens BIGINT NOT NULL,

                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 updated_at TIMESTAMPTZ,
                                 deleted_at TIMESTAMPTZ,

                                 CHECK (input_tokens >= 0),
                                 CHECK (output_tokens >= 0),
                                 CHECK (total_tokens >= 0)
);

CREATE INDEX idx_ai_token_usages_user_created
    ON ai_token_usages (user_id, created_at);

CREATE INDEX idx_ai_token_usages_model_id
    ON ai_token_usages (model_id);