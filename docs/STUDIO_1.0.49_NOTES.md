# Studio 1.0.49 notes
Cause found from his two recordings (1.0.48):
- Appearance change froze about 6 seconds. The code rebuilt the tab, then rebuilt it twice more (build, refresh, refresh), and each Home build read every entry of the month and a 400 day streak scan.
- Cold start: about 1 s black, about 2.5 s plain Hisab splash while the ledger opens, then the launch animation, then a Home build of 2 s or more on a computer, longer on a phone.
Changes: Store.kindTotals, entryDays, expenseByDay, expenseByAccount, topNotes, monthlyTotals (SQL sums). Used by HomePage, InsightsPage, Habits, Forecast, Speech. MainActivity.restyle(). About shows real version and last start times.
Not done: store open time itself (unmeasured on the phone until the About line reports it), Ledger page build (about 1 s on a computer with 100,000 entries), Diary, BudgetAlert and Wishlist still read the month row by row.
Tests: Perf1049Test (4 new + one timing print).

Also in 1.0.49 (Salman's 1:16 PM notes): launch screen shows AiCoN logo and "by AiCoN" instead of the colour name; AiCoN logo on the About note card; Brand.supportPage with the bundled UPI QR. Logo is the AiCoN site's official icon.svg as an Android vector. QR is the clean black and white image he sent (the purple dotted one decodes to the same UPI ID and name). The UPI ID and payee name are shown as text under the QR and are public in the app and repo. No payment code, no network.
Tests: Brand1049Test (3).
