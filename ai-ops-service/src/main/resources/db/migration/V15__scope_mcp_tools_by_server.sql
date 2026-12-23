ALTER TABLE mcp_tools
    ADD COLUMN server_name VARCHAR(128) NOT NULL DEFAULT 'grafana',
    DROP CONSTRAINT mcp_tools_name_key,
    ADD CONSTRAINT mcp_tools_server_name_unique UNIQUE (server_name, name);

UPDATE ai_system_prompts
SET content = replace(content, 'Use only relevant Grafana MCP tools.', 'Use only relevant MCP tools.')
WHERE name = 'Default Observability Assistant'
  AND content LIKE '%Use only relevant Grafana MCP tools.%'
  AND updated_at IS NULL;
