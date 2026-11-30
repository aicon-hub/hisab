# Hisab 1.0.50 test build notes

Version 1.0.50-pro, code 73, app ID in.aicon.hisab.pro. Branch studio-redesign.

## Changed
- StoreStart.run shows MainActivity.launchSplash() (AiCoN logo, wordmark, "by AiCoN") at once. It is the same view MainActivity.showLaunch() keeps and fades out, so the logo animation runs once. It is held until it has shown 850 ms.
- StoreStart.remember / restoreLook keep four colours and the reduce-motion flag in a plain SharedPreferences file ("launch"). No entries, names or PIN data. allowBackup stays false.
- Brand.supportPage: QR first, UPI ID only, Copy UPI ID, QR tap opens ACTION_VIEW upi://pay?pa=hisabaicon@nyes&pn=...&cu=INR through a chooser. No amount. No new permission, no network.
- MainActivity.keepScroll restores scroll in an OnPreDrawListener.

## Not changed
- Ledger open time, Ledger page build, Diary, BudgetAlert, Wishlist row loading.
- The old studio2 OAuth client is still in place until Salman confirms his restore.

## Tests
Launch1050Test (8). See AUDIT.md section 15 and PHONE-TEST-1.0.50.md.
