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

> Status: specification-first. The repository currently contains product requirements, architecture, delivery plans, website assets, and spec-kit workflows. Production runtime modules are planned but not yet implemented.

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

Planned runtime implementation uses JDK 21, Spring Boot 3.x, Maven multi-module architecture, PostgreSQL for production storage, and adapter contracts for internal systems.

## Repository Structure

```text
.
├── docs/                         # ESentOS reference docs and delivery roadmap
├── specs/001-enterprise-agent-os/ # Feature spec, plan, contracts, data model, quickstart
├── website/                      # VitePress website for ESentOS
├── images/                       # Source visual assets
├── .specify/                     # spec-kit templates, scripts, and constitution
├── .agents/skills/               # Local spec-kit agent skills
└── AGENTS.md                     # Contributor and agent guidance
```

## Documentation

- [Document index](docs/ESentOS/README.md)
- [Feature specification](specs/001-enterprise-agent-os/spec.md)
- [Implementation plan](specs/001-enterprise-agent-os/plan.md)
- [Integration contracts](specs/001-enterprise-agent-os/contracts/integration-contracts.md)
- [Acceptance guide](specs/001-enterprise-agent-os/quickstart.md)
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

This project follows a specification-first workflow. Before implementation, update the relevant files in `specs/001-enterprise-agent-os/` and keep `docs/` in sync.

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
