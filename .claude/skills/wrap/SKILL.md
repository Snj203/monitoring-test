---
name: wrap
description: End-of-session wrap-up - update docs/progress.md, check traceability and doc comments for the changed code, propose a commit. Use when the user types /wrap or says "заканчиваем", "на сегодня всё".
---

1. Look at the work of this session: `git status --short`, `git diff --stat`, and the conversation.
2. Get the other machine's latest work before writing shared files: `git pull --rebase --autostash`. If it reports a conflict, stop and tell the user; do not resolve it silently.
3. Add an entry at the top of `docs/progress.md`. The heading names the machine (`pc` or `laptop`, from the hardware in the context or ask the user), so `/sync-check` on each machine reads its own "Next":

   ```markdown
   ## YYYY-MM-DD · pc|laptop
   - Done: ...
   - Problems / open: ...
   - Next: ...
   ```

   Facts only, 3–8 lines. Hours if the user mentioned them.
4. If a feature was finished, check its row in `docs/traceability.md`; add or fix it.
5. If an architectural or tool choice was made (library, model, format, rejected alternative), add an entry to `docs/decisions.md`.
6. If Claude drafted text in the thesis (`../paper/`) this session, make sure each block starts with `% AI-draft`.
7. Quick doc-comment check on changed source files: list symbols without a doc comment (fix them if the user agrees).
8. Propose a commit: list of files and a message (English, imperative, ≤ 72 chars, body if needed). The user commits; never run `git commit` or `git push`.
9. Update `talk.md`: task checkboxes, one line in "Журнал" (`date · laptop|pc · what`), anything the other machine needs in "Передать"; every file outside git (weights, videos, datasets) the other machine needs goes as a `- [ ]` line in "### пользователь файлы". Remind the user to commit and push it so the other machine gets it with `git pull`.
10. If the work finishes a stage, suggest `/sample` (full project copy into `../samples/sampleN`).

Answer in Russian, short.
