/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** UPI payment alerts. The alert texts are invented examples; real apps may word them differently. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Upi1051Test {
 static final String GPAY = "com.google.android.apps.nbu.paisa.user", PHONEPE = "com.phonepe.app";
 private static View tagged(View v, String tag) { if (tag.equals(v.getTag())) return v; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; } return null; }
 private static Store on() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  db.setPref("upiNotif", "1"); db.setPref("upiAccount", "" + db.accounts().get(0).id); return db;
 }
 private static int entries(Store db) { return UpiNotif.imported(db).size(); }
 private static UpiNotif.Out go(Store db, String pkg, String title, String text, long when) { return UpiNotif.handle(db, pkg, title, text, when); }

 @Test public void readsPaymentsFromSeveralAppWordings() {
  UpiNotif.Hit g = UpiNotif.parse(true, "Payment successful\nPaid ₹250 to Rahul Kumar");
  assertEquals(25000, g.t.amount); assertEquals("Rahul Kumar", g.t.who); assertFalse(g.credit); assertTrue(g.t.p2p);
  UpiNotif.Hit p = UpiNotif.parse(true, "Sent ₹1,200.50 to Swiggy Instamart\nUPI");
  assertEquals(120050, p.t.amount); assertEquals("Swiggy Instamart", p.t.who); assertFalse(p.t.p2p);
  UpiNotif.Hit t = UpiNotif.parse(true, "Paytm\nPayment of Rs. 99 to Netflix successful");
  assertEquals(9900, t.t.amount); assertEquals("Netflix", t.t.who);
  UpiNotif.Hit r = UpiNotif.parse(true, "Received ₹500 from Anita Das");
  assertTrue(r.credit); assertEquals(50000, r.t.amount); assertEquals("Anita Das", r.t.who);
 }

 @Test public void refusesOffersCodesRequestsAndAmbiguousText() {
  for (String s : new String[]{"Your OTP is 123456. Paid ₹250 to Rahul", "Payment request of ₹200 from Rahul Kumar", "You won cashback ₹10 on your payment of ₹250 to Rahul", "Paid ₹250 and ₹300 to Rahul", "Paid to Rahul", "Autopay of ₹499 will be debited tomorrow"}) assertNull(s, UpiNotif.parse(true, s));
 }

 @Test public void anUnknownAppNeedsAUpiWordAndAKnownOneDoesNot() {
  assertNull(UpiNotif.parse(false, "Paid ₹250 to Rahul Kumar"));
  assertNotNull(UpiNotif.parse(false, "UPI payment: Paid ₹250 to Rahul Kumar"));
  assertNotNull(UpiNotif.parse(false, "Paid ₹250 to rahul@okaxis"));
 }

 @Test public void aPaymentBecomesAnExpenseInTheChosenAccountAndIsNotAddedTwice() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  UpiNotif.Out o = go(db, PHONEPE, "Payment successful", "Paid ₹250 to Rahul Kumar", now);
  assertTrue(o.added); assertEquals(1, entries(db));
  Store.Tx x = UpiNotif.imported(db).get(0);
  assertEquals("expense", x.kind); assertEquals(25000, x.amount); assertEquals(Long.parseLong(db.pref("upiAccount", "0")), x.account); assertTrue(x.note.contains("Rahul Kumar"));
  go(db, PHONEPE, "Payment successful", "Paid ₹250 to Rahul Kumar", now);
  assertEquals(1, entries(db));
 }

 @Test public void nothingHappensWhenOffOrForAnAppThatIsOffOrNotAllowed() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  db.setPref("upiApp:" + PHONEPE, "0"); assertFalse(go(db, PHONEPE, "", "Paid ₹250 to Rahul Kumar", now).added);
  assertFalse(go(db, "com.example.shop", "", "UPI Paid ₹250 to Rahul Kumar", now).added);
  db.setPref("upiNotif", "0"); assertFalse(go(db, GPAY, "", "Paid ₹250 to Rahul Kumar", now + 1).added);
  assertEquals(0, entries(db));
 }

 @Test public void anyAppIsReadOnlyWithTheGenericSwitchAndNeverAMessagingApp() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  assertFalse(go(db, "com.example.pay", "", "UPI: Paid ₹80 to Rahul Kumar", now).added);
  db.setPref("upiGeneric", "1");
  assertTrue(go(db, "com.example.pay", "", "UPI: Paid ₹80 to Rahul Kumar", now + 1).added);
  assertFalse(go(db, "com.whatsapp", "", "UPI: Paid ₹90 to Rahul Kumar", now + 2).added);
 }

 @Test public void askModeWaitsForYouAndYouCanAddOrIgnore() throws Exception {
  Store db = on(); db.setPref("upiMode", "ask"); long now = System.currentTimeMillis();
  UpiNotif.Out o = go(db, GPAY, "", "Paid ₹300 to Anita Das", now - 5000000L); assertTrue(o.pending); assertEquals(0, entries(db));
  go(db, GPAY, "", "Paid ₹70 to Kiran", now);
  List<UpiNotif.Pend> w = UpiNotif.pending(db); assertEquals(2, w.size());
  UpiNotif.Pend first = w.get(1); UpiNotif.Pend second = w.get(0);
  assertTrue(UpiNotif.confirm(db, first)); UpiNotif.discard(db, second);
  assertEquals(1, entries(db)); assertEquals(0, UpiNotif.pending(db).size());
 }

 @Test public void aPerAppModeBeatsTheMainOne() throws Exception {
  Store db = on(); db.setPref("upiMode", "ask"); db.setPref("upiMode:" + GPAY, "auto");
  assertTrue(go(db, GPAY, "", "Paid ₹300 to Anita Das", System.currentTimeMillis()).added);
 }

 @Test public void aPaymentAlreadyAddedFromBankSmsIsNotAddedAgainInEitherOrder() throws Exception {
  Store db = on(); db.setPref("smsEnabled", "1"); db.setPref("smsTxEnabled", "1"); db.setPref("smsMap:HDFC:1234", "" + db.accounts().get(0).id);
  long now = System.currentTimeMillis();
  String sms = "Rs.250.00 debited from A/c XX1234 on 30-11-26 to VPA rahul@okaxis. UPI Ref 412345678901. Avl bal Rs.5000.00";
  assertTrue(SmsTx.apply(db, "VM-HDFCBK", sms, now));
  assertEquals("Duplicate", go(db, PHONEPE, "", "Paid ₹250 to Rahul Kumar", now + 60000).result);
  assertTrue(go(db, PHONEPE, "", "Paid ₹777 to Rahul Kumar", now + 70000).added);
  // other order
  assertTrue(go(db, PHONEPE, "", "Paid ₹310 to Anita Das", now + 120000).added);
  String sms2 = "Rs.310.00 debited from A/c XX1234 on 30-11-26 to VPA anita@okicici. UPI Ref 412345678999. Avl bal Rs.4690.00";
  assertFalse(SmsTx.apply(db, "VM-HDFCBK", sms2, now + 130000));
 }

 @Test public void aRealSecondPaymentOfTheSameAmountStillGoesIn() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  assertTrue(go(db, PHONEPE, "", "Paid ₹20 to Chai Stall", now).added);
  assertTrue(go(db, GPAY, "", "Paid ₹20 to Chai Stall", now + 30000).added);
  assertEquals(2, entries(db));
 }

 @Test public void theJoinWindowCanBeTurnedOff() throws Exception {
  Store db = on(); db.setPref("upiWindow", "0"); db.setPref("smsEnabled", "1"); db.setPref("smsTxEnabled", "1"); db.setPref("smsMap:HDFC:1234", "" + db.accounts().get(0).id);
  long now = System.currentTimeMillis();
  assertTrue(go(db, PHONEPE, "", "Paid ₹250 to Rahul Kumar", now).added);
  assertTrue(SmsTx.apply(db, "VM-HDFCBK", "Rs.250.00 debited from A/c XX1234 on 30-11-26 to VPA rahul@okaxis. UPI Ref 412345678901.", now + 1000));
 }

 @Test public void ignoreRulesMinimumWordsDirectionAndHours() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  db.setPref("upiMin", "10000"); assertEquals("Below your minimum", go(db, PHONEPE, "", "Paid ₹50 to Rahul Kumar", now).result);
  db.setPref("upiMin", "0"); db.setPref("upiIgnore", "gift card, test"); assertEquals("Has a word you ignore", go(db, PHONEPE, "", "Paid ₹50 to Gift Card Store", now + 1).result);
  assertEquals("Money received is off", go(db, PHONEPE, "", "Received ₹50 from Rahul Kumar", now + 2).result);
  db.setPref("upiCredit", "1"); UpiNotif.Out in = go(db, PHONEPE, "", "Received ₹60 from Rahul Kumar", now + 3); assertTrue(in.added);
  assertEquals("income", UpiNotif.imported(db).get(0).kind);
  db.setPref("upiDebit", "0"); assertEquals("Payments out are off", go(db, PHONEPE, "", "Paid ₹55 to Rahul Kumar", now + 4).result);
  db.setPref("upiDebit", "1");
  int h = java.time.LocalTime.now().getHour(); db.setPref("upiFrom", "" + (h + 2) % 24); db.setPref("upiTo", "" + (h + 4) % 24);
  assertFalse(go(db, PHONEPE, "", "Paid ₹56 to Rahul Kumar", now + 5).added);
  db.setPref("upiFrom", "-1"); db.setPref("upiTo", "-1"); assertTrue(go(db, PHONEPE, "", "Paid ₹56 to Rahul Kumar", now + 6).added);
 }

 @Test public void aWordRuleThenAnAppCategoryThenTheDefaultChooseTheCategory() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  List<Store.Cat> cats = db.categories("expense"); long a = cats.get(0).id, b = cats.get(1).id;
  db.setPref("upiCat:" + PHONEPE, "" + a); db.setPref("upiRule:chai", "" + b);
  go(db, PHONEPE, "", "Paid ₹20 to Chai Stall", now); go(db, PHONEPE, "", "Paid ₹30 to Metro Store", now + 1);
  Map<String, Long> got = new HashMap<>(); for (Store.Tx t : UpiNotif.imported(db)) got.put(t.note, t.cat);
  assertEquals(b, (long) got.get("Chai Stall · UPI")); assertEquals(a, (long) got.get("Metro Store · UPI"));
 }

 @Test public void aPerAppAccountBeatsTheMainAccount() throws Exception {
  Store db = on(); List<Store.Acc> accs = db.accounts(); assertTrue(accs.size() > 1);
  db.setPref("upiAcc:" + GPAY, "" + accs.get(1).id);
  go(db, GPAY, "", "Paid ₹45 to Rahul Kumar", System.currentTimeMillis());
  assertEquals(accs.get(1).id, UpiNotif.imported(db).get(0).account);
 }

 @Test public void noAccountMeansNothingIsAdded() throws Exception {
  Store db = on(); db.setPref("upiAccount", "0");
  assertEquals("No account chosen", go(db, GPAY, "", "Paid ₹45 to Rahul Kumar", System.currentTimeMillis()).result);
  assertEquals(0, entries(db));
 }

 @Test public void yourOwnFormatReadsAnAlertTheBuiltInReaderCannot() throws Exception {
  Store db = on(); long now = System.currentTimeMillis();
  assertFalse(go(db, PHONEPE, "", "Mukesh Stores bill 640 settled", now).added);
  assertNull(UpiNotif.template("no marker here"));
  db.setPref("upiPat:1", "debit\t{who} bill {amount} settled");
  assertTrue(go(db, PHONEPE, "", "Mukesh Stores bill 640 settled", now + 1).added);
  assertEquals(64000, UpiNotif.imported(db).get(0).amount);
 }

 @Test public void theLogKeepsAmountAndResultButNeverTheWordsOfTheAlert() throws Exception {
  Store db = on(); db.setPref("upiLog", "1");
  go(db, PHONEPE, "Secret title words", "Paid ₹250 to Rahul Kumar thanks for choosing us", System.currentTimeMillis());
  go(db, PHONEPE, "Secret title words", "Offer: pay ₹250 and win", System.currentTimeMillis() + 1);
  assertEquals(2, UpiNotif.logLines(db).size());
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT v FROM prefs WHERE v LIKE '%Secret title%' OR v LIKE '%thanks for choosing%' OR v LIKE '%Offer:%'", null)) { assertEquals(0, c.getCount()); }
  db.setPref("upiLog", "0"); int before = UpiNotif.logLines(db).size();
  go(db, PHONEPE, "", "Paid ₹251 to Rahul Kumar", System.currentTimeMillis() + 9);
  assertEquals(before, UpiNotif.logLines(db).size());
 }

 @Test public void twoAlertsInTheSameMillisecondBothReachTheLog() throws Exception {
  Store db = on(); db.setPref("upiLog", "1");
  long now = System.currentTimeMillis();
  for (long t = now - 5; t < now + 50; t++) db.setPref("upiLog:" + String.format(java.util.Locale.ROOT, "%015d", t), "seed");
  go(db, PHONEPE, "", "Paid \u20B9250 to Rahul Kumar", now + 5000);
  List<String[]> l = UpiNotif.logLines(db);
  assertEquals(1, l.size());
  assertTrue(Long.parseLong(l.get(0)[0]) >= now + 50);
  assertEquals("seed", db.pref("upiLog:" + String.format(java.util.Locale.ROOT, "%015d", now + 49), ""));
 }

 @Test public void theListenerGateOpensOnlyForAllowedAppsAfterTheSwitchIsOn() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.setPref("upiNotif", "0"); UpiNotif.syncGate(a, db);
  assertFalse(UpiNotif.gateOpen(a, PHONEPE));
  db.setPref("upiNotif", "1"); db.setPref("upiCustom:com.example.pay", "1"); UpiNotif.syncGate(a, db);
  assertTrue(UpiNotif.gateOpen(a, PHONEPE)); assertTrue(UpiNotif.gateOpen(a, "com.example.pay")); assertFalse(UpiNotif.gateOpen(a, "com.example.game")); assertFalse(UpiNotif.gateOpen(a, "com.whatsapp"));
  db.setPref("upiApp:" + PHONEPE, "0"); UpiNotif.syncGate(a, db); assertFalse(UpiNotif.gateOpen(a, PHONEPE));
  db.setPref("upiGeneric", "1"); UpiNotif.syncGate(a, db); assertTrue(UpiNotif.gateOpen(a, "com.example.game")); assertFalse(UpiNotif.gateOpen(a, "com.whatsapp"));
 }

 @Test public void theListenerIsDeclaredWithTheSystemOnlyBindPermissionAndAddsNoInternetUse() throws Exception {
  MainActivity a = ShotTest.start(false);
  android.content.pm.ServiceInfo si = a.getPackageManager().getServiceInfo(new android.content.ComponentName(a, UpiListener.class), 0);
  assertEquals("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE", si.permission);
 }

 @Test public void packageNamesAreChecked() {
  assertTrue(UpiNotif.validPackage("com.example.pay")); assertFalse(UpiNotif.validPackage("pay")); assertFalse(UpiNotif.validPackage("com.exa mple")); assertFalse(UpiNotif.validPackage("")); assertFalse(UpiNotif.validPackage("1com.x"));
 }

 @Test public void settingsHasTheItemAndTheSwitchStaysOffWithoutAnAccount() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); a.settingsSection = "money"; Settings.open(a);
  View item = tagged(a.root, "upiItem"); assertNotNull(item); item.performClick();
  android.widget.Switch main = (android.widget.Switch) tagged(a.root, "upiMain"); assertNotNull(main); assertFalse(main.isChecked());
  main.setChecked(true);
  assertFalse(a.db.flag("upiNotif", false));
 }

 @Test public void theTryBoxSaysWhatWouldHappenAndSavesNothing() throws Exception {
  Store db = on();
  assertTrue(UpiPage.describe(db, "", "Paid ₹250 to Rahul Kumar").startsWith("Would add an expense of ₹250"));
  assertEquals("Not read as a payment", UpiPage.describe(db, "", "Your OTP is 4455"));
  assertEquals(0, entries(db));
 }

 @Test public void clearingRemovesWhatWasKeptHereButNotTheLedgerEntries() throws Exception {
  Store db = on(); db.setPref("upiLog", "1"); go(db, PHONEPE, "", "Paid ₹250 to Rahul Kumar", System.currentTimeMillis());
  long id = UpiNotif.imported(db).get(0).id; UpiNotif.clearAll(db);
  assertEquals(0, entries(db)); assertEquals(0, UpiNotif.logLines(db).size()); assertNotNull(db.txById(id));
 }

 @Test public void everyNewScreenAndMessageHasMalayalam() throws Exception {
  MainActivity a = ShotTest.start(false);
  for (String s : new String[]{"UPI payment alerts", "Read UPI payment alerts", "Ask me first", "Duplicate", "Below your minimum", "Not read as a payment", "Allow notification access?"}) assertTrue(s, L.ML.containsKey(s));
  a.db.setPref("language", "മലയാളം"); a.applyTheme();
  assertTrue(L.t("Would add an expense of ₹250 to Rahul Kumar").contains("Rahul Kumar")); assertNotEquals("Would add an expense of ₹250 to Rahul Kumar", L.t("Would add an expense of ₹250 to Rahul Kumar"));
  assertNotEquals("3 waiting", L.t("3 waiting"));
 }
}
