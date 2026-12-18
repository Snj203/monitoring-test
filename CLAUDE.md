# monitoring-test

Diploma project: on-premise CPU-only CV system that detects missing PPE (hard hat, vest) and sanitary items (head cover, mask, gloves) on camera video and turns them into incidents with notifications. Category: Full-Stack Software Development (Ala-Too FEI guideline, Appendix 1).

Plans live outside the repo: `../../z/ext_plan_eng.md` (requirements FR/NFR, architecture, experiments), `../../z/exec_plan_ru.md` (phases and weeks). Read them only when the task needs requirements or schedule, not by default.

## Layout

- `backend/` — Java 21, Spring Boot 3, Maven (`mvnw`): REST API, auth and roles, incidents, rules, notifications. PostgreSQL + Flyway, Testcontainers.
- `cv/` — Python 3.12, FastAPI, pytest: detection (YOLO family, ONNX Runtime / OpenVINO), ByteTrack, time filter, face blur.
- `frontend/` — React + TypeScript, Vite.
- `ml/` — training and experiment scripts (E1–E4), configs, results tables. Runs natively on the PC (CUDA), not in Docker. No datasets or weights in git.
- `infra/` — configs for Compose services (MediaMTX, MinIO/RabbitMQ init).
- `docker-compose.yml` — `docker compose up` starts infrastructure only (PostgreSQL, RabbitMQ with management UI, MinIO), services run from the IDE; `docker compose --profile app up` starts the whole system (demo, NFR-11). `.github/workflows/ci.yml` — tests on every push.
- `docs/` — progress, decisions, traceability, AI-use log, guideline checklist.
- `paper/cur/` — LaTeX thesis (build with latexmk, MiKTeX). `paper/old/` — accepted BSR proposal, source material. Rules in `paper/CLAUDE.md`.
- Services talk through RabbitMQ; files go to MinIO; everything runs with Docker Compose.

Folders are created as the work reaches them.

## Commands

- Infrastructure: `docker compose up -d` (PostgreSQL on 5433, RabbitMQ 5672 + UI 15672, MinIO 9000 + console 9001). Whole system: `docker compose --profile app up -d --build`, UI on http://localhost:3000.
- Backend (`backend/`): `./mvnw spring-boot:run` (needs the infrastructure), `./mvnw test` (Testcontainers, Docker must run).
- CV (`cv/`): venv in `cv/.venv` (Python 3.12, `py -3.12 -m venv .venv`, `pip install -e ".[dev]"`). Run: `.venv/Scripts/python -m uvicorn app.main:app --port 8000`; tests `.venv/Scripts/python -m pytest -q`; lint `.venv/Scripts/ruff check .`. Model: `MODEL_PATH` (default `../ml/weights/ppe.onnx`).
- Frontend (`frontend/`): `npm run dev` (proxy `/api` → :8080), `npm test`, `npm run lint`, `npm run build`.
- ML (`ml/`, PC only): venv `ml/.venv` via uv (setup in `ml/requirements.txt`; `py -3.12` does not see the uv Python). Dataset subset: `.venv/Scripts/python.exe prepare_dataset.py datasets/hard-hat-workers datasets/hhw-head-helmet --keep head helmet`. Train + export: `.venv/Scripts/python.exe train.py --data datasets/hhw-head-helmet --time 10 --name hhw-yolo11n` (batch 8 on the 4 GB GPU; long runs as a detached process, only when the user asks).

## Backend packaging (package by layer)

Inside the base package of `backend/`:

- `controller/` — REST controllers, only HTTP mapping, validation and calls to services.
- `service/` — service interfaces; `service/impl/` — their implementations: business logic, the only layer that calls repositories.
- `repository/` — repository interfaces (Spring Data); `repository/impl/` — classes only when custom repository code is needed, by analogy with services.
- Other layers as needed in the same horizontal style: `entity/`, `dto/`, `mapper/`, `config/`, `exception/`, `messaging/`, `security/`.

Controllers never call repositories directly. One interface + one `...Impl` class per service.

## Rules

- Every class, function and method gets a doc comment: what it does, params, return, thrown errors. Java: Javadoc `/** */`. Python: Google-style docstring. TypeScript: TSDoc `/** */`. Not needed for trivial getters/setters and generated code.
- A feature is done when it has a test for its acceptance criterion and a row in `docs/traceability.md` (FR → component → test).
- Server-side checks for every role restriction; a test that expects 403.
- No secrets in git: `.env` is ignored, `.env.example` lists the keys.
- Third-party datasets and models: record the license in `docs/decisions.md` (Ultralytics is AGPL-3.0, SH17 is non-commercial only — keep that visible).
- Code comments, identifiers, commit messages and docs in English (except `talk.md`, the Russian board between machines, and `split.md` / `results.md`, the Russian plans for splitting work into commits and samples). Chat with the user in Russian.
- The user makes all commits. Propose a message, never run `git commit` or `git push`.
- Never touch `../safety-monitoring/`. Write to `../samples/` only through `/sample`.
- This repository (`monitoring-test`) is the private working and transfer repo between the laptop and the PC, not the graded one. Commit message quality here does not matter; do not comment on it. The graded history is built in `../safety-monitoring/` from samples. `talk.md`, `split.md` and `results.md` are working notes and are excluded from samples.
- Thesis Section 5 (Application): the user decided not to think about it for now. Do not bring it up unless the user asks.

## Workflow

- Start of session: `/sync-check` (not `/status`: that name is a built-in Claude Code command). End: `/wrap`.
- Work happens on two machines (laptop: services, Compose, CI; PC: `ml/` training and experiments, thesis build) in separate Claude sessions. They share state only through files: `talk.md` (repo root, in Russian, synced through git) is the board between them (tasks, handoffs, log). Weights go to `ml/weights/` (ignored), moved by hand.
- New requirement: `/feature FR-xx`. Experiment run: `/experiment E1`. Finished stage: `/sample`.
- Thesis review: `thesis-reviewer` agent. Requirement coverage: `trace-checker` agent. Missing doc comments: `doc-checker` agent.
