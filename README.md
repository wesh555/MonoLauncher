# Mono: a black & white Android launcher

Kotlin + Jetpack Compose. Min Android 8.0 (API 26).

## What it does
- **Home screen**: big clock + date, up to 8 pinned apps. Swipe up for the app drawer, long-press empty space for settings.
- **App drawer**: alphabetical list or grid, search bar at the bottom (press Go to launch the first match).
- **Theme**: Black, White, or Auto (follows system). Strictly two colours.
- **Fonts**: Sans, Serif, Mono, Thin, Light, Condensed, Cursive, Casual. Applies to the whole launcher and the lock screen design.
- **App icons**: Text only, Silhouette (themed monochrome glyphs), Grayscale, Original.
- **Lock screen designer**: Minimal, Dots, Lines, Rings, Word. Live preview, then "Apply to lock screen".
- Long-press any app: pin/unpin, app info, uninstall.

## Build and install
1. Install **Android Studio** (current stable).
2. File > Open > select this `MonoLauncher` folder. Let Gradle sync (it downloads what it needs).
3. On your phone: enable Developer options + USB debugging, plug it in.
4. Press **Run**. Then press Home on the phone and choose **Mono** > Always.
   (Or open Mono's settings > "Set Mono as default launcher".)

To get a shareable APK: Build > Build Bundle(s) / APK(s) > Build APK(s).

## Limits worth knowing
- Android doesn't let a launcher replace the **lock screen** itself. Mono sets the lock screen **wallpaper**. The system clock and notifications draw on top; change their font/style in your phone's own Settings > Lock screen (varies by brand).
- Some phones (Xiaomi, Samsung, Oppo...) restrict third-party lock screen wallpaper changes. If "Apply" fails, the wallpaper picker in system settings is the fallback.
- Icon silhouettes use the app's themed (monochrome) icon on Android 13+, otherwise its foreground layer. Older non-adaptive icons fall back to grayscale.

## Adding your own font
Put a `.ttf` in `app/src/main/assets/fonts/`, then in `Prefs.kt` add an entry to `FontChoice` using
`Typeface.createFromAsset(...)` (you'll need an application context; pass it via a small holder object).
