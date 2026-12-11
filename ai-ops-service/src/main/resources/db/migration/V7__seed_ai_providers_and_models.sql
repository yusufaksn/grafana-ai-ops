-- AI Providers

INSERT INTO ai_providers (
    name,
    code,
    enabled,
    api_key_ref,
    base_url_ref
)
VALUES
    ('Ollama', 'ollama', TRUE, NULL, 'spring.ai.ollama.base-url'),
    ('OpenAI', 'openai', FALSE, 'spring.ai.openai.api-key', NULL),
    ('Anthropic', 'anthropic', FALSE, 'spring.ai.anthropic.api-key', NULL),
    ('Google Gemini', 'google-genai', FALSE, 'spring.ai.google.genai.api-key', NULL)
    ON CONFLICT (code)
WHERE deleted_at IS NULL
    DO NOTHING;


-- AI Models

INSERT INTO ai_models (
    provider_id,
    name,
    display_name,
    enabled,
    is_default
)
SELECT
    p.id,
    m.name,
    m.display_name,
    m.enabled,
    m.is_default AND NOT EXISTS (
        SELECT 1
        FROM ai_models
        WHERE is_default = TRUE
          AND deleted_at IS NULL
    )
FROM (
         VALUES

             -- OpenAI

             ('openai', 'gpt-6.3-astra', 'GPT-6.3 Astra', TRUE, FALSE),
             ('openai', 'gpt-6.2-astra', 'GPT-6.2 Astra', TRUE, FALSE),
             ('openai', 'gpt-6.2-sol', 'GPT-6.2 Sol', TRUE, FALSE),
             ('openai', 'gpt-6.1-terra', 'GPT-6.1 Terra', TRUE, FALSE),
             ('openai', 'gpt-6-astra', 'GPT-6 Astra', TRUE, FALSE),
             ('openai', 'gpt-6-luna', 'GPT-6 Luna', TRUE, FALSE),
             ('openai', 'gpt-5.6-sol', 'GPT-5.6 Sol', TRUE, FALSE),
             ('openai', 'gpt-5.4', 'GPT-5.4', TRUE, FALSE),
             ('openai', 'gpt-5.4-mini', 'GPT-5.4 Mini', TRUE, FALSE),

             -- Anthropic / Claude

             ('anthropic', 'claude-fable-5-2', 'Claude Fable 5.2', TRUE, FALSE),
             ('anthropic', 'claude-fable-5-1', 'Claude Fable 5.1', TRUE, FALSE),
             ('anthropic', 'claude-fable-5', 'Claude Fable 5', TRUE, FALSE),

             ('anthropic', 'claude-opus-5-5', 'Claude Opus 5.5', TRUE, FALSE),
             ('anthropic', 'claude-opus-5', 'Claude Opus 5', TRUE, FALSE),
             ('anthropic', 'claude-opus-4-8', 'Claude Opus 4.8', TRUE, FALSE),
             ('anthropic', 'claude-opus-4-7', 'Claude Opus 4.7', TRUE, FALSE),
             ('anthropic', 'claude-opus-4-6', 'Claude Opus 4.6', TRUE, FALSE),

             ('anthropic', 'claude-sonnet-5-5', 'Claude Sonnet 5.5', TRUE, FALSE),
             ('anthropic', 'claude-sonnet-5', 'Claude Sonnet 5', TRUE, FALSE),
             ('anthropic', 'claude-sonnet-4-6', 'Claude Sonnet 4.6', TRUE, FALSE),

             ('anthropic', 'claude-haiku-5-5', 'Claude Haiku 5.5', TRUE, FALSE),
             ('anthropic', 'claude-haiku-4-5', 'Claude Haiku 4.5', TRUE, FALSE),

             -- Google Gemini

             ('google-genai', 'gemini-4-carbon', 'Gemini 4 Carbon', TRUE, FALSE),
             ('google-genai', 'gemini-4-neon', 'Gemini 4 Neon', TRUE, FALSE),
             ('google-genai', 'gemini-4-hydrogen', 'Gemini 4 Hydrogen', TRUE, FALSE),

             ('google-genai', 'gemini-3.8-flash', 'Gemini 3.8 Flash', TRUE, FALSE),
             ('google-genai', 'gemini-3.6-flash', 'Gemini 3.6 Flash', TRUE, FALSE),
             ('google-genai', 'gemini-3.5-flash-lite', 'Gemini 3.5 Flash Lite', TRUE, FALSE),
             ('google-genai', 'gemini-3.1-flash-lite', 'Gemini 3.1 Flash Lite', TRUE, FALSE),

             -- Ollama / Qwen

             ('ollama', 'qwen3.5:9b', 'Qwen 3.5 9B', TRUE, TRUE),
             ('ollama', 'qwen3.5:27b', 'Qwen 3.5 27B', FALSE, FALSE),
             ('ollama', 'qwen3:8b', 'Qwen 3 8B', FALSE, FALSE),
             ('ollama', 'qwen3:14b', 'Qwen 3 14B', FALSE, FALSE),
             ('ollama', 'qwen3:32b', 'Qwen 3 32B', FALSE, FALSE),

             -- Ollama / GPT OSS

             ('ollama', 'gpt-oss:20b', 'GPT OSS 20B', FALSE, FALSE),
             ('ollama', 'gpt-oss:120b', 'GPT OSS 120B', FALSE, FALSE),

             -- Ollama / Llama

             ('ollama', 'llama3.1:8b', 'Llama 3.1 8B', FALSE, FALSE),
             ('ollama', 'llama3.3:70b', 'Llama 3.3 70B', FALSE, FALSE)

     ) AS m (
             provider_code,
             name,
             display_name,
             enabled,
             is_default
    )
         JOIN ai_providers p
              ON p.code = m.provider_code
                  AND p.deleted_at IS NULL
    ON CONFLICT (provider_id, name)
WHERE deleted_at IS NULL
    DO NOTHING;