# Guideline checklist

Condensed from `Diploma_Guideline_FEI_27Oct2026.pdf` (FEI, Ala-Too, 27 Oct 2026) and its Appendix 1 (Full-Stack). Used by `thesis-reviewer` and `trace-checker`. If in doubt, the PDF wins.

## Report structure (strict, all categories)

| Section | Pages | Must contain |
|---|---|---|
| 1. Problems | 3–4 | Problem statement, market research, literature and analog review |
| 2. Aim / Objectives | 3–4 | Goal and specific numbered objectives |
| 3. Methods & Material | 6–11 | System architecture, infrastructure (facilities), MVP, budget and resources (funds) |
| 4. Outcomes | 4–6 | Working product demonstration, deployment process |
| 5. Application | 4–6 | Practical implementation, scientific publication, or implementation/acceptance act |

Main body ≥ 20 pages. Deliverables: abstracts in Kyrgyz, Russian, English; report; AI prompt records for the whole project.

The thesis must answer: problem; existing solutions and their limits; proposed solution; innovation (especially for Kyrgyzstan — adaptation to local context counts); how it was implemented, tested, demonstrated.

## 1st pre-defense (December): 40–50%

Sections 1–3: problem statement, objectives, research, initial prototype / architecture.

Graded on three criteria (`z/predefence.txt`): **Presentation** (clarity, structure, objectives, ability to defend), **MVP** (functionality, progress, working prototype demo), **Research** (quality, relevance, problem analysis, findings). No plagiarism / AI check at the pre-defense.

## Section 1 — Problems (Appendix 1 §3)

- [ ] Context, significance, scope, constraints, intended contribution.
- [ ] Market research: Kyrgyzstan, who needs it, statistics with sources.
- [ ] Literature synthesis: academic papers, standards, official docs — not a catalogue of technologies.
- [ ] Comparable systems and their limitations.
- [ ] Gaps that justify the design.

## Section 2 — Aim / Objectives (Appendix 1 §3–4)

- [ ] Specific objectives aligned with evaluation; "build an application" is not an objective.
- [ ] At least one research / evaluation question answerable with evidence (here RQ1–RQ3).
- [ ] Stakeholders: users, administrators, external systems.
- [ ] Functional requirements: unique IDs, prioritized, testable, with acceptance criteria.
- [ ] Non-functional requirements with measurable targets ("fast" is not acceptable).
- [ ] Traceability: requirements → components → features → tests → evaluation.

## Section 3 — Methods & Material (Appendix 1 §5–7)

- [ ] Justified architecture with diagrams matching the implementation: context, container, component, sequence, data-flow, state, deployment.
- [ ] Technology selection justified against project criteria and alternatives — not popularity or familiarity.
- [ ] Data: entities, relationships, constraints, migrations, indexing. APIs: operations, payloads, validation, errors, auth.
- [ ] UI: main flows, navigation, error and empty states, accessibility; wireframes if used.
- [ ] Infrastructure (facilities), MVP description, budget and resources.
- [ ] Security: threats and controls (authn, authz, input validation, injection, XSS, CSRF, secrets, TLS, dependencies, logging, abuse).
- [ ] Privacy and ethics: what personal data, purpose, legal basis, access, retention, deletion, anonymization; bias, surveillance, misuse. Consent for human participants.
- [ ] Accessibility: keyboard, semantics, contrast, focus, labels, errors, responsive.

## Engineering expectations (Appendix 1 §2, §6, §8–10)

- Complexity from the problem, not from the number of frameworks. Not a CRUD.
- Git: regular meaningful history; README, architecture, setup, deployment docs; migrations; tests; config examples without secrets; identified final release. Private repo allowed if supervisor and committee have access.
- Individual contribution separated from reused work.
- Tests from requirements and risks: unit, integration, interface, persistence, E2E of critical flows, negative and authorization tests; performance, security, usability where relevant. Coverage is never the only measure.
- User evaluation with real users or domain experts; a supervisor demo is not user evaluation.
- Deployment accessible to the committee; evaluator can clone, configure, run, test, verify.
- AI use disclosed: tools, purposes, generated elements, how validated. Student must explain, modify and debug everything at the defense.

## Grading (Appendix 1 §12)

| Criterion | Weight |
|---|---|
| Problem, academic foundation, requirements | 15% |
| Architecture and technical design | 20% |
| Implementation and engineering quality | 25% |
| Testing and evaluation | 20% |
| Deployment, documentation, reproducibility | 10% |
| Written thesis and defense | 10% |

Fail regardless of score (§12.1): no working end-to-end system; authorship or contribution not established; student cannot explain substantial parts; tutorial or CRUD; critical requirements not verified; cannot be run or reproduced; serious security, privacy, ethics or integrity issues; conclusions without evidence.

## Academic integrity

Plagiarism + AI-generated content ≤ 30% (StrikePlagiarism). Supervisors monitor GitHub commit history.
