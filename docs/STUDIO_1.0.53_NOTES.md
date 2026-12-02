# Hisab 1.0.53 test build notes

Version 1.0.53-pro, code 76, app ID in.aicon.hisab.pro. Branch studio-redesign.

## Changed
- Settings: "Touch and motion" (Vibration, Reduce motion) added to the Look section. Still under Your data.
- Ui.tap: with animations off a press dims the button at once (no animation) and restores it on lift or cancel.
- Foreign amount: currency code is a picker (22 codes, plus Other code to type any).
- Categories: touch and hold to move earlier or later, or delete. Order is saved per kind in a setting, not the database layout. New categories go last.
- 107 more category icons (MoreIcons.java), with Malayalam names.
- UPI page: note on Protected message alerts, bank SMS and small credits.

## Not changed
- No new feature, permission or network. allowBackup false. No new strings.
- Screen build time after a tap is as in 1.0.52.

## Known limits
- The cause of "Home buttons insensitive or laggy" is not proven. This build fixes the missing press response only.

## Tests
Ui1052Test (16), Ui1053Test (4). See AUDIT.md section 18 and PHONE-TEST-1.0.53.md.

## Cannot do
- Reading notifications that the phone's app lock hides. The text is never given to Hisab. No workaround in Hisab; turn off hide content for the bank app or use SMS.
- Move is one place at a time, not drag.
