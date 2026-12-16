---
name: feature
description: Implement one functional requirement end to end - requirement, plan, code with doc comments, tests, traceability row. Use when the user types /feature FR-xx or asks to implement a specific FR.
argument-hint: FR-xx
---

Requirement: $ARGUMENTS

1. Find the requirement and its acceptance criteria in `../../z/ext_plan_eng.md` (section 4; related NFR in section 5; architecture in section 6). Quote it in one or two lines.
2. Look at the existing code it touches. Propose a short plan: files to add or change in each service, API endpoints and messages, DB migration, tests. Wait for the user's OK if the plan touches more than one service or changes the DB schema.
3. Implement:
   - doc comment on every new class, function and method (Javadoc / Google docstring / TSDoc);
   - validation and error handling at the boundaries; role checks on the server;
   - Flyway migration for schema changes, never edit an applied migration;
   - config through environment variables, new keys added to `.env.example`.
4. Tests: one for the acceptance criterion, plus a negative case (bad input, wrong role → 403). Run them.
5. Update `docs/traceability.md`: FR, component, code (class/file), test, status.
6. Report in Russian: what was done, how to check it by hand (command or UI steps), what is left.
