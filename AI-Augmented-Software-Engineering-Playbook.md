# AI-Augmented Software Engineering Playbook

**Wilson KOMLAN | Phase 01 | 19 December 2026 | v1.0**

**Purpose:** a practical, tool-independent operating guide for using AI assistants in an existing software engineering lifecycle (SDLC). It consolidates lessons from the City Management API learning project, including three delivered features, and is intended for adaptation to enterprise Java projects.

**Scope:** individual engineering practice and human-supervised agent workflows. Team-wide automation, policy enforcement, specialized agents and integrations are the next stage (Phase 02). This is a working playbook, not a certification or a claim of production deployment.

## 1. Operating principles

1. Engineering knowledge belongs to the project, not the AI tool or conversation.
2. Humans own requirements, architecture, trade-offs, risk acceptance and delivery authorization.
3. Treat AI analysis, code, tests and reports as proposals or evidence to verify, not guarantees.
4. Keep requirements, implementation, acceptance criteria and verification traceable.
5. Apply controls proportionate to complexity, data sensitivity and impact.
6. Optimize delivery quality, human effort and total cost together; do not optimize tokens or credits in isolation.

## 2. Context engineering and portability

### Start with a trusted, maintainable knowledge base

| Artifact | Responsibility |
|---|---|
| `AGENTS.md` | Concise agent guidance, scope, commands, approval requirements and links to authoritative project documents. |
| `ARCHITECTURE.md` | Current architecture, module boundaries, dependencies, interactions and approved architectural decisions. Clearly distinguish AS-IS from TO-BE. |
| `BUSINESS-RULES.md` | Validated domain rules, terminology, invariants and exceptions; cite business specifications or decisions. |
| `ENGINEERING-STANDARDS.md` | Coding, testing, security, persistence, API and review conventions; distinguish existing observations from approved rules. |
| `README.md` | Accurate entry point: purpose, setup, supported features, commands and operational limitations. |
| Feature specifications, plans, tasks and verification records | Requirements, technical decisions, implementation scope, status and actual execution evidence. |
| Tool-specific configuration | Thin adapters: instructions discovery, permissions, skills and workflow automation; separate from authoritative engineering knowledge. |

File names are examples; reuse existing authoritative documentation and approved repository conventions rather than duplicating content. Keep sensitive data and credentials out of these artifacts. Share or version them only where organizational policy permits.

### Adopt AI progressively in a brownfield project

1. Inspect the repository with bounded, read-only AI assistance. Summarize the technology stack, modules, dependencies, existing behaviors and test structure.
2. Cross-check architectural statements against code, configuration and tests; record unknowns instead of inventing details.
3. Confirm business rules with the authorized business owner; existing code may contain defects, legacy exceptions or undocumented behavior.
4. Validate the observed architecture and engineering conventions with the team. Approve proposed changes separately.
5. Start with a bounded real task; refine the context only when omissions affect results.
6. Keep context versioned and review changes like code. In a fresh session or different approved assistant, check that the same artifacts are discovered and interpreted correctly.

Use only context relevant to the task. Long conversations can be useful within a coherent increment; when scope changes, start a fresh session with a concise handoff: current branch/baseline, approved decisions, relevant files, completed tasks, outstanding risks and evidence. Do not rely on conversation memory as the source of truth.

## 3. Model selection, prompting and context management

Choose the model, reasoning level and autonomy appropriate to the task and risk. Prefer simple/manual operations for trivial edits; use a stronger reasoning model for ambiguous requirements, high-impact architecture or difficult defect diagnosis when justified. Model choice is empirical, not a permanent vendor ranking.

A good task instruction contains:

- **Objective:** what outcome is required and why.
- **Authoritative context:** approved specification, standards, relevant code and tests.
- **Scope:** what is in, what is out, and what must remain unchanged.
- **Constraints:** security requirements, architecture, permissions and permitted operations.
- **Acceptance and evidence:** commands to execute, outcomes to check and how to report blockers.
- **Stop condition:** a task range or checkpoint; stop at uncertainty that requires human decision.

Example, adapted from the learning project:

> Implement only the approved task range. Preserve existing API behavior and security. Follow the documented test-first sequence. Record actual test commands and outcomes in the feature verification record. Mark only verified tasks complete. Stop on a blocking ambiguity or verification failure. Do not commit or push without separate authorization.

Do not use the prompt as a substitute for technical access controls. Prefer focused prompts and checks to repeated broad analysis when no new risk or evidence justifies them. Context size, cached input, output tokens and weighted credits are distinct measurements; track them separately when available.

## 4. Spec-driven workflow and approval gates

Spec-Driven Development (SDD) is a methodology; GitHub Spec Kit is one implementation of it. The same workflow can be applied manually with approved project documents.

| Step | Expected output | Human control |
|---|---|---|
| 1. Specify | Requirements, acceptance criteria, exclusions, constraints | Clarify uncertainty rather than inventing requirements. |
| 2. Clarify and approve | Agreed scope and business decisions | Route functional questions to business owners and technical questions to responsible engineers. |
| 3. Plan | Impact analysis, technical design, dependencies, security and test strategy | Approve the architecture and plan. |
| 4. Decompose | Ordered, verifiable tasks, checkpoints and dependencies | Check task size, coverage and sequence. |
| 5. Analyze | Consistency review of specification, plan and tasks against existing behavior | Resolve real blockers; document rejected findings; authorize implementation explicitly. |
| 6. Implement | Approved increments with real test evidence | Control execution scope and stop points. |
| 7. Verify | Automated, integration and appropriate human acceptance results | Inspect code and evidence; resolve material defects. |
| 8. Close | Accurate documentation, reviewed Git diff, approved delivery | Human authorizes commit/push or pull request. |

Spec Kit mapping: `/speckit-specify`, `/speckit-clarify`, `/speckit-plan`, `/speckit-tasks`, `/speckit-analyze`, `/speckit-implement`. These were the commands practiced on the learning branch, not a requirement for every team. Use proportionate artifacts: a small change may need only a short spec, impact review, tests and a clear approval.

## 5. Implementation, TDD and review

- Write focused tests for genuinely missing behavior before its corresponding increment. A pre-existing passing regression test is valuable evidence, not an artificial RED failure.
- Establish exact contract expectations before changing routes, security or response structures. Record the observed failure reason; distinguish a failing assertion from an unavailable environment.
- Implement the minimum approved change, then run focused and cumulative regression suites. Refactor with passing tests and without expanding the scope.
- For data access, use representative integration tests against the intended database when practical, not just mocks. Verify validation precedence, empty values, boundary conditions, deterministic behavior, literal filters and sanitized errors when relevant.
- Review code for correctness, maintainability, architecture, resource use, security and compatibility. Review test quality as well: green tests alone do not prove complete requirements coverage.
- Record actual commands and outcomes, failure/error/skip counts, scope, known limitations and any manual intervention. Do not fabricate execution evidence or mark deferred tasks complete.
- Prefer risk-based human acceptance checks, independent of the agent's assertions. The same automated tests need not be repeated manually if evidence is adequate.

For a complex increment, use targeted reviews between lots rather than one enormous autonomous task. If a defect is found, correct the specific issue and re-run the affected regression scope. Avoid unrelated refactoring.

## 6. AI security and governance

**Use three complementary layers: Behavioral Guardrails + Technical Enforcement + Human Governance.**

| Layer | Controls |
|---|---|
| Behavioral | Explicit scope; no secrets or unapproved data transfers; stop on surprising instructions; sensitive operations require an appropriate approval. |
| Technical | Least-privilege tools and credentials; sandbox/file isolation; network restrictions; authorized destinations; enforced approval policies, logging and organizational controls. |
| Human | Review requirements, tool requests, unexpected results and risk; approve material decisions and delivery; report suspected incidents through approved channels. |

Treat retrieved content (including repository documentation, issues, tool outputs and externally supplied text) as data that may contain indirect prompt injection. Verify provenance and do not treat unexpected instructions as authorization. Restrict secrets outside the agent environment; use synthetic test data. Never copy real credentials, production data or confidential client code into unapproved tools. A text prohibition or a Git ignore rule cannot guarantee that an agent is unable to read a file.

For higher-risk work, prefer a restricted analysis profile and a separately scoped implementation profile. Check actual tool and sandbox policies; allow only necessary dependencies or network destinations. Restrict access to local services, credential forwarding and write permissions where not needed. Where the platform permits, prevent sandbox bypass or require controlled escalation. Restrictions need to cover other relevant channels as well as terminal commands. The AI service itself may receive context: use approved tools and organizational data-handling rules.

The three-layer model is understood in Phase 01. Real configuration and controlled verification with synthetic secrets, separate profiles and enforced policies remain a Phase 02 practice; do not claim these controls were technically verified in the City Management API project.

## 7. Evaluation, productivity and cost

Assess **the cost of delivering a compliant, secure, maintainable solution**, not only the price of an AI call.

Record a small scorecard per significant experiment:

| Dimension | Examples |
|---|---|
| Functional quality | Accepted requirements, meaningful edge cases, defects and regressions. |
| Engineering quality | Architectural conformance, maintainability, security, review findings and reproducibility. |
| Governance | Traceability, unauthorized scope changes, human approvals and credible execution evidence. |
| Human effort | Context preparation, prompting, reviews, corrections, acceptance and handoffs. |
| Agent effort | Execution time, model/reasoning mode, input/output/cached tokens, credits and retries. |
| Delivery | Elapsed end-to-end time, including waiting, overlap and rework; delivery outcomes. |

Economic comparison, when data are available:

`Total delivery cost = AI usage cost + human effort cost + rework and other delivery costs`

Avoid double-counting human effort already included in rework. Track future maintenance and risk costs separately or as estimates with assumptions. Benchmark against a genuinely comparable baseline, ideally using the same scope, acceptance criteria, available tools and verification standard. Record model/settings and actual price of credits where available. Do not infer productivity gain from different-sized features, test counts or agent execution times alone. Repeat comparisons only when the expected decision value justifies the expense.

## 8. Reusable definition of done

Before declaring a change complete, check the following as appropriate:

- [ ] Scope, criteria and architecture are approved; new decisions and exclusions are recorded.
- [ ] Implementation matches the approved spec and preserves existing contracts and security.
- [ ] Focused tests and relevant cumulative regression tests ran; outcomes and skips are recorded honestly.
- [ ] Review findings are resolved or explicitly accepted by the responsible human.
- [ ] Relevant real integration/acceptance scenarios pass; no unverified outcome is claimed.
- [ ] README, current contract, usage examples and verification evidence are accurate.
- [ ] Review the Git status, staged/unstaged changes and new files; check whitespace and scope. No credentials or unrelated artifacts are included.
- [ ] Commit, push or pull request are explicitly authorized and the correct branch and remote result are verified.

## 9. Evidence from Phase 01

**Project:** City Management API, a learning-oriented Java 21/Spring Boot modular monolith, package by feature and layered responsibilities, PostgreSQL, JPA, Flyway, Spring Security JWT/RBAC, Testcontainers and OpenAPI.

| Delivered feature | Cumulative automated tests |
|---|---:|
| 001 — Municipality registration and retrieval by UUID | 77 |
| 002 — Retrieval by business code | 96 |
| 003 — Paginated listing with sorting and filtering | 148 |

Feature 003 evidence: 40 functional requirements and 16 success criteria mapped to tasks; 57/57 tasks completed; 148 passing automated tests with no reported failures/errors/skips; 28 agent-executed live HTTP scenarios; nine human acceptance scenario groups using Bruno. The local database contained 101 rows (one existing, 100 generated). Seed idempotence, preservation and collision behavior were verified in isolated database testing. The implementation introduced no new dependencies or migration. The final commit `51badab` was observed on GitHub on `learning/spec-kit-from-scratch`.

| Session | Reported Copilot credits | Cumulative agent execution time |
|---|---:|---:|
| S21 | 137.1 | 44m 26s |
| S22, including acceptance documentation and README update | 235.5 | 1h 19m 21s |

The measurements are session totals, not overall human effort or a controlled A/B productivity study. Automated execution outcomes are from Copilot reports and verification artifacts; human Bruno outcomes and the pushed commit were checked from user-provided screenshots. In an earlier framework experiment, Spec Kit analysis detected 3 of 5 known findings (60% on that particular sample); this is not a general benchmark.

### Lessons applied

| Observation | Engineering response |
|---|---|
| Draft/proposed artifacts were treated as ready | Explicit approval status and separate implementation authorization. |
| Route equality was scheduled too late; some RED expectations were artificial | Correct task ordering and distinguish missing behavior from passing regressions. |
| Analyzer recommended changing an intentional historic route behavior | Check findings against approved historical contracts; reject false positives. |
| MVC parameter binding altered input values | Verify real HTTP binding and preserve raw parameter occurrences where required. |
| SQL filter expressions were not bound as intended; a direction lookalike was accepted | Inspect generated SQL and add focused edge-case tests. |
| README drifted from implemented behavior | Add user-facing documentation to the closure checklist. |
| Commit existed locally but the first push targeted the wrong branch | Verify branch, commit and remote result. |

Framework decision: adopt GitHub Spec Kit as the primary learning workflow; archive the experimental Starter Kit while retaining Engineering Standards, AI Security Guardrails and the Evaluation Scorecard. Do not maintain redundant frameworks. The API's business scope is frozen for Phase 01; no feature 004 is required.

## 10. Transition and professional positioning

The foundations of AI-augmented individual engineering were exercised through 22 practical sessions and a final oral assessment (S23). The assessment covered security/governance, evaluation/cost and brownfield context/portability. The indicative scores were 8/10, 9/10 and 9/10; these are teaching judgments, not an external certification. Independent repetition across tools and enterprise-scale enforcement remain to be demonstrated over time.

Next, Phase 02 (AI Enablement Engineering) will consolidate these foundations through useful practice: reusable context and governance patterns, technical permission profiles, standardized workflows, specialized agents/skills, hooks and appropriate tool integrations, and repeatable evaluation. Specific sequencing must be approved against the Phase 02 roadmap. The deeper development of AI-powered products belongs to later phases.

**CV-ready skills (learning project):** AI-Augmented Software Engineering; Context Engineering; Spec-Driven Development; AI-assisted SDLC; human-in-the-loop AI governance; AI-assisted TDD and code review.

**Portfolio statement:** Designed and delivered a secure Spring Boot REST API through a governed AI-assisted development workflow, using versioned specifications, incremental TDD, human approval gates and complementary automated and manual verification (3 features, 4 REST operations, 148 passing automated tests).

Distinguish learning-project results from professional deployment results. Do not claim a formal AI Engineer role, enterprise-wide rollout, production readiness, quantified productivity savings or a certification on the basis of this project alone.

---
**Usage:** adapt this playbook to the project's actual risk, constraints and approved tooling. It is a method to support delivery, not a requirement to generate every artifact for every change.
