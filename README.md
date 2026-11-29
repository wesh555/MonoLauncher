# wesh: a black & white Android launcher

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

## v2: glass edition
- Frosted-glass panels over a slowly moving black & white backdrop (real blur on Android 12+).
- Phone tilt shifts the backdrop for a parallax feel.
- Home: greeting with your name, big clock (solid hours, outlined minutes), DAY / WEEK / BATTERY rings, glass dock, phone / camera shortcuts.
- Swipe down on home: glass control panel (flashlight, theme, haptics, aurora, focus mode, tilt, Wi-Fi, Bluetooth, glass strength).
- Drawer: glass search bar, A-Z fast scroller, focus mode (pinned apps only).
- Long-press an app: glass menu (pin, info, uninstall).

## v3 extras
- Double-tap the home screen to lock (Settings > Enable double-tap to lock; needs the accessibility switch once).
- Swipe right on home: notes. Swipe left: camera. Swipe up: apps. Swipe down: control panel.
- Search bar is also a calculator (try 12*5+3) and falls back to a web search.
- Hide apps (long-press > Hide). They only show up when you search for them.
- Clock styles: Stacked, One line, Mini. Theme can switch black/white automatically by time of day (Day/Night).
- Control panel adds Notes, Alarm, Timer and Lock tiles.

## v4 extras
- Glass volume bar replaces the system volume popup (needs the accessibility switch; Settings > Glass volume bar).
- Weather on home (type a city in settings; data from open-meteo.com).
- Next calendar event on home (asks for calendar permission when you turn it on).
- Music card with prev / play / next, and a notification count (needs Notification access for Mono).
- Zoom animations when opening apps and when returning to Mono; the drawer rises, notes slide in from the left.
- Note: the phone's own Recents screen belongs to the system and can't be restyled by a launcher.

## v5: liquid glass
- Brighter backdrop (light blobs, glowing glass discs, sharp rings) so the glass is clearly visible.
- Smoked glass panels with rim light, a light sweep, press squish and flash.
- Home elements float in one after another; touch ripples spread from your finger anywhere.
- Glowing clock (fading hours, outlined minutes).
- New lock screen art: Glass, Liquid, Orbit, Horizon (plus the older designs), all with vignette and film grain.
- App is now called wesh and has its own icon. Recent apps appear as chips at the top of the drawer.
