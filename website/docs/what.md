# What is ESentOS?

ESentOS is an Agent OS foundation designed for enterprise-internal networks. It gives multiple business agents a shared runtime for identity, policy, models, knowledge, tools, approvals, and audit.

Unlike an internet-first agent framework, ESentOS assumes that enterprise data and execution must remain inside enterprise-controlled infrastructure. Runtime internet egress is denied by default. Models are accessed through an internal gateway or local inference service, and integrations target internal mail, messaging, identity, knowledge, OA, ITSM, and CMDB systems.

## First-release baseline

- SSO/RBAC and source identity propagation
- Internal IM and enterprise mail adapters
- ACL-aware knowledge retrieval with citations
- Governed tools with preview, approval, and idempotency
- Trace-linked, redacted audit events
- Offline installation, upgrade, and recovery

ESentOS starts as a Java 21 and Spring Boot modular monolith. Stable adapter contracts keep vendor-specific protocols outside the core runtime.
