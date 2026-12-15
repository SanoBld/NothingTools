# Nothing Tools

A tool box for Nothing phones (Phone (1), (2), (2a), (3), (3a) and CMF), made in the Nothing design
language: dot-matrix numbers (Ndot), NType 82 titles, black or light-grey pages, flat cards, and one
accent for what is live.

> Nothing Tools is an independent app. It is not made by, or linked to, Nothing Technology.

## Tools

| Shelf | Tools |
|---|---|
| Sensors | Compass (magnetic or true north), Level (surface or edge), Light meter, All sensors |
| Measure | Ruler (cm / inches, real size), Sound meter (approximate dB) |
| Device | About the phone, Memory (RAM and storage), Battery |
| Utilities | Location (GPS, satellites, copy, open in a map), Torch (with brightness on Android 13+) |

## Design

The look is taken from Nothing's own apps and sites (Nothing X, Settings, Weather, Recorder,
nothing.tech, Playground, Nothing OS 5.0):

- Dark: black page, `#1C1C1C` cards, `#323232` round buttons, `#B7B7B7` second text.
- Light: `#F2F2F2` page, white cards, `#585858` second text.
- Accent: red `#D71921` (classic), or yellow, blue and green from Nothing OS 5.0 / Playground.
- Groups of rows: 16 dp outside, 4 dp between rows, 2 dp gaps.
- Text in the phone's own font; titles in NType 82; big values in Ndot 55.

The design system is in `app/src/main/java/com/sanobld/nothingtools/ui` (`theme` and `components`).
It does not use Material components.

## Build

Requirements: JDK 21, Android SDK 36.

```
./gradlew :app:assembleDebug
```

The APK is in `app/build/outputs/apk/debug/`.

Screenshot tests (Robolectric + Roborazzi) draw the main screens to PNG files:

```
./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true
```

## Release

Push a tag like `v0.1.0`: the GitHub workflow builds the APK and publishes a release.
To sign with your own key, add these repository secrets: `NT_KEYSTORE_BASE64`,
`NT_KEYSTORE_PASSWORD`, `NT_KEY_ALIAS`, `NT_KEY_PASSWORD`.

## Fonts

`ndot55_regular.otf`, `ntype82_regular.otf` and `ntype82_headline.otf` come from the LastStats project.
Check their licence before publishing the app.
