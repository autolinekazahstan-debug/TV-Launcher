# CAR TUNING KZ TV

An independent Android TV launcher inspired by the usability patterns of open-source TV launchers. This project is not a fork of Lounge.

## Current implementation\n\n`main` already discovers installed Leanback/launcher apps, supports app launch, search/filter, recent apps, favorites and favorite ordering with D-pad focus. It also fetches Internet Archive film metadata and opens selected records externally; it does not stream those films. The current archive query is not a public-domain rights filter. Lift/Zona integration, movie watchlists, real continue-watching progress and content-driven backgrounds are not yet implemented.\n\nSee [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the verified implementation and limitations.\n\n## First milestone
- Native Android launcher entry point
- Lean Kotlin + Jetpack Compose foundation
- TV/remote-friendly home screen scaffold
- Russian and Kazakh strings
- GitHub Actions debug APK build

## Build
The workflow uses Gradle 8.11.1, JDK 17 and Android SDK to build `:app:assembleDebug`.

## Inspiration and attribution
The project studies the MIT-licensed [Lounge](https://github.com/Gingerbreadfork/lounge) project for general UX and architectural ideas. No Lounge source code is copied into this repository. If code is ever reused, its license and copyright notice will be preserved.
