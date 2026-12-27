# Hisab: instructions for automated agents

Hisab is a personal money ledger for Android. It is offline first: no server, no account, no analytics, no crash
upload. The code is Java (there is no Kotlin in this repo), licensed GPL-3.0-only (see `COPYING.md` and `LICENSE`).
Two flavours are built from one source tree: `github` (Google Drive backup, in-app update check, optional AI engine
and ML Kit reader) and `foss` (no Play Services, no downloaded native code, so F-Droid can build it).

## Build and test

```
./gradlew :studio:assembleGithubDebug          # the github flavour
./gradlew :studio:assembleFossDebug            # the foss flavour
./gradlew :studio:testGithubDebugUnitTest      # unit tests, github
./gradlew :studio:testFossDebugUnitTest        # unit tests, foss
./gradlew :studio:connectedGithubDebugAndroidTest   # instrumented tests, needs a device
```

- Both flavours must compile and both unit test tasks must pass before anything is called done. Never delete a test
  and never weaken an assertion to get green.
- The suite is heavy (Robolectric, `forkEvery = 1`, 1100m heap). Run two to six classes per invocation and check each
  class's XML in `studio/build/test-results/` for `failures="0"`; a Gradle invocation wipes the previous results.
- The foss flavour must never gain a Play Services or Play-services-derived dependency. That is the point of it.
- `:app` is an older preview application kept only for reference. `:studio` is the app.

## Hard rules

- Money is integer paise, never float, never a decimal string. Format through `Fmt.money`.
- Do not change the database schema or the backup format. Do not write a new database key while a database file
  exists.
- Every new user-facing English string needs its Malayalam entry in the same commit, through `L.add(en, ml)`.
- No em dashes in user-facing text. No marketing words: say what the thing does.
- Do not touch signing, release publishing, tags, or `.github/workflows`. Release builds, tags and store steps are
  the owner's, done by hand with a key that is not in this repo.

## Where things live

- `studio/src/main/java/in/aicon/hisab/`: the app. Screens are `*Page.java`, sheets and dialogs in `Sheets`/`EntrySheet`,
  the ledger and SQL in `Store.java`/`Sql.java`, backup and restore in `Backup.java`, the bill reader in `OcrImport`/
  `BillScan`/`OcrParse`, the model chat in `ChatPage`/`ModelChat`.
- `studio/src/test/`: unit tests. `studio/src/github/` and `studio/src/foss/`: flavour-only sources.
- `tools/`: off-device helpers (the tiny model trainer, the PP-OCRv6 reader path).
- `docs/`: `AUDIT.md` (the standing defect audit), `AUDIT-2026-12-27.md` (the 42-finding audit, H-01 to H-42),
  `MALAYALAM-REVIEW.md`, `SIGNING.md`, `STORE_READINESS.md`,
  `PHONE-TEST-*.md` per build, `privacy.html`, and `docs/readme/` for the README images.

## Release gate

Nothing goes public, and no build is called tested, without the owner's own go-ahead on his phone. Test builds are
GitHub prereleases signed with the release key; there is no store listing. The version lives in
`studio/build.gradle` only (one `versionCode` shared by both flavours).
