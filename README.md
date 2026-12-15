<div align="center">

<picture>
  <source media="(prefers-color-scheme: light)" srcset="docs/logo_light.png">
  <img src="docs/logo_dark.png" width="120" alt="Nothing Tools">
</picture>

# Nothing Tools

**Every tool your phone hides, in one app, in the Nothing design.**

[![Release](https://img.shields.io/github/v/release/SanoBld/NothingTools?style=flat-square&color=D71921&label=version)](https://github.com/SanoBld/NothingTools/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/SanoBld/NothingTools/build.yml?style=flat-square&label=build)](https://github.com/SanoBld/NothingTools/actions)
[![Licence](https://img.shields.io/github/license/SanoBld/NothingTools?style=flat-square&color=000000)](LICENSE)
![Android](https://img.shields.io/badge/Android-8.0%2B-000000?style=flat-square&logo=android)

[**Download the APK**](https://github.com/SanoBld/NothingTools/releases/latest/download/NothingTools.apk) · [Website](https://sanobld.github.io/NothingTools/) · [Changelog](CHANGELOG.md)

🇫🇷 [Version française plus bas](#-en-français)

</div>

<p align="center">
  <img src="docs/screenshots/home_dark.png" width="24%">
  <img src="docs/screenshots/compass_dark.png" width="24%">
  <img src="docs/screenshots/level_light.png" width="24%">
  <img src="docs/screenshots/battery_dark.png" width="24%">
</p>

## What it is

Nothing Tools gathers the small tools of a phone in one place: compass, level, torch, ruler, sound and light meters, location, sensors, and everything about your phone, memory and battery.

The home screen is a set of Nothing OS widgets (square, round and pill) that show their value live. Tap one to open the full tool. The design follows Nothing's own apps: black or light grey pages, NType 82 titles, Ndot 55 values in the dot matrix, and one red.

## Tools

| | Tool | What it does |
|---|---|---|
| ◎ | **Compass** | Magnetic or true north, dial over the whole screen, a vibration every 30° (firm on north) |
| ● | **Level** | Flat or on edge; the bubble glides and turns white with a vibration when level |
| ▮ | **Torch** | On from the home screen; brightness levels on Android 13+ |
| ┃ | **Ruler** | Real size on the edge of the screen, cm or inches, a tick on every unit |
| ◖ | **Sound meter** | Approximate dB, max and average; nothing is recorded |
| ☼ | **Light meter** | Lux, dot gauge, min / max |
| ⌖ | **Location** | Coordinates, altitude, speed, satellites, without Google services |
| ⁂ | **Sensors** | Every sensor, a search field, a live page with a graph for each |
| ▤ | **About phone** | CPU cores live, temperatures, display, network, connectivity, cameras, codecs, memory, battery |
| ✺ | **Glyph** | On Nothing phones, the Glyph lights as a second lamp (all on or breathing) |

## Screenshots

| Home | Torch | Light meter | Memory | Settings |
|:-:|:-:|:-:|:-:|:-:|
| <img src="docs/screenshots/home_light.png" width="150"> | <img src="docs/screenshots/torch_dark.png" width="150"> | <img src="docs/screenshots/light_dark.png" width="150"> | <img src="docs/screenshots/memory_light.png" width="150"> | <img src="docs/screenshots/settings_dark.png" width="150"> |

The screenshots are made by the tests (Robolectric + Roborazzi), with fixed sensor values.

## Battery and privacy

- Sensors, GPS and the microphone run only while their screen is visible, and stop in the background.
- No internet permission, no ads, no tracking. Location never leaves the phone.
- Permissions asked only when a tool needs them: location (location, true north) and microphone (sound meter).

## Install

Download `NothingTools.apk` from the [latest release](https://github.com/SanoBld/NothingTools/releases/latest) and open it on your phone (allow installs from this source if Android asks). Android 8.0 or later.

## Build

```bash
git clone https://github.com/SanoBld/NothingTools.git
cd NothingTools
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest      # tests
./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true   # screenshots in app/build/outputs/roborazzi/
```

Kotlin, Jetpack Compose (foundation only, no Material components), Gradle 9, JDK 17+.

**Glyph lights:** Nothing's Glyph SDK may not be redistributed, so it is not in this repository. Run `sh scripts/glyph-sdk.sh` to download it into `app/libs/` (the CI does it). Without it the app builds the same, without the Glyph controls.

## Publish a version

1. Add a `## vX.Y.Z` section at the top of [`CHANGELOG.md`](CHANGELOG.md) and push it.
2. In **Actions → Release → Run workflow**, start the release.

Nothing is published on a push: the **Build** workflow only tests and keeps the APKs as an artifact of the run. The **Release** workflow builds the signed APK, creates the tag and the GitHub release with that section as notes, and updates `version.properties`. A version like `v0.3.0-beta` is published as a pre-release.

To sign with your own key, add these secrets to the repository: `NT_KEYSTORE_BASE64` (the `.jks` in base64), `NT_KEYSTORE_PASSWORD`, `NT_KEY_ALIAS`, `NT_KEY_PASSWORD`. Without them the APK is signed with the debug key. Keep the same key between versions, or Android will refuse the update.

The website in `site/` is published on GitHub Pages by the **Site** workflow (Settings → Pages → branch `gh-pages`).

## Licence

[GPL-3.0](LICENSE). The NType 82 and Ndot 55 fonts belong to Nothing Technology and are not covered by the GPL. Nothing Tools is an independent app: it is not made by or affiliated with Nothing Technology.

---

## 🇫🇷 En français

**Nothing Tools** réunit les petits outils du téléphone dans une seule app au design Nothing : boussole, niveau, lampe torche, règle, sonomètre, luxmètre, localisation, capteurs, et tout sur le téléphone, la mémoire et la batterie.

L'accueil est un ensemble de widgets Nothing OS (carrés, ronds et en pilule) qui affichent leur valeur en direct ; on touche un widget pour ouvrir l'outil complet. Vibrations désactivables dans les paramètres, thème clair, sombre ou selon le système, interface en français et en anglais.

Les capteurs, le GPS et le micro ne tournent que quand leur écran est affiché. Pas d'accès à Internet, pas de pub, pas de pistage.

[**Télécharger l'APK**](https://github.com/SanoBld/NothingTools/releases/latest/download/NothingTools.apk) · Android 8.0 ou plus récent.

**Publier une version :** ajouter une section `## vX.Y.Z` en haut de `CHANGELOG.md` et pousser, puis lancer **Actions → Release → Run workflow**. Rien n'est publié automatiquement.
