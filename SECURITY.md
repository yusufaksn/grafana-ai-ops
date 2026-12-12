# Security Policy

## Supported Versions

This project is maintained on a best-effort basis. Security reports should target the latest code on the default branch. No guaranteed security support period or response time is provided.

## Reporting a Vulnerability

Please report suspected vulnerabilities privately through the repository's [Security advisories](https://github.com/yusufaksn/grafana-ai-ops/security/advisories/new) page, using GitHub private vulnerability reporting if enabled.

If private reporting is unavailable, open an issue requesting a private contact channel without disclosing vulnerability details.

Include the affected version or commit, reproduction steps, potential impact, and relevant sanitized logs or configuration. Do not include real credentials, personal data, or confidential infrastructure information.

Please avoid public disclosure of exploitable details until the issue has been assessed and coordinated with the maintainer. Reports are handled on a best-effort basis.

## Deployment Security

- Keep API keys, JWT secrets, Grafana tokens and database credentials out of source control. Rotate exposed credentials and replace development defaults.
- Use least-privilege, read-only Grafana service accounts and restrict MCP tool access. Read-only access does not eliminate data disclosure or prompt injection risks.
- Review sensitive logs, metrics, tool results and conversation history before sending them to external LLM providers. Apply appropriate access and retention controls.
- Token quotas are soft limits, not billing guarantees. Concurrent requests, interrupted streams and missing usage metadata may result in unrecorded usage or quota overruns. Configure provider-side spending limits where available.
- Use TLS, restrict exposed ports and Docker socket access, and harden the deployment before using it outside local development.
