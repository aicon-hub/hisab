# SMS permission on sideloaded installs (GitHub link, invite only)

Decision (Salman, 29 Nov): keep the SMS feature and its permissions. Hisab is shared by GitHub link to invited people only. It is not on Google Play. SMS data stays on the phone.

What a tester may see on Android 13 and newer:
- An app installed from a file or link (not a store) can have "restricted settings". The SMS permission may look greyed out, or the system may say the setting is restricted.
- To allow it: Settings > Apps > Hisab Studio 2 > three dots (More) > Allow restricted settings. Confirm with the phone PIN or fingerprint if asked. Then Settings > Apps > Hisab Studio 2 > Permissions > SMS > Allow.
- The "Allow restricted settings" item shows only after the first time the permission is refused. If it is missing, open the permission once, tap Allow, let it fail, then look in the three dots again.
- Steps follow Google's help page: https://support.google.com/android/answer/12623953 . That page says some steps work only on Android 13 and up. Whether SMS is covered on each phone model is not confirmed here: check on the phone.
- Each updated install keeps the allowed state. A fresh install asks again.

Limits: this guidance applies to sideloading only. A future Google Play submission would need a Play SMS declaration and is likely to be refused for this feature set. That stays a blocker for Play.

## Observed on one phone (Salman's, Xiaomi-style Android, Hisab Studio 2 1.0.44-pro, 29 Nov 6:59 AM)
- Path seen: Settings > Apps > Hisab Studio 2 (App info) > scroll to "Advanced settings" > "Allow restricted settings" (a switch, found ON).
- App permissions then listed SMS, Microphone and Notifications under Allowed, with nothing denied.
- This shows the SMS permission is granted on that phone. It does not show that SMS parsing works. This is one phone only; other makes may place the switch elsewhere (for example under the three-dot menu).
