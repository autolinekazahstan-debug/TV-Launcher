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


## Agreed expanded product vision — December 2026

The product is a personal home media center for Android TV boxes, televisions, and projectors. This direction is the visual and product source of truth for future work. Do not drift back to a generic app grid or add decorative features that do not serve the experience.

### Visual system
- Premium, calm, cinematic presentation: graphite and midnight-blue foundations, restrained gold accents, real photography/poster artwork, large readable type, generous spacing.
- Avoid fake 3D, excessive glow, clutter, tiny controls, and fabricated movie metadata.
- Hero artwork may change with focused/featured content only when a real local or remote image exists; otherwise use the branded CAR TUNING KZ visual.
- Cards use consistent geometry, a clear lower text gradient where needed, subtle focus scaling, and a strong but restrained focus ring.
- Themes: Midnight, Aurora, Cinema as the first built-in palettes. Custom wallpapers are a later optional capability.

### Agreed home-screen hierarchy
1. Compact brand/status header: logo, local clock/date, search and settings entry; weather remains optional.
2. Cinematic hero panel with one clear action and real artwork/metadata only when available.
3. Favorites dock/shelf near the top, including user-selected apps such as Lift and Zona when installed.
4. Continue watching / recently opened media. True title-level progress is shown only when a supported integration supplies it; otherwise label app launch history honestly.
5. Movie and series discovery shelves with real posters and source attribution.
6. TV/IPTV, video, music and user-created shelves.
7. Full app library and custom app groups, available without dominating the home screen.

### Personalization and remote behavior
- User can reorder, resize where practical, hide/show, rename, and configure shelves and cards.
- Long-press/OK context actions expose edit operations; normal mode remains clean.
- D-pad is primary: visible focus, predictable directional movement, OK activation, Back behavior, and no touch-only essential action.
- Editors live in a separate customization mode, not permanently in the home content flow.
- Preserve all customization after restart and provide export/import backup in a later milestone.

### Dynamic ambience
- Support local static images first, then animated GIF/video wallpapers as an optional layer.
- Provide dim/blur/overlay controls so text remains legible.
- Pause or reduce animation when not visible or when device performance is constrained.
- Seasonal overlays such as snow are optional, lightweight, and must never obscure focus or block remote interaction.

### Technical truth and constraints
- Keep Kotlin + Jetpack Compose; use Compose Foundation lazy layouts and TV-focused components/patterns for remote navigation.
- Use Android package/launcher APIs for installed apps and Android MediaSession/MediaController for compatible now-playing metadata and transport controls.
- Third-party apps such as Lift and Zona do not automatically expose watched-title history or playback position. Never promise per-title resume unless a documented public integration or user-authorized accessible source exists.
- Movie posters and metadata require a legitimate accessible source; cache locally, handle offline/error states, and show attribution. Do not imply that a catalog card grants streaming rights.
- Video wallpaper playback is technically possible but more expensive than still images; implement behind a user setting, test on target hardware, and stop playback when backgrounded.
- Avoid requiring API keys, subscriptions, accounts, or cloud services for core launcher behavior. Optional online metadata can be added only if a suitable key-free source and its terms are verified.

### Non-negotiable acceptance principles
- The home screen must look intentional and useful at 720p and 1080p from normal viewing distance.
- No editor controls on the default home screen.
- No dead buttons, fake progress bars, invented ratings, or placeholder posters presented as real.
- Preserve current working features; implement incrementally in the single approved feature branch.
- A milestone is not complete until CI succeeds and the resulting APK artifact is checked. TV-device behavior still needs physical or emulator smoke testing.
