<p align="center">
  <img src="images/esentos-logo.svg" alt="ESentOS" width="220">
</p>

<p align="center">
  <strong>An Enterprise-internal Agent OS</strong>
</p>

<p align="center">
  <a href="https://github.com/oryx-labs/oryxos/releases"><img src="https://img.shields.io/badge/version-1.0.0--SNAPSHOT-orange?style=flat-square" alt="version"/></a>
  <a href="https://www.java.com"><img src="https://img.shields.io/badge/Java-21-007396?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21"/></a>
  <a href="https://spring.io/projects/spring-boot"><img src="https://img.shields.io/badge/Spring%20Boot-3.x-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3"/></a>
</p>

ESentOS is an enterprise-internal Agent OS foundation for running governed AI agents inside private networks. It connects internal messaging, enterprise mail, identity systems, knowledge bases, model gateways, approval flows, and business systems under one auditable runtime.

ESentOS is designed for organizations where data, prompts, memory, tools, and model traffic must stay within enterprise-controlled infrastructure. Public internet access is denied by default, and every protected action is tied to enterprise identity, policy, approval, and traceable audit events.

> Status: specification-first plus engineering foundation. Product requirements, architecture, delivery plans, website assets, and spec-kit workflows are in place; the JDK 21 + Spring Boot 3.x Maven multi-module foundation (logging, monitoring, OpenAPI, coding-standards and security gates) has landed. The CLI channel and session runtime are now in place as well (`specs/002-cli-session`): a picocli command tree, an interactive stdin/stdout channel, deterministic session identity, and JDBC session persistence. The outbound notification module has landed (`specs/003-notify`): a unified outbound notification contract with webhook and email adapters, with notification targets confined to the Profile `notify_channels` configuration. The Tool system has landed (`specs/004-tool-system`, lesson 20): a unified `OryxTool` contract, a `ToolRegistry` with per-profile filtering, six built-in file/command/HTTP tools, external MCP server integration with failure isolation, and the `notify` capability registered as a tool. The Sandbox module has landed and passed verification (`specs/006-sandbox-module`, lesson 24): the neutral `Sandbox` interface, application-level whitelist enforcement, and pre-execution enforcement for file, command, HTTP, and notification egress. `mvn clean verify` is green. The remaining core lessons are still being built incrementally against the specs.

## Key Features

- Enterprise identity propagation from internal IM, mail, portals, and APIs
- ACL-aware internal knowledge retrieval with citations
- Internal model gateway integration only, with default-deny egress
- Governed Tool and Connector execution with preview, approval, idempotency, and audit
- Multi-agent configuration through versioned Agent, Skill, and Profile definitions
- Offline installation, upgrade, rollback, and recovery requirements
- Full traceability across message ingress, model calls, retrieval, tools, approvals, and replies

## Architecture

![ESentOS System Architecture](images/esentos-architecture.svg)

The runtime foundation is implemented with JDK 21, Spring Boot 3.x, and a Maven multi-module architecture. PostgreSQL for production storage and adapter contracts for internal systems are planned.

## Repository Structure

```text
.
├── docs/                         # ESentOS reference docs and delivery roadmap
├── specs/001-enterprise-agent-os/ # Feature spec, plan, contracts, data model, quickstart
├── specs/002-cli-session/        # CLI channel & session spec, plan, contracts, data model
├── specs/003-notify/             # Outbound notification spec, plan, contracts, data model
├── specs/004-tool-system/        # Tool system (lesson 20) spec, plan, and implementation
├── specs/006-sandbox-module/     # Sandbox module (lesson 24) spec, plan, and implementation
├── website/                      # VitePress website for ESentOS
├── images/                       # Source visual assets
├── esentos-core/ … esentos-boot/    # Maven multi-module foundation (9 modules)
├── config/                       # SpotBugs / Dependency-Check filters
├── .github/workflows/            # CI (verify + scheduled dependency scan)
├── .pre-commit-config.yaml       # Pre-commit gates (Spotless + SpotBugs)
├── .specify/                     # spec-kit templates, scripts, and constitution
├── .agents/skills/               # Local spec-kit agent skills
└── AGENTS.md                     # Contributor and agent guidance
```

## Engineering Foundation

The engineering foundation follows the [OryxOS initialization conventions](.agents/skills/oryxos-init/SKILL.md):

- 9 Maven modules (core / provider / memory / tool / storage / web / cli / channel-cli / boot); `esentos-boot` is the entry point and produces an executable fat JAR
- CLI channel and session runtime: `esentos` picocli command tree (`init`, `profile`, `provider`, `tool`, `session`, `chat`, ...); `CliChannel` runs the interactive stdin/stdout loop; `SessionManager` derives stable session IDs; `JdbcSessionRepository` persists sessions in the `sessions` table
- Outbound notifications: a unified outbound notification contract with webhook and email adapters; notification targets are confined to the Profile `notify_channels` configuration, with credentials via environment placeholders only
- Tool system: unified `OryxTool`/`ToolResult` contract in esentos-core; `ToolRegistry` with exact per-profile `tools` filtering; six built-in file/command/HTTP tools (every execution starts with a `Sandbox` interface call); MCP server integration (stdio, failure isolation); `notify` registered as a unified tool
- Sandbox: core-stage `WhitelistSandbox` application-level allowlist enforcement for `file.allowed-paths`, `shell.allowed-commands`, and `http.allowed-domains`; empty allowlists deny all and do not disable enforcement. This implementation is a first guardrail against accidental unsafe actions, not container- or microVM-grade strong isolation; upgrade to container or microVM implementations when untrusted code execution or strong multi-tenant isolation becomes required
- Spring Boot 3.x + JDK 21 virtual threads, default port 8080, `/api/v1` REST prefix
- Structured logging: colored console for development, JSON with `traceId` for the `prod` profile; `TraceIdFilter` propagates/generates `X-Trace-Id` into MDC and the response header
- Actuator + Micrometer + Prometheus: `/actuator/health`, `/actuator/prometheus`
- springdoc OpenAPI: `/swagger-ui.html`, `/v3/api-docs`, unified `ApiResponse` and `GlobalExceptionHandler` (400/404/500/503, including Bean Validation)
- Standards and security gates: Spotless (Google format) + Alibaba P3C/PMD (10 rulesets) + Checkstyle + SpotBugs/Find Security Bugs
- OWASP Dependency-Check behind a dedicated `security-scan` profile, run weekly by CI

Note: p3c-pmd only supports PMD 6, whose ASM cannot read JDK 21 class files, so PMD type resolution is disabled (`typeResolution=false`) in the parent POM. The P3C AST/XPath rules work normally on JDK 21; rules that rely on type inference lose some precision.

JDK 21 is required to build (the project uses `release=21`):

```powershell
mvn clean verify                                    # full build: compile + tests + all gates
mvn -Psecurity-scan verify                          # additionally run OWASP dependency scan
mvn -pl esentos-boot spring-boot:run                # run locally
```

After startup, visit `http://localhost:8080/actuator/health` and `http://localhost:8080/swagger-ui.html`.

Verified so far: `mvn clean verify` is green across all 10 modules and the fat JAR; the running app reports UP on `/actuator/health`, exposes `application="esentos"` metrics on `/actuator/prometheus`, and `/api/v1/system/status` returns the unified envelope and echoes `X-Trace-Id`. Sandbox lesson 24 focused tests cover file traversal blocking, shell command allowlists, HTTP exact/wildcard domain matching, notification egress enforcement, and tool-failure audit reuse. `mvn -Psecurity-scan verify` requires a local NVD database (initial sync needs network); the weekly CI job maintains that scan.

## Documentation

- [Document index](docs/ESentOS/README.md)
- [Feature specification](specs/001-enterprise-agent-os/spec.md)
- [Implementation plan](specs/001-enterprise-agent-os/plan.md)
- [Integration contracts](specs/001-enterprise-agent-os/contracts/integration-contracts.md)
- [Acceptance guide](specs/001-enterprise-agent-os/quickstart.md)
- [CLI session specification](specs/002-cli-session/spec.md)
- [CLI session plan](specs/002-cli-session/plan.md)
- [CLI contract](specs/002-cli-session/contracts/cli-contract.md)
- [Outbound notification specification](specs/003-notify/spec.md)
- [Outbound notification plan](specs/003-notify/plan.md)
- [Tool system specification](specs/004-tool-system/spec.md)
- [Sandbox specification](specs/006-sandbox-module/spec.md)
- [Delivery roadmap](docs/ESentOS/DeliveryRoadmap.md)
- [Project constitution](.specify/memory/constitution.md)

## Website

The project website is built with VitePress:

```powershell
cd website
npm install
npm run docs:dev
npm run docs:build
```

Local preview defaults to the VitePress dev server URL printed by the command. The website content is under `website/docs/` and `website/zh/docs/`.

## Development Roadmap

1. Confirm pilot boundaries: identity source, internal IM, mail, model gateway, knowledge base, ITSM/CMDB connectors.
2. Build the governed foundation: identity, policy, audit, offline packaging, and runtime contracts.
3. Add internal messaging and mail ingress with deduplication and same-channel replies.
4. Add permission-aware knowledge retrieval.
5. Add governed business actions with approval and idempotency.
6. Add operational management, emergency stop, backup, recovery, and HA.

## Contributing

This project follows a specification-first workflow. Before implementation, update the relevant feature files under `specs/` (for example `specs/001-enterprise-agent-os/` or `specs/002-cli-session/`) and keep `docs/` in sync.

Use Conventional Commits where possible:

```text
feat: add identity adapter contract
docs: update delivery roadmap
test: cover fail-closed tool policy
```

See [AGENTS.md](AGENTS.md) for repository conventions, testing expectations, and security rules.

## Security Principles

- No runtime internet dependency by default
- No public model APIs in the default deployment
- No shared high-privilege service account to bypass source ACLs
- No high-risk side effects without confirmation or approval
- No sensitive prompt, attachment, credential, or message body in normal logs
- Every protected request must produce a trace ID and redacted audit chain

Security issues should be handled privately through the project maintainers until a formal disclosure process is published.

## License

No open source license has been selected yet. Until a license is added, all rights are reserved by the project owner.
