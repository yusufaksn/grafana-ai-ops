CREATE TABLE ai_usage_limits (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                 user_id UUID NOT NULL REFERENCES users(id),
                                 model_id UUID NOT NULL REFERENCES ai_models(id),

                                 period_type VARCHAR(20) NOT NULL,
                                 token_limit BIGINT NOT NULL,

                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 created_by UUID REFERENCES users(id),

                                 updated_at TIMESTAMPTZ,
                                 updated_by UUID REFERENCES users(id),

                                 deleted_at TIMESTAMPTZ,
                                 deleted_by UUID REFERENCES users(id),

                                 CHECK (period_type IN ('DAILY', 'MONTHLY')),
                                 CHECK (token_limit >= 0)
);

CREATE UNIQUE INDEX uq_ai_usage_limits_user_model_period
    ON ai_usage_limits (user_id, model_id, period_type)
    WHERE deleted_at IS NULL;