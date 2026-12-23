CREATE TABLE mcp_servers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    base_url_ref VARCHAR(128) NOT NULL,
    api_key_ref VARCHAR(128),
    endpoint VARCHAR(255) NOT NULL DEFAULT '/mcp',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users(id),
    updated_at TIMESTAMPTZ,
    updated_by UUID REFERENCES users(id),
    deleted_at TIMESTAMPTZ,
    deleted_by UUID REFERENCES users(id)
);

CREATE UNIQUE INDEX uq_mcp_servers_code ON mcp_servers(code) WHERE deleted_at IS NULL;

INSERT INTO mcp_servers (name, code, enabled, base_url_ref, api_key_ref)
VALUES ('Grafana', 'grafana', TRUE, 'app.mcp.servers.grafana.base-url', 'app.mcp.servers.grafana.api-key');
