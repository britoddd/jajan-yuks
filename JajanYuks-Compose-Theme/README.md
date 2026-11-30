# JajanYuks Compose theme · Pasar Segar (Clean)

Material 3 theme for Jetpack Compose, made from the JajanYuks design system canvas.

## Install

1. Copy `ui/theme/*.kt` into `app/src/main/java/<your package>/ui/theme/`.
2. In each file, change `com.example.jajanyuks` to your app's package (also the `R` import in `Type.kt`).
3. Copy `res/font/*.ttf` into `app/src/main/res/font/`. (Plus Jakarta Sans, SIL Open Font License, license in `OFL-PlusJakartaSans.txt`; do not copy this .txt into res/font, Android accepts only font files there.)
4. Wrap your UI:

```kotlin
setContent {
    JajanYuksTheme {
        // your screens
    }
}
```

## Use

- Standard components (`Button`, `FilterChip`, `NavigationBar`, `OutlinedTextField`) take the colors, type and shapes automatically.
- Status and map colors: `JajanTheme.extra.open`, `.closed`, `.moving`, `.pin`, `.userLocation`.
- Spacing: `Spacing.md` (16dp side padding), `Spacing.touchTarget` (48dp).

## Rules from the design sheet

- `SambalOrange` is for actions and text accents. `PinOrange` (logo orange) is for pins and illustrations only, because it fails contrast as text on white.
- Green is only for "Buka" (open). Red is only for "Tutup" (closed) and errors.
- Only a light scheme exists. Dynamic color is off.
