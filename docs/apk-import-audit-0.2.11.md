# APK import audit — Micha Krzycha 0.2.11

Inspection date: 2026-12-22  
Input: `micha krzycha1.apk`  
SHA-256: `f0b49fc4f8919af841035c362073928fe20e2d8341403a10e24197793f74a0b2`

## APK identity

| Field | Value |
|---|---|
| Package | `pl.michakrzycha.app` |
| Version name | `0.2.11` |
| Version code | `14` |
| Min SDK | `26` |
| Target SDK | `35` |
| APK size | `65,091,926` bytes |
| Debuggable | `true` |

The repository's `app/build.gradle.kts` on `main` matches the package/application ID, version name, version code, min SDK and target SDK found in the APK.

## Embedded data inventory

A ZIP-level inventory of the APK found one application asset:

- `assets/mlkit_label_default_model/mobile_ica_8bit_with_metadata_tflite` — 3,042,638 bytes. This is the default ML Kit image-labeling model asset.

No standalone food catalogue database, SQLite database, CSV, JSON, GZIP catalogue, or other food-data archive was present in the APK's assets or under the corresponding packaged resource paths.

## What this means for source synchronization

The APK contains compiled DEX bytecode, Android resources and the ML Kit model asset. It does not contain the original Kotlin source files in recoverable source form. Food catalogue records that were compiled into application code, if any, are not available as a clean source-data export from this inventory.

The repository already contains the editable food-catalogue implementation under `app/src/main/java/pl/michakrzycha/app/data/`, including `FoodCatalogSeeder.kt`, `FoodDatabaseHelper.kt`, `FoodCsvImporter.kt` and `FoodCatalogGzipImporter.kt`. The APK's version metadata agrees with the checked-in Gradle configuration, so there is no version/configuration mismatch to repair from the APK.

## Import result

- APK identity and checksum: recorded.
- Source version configuration: verified against APK metadata.
- Standalone food database/catalogue payload: not present in the APK; nothing of that kind could be imported.
- ML Kit default model: identified, but not copied into app source assets because it is a dependency-provided runtime model, not the food catalogue or editable application source.
- Original Kotlin source reconstruction: not claimed.

This report deliberately distinguishes verified APK contents from data that the APK does not contain.
