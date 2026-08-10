# Architecture

![ESentOS enterprise architecture](/images/architecture.svg)

Internal IM, mail, portals, and APIs enter through channel adapters. The identity resolver creates a required `PrincipalContext`, and the policy gateway applies least-privilege, fail-closed decisions before the runtime assembles context or invokes a tool.

The Agent runtime coordinates sessions, context construction, ReAct execution, and model routing. Model, knowledge, and tool gateways connect only to registered internal services. High-risk side effects wait for enterprise approval. Audit events connect the inbound request, identity, retrieval, model calls, policy decisions, approval, tool execution, and final response.
