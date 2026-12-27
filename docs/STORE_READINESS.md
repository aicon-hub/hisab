# Store readiness, 27 December 2026

*Re-checked against `main` at 1.0.76-pro-test (versionCode 102). Items 1 and 3 below were written before the two flavours existed and are answered; what is still open is listed as open.*

Preparation only. No submission, public listing request or acceptance is claimed. The owner must give a separate go before any request. GPL version 3 was selected for the original Hisab code/assets; bundled fonts retain OFL notices and third-party dependencies retain their licences.

## Prepared

- English Fastlane title, 72-character short description, full description, per-versionCode change notes, original icon and four native-render screenshots under `fastlane/metadata/android/en-US/`.
- Screenshot data is synthetic; images are framework renders, not evidence of a tested physical device. Replace/recheck against the eventual store build.
- Gradle 8.14.3 wrapper with distribution SHA-256, fixed AGP/dependency versions, and ignores for keys/local build output.
- Build command without private signing/dependency overrides succeeded on the existing developer environment: `:studio:assembleFossDebug`. No clean-machine or independent byte-comparison result exists. A release build without the signing key is now allowed (it produces an unsigned APK), so a third-party builder can build the foss flavour; that change is on `fix/audit`, not yet on `main`.

## F-Droid: not ready to submit

1. **Answered.** The `foss` flavour is that variant and is built from the same sources: every Google dependency is `githubImplementation`, so the foss APK carries no Play Services, no ML Kit, no in-app updater and no downloaded native code. It still needs the dependency and provenance checks in items 2 and 4 before a submission.
2. Audit every dependency and transitive dependency plus original asset/font provenance. Retain applicable licence notices and verify the finished APK with repository scanners. No scanner-clean claim exists yet.
3. **Answered for the ID.** The app ships as `in.aicon.hisab.pro` and both flavours share one `versionCode`, so an install moves between them in place. The signing strategy is still the owner's: one release key, held outside the repo, documented in `docs/SIGNING.md`, and no store build has been cut with it.
4. Record and pin the exact FLOSS JDK, SDK/build-tools and environment. Add dependency verification/locks after reviewing the resolved graph, not by copying unchecked checksums. Build twice from a fresh clone at one immutable commit in independently prepared environments. Compare unsigned APK content and report differences. Wrapper pinning alone is not reproducibility.
5. Reproducible upstream-signature distribution additionally needs an independent rebuild and supported APK-signature-copy verification. Never publish the preview signing key or any credentials.
6. Complete real-phone functional/backup/restore/upgrade/privacy/background checks before advertising usable functionality. Review the history/maintenance requirement (three months, with listed exceptions). Inclusion is a maintainer decision.
7. Only after a reviewed libre build exists, prepare an executable F-Droid build-metadata YAML with the actual versionCode/commit/variant. Do not ship a placeholder that looks installable or claim an F-Droid badge.

## IzzyOnDroid: separate policy obstacle

The current official policy rejects vibe-coded apps and says apps with code partly or fully generated using generative AI are likely rejected. Hisab includes AI-assisted generated code. Do not conceal this origin or claim eligibility. The policy allows generated README/changelog text, not generated app code. This is independent of licence and Google dependencies. If the owner later requests an eligibility inquiry, disclose the development method accurately, without credentials, private conversations or internal development records.

Other Izzy criteria include libre licensing, accessible source and signed APK release assets, Fastlane descriptions/icon/screenshots, a stable package ID and no debug/testOnly flags except limited stated testing exceptions. Passing some criteria does not override the AI-code restriction or guarantee acceptance.

## Preliminary anti-feature review, not a scanner result

| Area | Current source finding | Required final check |
| --- | --- | --- |
| NonFreeDep / NonFreeNet | Optional Google/Drive path uses Play Services and Google APIs. | Remove proprietary libraries from libre variant; reassess any remaining network service flags under current policy. |
| Ads / Tracking | No first-party ad, analytics, referral or tracking feature is implemented. | Scan final dependency graph/APK and inspect network behaviour. Do not label this a completed independent audit. |
| Permissions | INTERNET, READ_CONTACTS, POST_NOTIFICATIONS and RECEIVE_BOOT_COMPLETED support optional features; no SEND_SMS, SMS reading, accessibility or notification listener. | Inspect the final merged variant manifest, consent timing and runtime behaviour. |
| Data | Phone-first storage; optional own-Drive is not application-encrypted backup. CSV/PDF are readable. Phone-only profile/contact/pay-by data is outside backups. | Test these exact boundaries, account changes, revoke/reset and file contents on a phone. |
| Updates | The `github` flavour has an in-app APK updater that reads Hisab's own GitHub releases and checks the published SHA-256 before installing; the `foss` flavour has none. | Verify the foss APK carries no updater and no install permission. |

Anti-feature names/decisions belong to store reviewers and the eventual variant. Do not submit a guessed final label set now.

## Current official references

- https://f-droid.org/docs/Inclusion_Policy/
- https://f-droid.org/docs/Reproducible_Builds/
- https://f-droid.org/docs/Build_Metadata_Reference/
- https://izzyondroid.org/docs/general/AppInclusionPolicy/
- https://izzyondroid.org/docs/general/Fastlane/
- https://izzyondroid.org/docs/devpractices/
