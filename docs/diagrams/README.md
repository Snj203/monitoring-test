# Diagrams

TikZ sources for thesis Section 3 and the slides. Rendered files are in `out/` and kept in git, so they can be used without LaTeX: `out/*.pdf` for the thesis (`\includegraphics`), `out/*.png` (300 dpi) for slides.

| File | What it shows | State |
|---|---|---|
| `c4_context` | C4 level 1: system, users, cameras, Telegram, workers | target |
| `c4_container` | C4 level 2: Compose services and their links; dashed = after the MVP | MVP + target |
| `c4_container_vertical` | Same as `c4_container`, portrait layout for the thesis page | MVP + target |
| `seq_mvp_upload` | Upload → queue → CV → result page (FR-01–FR-03), as in the code | MVP |
| `seq_incident` | Live frame → incident → Telegram → officer's decision (FR-04, 07, 10, 12, 14) | target |
| `state_incident` | Incident life cycle (plan 6.3, FR-07) | target |
| `state_job` | Video job status `QUEUED → PROCESSING → DONE / FAILED` (`VideoJobStatus`) | MVP |
| `er` | Database: MVP tables (orange) and the target design (blue) | MVP + target |
| `er_vertical` | Same as `er`, portrait layout for the thesis page | MVP + target |
| `deployment` | Company server, LAN cameras, outbound-only Telegram, demo VPS for the committee | target |

Build (MiKTeX or TeX Live, from this folder): `bash build.sh` for all, `bash build.sh er` for one. Shared colours and box styles are in `style.tex`. Intermediate files go to `build/` (ignored).

When the code changes (new tables, queues, statuses), update the matching diagram: `seq_mvp_upload`, `state_job` and the orange part of `er` / `er_vertical` describe what is built; keep the wide and portrait versions in step.
