# results — что сделано и как разложить работу по коммитам и samples

Рабочий файл (по-русски, как `talk.md` и `split.md`, в samples не попадает). Состояние на 2026-12-17, вечер. Продолжение `split.md`: samples 1–4 уже собраны по нему из `dbb7769`; здесь — всё, что сделано после, и план sample5–9.

## 1. Итог: что готово

**MVP для предзащиты готов.** Минутное видео 720p загружается через веб-интерфейс, обрабатывается за 18–24 с на CPU и даёт список нарушений со снимками; клик по нарушению переводит видео на нужную секунду.

| Требование | Статус | Чем подтверждено |
|---|---|---|
| FR-01 Загрузка видео, асинхронная обработка | готово | backend 13 тестов (Testcontainers), `cv/tests/test_jobs.py`, `UploadForm.test.tsx` |
| FR-02 Детекция: каска | готово | YOLO11n head/helmet, test mAP@0.5 0.973 (`ml/results/train_hhw_yolo11n.md`) |
| FR-02 Детекция: жилет, санитарный набор | не начато | жилет — SH17 после предзащиты (к 26.01), санитарный — Ф2 |
| FR-03 Страница результата | готово | `VideoResultPage.test.tsx`, проверено глазами, скриншоты |
| FR-04 Трекинг + фильтр по времени | код готов, приёмка — в E2 | `cv/tests/test_tracking.py`; демо: 20 интервалов → 10 (≈ по одному на человека) |
| FR-05–FR-17 | не начато | план Ф1б (до 26.01) и Ф2 |
| NFR-05 Минута 720p ≤ 3 мин | выполнено | 18,5–24,4 с на ноутбуке (`docs/traceability.md`) |
| NFR-03 mAP@0.5 ≥ 0.80 | выполнено для каски | 0.973; жилет и санитарные — позже |
| NFR-01 ≥ 10 FPS на CPU | предварительно да | 29 FPS (i5-9400F), 32 FPS (i5-1235U), только сеть; полный E1 — февраль |

Готовность ядра по функциям: 2 из 17 FR готовы полностью (FR-01, FR-03), 2 в работе (FR-02 — каска есть, жилета нет; FR-04 — код есть, приёмки нет).

Тесты: backend 13, cv 32, frontend 10 (+ lint, build). CI на GitHub падает — чинить после 23.12.

Исследование: обучение модели, замеры скорости на двух CPU, анализ ошибки head+helmet → `ml/results/summary.md`. Диаграммы для раздела 3 и слайдов — `docs/diagrams/out/`.

Текст: раздел 1 — надиктован автором (`paper/v3`), раздел 2 — таблицы FR/NFR из плана, проза ИИ (переписать по `z/skeleton_s2.md`), раздел 3 — ИИ из v1.

## 2. Код по папкам

| Папка | Что внутри | Кто делал |
|---|---|---|
| `backend/` | Spring Boot 4.2, Java 21, Maven, package-by-layer (`controller`, `service` + `impl`, `repository`, `entity`, `dto`, `messaging`, `config`, `exception`). Загрузка видео с проверкой формата → MinIO → задача в `video.jobs`; приём событий из `video.events`; API видео, нарушений, детекций. Flyway V1. | laptop |
| `cv/` | FastAPI, Python 3.12. `detector.py` — YOLO на ONNX Runtime (свой letterbox и NMS, подавление head/helmet на одной голове, число потоков `ORT_THREADS`); `tracking.py` — ByteTrack (`trackers`); `violations.py` — интервалы нарушений по человеку и фильтр T; `processor.py`, `worker.py`, `jobs.py` — обработка видео из очереди, снимки, `detections.json`. | laptop (+ функция подавления с ПК) |
| `frontend/` | React 19 + Vite + TS. Загрузка с прогрессом, список видео со статусами, страница результата: видео с рамками, список нарушений, переход к моменту. nginx для полной системы. | laptop |
| `ml/` | `prepare_dataset.py` (подмножество классов), `train.py` (обучение → тест → экспорт ONNX), `bench.py` (скорость на CPU), `eval_overlap.py` (head+helmet на одной голове); `results/` — таблицы. Датасеты и веса не в git. | pc |
| `docker-compose.yml`, `.env.example` | по умолчанию PostgreSQL (5433), RabbitMQ, MinIO; профиль `app` — вся система | laptop |
| `.github/workflows/ci.yml` | тесты трёх сервисов на push | laptop |
| `docs/` | `traceability.md`, `decisions.md`, `progress.md`, `ai-usage.md`, `guideline-checklist.md`, `slides-draft.md`, `diagrams/` (TikZ → PDF/PNG) | оба |
| `paper/` | `old/` — BSR, `cur/` — первый каркас; рабочие версии `v1`–`v3` не в git (см. п. 5) | pc + автор |

## 3. Что в samples 1–4 (`../samples/`, пересобраны на ПК 17.12)

| Sample | Содержание |
|---|---|
| sample1 | Инфраструктура (Compose) и каркас backend |
| sample2 | Backend: загрузка видео и API задач (FR-01) |
| sample3 | CV-сервис: детекция, интервалы, воркер очереди (FR-02, на заглушке) |
| sample4 | MVP: страница результата, CI, документы (FR-03) |

## 4. Новые стадии: sample5–9

Коммиты в этом репозитории перемешаны между машинами («pc intermediate», «laptop wrap»), поэтому снимки делаются, как sample1–4: из текущего состояния файлов по спискам ниже. Каждый файл целиком входит в одну стадию. Каждый sample = предыдущий + файлы стадии; каждая стадия оставляет проект рабочим. Общие документы (`docs/decisions.md`, `traceability.md`, `progress.md`, `ai-usage.md`) меняли много раз — они целиком в последней стадии.

### sample5 — ML: данные и обучение модели каски

Файлы: `ml/prepare_dataset.py`, `ml/train.py`, `ml/requirements.txt`, `ml/results/train_hhw_yolo11n.md`.

```bash
git add ml/prepare_dataset.py ml/requirements.txt
git commit -m "Add dataset preparation script for Hard Hat Workers" -m "Keeps only head and helmet classes and hard-links images; person is dropped as too sparse."
git add ml/train.py ml/results/train_hhw_yolo11n.md
git commit -m "Add training and ONNX export; first YOLO11n model (mAP@0.5 0.973)" -m "Train, evaluate on the test split, export to ONNX in the format the CV service reads. 113 epochs, early stop."
```

Проверка: `cd ml && .venv/Scripts/python.exe train.py --help`. Модель (`ml/weights/ppe.onnx`) в git не идёт.

### sample6 — Исследование: скорость на CPU

Файлы: `ml/bench.py`, `ml/results/bench_pc.csv`, `ml/results/bench_pc.md`, `ml/results/bench_laptop.csv`, `ml/results/bench_laptop.md`.

```bash
git add ml/bench.py ml/results/bench_pc.csv ml/results/bench_pc.md
git commit -m "Add CPU benchmark and results for i5-9400F" -m "ONNX Runtime FP32 at 640 and 416 px, thread counts; 5 of 6 threads remove the p95 tail."
git add ml/results/bench_laptop.csv ml/results/bench_laptop.md
git commit -m "Add CPU benchmark results for i5-1235U"
```

Проверка: `python ml/bench.py --help`.

### sample7 — Диаграммы архитектуры

Файлы: вся папка `docs/diagrams/` (исходники `.tex`, `style.tex`, `build.sh`, `README.md`, `out/*.pdf`, `out/*.png`).

```bash
git add docs/diagrams
git commit -m "Add architecture diagrams (C4, sequence, states, ER, deployment)" -m "TikZ sources with PDF for the thesis and PNG for slides."
```

Проверка: `cd docs/diagrams && bash build.sh` (нужен MiKTeX).

### sample8 — FR-04: трекинг, фильтр по времени, подавление head/helmet

Файлы: `cv/app/tracking.py`, `cv/app/violations.py`, `cv/app/processor.py`, `cv/app/jobs.py`, `cv/app/detector.py`, `cv/app/config.py`, `cv/app/main.py`, `cv/pyproject.toml`, `cv/Dockerfile`, `cv/tests/test_tracking.py`, `cv/tests/test_violations.py`, `cv/tests/test_detector.py`, `frontend/src/api/types.ts`, `docker-compose.yml`, `.env.example`, `ml/eval_overlap.py`, `ml/results/overlap_hhw.md`.

```bash
git add ml/eval_overlap.py ml/results/overlap_hhw.md
git commit -m "Measure head/helmet boxes on one head" -m "On the test split 3 pairs at conf 0.4; suppressing the weaker box removes them at no cost."
git add cv/app/tracking.py cv/app/violations.py cv/app/processor.py cv/app/jobs.py cv/app/config.py cv/app/main.py cv/app/detector.py cv/pyproject.toml cv/Dockerfile cv/tests frontend/src/api/types.ts docker-compose.yml .env.example
git commit -m "Add person tracking and time filter (FR-04), head/helmet suppression, ORT threads" -m "ByteTrack from trackers on head boxes, violations per track, intervals shorter than T = 2 s dropped. Conflicting head/helmet pairs keep the more confident box. ORT_THREADS setting. Settings give the E2 baselines."
```

Проверка: `cd cv && .venv/Scripts/python -m pytest -q` (32 теста); `docker compose --profile app up -d --build` и прогон демо-видео.

### sample9 — Готовность к демо и документы

Файлы: `frontend/nginx.conf`, `docs/decisions.md`, `docs/traceability.md`, `docs/progress.md`, `docs/ai-usage.md`, `docs/slides-draft.md`, `ml/results/summary.md`, `CLAUDE.md`, `.claude/skills/sync-check/SKILL.md`, `.claude/skills/wrap/SKILL.md`, `.claude/skills/sample/make_sample.py`.

```bash
git add frontend/nginx.conf
git commit -m "Fix 403 on upload through the full system" -m "nginx passed Host without the port, so Spring treated the POST as cross-origin."
git add docs/decisions.md docs/traceability.md docs/progress.md docs/ai-usage.md
git commit -m "Update decisions, traceability and progress for FR-02, FR-04, NFR-05"
git add docs/slides-draft.md ml/results/summary.md
git commit -m "Add pre-defense slides draft and results summary"
git add CLAUDE.md .claude
git commit -m "Update project tooling notes"
```

Проверка: полная система в Compose, загрузка через UI без 403, `docs/traceability.md` открывается.

## 5. Как собирать и что решить

- **Сделано 17.12 на ПК:** все sample1–9 собраны в `../samples/` (+ `INDEX.md`), ноутбук до предзащиты не используется. sample1–4 — из коммита `dbb7769` по `split.md` (как на ноутбуке), sample5–9 — из рабочей папки по спискам выше. Отличия sample9 от рабочей папки — только концы строк (git хранит LF, на диске CRLF).
- **Проверено (на копиях, samples не тронуты):**

  | Sample | Проверка | Итог |
  |---|---|---|
  | sample1 | backend `mvnw compile` | ок |
  | sample2 | backend `mvnw test` (Testcontainers) | 13/13 |
  | sample3 | cv `ruff` + `pytest` | 19/19, ок |
  | sample4 | frontend test + lint + build | 10/10, ок |
  | sample5–7 | `prepare_dataset.py`, `train.py`, `bench.py --help` | ок |
  | sample8 | cv `ruff` + `pytest` | 32/32, ок |
  | sample9 | frontend test + lint + build | 10/10, ок |

- **Как пересобрать:** копия предыдущего sample + файлы стадии из текущего репозитория, затем проверка из «Проверка».
- **Не брать в samples:** `talk.md`, `split.md`, `results.md`, `paper/recordings.txt`, `paper/v1`–`v3` (не в git; `make_sample.py` берёт и неотслеживаемые файлы — поэтому не запускать его на рабочей папке без списков).
- **Решить автору:**
  - Диплом в репозитории: класть ли текст (`paper/v3`) в `safety-monitoring` и с какой стадии. Рекомендация — отдельной стадией после предзащиты, когда текст будет своим.
  - Слияние с ноутбуком (`20dae41`) ещё не закоммичено (`git status` — «All conflicts fixed but you are still merging»): закоммитить до переноса samples в `safety-monitoring`.
  - `paper/cur/v1` удалён из рабочей папки (перенесён в `paper/v1`) — это изменение тоже попадёт в следующий коммит.
