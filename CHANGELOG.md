# Changelog

To publish a version: add a `## vX.Y.Z` section at the top and push, then run Actions > Release > Run workflow.

## Unreleased

### New
- Accelerometer on the home screen (next to the compass): a dot grid where the lit dot follows the lean of the phone, the force in g, three axes, graph and peak; a switch hides gravity to show motion only
- Gyroscope, barometer (pressure and estimated altitude) and proximity tools
- Battery moved lower on the home screen, as a wide card under the memory

### Changed
- "North reached" and "level reached": the whole screen turns red (and what is drawn on it turns white) instead of a red wave
- Graphs are made of dots, like the sound meter
- Tools whose sensor the phone lacks are hidden from the home screen; Settings > Tools can show them again
- Accelerometer has a Speed tab (km/h or mph, measured by GPS) with a graph, top and average speed
- The red of north and level fades in softly; Settings can turn the fade off
- Level: no more automatic mode, choose Surface or Edge with the switch at the bottom
- Every choice (north type, level mode, units, decoders…) is a sliding switch you can tap or drag
- The status bar (clock, battery) stays visible on every tool and titles sit lower, clear of the camera cut-out
- The app is locked in portrait

## v0.3.0

### New
- About phone, as in Device Info apps: processor (live frequency of each core), temperatures (battery, thermal status, chip sensors when Android allows it), display (HDR, rates, size), network (Wi-Fi signal, band, standard, IP, DNS, operator), connectivity (Wi-Fi 6/7, Bluetooth, NFC, UWB, 5G, infrared…), cameras (megapixels, aperture, focal length, stabilisation…) and codecs (decoders and encoders, hardware or software)
- Glyph lights on Nothing phones, in the torch page: all on or breathing (Phone (3): the Glyph Matrix lit)
- Sound meter right on the home screen: tap the widget to listen, hold to open the full meter
- Temperature widget on the home screen
- Language setting: system, English or French
- Sensors: live graph that really scrolls (one line per axis), units, step sensors permission

### Changed
- Smarter vibrations: a light tick every 15°, a tap on east, south and west, and a strong double knock on north, with a red pulse and "NORTH" written
- Compass works held up like a camera (direction of the back), with lower latency
- Level: picks flat or edge by itself, pulse and "LEVEL" when it is level, faster bubble
- Numbers change at a readable pace while dials move at full rate
- Compass, level, light, sound, ruler and torch are full screen (status bar hidden)
- Sound meter: ring that lights with the level, peak mark, last 12 seconds in dots, what the level sounds like
- No live level on the home screen any more (held in the hand, the phone is never flat): it is a shortcut now
- Home widgets start their sensor only once visible, after the page has settled

## v0.2.0

### New
- New icon: a dial of ticks with the red dot on north and a dot matrix, the way Nothing draws its own icons
- Home in the style of Nothing OS widgets: square, round and pill widgets that show live values (compass, battery, level, memory, light…)
- Torch switches on straight from its widget on the home screen
- Vibrations, with an option to turn them off: on taps, on every 30° of the compass (firm on north), when the level is flat, on each centimetre of the ruler
- Sensors: search field, and a live page for each sensor with its values and a moving graph
- Website for the app

### Changed
- One accent, Nothing red: the colour choice is gone
- Compass, level and dials use the whole width of the screen
- The level bubble and the gauges glide on soft springs, with no jerks
- French and English texts reviewed

### Fixed
- Text no longer goes under the clock and the battery when scrolling: the top bar stays in place
- Sensors, location and microphone stop when the app is in the background (less battery used)
- GitHub Actions build: `./gradlew` was not executable

## v0.1.0

First version: compass, level, light meter, sensors, ruler, sound meter, torch, location, about phone, memory and battery, in the Nothing design.
