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

## 2026-11-19 — Initial stack (from the project plan)
- Context: CPU-only on-premise system, async video processing, roles and incidents, thesis category Full-Stack.
- Chosen: Spring Boot backend, FastAPI CV service, React + TypeScript frontend, PostgreSQL + Flyway, RabbitMQ, MinIO, Docker Compose. Detection models compared in E1 (YOLO family, YOLOX, RT-DETR) on PyTorch / ONNX Runtime / OpenVINO.
- Full justification and alternatives: `../../z/ext_plan_eng.md` section 7.
- Licenses to watch: Ultralytics is AGPL-3.0; SH17 is non-commercial only; YOLOX and RT-DETR are Apache-2.0.
