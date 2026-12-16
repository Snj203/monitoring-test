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

## 2026-12-16 — Repository layout, build tools, Compose modes
- Context: monorepo for three services + ML; short time to the pre-defense; dev on a laptop (32 GB RAM, i5-1235U), training on a PC (GTX 1650 Super).
- Chosen: `backend/` (Maven, not Gradle — user's preference), `cv/`, `frontend/` (Vite), `ml/`, `infra/`, one `docker-compose.yml`. Default `docker compose up` = infrastructure only, services from the IDE for fast debugging; profile `app` = full system for demo and reproducibility (NFR-11). Backend packaging by layer: controller / service + service/impl / repository (+ repository/impl when needed).
- Consequences: two run modes must both stay working; CI builds every service.

## 2026-12-16 — Hardware roles
- PC (i5-9400F, no AVX-VNNI, 16 GB, GTX 1650 Super): training (CUDA), overnight runs, E1 stand "cheap old server".
- Laptop (i5-1235U with AVX-VNNI, Iris Xe, 32 GB): development with full Compose stack, second E1 stand (INT8 gain, OpenVINO on iGPU). U-series throttles: measure on mains power, max performance mode, and record it.

## 2026-11-19 — Initial stack (from the project plan)
- Context: CPU-only on-premise system, async video processing, roles and incidents, thesis category Full-Stack.
- Chosen: Spring Boot backend, FastAPI CV service, React + TypeScript frontend, PostgreSQL + Flyway, RabbitMQ, MinIO, Docker Compose. Detection models compared in E1 (YOLO family, YOLOX, RT-DETR) on PyTorch / ONNX Runtime / OpenVINO.
- Full justification and alternatives: `../../z/ext_plan_eng.md` section 7.
- Licenses to watch: Ultralytics is AGPL-3.0; SH17 is non-commercial only; YOLOX and RT-DETR are Apache-2.0.
