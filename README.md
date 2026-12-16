# monitoring-test

Working repository of the diploma project **System for monitoring occupational safety and sanitary compliance at production sites** (Ala-Too International University, FEI, 2026–2027).

On-premise, CPU-only computer vision system: detects missing PPE (hard hat, vest) and sanitary items (head cover, mask, gloves) on camera video and turns violations into incidents with notifications.

## Structure

| Path | Contents |
|---|---|
| `backend/` | Spring Boot API: auth and roles, incidents, rules, notifications *(planned)* |
| `cv/` | FastAPI CV service: detection, tracking, face blur *(planned)* |
| `frontend/` | React + TypeScript UI *(planned)* |
| `ml/` | Training and experiments E1–E4 *(planned)* |
| `docs/` | Progress log, decisions, traceability matrix, AI-use log, guideline checklist |
| `paper/` | `paper/cur/` — LaTeX source of the thesis; `paper/old/` — accepted research proposal used as source material |
| `CLAUDE.md`, `.claude/` | Claude Code setup: project rules, agents, skills |

Setup, architecture and deployment docs are added as the services appear.

## License

MIT, see [LICENSE](LICENSE). Third-party models and datasets keep their own licenses (see `docs/decisions.md`).
