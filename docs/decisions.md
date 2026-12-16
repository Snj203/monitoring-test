# Decisions

Short records of technical choices: what was chosen, alternatives, why. Source for the "technology selection" part of Section 3. Newest on top.

Format:

```markdown
## YYYY-MM-DD — <decision>
- Context: ...
- Options: A / B / C
- Chosen: ... because ...
- Consequences: licenses, risks, what to measure
```

## 2026-12-16 — Video processing pipeline (FR-01–FR-03)
- Context: MVP for the pre-defense; CPU only; NFR-05 (1-min 720p in ≤ 3 min).
- Chosen: backend stores the file in MinIO, then the DB row, then publishes `{jobId, bucket, objectKey}` to `video.jobs`; CV answers on `video.events` with `PROCESSING` and `DONE`/`FAILED` (plain JSON, camelCase). Status only moves forward (`VideoJobStatus.canMoveTo`), late or repeated events are ignored. CV analyses 5 frames/s (`SAMPLE_FPS`), writes per-frame boxes to `results/{id}/detections.json` and one snapshot per violation interval; hits of one type with gaps ≤ 1 s form one interval (no tracking yet, FR-04 replaces this). Browser gets the video and snapshots through presigned MinIO links, boxes through the backend.
- Upload check: extension + first bytes (`ftyp`/RIFF AVI); real decoding check in CV, reported as `FAILED` with a reason.
- Inference: ONNX Runtime with own letterbox/NMS code, no Ultralytics package at runtime (AGPL-3.0 stays in training only). Class names come from the ONNX metadata, mapping to violations in `cv/class_map.json`, so a new model needs no code change.
- CV worker: one job at a time; the job runs in a thread while the consumer thread keeps RabbitMQ heartbeats; ack after the result event is sent.
- Consequences: several people with the same violation at once give one interval until FR-04; frames are analysed at 5 fps, so boxes in the player update 5 times per second.

## 2026-12-16 — Versions and images
- Spring Boot 4.2 (not 3.x as in the plan: 3.x open-source support has ended), Jackson 3, Testcontainers 2. Python 3.12, React 19 + Vite 8 + TypeScript, React Router 7, Vitest.
- MinIO: the official `minio/minio` image is no longer published; `cgr.dev/chainguard/minio:latest` (built from source by Chainguard; only `latest` is free, so the version is not pinned). Alternatives if it disappears: RustFS, SeaweedFS (both S3-compatible).
- PostgreSQL in Compose is published on host port 5433 (`DB_PORT`), because the laptop already runs a local PostgreSQL on 5432.

## 2026-12-16 — Repository layout, build tools, Compose modes
- Context: monorepo for three services + ML; short time to the pre-defense; dev on a laptop (24 GB RAM, i5-1235U), training on a PC (GTX 1650 Super).
- Chosen: `backend/` (Maven, not Gradle — user's preference), `cv/`, `frontend/` (Vite), `ml/`, `infra/`, one `docker-compose.yml`. Default `docker compose up` = infrastructure only, services from the IDE for fast debugging; profile `app` = full system for demo and reproducibility (NFR-11). Backend packaging by layer: controller / service + service/impl / repository (+ repository/impl when needed).
- Consequences: two run modes must both stay working; CI builds every service.

## 2026-12-16 — Hardware roles
- PC (i5-9400F, no AVX-VNNI, 16 GB, GTX 1650 Super): training (CUDA), overnight runs, E1 stand "cheap old server".
- Laptop (i5-1235U with AVX-VNNI, Iris Xe, 24 GB): development with full Compose stack, second E1 stand (INT8 gain, OpenVINO on iGPU). U-series throttles: measure on mains power, max performance mode, and record it.

## 2026-11-19 — Initial stack (from the project plan)
- Context: CPU-only on-premise system, async video processing, roles and incidents, thesis category Full-Stack.
- Chosen: Spring Boot backend, FastAPI CV service, React + TypeScript frontend, PostgreSQL + Flyway, RabbitMQ, MinIO, Docker Compose. Detection models compared in E1 (YOLO family, YOLOX, RT-DETR) on PyTorch / ONNX Runtime / OpenVINO.
- Full justification and alternatives: `../../z/ext_plan_eng.md` section 7.
- Licenses to watch: Ultralytics is AGPL-3.0; SH17 is non-commercial only; YOLOX and RT-DETR are Apache-2.0.
