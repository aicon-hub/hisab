# Release 1.0.0.1 (22 December)

The store build. Everything below is done from the tip of `glass-bg`, on one branch, in this order.

## 1. Version
- `studio/build.gradle`: `versionCode 95` in `defaultConfig`, shared by both flavours. Do not add per-flavour codes: the same code lets either flavour install over the other.
- `versionName '1.0.0.1'` for the store build. Test builds before the cut keep the `-pro` names.
- `fastlane/metadata/android/en-US/changelogs/95.txt` must exist and match the code.

## 2. Tests, before anything is built
- Full suite on both flavours: `testGithubDebugUnitTest` (65 classes) and `testFossDebugUnitTest` (57). Chunked, each chunk checked FRESH with zero failures.
- No class may be skipped, and a failure is fixed or reported, never waved through.

## 3. Build and sign
- `HISAB_STOREFILE`, `HISAB_STOREALIAS`, `HISAB_STOREPASSWORD`, `HISAB_KEYPASSWORD` from the vault. The key is never committed.
- `./gradlew :studio:assembleGithubRelease :studio:assembleFossRelease`.
- Verify each APK with `aapt2 dump badging` (package `in.aicon.hisab.pro`, versionCode 95, versionName 1.0.0.1) and `apksigner verify --print-certs` (CN=Hisab Studio 2, cert SHA-256 1a2f0b2820e447304881812ab552dbdb0c195124e27a0dbf0f2dcb0a303111be).
- Record the SHA-256 of each APK and re-download it from the release to compare.

## 4. Publish
- GitHub release tagged `v1.0.0.1`, not a pre-release, target the exact commit hash.
- Assets: both APKs and the three `libhisabllm` `.so` files.
- Flavour split: the github APK is the GitHub release download, the foss APK is what F-Droid builds. Nothing goes to Play.
- GitHub release notes must say: the github APK reads bills with Google's ML Kit first and falls back to PP-OCRv6 automatically; the foss build is PP-OCRv6 only, with no ML Kit in it.
- Measured ML Kit payload in the github APK (debug build of 3654160, arm64 only): 12,348,823 bytes compressed, 11.8 MB, of which `lib/arm64-v8a/libmlkit_google_ocr_pipeline.so` is 11,064,544 bytes and the bundled model assets 1,284,049 bytes. Google's docs say about 4 MB; the shipped AAR is nearly three times that, so quote the measured figure, not the doc. Whole-APK difference github against foss: 62.18 MB against 47.42 MB.
- Store upload is the user's: the fastlane folder carries title, short and full description, the changelog and the icon.

## 5. Upgrade check he will feel
- Install 1.0.0.1 over 1.0.68 (github 93 or foss 94) with entries already in it. Nothing lost, no uninstall, no downgrade block.
- `Safety1044Test.aVersionFiveDatabaseUpgradesToSixWithItsRowsAndNewIndexes` covers the v5 to v6 path; the fx columns and the `tx_day` index are repaired on upgrade.

## 6. After it ships
- Notion "Hisab Dev Log" row and the matching Linear issue (team AIC, project Hisab), deduplicated by version.
- Previous version rows flipped to Superseded.

## Still open
- Screenshots for the store listing: none in the repo. Renders only, never invented screens.
- Feature graphic: drawn and sent for approval, not committed.
- F-Droid: the foss build downloads the two OCR model files (data, not code) on first use, and carries onnxruntime. Worth a line to them if they ask.
