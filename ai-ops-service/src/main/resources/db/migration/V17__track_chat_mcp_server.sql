ALTER TABLE ai_conversations ADD COLUMN mcp_server_id UUID REFERENCES mcp_servers(id);
ALTER TABLE ai_messages ADD COLUMN mcp_server_id UUID REFERENCES mcp_servers(id);

CREATE INDEX idx_ai_messages_server_history
    ON ai_messages (conversation_id, mcp_server_id, created_at DESC, id DESC);
