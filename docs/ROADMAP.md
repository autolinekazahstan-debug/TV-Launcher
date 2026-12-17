# CAR TUNING KZ TV — Delivery Roadmap

This roadmap is the agreed implementation sequence for the single working branch `feature/custom-app-groups-and-shelves`. Keep `main` untouched until the user explicitly approves a reviewed, verified release.

## Milestone 0 — Baseline and safety
- [x] Record product direction and acceptance criteria.
- [x] Keep work isolated on the shared development branch.
- [x] Verify the Android CI workflow and capture a successful baseline debug build (run 50151639055, commit a97a4d9; artifact uploaded).
- [x] Add a repeatable smoke-test checklist for Android TV / TV Box (`docs/TV_DEVICE_SMOKE_TEST.md`).

## Milestone 1 — Home screen visual foundation
- [x] Refresh the header hierarchy and hero proportions, typography, spacing, and branded panel.
- [ ] Add a genuinely useful status area (local time; weather only if an optional source is later chosen).
- [x] Add persistent built-in wallpaper themes (Midnight, Aurora, Cinema) selectable from the TV home header.
- [x] Replace generic hero copy with a deliberate CAR TUNING KZ brand panel.
- [x] Keep the hero free of fabricated artwork or fake media metadata.
- Acceptance: readable at 720p and 1080p, coherent at common TV viewing distances, no clipped focus states.

## Expanded visual and media roadmap (locked direction)

The detailed product and visual source of truth is `docs/PRODUCT_VISION.md`. The sequence below extends the existing milestones; it does not replace the safety and acceptance gates.

### Phase A — Home-screen composition
- [ ] Refine compact header/status hierarchy and remove hardcoded labels into Russian/Kazakh resources.
- [ ] Make the hero cinematic but useful, with real art only when available and a clear action.
- [ ] Place favorites directly after the hero; keep edit/reorder controls hidden outside customization mode.
- [ ] Tune spacing, card geometry, focus scale/ring, and 720p/1080p layouts.
- [ ] Physically validate the screen on TV/projector with D-pad.

### Phase B — Media shelves
- [ ] Build a real poster-card component with loading, offline, missing-art and attribution states.
- [ ] Add a recent-app / recently-opened shelf with honest labels.
- [ ] Investigate Lift and Zona package identity and publicly supported integrations; do not assume access to their internal playback history.
- [ ] Add title-level Continue Watching only when a source actually provides title and position.
- [ ] Improve discovery catalog only with a verified, permitted metadata/artwork source.

### Phase C — Personalization
- [ ] Let users reorder and hide shelves from a focused remote-first editor.
- [ ] Add card/shelf size presets (compact, standard, wide) before arbitrary freeform positioning.
- [ ] Add local image wallpaper picker and readable overlay controls.
- [ ] Consider GIF/video wallpapers only after static wallpaper and performance tests.
- [ ] Add backup/restore for launcher customization.

### Phase D — Ambient and polish
- [x] Remove the seasonal snow overlay and Santa animation entirely; keep the home screen lightweight and distraction-free.
- [ ] Add idle screensaver/ambient mode with a safe timeout and clear exit.
- [ ] Add optional clock/date and optional weather provider only if it can work without mandatory credentials.
- [ ] Audit D-pad focus graph, accessibility descriptions, localization and memory/performance.

## Milestone 2 — Shelf constructor
- [x] Connect the existing LauncherShelf model and persistence store to the home screen.
- [x] Seed a sensible default shelf on first launch without overwriting saved or intentionally empty user configurations.
- [x] Implement create, rename, hide/show, delete, and reorder actions.
- [x] Implement adding/removing installed apps from a shelf.
- [x] Persist shelf order, visibility, names, and app membership in SharedPreferences.
- [ ] Acceptance: verify all operations with a physical D-pad and after force-stop/relaunch.

## Milestone 3 — Remote-first navigation
- [x] Add a deterministic initial focus target in the home navigation and expose a visible focus treatment on navigation controls.
- [x] Add visible focus feedback to app-library search and custom-group launch cards.
- [ ] Audit complete D-pad focus order across every shelf, editor action, and app library on a physical TV target.
- [x] Add consistent focused states to navigation pills and search; retain the existing gold focus treatment on app cards.
- [ ] Audit pressed and disabled states across all controls.
- [x] Back clears an active app search first; otherwise it returns the home list to the top when scrolled down.
- [ ] Add and validate context/edit actions using the remote.
- [ ] Test with keyboard/D-pad, not only touch.
- Acceptance: complete core flow without touchscreen.

## Milestone 4 — App library and classification
- [ ] Keep app discovery based on Android launcher/Leanback intents.
- [ ] Make Video / TV / Music categorization user-correctable.
- [ ] Improve search and empty states.
- [ ] Keep favorites and recent apps stable when apps are uninstalled or updated.
- Acceptance: app categories can be corrected without package-name guesswork.

## Milestone 5 — Media experience
- [ ] Improve cinema shelf with verified artwork and clear source attribution.
- [ ] Treat external catalogs as discovery links unless playback rights and playback support are established.
- [ ] Add optional Android MediaSession now-playing controls where compatible.
- [ ] Gracefully handle no active session / no network.
- Acceptance: no dead controls, no misleading playback promises.

## Milestone 6 — Localization and accessibility
- [ ] Complete Russian and Kazakh strings for every visible control and dialog.
- [ ] Audit truncation and layout expansion in both languages.
- [ ] Verify contrast, focus indicators, font scaling, and accessibility labels.
- Acceptance: no hardcoded user-facing Russian/English text outside localized resources.

## Milestone 7 — Performance, compatibility, release
- [ ] Test startup, app discovery, scrolling, image loading, and memory use on modest TV boxes.
- [ ] Verify minimum supported Android version and target-device compatibility.
- [ ] Run clean debug build and inspect APK artifact metadata.
- [ ] Produce release notes and direct APK artifact only after successful CI.
- Acceptance: CI green, artifact present, installation/smoke test completed on a real or emulator TV target.

## Current implementation notes
- Existing stack: Kotlin, Jetpack Compose, Material 3, Coil, SharedPreferences-backed customization.
- Existing features observed in code: app discovery, favorites, recents, custom app groups, Internet Archive discovery shelf.
- `LauncherShelf` is now connected to the home screen with create/rename/hide/show/delete/reorder and app membership controls; shelf state is persisted in SharedPreferences.
- First launch seeds one default shelf with the installed app package names. A saved empty shelf list is respected and does not trigger reseeding.
- The hero/header received an initial visual refresh with localized Russian/Kazakh copy; the broader visual and TV-device focus audit remains in progress.
- Built-in wallpaper themes are selectable from the header and persist in SharedPreferences; these are lightweight local gradients, not external video/GIF wallpapers.
- The expanded cinematic media-center direction is locked in `docs/PRODUCT_VISION.md`; new phases are recorded above. Treat third-party title-level playback progress and video wallpapers as conditional capabilities, not guaranteed features.
- Milestone 3 now has initial focus on the home navigation, shared focus styling for navigation pills, visible search focus, custom-group launch focus, and Back handling for clearing search / returning to the top. Physical remote validation is still required.
- Current app category detection uses package/label substring heuristics; this is a known limitation.

- User-created visible shelves now render on the normal home screen in their saved order; shelf creation/editing controls remain isolated in customization mode. Empty/hidden shelves do not create empty rows.
- Seasonal snow, Santa drawing, tile snow caps, the snow toggle, and their animation source file have been removed from the TV launcher. Wallpaper themes and focus animations remain unchanged.
- Film discovery now uses film-specific Internet Archive artwork for the selected-card backdrop, crossfades the full-screen background on D-pad focus, updates the featured title/year/creator, and opens that exact film from the hero action. Poster cards use larger artwork with crossfade loading; missing images fall back to the card surface.
- The home customization toggle and video/music empty-state hint now use Russian/Kazakh resources. Full localization audit remains open.

## Working rules
- One active development branch for this product; do not scatter related work across feature branches.
- Keep commits small and attributable to a milestone.
- Fetch the current file and blob SHA before every file replacement.
- Never report a build as successful without checking the actual workflow result and artifact.


### Verified baseline build
- Workflow run: https://github.com/autolinekazahstan-debug/TV-Launcher/actions/runs/50151639055
- Source commit: `a97a4d94d81b040a75c397f52de9f9ba93df75b5`
- Result: build job succeeded; debug APK artifact `CAR-TUNING-KZ-TV-debug` uploaded (16,874,713 bytes; artifact has not been installed on a physical TV device).
