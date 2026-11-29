# Hisab 1.0.45 (test build)

Branch `studio-redesign` only. Test build, not a store release. Invite-only GitHub link.

## The app ID changed: in.aicon.hisab.pro
- The old ID was `in.aicon.hisab.studio2`. Android treats `in.aicon.hisab.pro` as a different app. It installs next to the old one. Your data, settings and lock do not carry over by themselves.
- The launcher name is now just "Hisab". The old app is still called "Hisab Studio 2", so you can tell them apart until you remove the old one.
- Same release key (cert SHA-1 ab9d4f4acf51c29f3d179c374d3c160733c2dba4). Later builds update in place over this one.

### Move your data (do this before you remove the old app)
1. In the old app (1.0.44): open the encrypted backup (the row that opens "Encrypted backup"). Choose a password of 8 or more characters, then choose where to save the file (for example Downloads). Remember the password: it is not saved anywhere.
2. Install Hisab 1.0.45 (the new app). Open it, allow what it asks.
3. In the new app: open "Restore backup", enter the same password, choose the file. A preview of entries and dates shows first. Confirm. A 24 hour safety copy is taken first.
4. Check entries, accounts and people. Then reset the PIN, fingerprint and Drive backup in the new app: the lock and Drive sign-in are not part of a file backup.
5. Only when you are happy, uninstall the old app.
The backup file does not depend on the app ID, so this path is expected to work. It has not been run between the two apps yet.

### Things tied to the old ID
- Google Drive backup: Google identifies the app by package name plus signing certificate. The Android OAuth client in the Google Cloud project lists `in.aicon.hisab.studio2`. The new ID needs its own Android OAuth client (package `in.aicon.hisab.pro`, SHA-1 above) and the test users on the consent screen stay as they are. Until that client exists, Drive sign-in in the new app is expected to fail. Not done yet: it needs a Google Cloud step.
- Obtainium: add the same GitHub release URL as a new app. The old entry points at the old ID and will warn about a mismatch. Remove the old entry after you move.
- Release asset names stay `Hisab-1.0.NN-pro-test-releasekey.apk`.
- File sharing (PDF, photos) and launcher shortcuts were changed to the new ID. A test checks they agree.
- Home-screen widget and quick-settings tile on the old app are not moved. Add them again from the new app.
