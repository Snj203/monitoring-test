# AI usage log

Basis for the AI-use declaration (guideline Appendix 1, §11) and the AI prompt records deliverable. Session logs are exported with `claude_guide/export_sessions.py` (outside the repo).

## Tools

| Tool | Purpose |
|---|---|
| Claude Code (Anthropic) | code generation and review, tests, LaTeX layout, thesis review comments |

## AI drafts in the thesis (paper/cur/)

Drafts written by AI start with `% AI-draft` in the .tex file and are rewritten by the author before the final report. Target for the final report: AI + plagiarism ≤ 30% (StrikePlagiarism).

| Date | File | What | Words | Rewritten by author |
|---|---|---|---|---|

## Substantial generated code

Code is not limited by the 70/30 rule, but large generated parts are listed here with how they were checked (tests, review).

| Date | Area | What | How validated |
|---|---|---|---|
| 2026-12-16 | backend, cv, frontend, compose, CI | Project skeleton and FR-01–FR-03 MVP (upload, queue, CV worker, result page) | 13 backend tests (Testcontainers), 19 pytest, 10 Vitest; manual run of the whole path with a stub model |
| 2026-12-17 | cv | FR-04: ByteTrack wrapper, per-track violation intervals, time filter, ORT thread setting | 9 new pytest (28 total); demo video run in three E2 modes, best frames checked by eye |
