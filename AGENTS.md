# Repository Guidelines

## Project Structure & Module Organization

This repository is currently specification-first; production source code has not been added yet.

- `docs/` contains reference material, ESentOS architecture notes, demand analysis, and the delivery roadmap.
- `specs/001-enterprise-agent-os/` contains the specification, research, plan, data model, contracts, acceptance scenarios, and checklists.
- `.specify/` contains spec-kit configuration, templates, workflow scripts, and the constitution.
- `.agents/skills/` contains local spec-kit skills for creating, planning, analyzing, and implementing features.

When implementation begins, follow the planned Maven multi-module layout in `specs/001-enterprise-agent-os/plan.md` (for example, `esentos-domain/`, `esentos-runtime/`, `esentos-policy/`, `esentos-channel/`, and `esentos-web/`). Keep vendor-specific integrations behind adapter contracts.

## Build, Test, and Development Commands

There is no buildable application yet. For specification work, run `specify check` to verify spec-kit, and use the PowerShell workflows as appropriate:

```powershell
.specify/scripts/powershell/create-new-feature.ps1 -FeatureName "short-name"
.specify/scripts/powershell/setup-plan.ps1
.specify/scripts/powershell/setup-tasks.ps1
```

After Java implementation lands, use the Maven wrapper (or `mvn`) with `./mvnw test`, `./mvnw verify`, and the documented Spring Boot run command. Do not require public-network downloads.

## Coding Style & Naming Conventions

Use JDK 21, Spring Boot 3.x, and Maven conventions from the plan. Use four-space indentation, `PascalCase` classes, `camelCase` methods and fields, and lowercase hyphenated feature directories (for example, `001-enterprise-agent-os`). Name interfaces by capability (`ChannelAdapter`) and implementations by system (`AcmeMailAdapter`). Apply formatter and static analysis in CI once configured; avoid unrelated reformatting.

## Testing Guidelines

Planned tests use JUnit 5, Spring Boot Test, Testcontainers with internal images, adapter contracts, policy/security, offline-network, and end-to-end scenarios. Name tests after behavior, such as `deniesToolWhenPrincipalIsMissing`. Every feature must cover identity propagation, fail-closed policy, deduplication, approval/idempotency, audit trace completeness, and zero-egress operation. Run the narrowest relevant set locally, then `./mvnw verify` before review.

## Commit & Pull Request Guidelines

There is no commit history yet, so use Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`, `chore:`) with imperative subjects under 72 characters. PRs should explain scope and security impact, link the spec or issue, list validation commands and results, and include screenshots or API examples for user-facing changes. Update `docs/` and `specs/` when behavior, contracts, or architecture changes.

## Security & Configuration

Treat internet egress as deny-by-default. Never commit credentials, production data, or unredacted message content. Preserve source-system identity and ACLs through retrieval and tool calls; require confirmation or approval for side effects; and include a trace ID and redacted audit event for every request.
