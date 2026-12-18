# paper/ — thesis text

- `cur/` — current thesis (English). Structure is fixed by the guideline: 5 sections, main body ≥ 20 pages, abstracts in Kyrgyz, Russian and English. Section requirements: `../docs/guideline-checklist.md`.
- `old/` — accepted BSR proposal (chapters 1–3). Source material for `cur/`. Leftovers from the template (acknowledgements about another topic, sample links, sample figures) must not reach `cur/`.

## cur/ layout

`main.tex` (title page, declaration, abstracts, contents), `frontmatter/` (abstracts EN/RU/KG, abbreviations), `sections/section1_problems.tex` … `section5_application.tex`, `appendices/`, `figures/`, `references.bib`. Placeholders in `[...]` (supervisor, department, date) stay until the user fills them.

`% TODO (author)` comments in section files list what to write and what to reuse from `old/`.

## Build

Local MiKTeX + LaTeX Workshop (default latexmk recipe). From `cur/`: `latexmk -pdf -interaction=nonstopmode main.tex`. pdfLaTeX + BibTeX (biblatex, authoryear). Build files and `main.pdf` are git-ignored. Cyrillic needs the `cm-super` MiKTeX package (installed).

## Text and AI

Claude may draft text in `cur/`: the user rewrites it by hand later. The 70/30 limit (plagiarism + AI-generated ≤ 30 %) also applies at Pre-defence I: the official template (`../../../FEI Pre-defence I presentation template.pdf`) asks for the originality percentage and AI prompt records. Start every drafted block with `% AI-draft` so the user sees what is still to rewrite; the marker is removed after rewriting.

Every factual claim and statistic needs a citation. Don't invent references: only sources the user gave, sources from `old/`, or ones checked online; record DOI or URL in `references.bib`.
