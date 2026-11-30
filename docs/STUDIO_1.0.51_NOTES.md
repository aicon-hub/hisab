# Hisab 1.0.51 test build notes

Version 1.0.51-pro, code 74, app ID in.aicon.hisab.pro. Branch studio-redesign.

## Changed
- UpiListener (NotificationListenerService, BIND_NOTIFICATION_LISTENER_SERVICE). It checks a small gate file before reading any text. Group-summary and ongoing alerts are skipped.
- UpiNotif: parsing, settings, ignore rules, dedupe, pending list, short log. Settings are stored as prefs in the app database.
- UpiPage: main page, apps, rules, review list, try box.
- SmsTx.apply calls UpiNotif.claim so a payment in both SMS and a UPI alert is added once.
- Settings item after Bank SMS. 116 Malayalam entries and 7 regex rows in L3.

## Not changed
- No network, no new permission besides Notification access (granted by the user in system settings). allowBackup false.
- SMS flow otherwise unchanged. Income is still never added by SMS.

## Known limits
- Package names for the 21 apps were written from memory.
- Alert formats are invented examples.
- Credit alerts are not matched against SMS. The same payment in two different accounts is not handled.
- An alert with both debit and credit words is ignored as ambiguous.
- The log keeps only amount, name and result.

## Tests
Upi1051Test (22) plus the Stage3 audit extended to the four UPI pages. See AUDIT.md section 16 and PHONE-TEST-1.0.51.md.
