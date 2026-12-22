# Micha Krzycha

Offline-first Android calorie and macronutrient tracker.

## Product principles
- User-defined daily targets: calories, protein, fat and carbohydrates.
- Food nutrition values are represented per 100 g / 100 ml.
- Food entries scale nutrition values by the consumed amount.
- Core tracking, product catalogue and journal work locally without an account.
- Online product lookup is explicit or user-controlled and reports incomplete source data honestly.
- Nutrition estimates remain editable and are not presented as medical advice.

## Current foundation
- Jetpack Compose dashboard with calorie balance, macro progress and BMI.
- Local SQLite food catalogue, journal, saved portions and meal templates.
- Open Food Facts search and barcode lookup.
- Product import/export, meal-template transfer and body-weight history.
- Nutrition history with continuous calendar days, goal adherence, near-target days and logging streaks.

## Verified APK baseline (2026-12-22)
The following metadata was read directly from the APK supplied for this repository update:
- APK filename supplied: `micha krzycha1.apk`
- Package / application ID: `pl.michakrzycha.app`
- Version name: `0.2.11`
- Version code: `14`
- Minimum Android SDK: `26`
- Target Android SDK: `35`
- APK size: `65,091,926` bytes
- SHA-256: `f0b49fc4f8919af841035c362073928fe20e2d8341403a10e24197793f74a0b2`
- Manifest marks this package as debuggable.

The `app/build.gradle.kts` configuration on `main` reports the same application ID, version name, version code, min SDK and target SDK. This confirms metadata alignment, but does not by itself prove that the supplied APK was built from a particular Git commit. The APK binary is not stored in the Git repository; use the SHA-256 above to identify the supplied file.

## Planned capability: meal recognition from a photo
The photo workflow is planned as a separate feature, not a placeholder implementation:
1. Capture a meal photo or select one from the gallery.
2. Identify likely dishes and ingredients with an on-device or explicitly consented online vision model.
3. Ask the user to confirm ingredients and portion size; never infer exact weight from pixels alone.
4. Calculate calories and macros using the existing food catalogue and nutrition calculator.
5. Present an editable review screen before adding anything to the journal.

The feature must keep image processing isolated from journal persistence, clearly disclose when an image leaves the device, and avoid sending photos to a service without the user's explicit action.

## Development cadence
Work is delivered in four-point development packages. The 40-point checkpoint includes full verification and a Debug APK. Subsequent packages continue on the existing main branch.
