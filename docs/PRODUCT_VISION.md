# CAR TUNING KZ TV Experience

## Product direction

Build an original, premium Android TV launcher for TV boxes and televisions. The product borrows proven interaction patterns from Apple TV and Google TV without copying their layouts, assets, or branding.

### Visual identity
- Deep graphite / midnight-blue surfaces with restrained warm-gold accents.
- Cinematic, content-aware hero area; real app artwork or metadata where available.
- Large readable typography, generous spacing, clear focus states, and consistent card geometry.
- Avoid fake 3D scenes, excessive glow, decorative clutter, and placeholder content presented as real data.
- Keep the interface fast on modest Android TV boxes.

### Home screen structure
1. Brand / status header (brand, local time, settings entry).
2. Featured hero panel with a useful action.
3. User-controlled app shelves.
4. Video and cinema shelf.
5. TV / IPTV shelf.
6. Music shelf.
7. Favorites and recently used apps.
8. Full app library and user-created groups.

The exact order and visibility of shelves must be user-configurable. Empty optional shelves should not occupy prominent space.

### Remote-first interaction
- Every actionable element must be reachable using D-pad navigation.
- Focus is always visible and uses the gold accent without obscuring content.
- OK activates; Back exits dialogs/menus predictably.
- Long-press/context actions expose edit, move, hide, and remove operations where supported.
- Touch input remains supported but is not the primary interaction model.

### Personalization
- Create, rename, delete, reorder, and hide shelves.
- Add/remove installed apps in shelves.
- Create and manage named app groups.
- Reorder favorites.
- Persist all choices across process death and device restart.
- Never silently discard unknown or unavailable packages; hide them from rendering while retaining recoverable user configuration where practical.

### Content and privacy
- Discover installed launchable TV and phone apps through Android package APIs.
- Categorization must be editable; package-name heuristics are fallback suggestions, not authoritative truth.
- External catalogs must clearly identify their source, handle offline/error states, and never imply streaming rights or availability that are not verified.
- Do not require accounts, API keys, subscriptions, or cloud services for core launcher functions.

### Localization and accessibility
- Russian and Kazakh are first-class languages.
- All user-facing controls, dialogs, empty states, and accessibility descriptions must be localized.
- Support large-screen readability, contrast, D-pad focus visibility, and reduced motion where feasible.

## Product principles
1. Build on the existing Kotlin + Jetpack Compose project; do not rewrite from scratch.
2. Preserve working features and migrate incrementally.
3. No merge into `main` without explicit review and a verified build.
4. Every milestone must include code review, build verification, and a concise changelog.
5. Do not claim an APK is installable until the artifact exists and has been checked.
