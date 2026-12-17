# FingerUnlock Mobile — Complete Android Logo & Splash Screen XML Pack

Use the exact XML files and instructions below to configure the app launcher icon (Adaptive Icon + Monochrome) and the Android 12+ Splash Screen using the same solid OLED dark background (`#0A0A0C`) and flat geometric logo.

## Color Palette
- Background (`ic_launcher_background` / `splash_background`): `#0A0A0C`
- Logo Green (`logo_green`): `#22E06B`
- Logo White (`logo_white`): `#F5F5F7`

---

## 1. File: `app/src/main/res/values/colors.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#0A0A0C</color>
    <color name="splash_background">#0A0A0C</color>
    <color name="logo_green">#22E06B</color>
    <color name="logo_white">#F5F5F7</color>
</resources>
```

---

## 2. File: `app/src/main/res/drawable/ic_launcher_foreground.xml`
Adaptive icon foreground (`108dp x 108dp`, logo centered inside the `66dp` safe zone so it never clips on circle/squircle/rounded-square masks).
```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- Outer Fingerprint Arc (Top & Right) -->
    <path
        android:pathData="M32.4,46.2 A21.6,21.6 0 0,1 75.6,46.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="butt" />

    <!-- Outer Fingerprint Left Leg -->
    <path
        android:pathData="M32.4,50.8 L32.4,73.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="round" />

    <!-- Middle Fingerprint Arc + Left Leg -->
    <path
        android:pathData="M40.3,67.2 L40.3,46.2 A13.7,13.7 0 0,1 67.7,46.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="butt" />

    <!-- Inner Fingerprint Arc + Left Leg -->
    <path
        android:pathData="M48.1,61.2 L48.1,46.2 A5.9,5.9 0 0,1 59.9,46.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="butt" />

    <!-- Upper-Left Green Triangle Notch -->
    <path
        android:fillColor="#22E06B"
        android:pathData="M53.0,50.2 L62.0,50.2 L53.0,57.4 Z" />

    <!-- Main Green Lock Body (Diagonal Cut + Rounded Corners) -->
    <path
        android:fillColor="#22E06B"
        android:pathData="M67.8,50.2 L70.2,50.2 Q77.5,50.2 77.5,57.5 L77.5,78.0 Q77.5,85.3 70.2,85.3 L37.8,85.3 Q30.5,85.3 30.5,78.0 L30.5,77.2 L67.8,50.2 Z" />

</vector>
```

---

## 3. File: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

---

## 4. File: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

---

## 5. File: `app/src/main/res/drawable/ic_splash_logo.xml`
Android 12+ Splash Screen icon (`288dp x 288dp` canvas with logo centered in the visible inner circle).
```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="288dp"
    android:height="288dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- Outer Fingerprint Arc (Top & Right) -->
    <path
        android:pathData="M32.4,46.2 A21.6,21.6 0 0,1 75.6,46.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="butt" />

    <!-- Outer Fingerprint Left Leg -->
    <path
        android:pathData="M32.4,50.8 L32.4,73.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="round" />

    <!-- Middle Fingerprint Arc + Left Leg -->
    <path
        android:pathData="M40.3,67.2 L40.3,46.2 A13.7,13.7 0 0,1 67.7,46.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="butt" />

    <!-- Inner Fingerprint Arc + Left Leg -->
    <path
        android:pathData="M48.1,61.2 L48.1,46.2 A5.9,5.9 0 0,1 59.9,46.2"
        android:strokeWidth="3.8"
        android:strokeColor="#F5F5F7"
        android:strokeLineCap="butt" />

    <!-- Upper-Left Green Triangle Notch -->
    <path
        android:fillColor="#22E06B"
        android:pathData="M53.0,50.2 L62.0,50.2 L53.0,57.4 Z" />

    <!-- Main Green Lock Body (Diagonal Cut + Rounded Corners) -->
    <path
        android:fillColor="#22E06B"
        android:pathData="M67.8,50.2 L70.2,50.2 Q77.5,50.2 77.5,57.5 L77.5,78.0 Q77.5,85.3 70.2,85.3 L37.8,85.3 Q30.5,85.3 30.5,78.0 L30.5,77.2 L67.8,50.2 Z" />

</vector>
```

---

## 6. File: `app/src/main/res/values/themes.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.FingerUnlock.Splash" parent="Theme.SplashScreen">
        <item name="windowSplashScreenBackground">@color/splash_background</item>
        <item name="windowSplashScreenAnimatedIcon">@drawable/ic_splash_logo</item>
        <item name="postSplashScreenTheme">@style/Theme.FingerUnlock</item>
    </style>
</resources>
```

---

## 7. Gradle Dependency (`app/build.gradle` or `app/build.gradle.kts`)
```kotlin
implementation("androidx.core:core-splashscreen:1.0.1")
```

---

## 8. `AndroidManifest.xml`
Set the splash theme on your `<application>` or launcher `<activity>`:
```xml
<activity
    android:name=".MainActivity"
    android:exported="true"
    android:theme="@style/Theme.FingerUnlock.Splash">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

---

## 9. `MainActivity.kt`
Call `installSplashScreen()` before `super.onCreate(savedInstanceState)`:
```kotlin
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    // ... existing code
}
```
