# monitoring-test

Diploma project: on-premise CPU-only CV system that detects missing PPE (hard hat, vest) and sanitary items (head cover, mask, gloves) on camera video and turns them into incidents with notifications. Category: Full-Stack Software Development (Ala-Too FEI guideline, Appendix 1).

Plans live outside the repo: `../../z/ext_plan_eng.md` (requirements FR/NFR, architecture, experiments), `../../z/exec_plan_ru.md` (phases and weeks). Read them only when the task needs requirements or schedule, not by default.

## Layout

- `backend/` — Java 21, Spring Boot 3, Maven (`mvnw`): REST API, auth and roles, incidents, rules, notifications. PostgreSQL + Flyway, Testcontainers.
- `cv/` — Python 3.12, FastAPI, pytest: detection (YOLO family, ONNX Runtime / OpenVINO), ByteTrack, time filter, face blur.
- `frontend/` — React + TypeScript, Vite.
- `e2e/` — UI e2e tests: Java 21, Maven, JUnit 6, Selenium 4. Page objects in `pages/` + `components/`, test data through the REST API (`api/`), unique file names per test (`data/TestFiles`). Run in parallel (3 threads = 3 sessions of `selenium/standalone-chrome`) in an isolated Compose stack `monitoring-e2e` (`docker-compose.e2e.yml`); browser settings in `e2e/src/test/resources/browser.properties`.
- `ml/` — training and experiment scripts (E1–E4), configs, results tables. Runs natively on the PC (CUDA), not in Docker. No datasets or weights in git.
- `infra/` — configs for Compose services (MediaMTX, MinIO/RabbitMQ init).
- `docker-compose.yml` — `docker compose up` starts infrastructure only (PostgreSQL, RabbitMQ with management UI, MinIO), services run from the IDE; `docker compose --profile app up` starts the whole system (demo, NFR-11). `.github/workflows/ci.yml` — tests on every push.
- `docs/` — decisions, traceability, AI-use log, diagrams. Progress and the guideline checklist are outside the repo: `../../z/progress.md`, `../../z/guideline-checklist.md`.
- Thesis: written in Overleaf and kept outside this repository (local build copies in `../paper/`, rules in `../paper/CLAUDE.md`).
- Services talk through RabbitMQ; files go to MinIO; everything runs with Docker Compose.

Folders are created as the work reaches them.

## Commands

- Infrastructure: `docker compose up -d` (PostgreSQL on 5433, RabbitMQ 5672 + UI 15672, MinIO 9000 + console 9001). Whole system: `docker compose --profile app up -d --build`, UI on http://localhost:3000.
- Backend (`backend/`): `./mvnw spring-boot:run` (needs the infrastructure), `./mvnw test` (Testcontainers, Docker must run).
- CV (`cv/`): venv in `cv/.venv` (Python 3.12, `py -3.12 -m venv .venv`, `pip install -e ".[dev]"`). Run: `.venv/Scripts/python -m uvicorn app.main:app --port 8000`; tests `.venv/Scripts/python -m pytest -q`; lint `.venv/Scripts/ruff check .`. Model: `MODEL_PATH` (default `../ml/weights/ppe.onnx`).
- Frontend (`frontend/`): `npm run dev` (proxy `/api` → :8080), `npm test`, `npm run lint`, `npm run build`.
- E2E: `.\e2e\run.ps1` (or `e2e/run.sh`) builds and starts the isolated stack next to the demo one (no host ports, own volumes), runs the tests, always ends with `down -v`. One class: `.\e2e\run.ps1 -Dtest=UploadTest`. Reports in `e2e/target/surefire-reports/`, failure snapshots (screenshot, page.html, console.log, info.txt) in `e2e/target/failures/`. Threads = sessions: `E2E_THREADS` (default 3). Never run e2e against the demo stack: it would add test videos to its database.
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
- Code comments, identifiers, commit messages and docs in English. Working notes outside the repo (`../../z/`) may be in Russian. Chat with the user in Russian.
- The user makes all commits. Propose a message, never run `git commit` or `git push`.
- The graded repo `safety-monitoring` is on GitHub only (branch `dev`); the local copy and `samples/` were removed on 2026-12-21. Touch it only when the user asks.
- This repository (`monitoring-test`) is the private working repo, not the graded one. Commit message quality here does not matter; do not comment on it. The graded history is in `safety-monitoring`. Work tracking lives outside the repo: `../../z/progress.md` (session log) and `../../z/tasks.md` (open tasks, technical notes).
- Thesis Section 5 (Application): the user decided not to think about it for now. Do not bring it up unless the user asks.

## Workflow

- Skills and agents live in `D:\IT\diplo\.claude\`: start Claude in `D:\IT\diplo`, not in this folder.
- Start of session: `/sync-check` (not `/status`: that name is a built-in Claude Code command). End: `/wrap`.
- Since 2026-12-21 all work is on the PC (the laptop is not used for now). Weights go to `ml/weights/` (ignored).
- New requirement: `/feature FR-xx`. Experiment run: `/experiment E1`.
- Thesis review: `thesis-reviewer` agent. Requirement coverage: `trace-checker` agent. Missing doc comments: `doc-checker` agent.
