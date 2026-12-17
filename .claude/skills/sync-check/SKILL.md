---
name: sync-check
description: Start-of-session summary - where the project stands and what to do next. Use when the user types /sync-check or asks "где мы", "что дальше", "что делаем сегодня".
---

1. Read `docs/progress.md`: the last entry for this machine (heading `· pc` or `· laptop`) and its "Next"; skim the other machine's last entry.
2. Run `git status --short` and `git log --oneline -10`.
3. Find the current week in `../../z/exec_plan_ru.md` (section 5, phase table by dates; today's date is in the context).
4. Read `talk.md` (shared board between the laptop and PC sessions): tasks marked for this machine, open items in "Передать" and unchecked files in "### пользователь файлы" (files outside git the user must carry by hand).
5. Compare: what the plan expects by now vs what is done (progress + commits).

Answer in Russian, at most 12 lines:
- Сделано с прошлого раза (1–3 пункта).
- Неделя по плану: задачи кода и текста.
- Отставание: нет / N дней, и что из списка сокращений (раздел 7) стоит резать, если больше недели.
- Предложение на сегодня: 1–3 задачи, которые влезают в 6 часов, код и текст отдельно.
- Из `talk.md`: что ждёт эту машину, что передано с другой, какие файлы вне git ещё не перенесены.
- Незакоммиченные изменения, если есть.
