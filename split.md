# split — как разбить работу на коммиты и samples

Рабочий файл для Claude и пользователя (по-русски, как `talk.md`). Описывает незакоммиченную работу сессии ноутбука 2026-12-16 и план её разбивки. После разбивки и создания samples файл можно удалить или очистить.

## Что сделано (сессия laptop, 2026-12-16)

- Скилл `/status` переименован в `/sync-check` (`/status` — встроенная команда Claude Code); `/wrap` делает `git pull` и пишет машину в заголовке `progress.md` (правка с ПК).
- Docker Compose: по умолчанию PostgreSQL (хост-порт 5433), RabbitMQ, MinIO (`cgr.dev/chainguard/minio`, официальный образ больше не публикуется); профиль `app` — backend, cv, frontend. `.env.example`.
- Backend (Spring Boot 4.2, Java 21): загрузка видео с проверкой формата → MinIO → строка в БД → сообщение в `video.jobs`; приём событий из `video.events`; API `POST/GET /api/videos`, `GET /api/videos/{id}`, `/detections`. Flyway V1. 13 тестов (Testcontainers).
- CV (Python 3.12, FastAPI): YOLO на ONNX Runtime (свой letterbox/NMS, без Ultralytics), классы → нарушения через `class_map.json`, анализ 5 кадров/с, интервалы нарушений, снимки, `detections.json`; воркер RabbitMQ; `/health`. 19 тестов.
- Frontend (React 19, Vite 8, TS): загрузка с прогрессом, список видео со статусами, страница результата — видео с рамками, список нарушений, клик → переход к секунде. 10 тестов (Vitest), включая приёмочный FR-03.
- CI GitHub Actions: три job'а (backend, cv, frontend). На GitHub ещё не запускался.
- Документы: traceability (FR-01–FR-03), decisions (конвейер, версии, MinIO, порт 5433), команды в `CLAUDE.md`, README (quick start), ai-usage, `talk.md`.
- Весь путь проверен в Compose с моделью-заглушкой `ml/weights/fake-smoke.onnx` (в git не попадает). Настоящую модель ждём с ПК.

## Коммиты

Порядок важен: каждый коммит оставляет проект в рабочем состоянии (проверка — в последней строке пункта). Каждый файл целиком входит ровно в один коммит, частичных `git add -p` не нужно. Команды — из корня `monitoring-test`.

### 1. Rename /status skill to /sync-check

```bash
git add -A .claude
git commit -m "Rename /status skill to /sync-check; wrap pulls before writing" -m "/status is a built-in Claude Code command, so the project skill never ran. /wrap now runs git pull first and tags progress entries with the machine (pc/laptop)."
```

### 2. Docker Compose infrastructure

```bash
git add docker-compose.yml .env.example .gitignore ml/weights/README.md
git commit -m "Add Docker Compose infrastructure: PostgreSQL, RabbitMQ, MinIO" -m "Default 'docker compose up' starts infrastructure only; profile 'app' adds the services (their images build from later commits). MinIO image from Chainguard, PostgreSQL on host port 5433. ml/weights/ is ignored except its README."
```

Проверка: `docker compose up -d` — три контейнера healthy. (`--profile app` до коммита 7 не собирается.)

### 3. Backend skeleton: config, storage, schema

```bash
git add backend/.gitattributes backend/.gitignore backend/.mvn backend/mvnw backend/mvnw.cmd backend/pom.xml \
  backend/src/main/java/kg/safety/monitoring/MonitoringBackendApplication.java \
  backend/src/main/java/kg/safety/monitoring/config \
  backend/src/main/java/kg/safety/monitoring/service/StorageService.java \
  backend/src/main/java/kg/safety/monitoring/service/impl/MinioStorageServiceImpl.java \
  backend/src/main/java/kg/safety/monitoring/exception/StorageException.java \
  backend/src/main/resources \
  backend/src/test/java/kg/safety/monitoring/TestcontainersConfiguration.java \
  backend/src/test/java/kg/safety/monitoring/TestMonitoringBackendApplication.java
git commit -m "Add backend skeleton: Spring Boot 4.2, config, MinIO storage, schema" -m "Maven project with PostgreSQL + Flyway, RabbitMQ queues, MinIO clients (internal and presigning), CORS. Flyway V1 creates video_job and violation tables. Testcontainers setup for PostgreSQL, RabbitMQ and MinIO."
```

Проверка: `cd backend && ./mvnw -q compile`.

### 4. Backend: video upload and jobs (FR-01, FR-03 API)

```bash
git add backend/src backend/Dockerfile backend/.dockerignore
git commit -m "Add video upload and job processing API (FR-01, FR-03)" -m "POST /api/videos validates MP4/MOV/AVI by extension and header, stores the file in MinIO, creates a job and publishes it to video.jobs. Events from video.events move the status forward only (QUEUED -> PROCESSING -> DONE/FAILED) and save violations. GET endpoints return jobs, violations with presigned links and per-frame detections. Integration tests with real PostgreSQL, RabbitMQ and MinIO."
```

Проверка: `cd backend && ./mvnw test` (Docker должен работать) — 13 тестов.

### 5. CV: detection and violation intervals (FR-02)

```bash
git add cv/pyproject.toml cv/class_map.json cv/app/__init__.py cv/app/config.py cv/app/detector.py \
  cv/app/violations.py cv/app/processor.py cv/tests/__init__.py cv/tests/conftest.py \
  cv/tests/test_detector.py cv/tests/test_violations.py cv/tests/test_processor.py
git commit -m "Add CV detection core: YOLO on ONNX Runtime, violation intervals (FR-02)" -m "Own letterbox and NMS for YOLOv8/YOLO11 ONNX output, so Ultralytics (AGPL-3.0) is not needed at runtime. Class names come from model metadata and map to violations via class_map.json. Video is analysed at 5 fps; hits of one type with gaps up to 1 s form one interval with a snapshot of its best frame."
```

Проверка: `cd cv && .venv/Scripts/python -m pytest -q` — 14 тестов.

### 6. CV: queue worker and service

```bash
git add cv/app/storage.py cv/app/jobs.py cv/app/worker.py cv/app/main.py \
  cv/tests/test_jobs.py cv/tests/test_health.py cv/Dockerfile cv/.dockerignore
git commit -m "Add CV queue worker and FastAPI service (FR-01)" -m "Consumes video.jobs one at a time, reports PROCESSING and DONE/FAILED to video.events, writes detections.json and snapshots to MinIO. The job runs in a thread while the consumer keeps RabbitMQ heartbeats; the message is acked after the result event. Missing model or undecodable video fail the job with a clear reason. /health shows queue and model state."
```

Проверка: `cd cv && .venv/Scripts/ruff check . && .venv/Scripts/python -m pytest -q` — 19 тестов.

### 7. Frontend: upload, video list, result page

```bash
git add frontend
git commit -m "Add frontend: upload, video list and result page (FR-01, FR-03)" -m "React + TypeScript + Vite. Upload with progress and format/size checks, list with live statuses, result page with bounding boxes drawn over the video and a violation list with snapshots; clicking a violation jumps the video to its start. Russian UI strings kept in one file for FR-17. nginx image proxies /api to the backend."
```

Проверка: `cd frontend && npm test && npm run lint && npm run build`; затем `docker compose --profile app up -d --build` — вся система.

Внутри frontend делить не стоит: `App.tsx` ссылается на обе страницы, промежуточные версии пришлось бы писать руками.

### 8. CI

```bash
git add .github
git commit -m "Add CI: backend, CV and frontend tests on every push"
```

### 9. Docs

```bash
git add CLAUDE.md README.md docs talk.md split.md
git commit -m "Update docs: commands, quick start, decisions, traceability for FR-01..03"
```

## Samples

Sample — полная копия проекта на момент коммита. `make_sample.py` берёт и неотслеживаемые файлы, поэтому снимок промежуточного коммита делать не из рабочей папки, а из отдельного worktree:

```bash
git worktree add ../mt-snap <hash коммита>
cd ../mt-snap && python .claude/skills/sample/make_sample.py "<описание>"
cd ../monitoring-test && git worktree remove ../mt-snap
```

Предлагаемые точки (каждая включает предыдущие):

| Sample | После коммита | Описание |
|---|---|---|
| sample1 | 3 | Infrastructure and backend skeleton |
| sample2 | 4 | Backend: video upload and jobs API (FR-01) |
| sample3 | 6 | CV service: detection, intervals, queue worker (FR-02) |
| sample4 | 9 | MVP: frontend result page, CI, docs (FR-03) |

`talk.md` и `split.md` в samples не попадают: они в списке `EXCLUDED` в `make_sample.py`.
