# monitoring-test

Working repository of the diploma project **System for monitoring occupational safety and sanitary compliance at production sites** (Ala-Too International University, FEI, 2026–2027).

On-premise, CPU-only computer vision system: detects missing PPE (hard hat, vest) and sanitary items (head cover, mask, gloves) on camera video and turns violations into incidents with notifications.

## Structure

| Path | Contents |
|---|---|
| `backend/` | Spring Boot API: video upload and jobs (FR-01, FR-03); auth, incidents, rules, notifications later |
| `cv/` | FastAPI CV service: queue worker, YOLO on ONNX Runtime, violation intervals; tracking and face blur later |
| `frontend/` | React + TypeScript UI: upload, video list, result page with boxes |
| `e2e/` | UI e2e tests: Selenium + `selenium/standalone-chrome`, isolated Docker stack |
| `ml/` | Training and experiments E1–E4; `ml/weights/` holds the ONNX model (not in git) |
| `docker-compose.yml` | Infrastructure by default, whole system with `--profile app` |
| `docs/` | Progress log, decisions, traceability matrix, AI-use log, guideline checklist |
| `CLAUDE.md`, `.claude/` | Claude Code setup: project rules, agents, skills |

## Quick start

Requirements: Docker Desktop. A model file `ml/weights/ppe.onnx` (YOLOv8/YOLO11 exported to ONNX with class names).

```bash
cp .env.example .env
docker compose --profile app up -d --build
```

Open http://localhost:3000, upload an MP4/MOV/AVI video, wait for status "Готово", click a violation to jump to it.

UI e2e tests: `./e2e/run.sh` (Windows: `.\e2e\run.ps1`). They start their own stack `monitoring-e2e` with separate volumes, so the demo data is not touched, and remove it afterwards.

Development: `docker compose up -d` starts only PostgreSQL, RabbitMQ and MinIO; run the services from the IDE (commands in `CLAUDE.md`).

## License

MIT, see [LICENSE](LICENSE). Third-party models and datasets keep their own licenses (see `docs/decisions.md`).
