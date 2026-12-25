# Project status — TV-Launcher

Last reviewed: 2026-12-26. Default branch: `main`.

## Реализовано в main
- Compose-based Android TV/projector launcher foundation.
- App discovery, favorites/recent, search and D-pad focus behavior.
- Architecture documents current behavior and the limits of external catalog metadata.

## В работе
- PR #6 remains Draft. It adds persistent user-defined app groups/shelves and Lift/Zona favorite seeding.
- PR #6 is a large branch (62 commits); GitHub currently reports mergeable=false.
- Latest recorded branch CI run 50178512244 passed APK assembly only.

## Запланировано
- Unit tests for shelf persistence/order/missing packages.
- Physical D-pad, remote-control and projector testing.
- Validate Lift/Zona launch and content rows without assuming private playback history.

## Блокеры
- No physical Android TV/projector test recorded.
- Resolve PR #6 merge conflict/status and review large MainActivity changes before considering merge.
