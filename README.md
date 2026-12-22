# Deep Space

A home screen and screensaver for Android TV. Your apps orbit a clock in front of slowly changing NASA
pictures, or in one of six drawn themes.

[![The home screen: apps in orbit around the clock, with the weather at the top left](docs/tour.jpg)](docs/tour.mp4)

**[Watch the narrated tour](docs/tour.mp4)** (3 min 51 s, with captions). If GitHub doesn't play it, download it from that page.
It was made before the themes, so it still shows a Settings button where Themes is now.

## What it does

![The clock with four apps in orbit around it](docs/home.jpg)

- **Orbits:** apps circle the clock on three rings, each at its own speed. They slow down while you choose.
- **Themes:** seven looks, changed with one button: see below.
- **Backgrounds:** ten NASA pictures that drift closer and fade into each other.
- **Weather:** temperature, conditions, today's maximum and minimum, and wind, from Open-Meteo.
- **Network button:** shows Wi-Fi, Ethernet or Offline, and changes by itself.
- **Inputs:** a list of the HDMI ports and live TV.
- **Screensaver:** twelve pictures of all eight planets, a new one every two minutes, alternating between
  a star warp and a slow fly-through.

![The planets in the screensaver](docs/planets.jpg)

![The warp between two planets](docs/warp.jpg)

No adverts, no tracking and no accounts. The app goes online only for the weather, and only if you set a
location.

## Themes

Press Up for the Themes button, then OK to go through them. A theme changes only how things look: the apps keep
moving and every button does the same job. The screensaver follows the theme, and your choice is remembered.

![Black & White, Prism, 3D Glasses, Blueprint, Radar and Neon](docs/themes.jpg)

| Theme | Look |
|---|---|
| Deep Space | The NASA pictures |
| Black & White | High contrast: everything outlined in white on black |
| Prism | Black & White with its white split into red, green and blue, and a glow |
| 3D Glasses | For red and blue (or red and cyan) glasses: the top is behind the screen and the bottom in front |
| Blueprint | Pale blue lines on a navy grid |
| Radar | Green lines and a turning sweep |
| Neon | Colour icons over a moving grid |

Only Deep Space uses the pictures. In the other themes the screensaver is a turning planet drawn in lines. The
split in Prism and the depth in 3D Glasses both grow evenly from the top of the screen to the bottom.

For 3D Glasses, wear the **red lens over your left eye**; the other way round, near and far swap. Prism and
3D Glasses need Android 12: on older versions they look like Black & White.

## The remote

| Button | What it does |
|---|---|
| Right / Left | Moves out from the clock through the apps / back in |
| Up / Down | Themes / network |
| OK | Opens what is selected |
| OK on Themes | Changes to the next theme |
| Hold OK on Themes | Opens the TV's settings |
| OK on the clock | Opens the inputs list |
| Hold OK on an app | Opens its information page, where it can be uninstalled |
| Back or Home | Returns to the clock |
| Left / Right in the screensaver | Skips to the next picture |

## Build it

You need JDK 17 and the Android SDK (platform 34). [Android Studio](https://developer.android.com/studio)
includes both.

1. Copy `local.properties.example` to `local.properties`. Set `sdk.dir`, and your location if you want
   the weather. Git ignores this file, so your location stays private.
2. Build it and run the tests:

   ```
   sh gradlew testReleaseUnitTest assembleRelease
   ```

   On Windows, use `.\gradlew.bat` instead of `sh gradlew`.

The app is written to `app/build/outputs/apk/release/app-release.apk`. Your location is built into it, so
think twice before sharing an APK you built with one.

It is signed with your computer's own Android debug key. Keep that key: Android only accepts an update
signed with the same one.

## Install it

On the TV, turn on USB or network debugging in **Developer options**. Then, with
[adb](https://developer.android.com/tools/adb):

```
adb connect YOUR_TV_ADDRESS
```

**Write down your current home screen and screensaver first**, so that you can go back:

```
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell settings get secure screensaver_components
```

Then install Deep Space, and make it the home screen and the screensaver:

```
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity local.deepspace.home/.MainActivity
adb shell settings put secure screensaver_components local.deepspace.home/local.deepspace.home.SpaceDream
```

Installing an update can reset the home screen, so run the `set-home-activity` line again afterwards.
Turn debugging off when you have finished.

### Going back

Run the last two commands again with the values you wrote down. Leave your old home screen installed, or
the TV may have none to go back to.

## Change it

| To change | Look in |
|---|---|
| Which apps come first | `FIRST` in `AppItem.java` |
| The size and speed of the orbits | the constants at the top of `OrbitView.java` |
| The themes | `Theme.java`: the order, colours and names |
| How strong the colour split and the 3D are | `FULL` in `LensLayout.java` |
| The pictures | `app/src/main/assets/space` and `planets`: add a 16:9 JPEG and a line to `captions.txt` (`file\|title\|credit`), then update the count in `PicturesTest.java` |
| How long the screensaver shows each picture | `SHOW_MS` in `SpaceDream.java` |

## Good to know

- It has been tried on one TV, a Sony BRAVIA with Android TV 12. It should work on Android 8 or later, but
  the inputs list opens Sony's TV app (`LIVE_TV` in `MainActivity.java`), so other makes need that changed.
- The Ethernet icon has been checked with a simulated connection, not a real cable.
- Starting up as the home screen after a restart has not been tested.

## Credits

Deep Space began with **[CleanYourTV](https://github.com/Gathin23/cleanyourtv)**, created by
**[Gathin](https://github.com/Gathin23)**. It cleaned up the TV this was made on, and its launcher was the
home screen before this one. Deep Space is a separate app and contains none of its code. Thank you, Gathin!

Pictures are from NASA and its partners, and the weather is from
[Open-Meteo](https://open-meteo.com/). Every picture's credit is in [CREDITS.md](CREDITS.md).

The code is under the [MIT licence](LICENSE). This project is not affiliated with or endorsed by NASA, ESA,
Sony, Google or CleanYourTV.
