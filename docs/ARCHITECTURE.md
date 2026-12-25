# Architecture — CAR TUNING KZ TV Launcher

Last verified against `main`: 2026-12-26.

## Current implementation

- Single Android application module using Kotlin, Jetpack Compose, Material 3 and Coil Compose.
- `MainActivity` discovers installed apps through both `CATEGORY_LEANBACK_LAUNCHER` and `CATEGORY_LAUNCHER` package queries.
- App cards launch the selected package using Android's package launch intent.
- Recent app package names and favorites are persisted in `SharedPreferences` under `launcher_state`.
- Users can toggle favorites and reorder favorite packages.
- The home screen includes app search, category filters, recent apps, video/music app groupings, favorites and D-pad focus styling.
- A remote Internet Archive search loads up to 24 entries from the `feature_films` collection. Selecting an item opens its Internet Archive details page in an external handler; the launcher does not stream the film itself.
- The archive catalogue is not a curated public-domain allowlist. Rights and playback availability vary by individual record; the app must not describe every returned title as free/legal to watch.

## UI and data flow

```mermaid
flowchart TD
    A[MainActivity] --> B[PackageManager app discovery]
    B --> C[Leanback + launcher activities]
    C --> D[InstalledApp list and icons]
    A --> E[launcher_state SharedPreferences]
    E --> F[Recent packages and favorites]
    D --> G[Compose TvHome]
    F --> G
    G --> H[Search and app filters]
    G --> I[Favorite toggle and ordering]
    G --> J[Launch package intent]
    G --> K[Internet Archive metadata search]
    K --> L[Film detail page in external browser/app]
```

## Platform configuration

- Namespace/application ID: `kz.cartuning.tv`.
- minSdk 23, targetSdk 28, compileSdk 35.
- Kotlin/JVM target 17.
- INTERNET permission is used for the Internet Archive metadata request and remote image loading.
- The manifest registers both `LAUNCHER`, `LEANBACK_LAUNCHER` and `HOME` categories.
- Target SDK 28 is old and should be reviewed before a public release; compatibility and platform behavior must be checked before changing it.

## Product gaps versus the intended launcher

The intended product includes Lift and Zona as primary movie sources, favorites and continue-watching rows with real playback progress, and a background that can adapt to selected content. The current main branch does not yet integrate Lift or Zona, does not track movie playback progress, and does not dynamically change the background based on a selected title. Current favorites/recent rows are primarily installed-app shortcuts, not a synchronized movie watchlist.

The repository has a `feature/custom-app-groups-and-shelves` branch. It is not merged into `main`; review its commits and tests before treating its features as available.

## Validation boundaries

GitHub Actions builds a debug APK. This does not verify:
- D-pad focus order and focus visibility on every TV/remote;
- HOME launcher selection and default-home behavior on target projectors;
- app discovery under package visibility rules on different Android versions;
- Internet Archive content rights or playback support for each record;
- real Lift/Zona deep links, movie history or playback progress;
- memory/performance with large app icon sets on low-end projectors.

## Next engineering steps

1. Test focus order, selection and scrolling with a physical Android TV remote.
2. Decide whether to keep the Internet Archive section. If retained, check license/rights metadata per item and label external playback honestly.
3. Add explicit app groups with user-managed membership and persistent ordering.
4. Integrate Lift and Zona only through supported app/deep-link mechanisms; never claim access to private app history without an API.
5. Add a real continue-watching data source or keep that row clearly disabled until one exists.
6. Add playback-progress observation only where Android MediaSession APIs expose it and test across player apps.
7. Review targetSdk upgrade and validate the HOME role on Android 8 through current Android TV/projector firmware.
