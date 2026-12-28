# Signing Hisab Studio 2

Release builds are signed with one key. The key is not in this repo and must never be committed. Do not make a second key: an app signed with a different key cannot update the first one.

## The key
- Type: PKCS12 keystore, alias `hisab`.
- Certificate SHA-1 of the current key: `6e2ccc62579c56c85a48b8d944af50e62d080b7e`.
- Certificate SHA-256 of the current key: `72832f17ddb5c5fde1833487e859435f1b0a6be17d6a6fa15407666991fda8ca`.
- Made 28 December 2026: RSA 4096, alias `hisab`, valid until 15 May 2054.

## Signature changed on 28 December 2026

The key made on 28 November 2026 could not be opened again. Neither the password stored in the vault nor the passphrase for its 2 December encrypted backup opened the keystore or the archive, and every cipher and key-derivation variant was tried. That key is kept, unchanged, in the "Hisab keys" Drive folder as `hisab-release-2026-11-28-unopenable.jks`; its certificate was SHA-1 `ab9d4f4acf51c29f3d179c374d3c160733c2dba4`, SHA-256 `1a2f0b2820e447304881812ab552dbdb0c195124e27a0dbf0f2dcb0a303111be`, and it signed 1.0.76 and everything before it.

Because the signature changed, **every installed copy needs one uninstall and reinstall**, in this order: open Hisab, Settings, Your data, export an encrypted backup; uninstall Hisab; install the new build; restore that backup. Android refuses an update signed with a different key, so the uninstall is not optional. Builds released before this date stay downloadable, but they cannot update over the new one.

## Make a key (only for a brand new project)
```
keytool -genkeypair -v -keystore hisab-release.jks -storetype PKCS12 -alias hisab \
  -keyalg RSA -keysize 4096 -validity 10000
```
Pick a long password. Write it down in a password manager.

## Back it up in two places
1. An encrypted copy in your own cloud drive (private, not shared).
2. An offline copy on a USB stick or another computer, kept apart from the first.
Keep the password with each copy, but not in the same file. Check each copy by running
`keytool -list -keystore <copy> -alias hisab` and confirming the SHA-1 above.
If the key and all copies are lost, nobody can update installed apps. Users must back up, uninstall and reinstall.

## A release build with no key in reach

`assemble*Release` and `bundle*Release` refuse to run without the key only when the build asks for that check:

```
./gradlew :studio:assembleGithubRelease -Phisab.releaseKeyRequired=true
```

That is how the owner's own release is built, and it is the only build that needs it. Without the property a
release build goes ahead and produces an APK the app did not sign, which is what a third-party builder such as
F-Droid needs: it signs with its own key and never has this one.

## Give the key to Gradle (not committed)
Either set environment variables:
```
export HISAB_STOREFILE=/path/to/hisab-release.jks
export HISAB_STOREPASSWORD='...'
```
or add to `local.properties` (already in .gitignore):
```
hisab.storeFile=/path/to/hisab-release.jks
hisab.storePassword=...
```
Optional: `HISAB_KEYALIAS` or `hisab.keyAlias` (default `hisab`), `HISAB_KEYPASSWORD` or `hisab.keyPassword` (default same as the store password).

Then run `./gradlew :studio:assembleRelease`. If the key is missing, the release build stops with the message
"Release signing key not found" and points here. Debug builds and tests never need the key.

## Check the result
```
apksigner verify --print-certs studio/build/outputs/apk/release/*.apk
```
The SHA-1 must match the one above.

## What happens to existing users when the key changes
Android refuses to install an update signed with a different key ("signed with a different certificate"). The user must make a Hisab backup, uninstall once, install the new build and restore. This happened once, when builds moved from the debug key to this release key (1.0.37). Changing the key again would repeat it, so do not.
