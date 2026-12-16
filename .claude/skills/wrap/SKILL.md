---
name: wrap
description: End-of-session wrap-up - update docs/progress.md, check traceability and doc comments for the changed code, propose a commit. Use when the user types /wrap or says "заканчиваем", "на сегодня всё".
---

1. Look at the work of this session: `git status --short`, `git diff --stat`, and the conversation.
2. Add an entry at the top of `docs/progress.md`:

   ```markdown
   ## YYYY-MM-DD
   - Done: ...
   - Problems / open: ...
   - Next: ...
   ```

   Facts only, 3–8 lines. Hours if the user mentioned them.
3. If a feature was finished, check its row in `docs/traceability.md`; add or fix it.
4. If an architectural or tool choice was made (library, model, format, rejected alternative), add an entry to `docs/decisions.md`.
5. If Claude drafted text in `paper/cur/` this session, make sure each block starts with `% AI-draft`.
6. Quick doc-comment check on changed source files: list symbols without a doc comment (fix them if the user agrees).
7. Propose a commit: list of files and a message (English, imperative, ≤ 72 chars, body if needed). The user commits; never run `git commit` or `git push`.
8. Update `../../z/talk.md`: task checkboxes, one line in "Журнал" (`date · laptop|pc · what`), anything the other machine needs in "Передать". Remind the user that `z/` is not in git and must be copied to the other machine.
9. If the work finishes a stage, suggest `/sample` (full project copy into `../samples/sampleN`).

Answer in Russian, short.
