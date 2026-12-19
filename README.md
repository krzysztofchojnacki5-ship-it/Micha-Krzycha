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
