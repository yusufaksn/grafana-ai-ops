CREATE INDEX IF NOT EXISTS idx_ai_token_usages_user_model_created
    ON ai_token_usages (user_id, model_id, created_at)
    INCLUDE (total_tokens)
    WHERE deleted_at IS NULL;