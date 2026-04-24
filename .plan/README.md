# `.plan` — process, decisions, and AI usage

This folder standardizes **how we plan**, **what we decided**, and **how AI tools fit in**, without mixing that content into production source trees.

## Files

| File | Purpose |
|------|---------|
| [`prompts.md`](prompts.md) | Reusable **prompts**, norms for AI use, examples. |
| [`plan.md`](plan.md) | **Current** goal/scope/approach checklist (living plan). |
| [`decisions.md`](decisions.md) | Durable **decision log** (ADR-style); human choice + optional AI note. |
| [`iterations.md`](iterations.md) | **Session log**—what happened when; summarize, don’t dump transcripts. |

## Process (short)

1. Capture intent in **`plan.md`** before large changes (or update it as you go).
2. Reuse or refine **`prompts.md`** when starting AI chats so context stays consistent.
3. Record non-obvious choices in **`decisions.md`**.
4. Append session notes to **`iterations.md`**; promote stable learnings to **decisions** when needed.

## Decisions

- **Stable / cross-cutting** → `decisions.md` (with date and consequences).
- **Ephemeral / play-by-play** → `iterations.md`.

## AI usage

- AI assistants may **draft** plans, code, and tests; **humans** merge, review, and own outcomes.
- Never commit **secrets** or production credentials in any `.plan` file.
- Use **`*.local.*`** files under `.plan/` for machine-private snippets (see root `.gitignore`).

## Local-only files

Patterns like `.plan/*.local.*` and `.plan/_private/` are **ignored by Git**—use them for scratch prompts or notes you do not want in the remote repository.
