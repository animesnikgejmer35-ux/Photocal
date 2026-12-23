# PhotoCalc

PhotoCalc is an Android-first scientific calculator with a clean calculator interface and a foundation for step-by-step math solving.

## Current MVP
- Standard arithmetic with operator precedence
- Scientific functions: sin, cos, tan, log, ln, square root, powers
- Parentheses, constants π and e
- Calculation history in the current session
- Material 3 Compose UI
- GitHub Actions debug APK build

## Build
Open this repository in Android Studio, or run:

```bash
./gradlew assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap
Camera/OCR input, equation solving, symbolic algebra, and detailed solution steps are planned next. The current MVP does not yet claim Photomath-level OCR or symbolic coverage.
