/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.widget.*;
import android.view.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=35)
public class FeatureTest {
 MainActivity a;
 @Before public void start(){a=Robolectric.buildActivity(MainActivity.class,new android.content.Intent().putExtra("noLaunch",true)).setup().get();}
 /** H-20: after the process is reclaimed, the screen, the month, the filter and the query come back. */
 @Test public void theScreenAndTheFilterComeBackAfterProcessDeath(){
  a.tab = 1; a.ledgerMonth = java.time.YearMonth.of(2026, 3); a.ledgerFilter = "expense"; a.ledgerQuery = "tea";
  android.os.Bundle out = new android.os.Bundle();
  a.onSaveInstanceState(out);
  MainActivity again = Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).create(out).get();
  assertEquals("the tab", 1, again.tab);
  assertEquals("the month", java.time.YearMonth.of(2026, 3), again.ledgerMonth);
  assertEquals("the filter", "expense", again.ledgerFilter);
  assertEquals("the search text", "tea", again.ledgerQuery);
 }

 /** H-41 and H-42: a failed row count is a failed copy, and every side file goes with the plain ledger. */
 @Test public void aFailedCountIsNeverAMatch() {
  assertTrue(Migrate.sameCounts(12, 12));
  assertFalse(Migrate.sameCounts(12, 11));
  assertFalse("two failed counts must not compare equal", Migrate.sameCounts(-1, -1));
  assertFalse(Migrate.sameCounts(-1, 12));
  assertFalse(Migrate.sameCounts(12, -1));
 }

 @Test public void everySideFileIsDeletedWithThePlainLedger() throws Exception {
  java.io.File dir = a.getCacheDir(); dir.mkdirs();
  java.io.File db = new java.io.File(dir, "plain.db");
  java.io.File journal = new java.io.File(db.getPath() + "-journal"), wal = new java.io.File(db.getPath() + "-wal"), shm = new java.io.File(db.getPath() + "-shm");
  assertTrue(db.createNewFile()); assertTrue(journal.createNewFile()); assertTrue(wal.createNewFile()); assertTrue(shm.createNewFile());
  Migrate.sideFiles(db);
  assertFalse(journal.exists()); assertFalse(wal.exists()); assertFalse(shm.exists());
  assertTrue("the database file itself is left for the wipe step", db.exists());
 }

 /** H-40: a camera scan waits in the app's own cache, and a killed process leaves nothing behind for long. */
 @Test public void oldScanFilesAreSweptAndLiveOnesAreKept() throws Exception {
  java.io.File dir = new java.io.File(a.getCacheDir(), "scans"); dir.mkdirs();
  java.io.File old = new java.io.File(dir, "scan-old.jpg"); assertTrue(old.createNewFile());
  assertTrue("the file can be aged", old.setLastModified(System.currentTimeMillis() - 48L * 60 * 60 * 1000));
  java.io.File fresh = new java.io.File(dir, "scan-fresh.jpg"); assertTrue(fresh.createNewFile());
  BillScan.sweepOldScans(a);
  assertFalse("a scan file from two days ago is gone", old.exists());
  assertTrue("a scan file from a moment ago is kept", fresh.exists());
 }

 /** H-18: the spending calendar draws its numbers into a Canvas, so it has to say them too. */
 @Test public void theSpendingCalendarSaysWhatItShows(){
  java.time.YearMonth m = java.time.YearMonth.of(2026, 5);
  java.util.Map<Integer, Long> spend = new java.util.HashMap<>();
  spend.put(3, 12500L); spend.put(9, 40000L); spend.put(20, 9000L);
  Charts.Heat h = new Charts.Heat(a, m, spend, -1, d -> { });
  String said = h.getContentDescription() == null ? "" : h.getContentDescription().toString();
  assertTrue("the calendar has a description", said.length() > 0);
  assertTrue("it names the month's total: " + said, said.contains(Fmt.money(61500L)));
  assertTrue("it names the biggest day: " + said, said.contains("day 9"));
  Charts.Heat empty = new Charts.Heat(a, m, new java.util.HashMap<>(), -1, d -> { });
  assertTrue("an empty month says so", empty.getContentDescription().toString().contains("No spending"));
 }

 /** H-11: the screen shown when the ledger will not open must offer a way out, and must never delete the old file. */
 @Test public void theFailureScreenOffersRestoreAndStartOverAndKeepsTheOldFile() throws Exception {
  java.io.File db = a.getDatabasePath(Profiles.dbName(a));
  db.getParentFile().mkdirs();
  try (java.io.FileOutputStream o = new java.io.FileOutputStream(db)) { o.write(new byte[]{1, 2, 3}); }
  android.view.View v = StoreStart.failure(a);
  assertNotNull("Restore is on the failure screen", label(v, "Restore a backup"));
  assertNotNull("Start over is on the failure screen", label(v, "Start over with an empty ledger"));
  assertTrue(StoreStart.keepOldAndReset(a));
  assertFalse("the ledger file is moved, not deleted", db.exists());
  boolean kept = false; java.io.File[] sib = db.getParentFile().listFiles();
  if (sib != null) for (java.io.File f : sib) if (f.getName().startsWith(db.getName() + ".unreadable-")) kept = true;
  assertTrue("the old file is still on the phone", kept);
 }

 static android.view.View label(android.view.View v, String text) {
  if (v instanceof TextView && ((TextView) v).getText().toString().startsWith(text)) return v;
  if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { android.view.View r = label(g.getChildAt(i), text); if (r != null) return r; } }
  return null;
 }

 /** H-05: a portrait photo picked from the gallery must reach the reader upright, not as a sideways page. */
 @Test public void aPortraitPhotoIsTurnedUprightBeforeTheReaderSeesIt(){
  android.graphics.Bitmap wide = android.graphics.Bitmap.createBitmap(40, 20, android.graphics.Bitmap.Config.ARGB_8888);
  assertEquals("no tag means no change", wide, OcrImport.upright(wide, android.media.ExifInterface.ORIENTATION_NORMAL));
  android.graphics.Bitmap turned = OcrImport.upright(wide, android.media.ExifInterface.ORIENTATION_ROTATE_90);
  assertEquals(20, turned.getWidth()); assertEquals(40, turned.getHeight());
  android.graphics.Bitmap half = OcrImport.upright(android.graphics.Bitmap.createBitmap(40, 20, android.graphics.Bitmap.Config.ARGB_8888), android.media.ExifInterface.ORIENTATION_ROTATE_180);
  assertEquals(40, half.getWidth()); assertEquals(20, half.getHeight());
  android.graphics.Bitmap other = OcrImport.upright(android.graphics.Bitmap.createBitmap(40, 20, android.graphics.Bitmap.Config.ARGB_8888), android.media.ExifInterface.ORIENTATION_ROTATE_270);
  assertEquals(20, other.getWidth()); assertEquals(40, other.getHeight());
 }

 /** H-04: two connections open this file, so the ledger waits for a lock instead of failing at once. */
 @Test public void theLedgerWaitsForALockInsteadOfFailingAtOnce(){
  try (android.database.Cursor c = a.db.getWritableDatabase().rawQuery("PRAGMA busy_timeout", null)) {
   assertTrue(c.moveToFirst()); assertEquals(5000, c.getLong(0));
  }
 }

 /** H-12: a hard delete takes the photo row and the file with it, and never a file something else still uses. */
 @Test public void deletingAnEntryRemovesItsPhotoRowAndFile() throws Exception {
  Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 500; t.day = "2026-05-02"; t.account = a.db.accounts().get(0).id; t.note = "with a photo";
  long id = a.db.save(t);
  java.io.File f = new java.io.File(a.getFilesDir(), "att-test-" + id + ".jpg"); assertTrue(f.createNewFile());
  a.db.addAttach(id, f.getAbsolutePath());
  assertEquals(1, a.db.attachments(id).size());
  a.db.deleteTx(id);
  assertEquals("the photo row goes with the entry", 0, a.db.attachments(id).size());
  assertFalse("the file goes with the entry", f.exists());
 }

 @Test public void deletingAnEntryKeepsAPhotoAnotherEntryStillUses() throws Exception {
  long acc = a.db.accounts().get(0).id;
  Store.Tx one = new Store.Tx(); one.kind = "expense"; one.amount = 700; one.day = "2026-05-03"; one.account = acc; one.note = "first";
  Store.Tx two = new Store.Tx(); two.kind = "expense"; two.amount = 800; two.day = "2026-05-03"; two.account = acc; two.note = "second";
  long idOne = a.db.save(one), idTwo = a.db.save(two);
  java.io.File f = new java.io.File(a.getFilesDir(), "att-test-shared.jpg"); assertTrue(f.createNewFile());
  a.db.addAttach(idOne, f.getAbsolutePath()); a.db.addAttach(idTwo, f.getAbsolutePath());
  a.db.deleteTx(idOne);
  assertTrue("a file another entry still points at stays", f.exists());
  assertEquals(1, a.db.attachments(idTwo).size());
 }

 /** H-09: a stored date that does not parse must not take a screen down, and a backup carrying one must be refused. */
 @Test public void aBadDateNeverTakesAScreenDown(){
  assertEquals("2026-13-40", Fmt.dayLabel("2026-13-40"));
  assertEquals("2026-13-40", Fmt.shortDate("2026-13-40"));
  assertEquals("", Fmt.dayLabel(""));
  assertEquals(Fmt.today(), Fmt.dateOr("nope", Fmt.today()));
  assertEquals("Today", Fmt.dayLabel(Fmt.today().toString()));
 }

 @Test public void aBadDateInATrashedRowIsRefusedAtRestore() throws Exception {
  Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 1000; t.day = "2026-05-01"; t.account = a.db.accounts().get(0).id; t.note = "invented";
  a.db.trashTx(a.db.save(t));
  byte[] before = Backup.snapshot(a.db);
  org.json.JSONObject bad = new org.json.JSONObject(new String(before, StandardCharsets.UTF_8));
  org.json.JSONArray rows = bad.getJSONArray("tx"); boolean touched = false;
  for (int i = 0; i < rows.length(); i++) { org.json.JSONObject o = rows.getJSONObject(i); if (o.optLong("deleted", 0) != 0) { o.put("day", "2026-13-40"); touched = true; } }
  assertTrue("the trashed row has to be in the snapshot", touched);
  try { Backup.restore(a.db, bad.toString().getBytes(StandardCharsets.UTF_8)); fail("a bad date in a trashed row must be refused"); }
  catch (java.io.IOException expected) {}
  assertArrayEquals("a refused restore leaves the ledger as it was", before, Backup.snapshot(a.db));
 }

 /** H-03 said a PIN alone must protect the screen. On 28 Dec he changed that rule: screenshots are allowed unless he
  *  turns them off, and the switch is his to set. The claim below is the new one, and the block is still asserted. */
 @Test public void screenshotsAreHisSwitchNotThePins(){
  int flag=WindowManager.LayoutParams.FLAG_SECURE;
  a.db.setPref("secureScreen","0"); Lock.clear(a.db);
  Privacy.apply(a); assertEquals("no PIN and no switch means no protection",0,a.getWindow().getAttributes().flags & flag);
  Lock.set(a.db,"1234");
  Privacy.apply(a); assertEquals("a PIN alone no longer blocks screenshots",0,a.getWindow().getAttributes().flags & flag);
  a.db.setPref("shots","0");
  Privacy.apply(a); assertTrue("turning screenshots off blocks them, PIN or not",(a.getWindow().getAttributes().flags & flag)!=0);
  Lock.clear(a.db); a.db.setPref("secureScreen","1"); a.db.getWritableDatabase().delete("prefs","k='shots'",null);
  Privacy.apply(a); assertTrue("the older switch still protects the screen on its own",(a.getWindow().getAttributes().flags & flag)!=0);
  a.db.setPref("secureScreen","0"); Privacy.apply(a); assertEquals("and off with neither",0,a.getWindow().getAttributes().flags & flag);
 }

 @Test public void encryptedRoundTripAndAuthentication() throws Exception {
  byte[] source=Backup.snapshot(a.db);byte[] encrypted=Backup.crypt(source,"test-only-passphrase".toCharArray(),true);assertFalse(new String(encrypted,StandardCharsets.UTF_8).contains("Salary"));
  byte[] decrypted=Backup.crypt(encrypted,"test-only-passphrase".toCharArray(),false);assertArrayEquals(source,decrypted);
  a.db.wipe();a.db.seedBasics();Backup.restore(a.db,decrypted);assertTrue(a.db.hasData());assertEquals("0",a.db.pref("smsEnabled",""));
  /* A wrong password and a changed byte both fail. The app turns the crypto exception into an IOException with a message it can show, so that is what the callers see. */
  try{Backup.crypt(encrypted,"wrong-password".toCharArray(),false);fail();}catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("Wrong password"));}
  encrypted[40]^=1;try{Backup.crypt(encrypted,"test-only-passphrase".toCharArray(),false);fail();}catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("Wrong password"));}
 }
 @Test public void failedRestoreRollsBackAllTables() throws Exception {
  byte[] before=Backup.snapshot(a.db);org.json.JSONObject bad=new org.json.JSONObject(new String(before,StandardCharsets.UTF_8));bad.getJSONArray("tx").getJSONObject(0).put("day","not-a-date");
  try{Backup.restore(a.db,bad.toString().getBytes(StandardCharsets.UTF_8));fail();}catch(Exception expected){}
  assertArrayEquals(before,Backup.snapshot(a.db));
 }
 @Test public void allBankSenderFamiliesSyntheticFormats(){
  int i=0;for(Map.Entry<String,String> bank:BankSms.BANKS.entrySet()){
   for(String balance:new String[]{"Avl Bal: Rs. 1,23,456.78","Available balance INR 123456.78","Bal. Rs 123456.78","Clear Balance: INR 123456.78"}){
    BankSms.Result r=BankSms.parse("VM-"+bank.getKey(),"Your A/c XX1234 debited Rs. 50. "+balance+" on 15-11-26");assertNotNull(bank.getKey()+balance,r);assertEquals(bank.getValue(),r.bank);assertEquals("1234",r.last4);assertEquals(12345678L,r.balance);i++;
   }
  }assertEquals(80,i);
 }
 @Test public void rejectAmbiguousOtpUnknownAndNoBalance(){
  for(String s:new String[]{"OTP 123456 for a/c XX1234. Avl bal INR 5000","A/c XX1234 debited INR 10","Credit card XX1234 available balance INR 3000","A/c XX1234 balance INR 30 A/c XX5678 balance INR 50","Account XX1234 balance INR 50.123","Offer for account XX1234 balance INR 50","Account XX1234 minimum balance INR 1000","Account XX1234 transaction failed. Balance INR 1000"})assertNull(s,BankSms.parse("VM-HDFCBK",s));
  assertNull(BankSms.parse("+919999999999","A/c XX1234 bal INR 1000"));assertNull(BankSms.parse("FAKEBK","A/c XX1234 bal INR 1000"));
 }
 @Test public void smsRequiresOptInLinkAndNewerTimestamp(){
  long id=a.db.accounts().get(0).id;long ledger=a.db.balance(a.db.account(id));String sms="A/c XX1234 available balance INR 1200.50";
  assertFalse(BankSms.apply(a.db,"VM-HDFCBK",sms,100));a.db.setPref("smsEnabled","1");assertFalse(BankSms.apply(a.db,"VM-HDFCBK",sms,100));a.db.setPref("smsMap:HDFC:1234",""+id);
  assertTrue(BankSms.apply(a.db,"VM-HDFCBK",sms,100));assertFalse(BankSms.apply(a.db,"VM-HDFCBK",sms,100));assertFalse(BankSms.apply(a.db,"VM-HDFCBK",sms,99));assertEquals("120050",a.db.pref("smsBalance:"+id,""));assertEquals(ledger,a.db.balance(a.db.account(id)));
 }
 @Test public void quickTextPersistsOnceThroughActualButton(){
  EditText input=a.root.findViewWithTag("quickEntry");assertNotNull(input);input.setText("auto 60 yesterday");ViewGroup row=(ViewGroup)input.getParent();View go=row.getChildAt(row.getChildCount()-1);int before=a.db.txs("","~").size();go.performClick();assertEquals(before+1,a.db.txs("","~").size());Store.Tx t=a.db.recent(1).get(0); // recent can sort future sample; query by note instead
  boolean found=false;for(Store.Tx x:a.db.txs("","~"))if(x.note.equals("Auto")&&x.amount==6000&&x.day.equals(java.time.LocalDate.now().minusDays(1).toString()))found=true;assertTrue(found);
 }
 @Test public void quickDatesCurrencyAndAmbiguity(){
  for(String s:new String[]{"tea 40","tea Rs. 40","INR 40 tea","₹40 tea"})assertEquals(4000,HomePage.parse(a.db,s).amount);
  assertEquals("2026-11-10",HomePage.parse(a.db,"tea 40 2026-11-10").day);assertNull(HomePage.parse(a.db,"tea 40 50"));assertNull(HomePage.parse(a.db,"tea -40"));assertNull(HomePage.parse(a.db,"tea 40 2026-02-31"));assertNull(HomePage.parse(a.db,"tea 40.123"));
 }
 @Test public void customSenderMappingAndZeroBalance(){
  long id=a.db.accounts().get(0).id;a.db.setPref("smsEnabled","1");a.db.setPref("smsSender:MYBANK","Regional Bank");a.db.setPref("smsMap:Regional Bank:4321",""+id);assertTrue(BankSms.apply(a.db,"VM-MYBANK","Account XX4321 available balance INR 0.00",100));assertEquals("0",a.db.pref("smsBalance:"+id,""));
 }
 @Test public void profileBitmapAndIconCategoryPersistence() throws Exception {
  android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(40,40,android.graphics.Bitmap.Config.ARGB_8888);b.eraseColor(0xFF0099AA);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);a.db.setPref("profilePhoto",android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP));assertTrue(Profile.avatar(a,44) instanceof android.widget.ImageView);
  long id=a.db.addCategory("Pets","expense","health");Store.Cat cat=a.db.categoryMap().get(id);cat.icon="gift";a.db.updateCategory(cat);assertEquals("gift",a.db.categoryMap().get(id).icon);byte[] snap=Backup.snapshot(a.db);a.db.wipe();a.db.seedBasics();Backup.restore(a.db,snap);assertTrue(Profile.avatar(a,44) instanceof android.widget.ImageView);assertEquals("gift",a.db.categoryMap().get(id).icon);
 }
 @Test public void launcherAliasMatchesEveryAccent(){
  for(String accent:Ui.ACCENT_NAMES){a.db.setPref("accent",accent);LauncherIcons.apply(a);assertEquals(accent,LauncherIcons.variant(a.db));for(String other:Ui.ACCENT_NAMES)assertEquals(accent.equals(other)?android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED:android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,a.getPackageManager().getComponentEnabledSetting(new android.content.ComponentName(a,"in.aicon.hisab.Icon"+other.replace(" ",""))));}
  a.db.setPref("matchLauncher","0");LauncherIcons.apply(a);assertEquals("Original",LauncherIcons.variant(a.db));
 }
 @Test public void lastAccountCannotBeDeleted(){a.db.wipe();a.db.seedBasics();java.util.List<Store.Acc> accounts=a.db.accounts();assertTrue(a.db.deleteAccount(accounts.get(0).id));assertFalse(a.db.deleteAccount(accounts.get(1).id));}
 @Test public void iconPickerAndFeaturePagesBuild(){Pages.iconPicker(a,"other",s->{});a.closeAll();BankSms.open(a);a.closeAll();Backup.password(a,true);a.closeAll();Backup.password(a,false);a.closeAll();Profile.choose(a);a.closeAll();for(String accent:Ui.ACCENT_NAMES){a.db.setPref("accent",accent);a.applyTheme();a.build();}assertEquals(18,Ui.ACCENT_NAMES.length);}
}
