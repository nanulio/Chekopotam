# Project roles

Codex remains responsible for product scope, architecture, integrating changes, checking the shared project state, and reporting verified results. Specialists are assigned bounded tasks on demand; they are not permanent background workers.

## On-demand specialists

- **Product researcher:** clarify user needs, compare familiar products, and keep the first release small.
- **UX/design reviewer:** explore screen flows, visual directions, accessibility, and Android conventions.
- **Android engineer:** advise on Kotlin, Compose, local storage, notifications, and implementation slices.
- **Habit logic specialist:** review schedules, one-time task semantics, history edits, streak calculations, and reminders.
- **Independent QA reviewer:** inspect each completed slice for correctness, privacy, accessibility, and portability. Read-only unless explicitly assigned an implementation task.

The main agent assigns one concrete output per task, avoids overlapping file edits, and checks recommendations against current sources and project files. No agent commits or pushes without explicit authorization.
