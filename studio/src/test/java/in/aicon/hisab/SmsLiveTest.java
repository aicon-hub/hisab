/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import java.util.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=35)
public class SmsLiveTest {
 MainActivity a; long now;
 @Before public void start(){
  a=Robolectric.buildActivity(MainActivity.class,new android.content.Intent().putExtra("noLaunch",true)).setup().get();
  a.db.wipe();a.db.seedBasics();a.db.setPref("sample","0");
  a.db.setPref("smsEnabled","1");a.db.setPref("smsTxEnabled","1");a.db.setPref("smsLive","1");a.db.setPref("smsAutoLink","1");a.db.setPref("smsNotify","1");
  now=System.currentTimeMillis();
 }
 List<Store.Tx> all(){return a.db.txs("0000-01-01","9999-12-31");}
 Store.Acc acc(String n){for(Store.Acc x:a.db.accounts())if(x.name.equals(n))return x;return null;}

 @Test public void firstDebitCreatesAccountWithMatchingLedger(){
  SmsAuto.Out o=SmsAuto.handle(a.db,"VM-HDFCBK","Rs.500.00 debited from A/c XX1234 on 18-11-26 to VPA shop@okhdfc. Avl bal INR 4,500.00",now);
  assertTrue(o.created);assertTrue(o.expense);assertTrue(o.balance);
  Store.Acc x=acc("HDFC ••1234");assertNotNull(x);
  assertEquals(450000L,a.db.balance(x));
  assertTrue(all().get(0).note.contains("bal"));
  assertEquals(0L,(long)BankSms.mismatch(a.db,x.id));
 }
 @Test public void secondMessageKeepsLedgerInSync(){
  SmsAuto.handle(a.db,"VM-HDFCBK","Rs.500.00 debited from A/c XX1234 on 18-11-26 to VPA shop@okhdfc. Avl bal INR 4,500.00",now-5000);
  SmsAuto.handle(a.db,"VM-HDFCBK","Rs.200.00 debited from A/c XX1234 on 18-11-26 to VPA tea@okhdfc. Avl bal INR 4,300.00",now);
  Store.Acc x=acc("HDFC ••1234");assertEquals(1,a.db.accounts().stream().filter(y->y.name.equals("HDFC ••1234")).count());
  assertEquals(2,all().size());assertEquals(430000L,a.db.balance(x));assertEquals(0L,(long)BankSms.mismatch(a.db,x.id));
 }
 /** H-15: two real payments of the same amount to the same payee on the same day are two entries, not one. */
 @Test public void twoIdenticalPaymentsOnOneDayAreBothRecorded(){
  String first = "Rs.50.00 debited from A/c XX1234 to VPA tea@okhdfc. Avl bal INR 4,500.00";
  String second = "Rs.50.00 debited from A/c XX1234 to VPA tea@okhdfc. Avl bal INR 4,450.00";
  SmsAuto.Out one = SmsAuto.handle(a.db, "VM-HDFCBK", first, now - 3600000L);
  SmsAuto.Out two = SmsAuto.handle(a.db, "VM-HDFCBK", second, now);
  assertTrue("the first payment is recorded", one.expense);
  assertTrue("the second payment is recorded too", two.expense);
  assertEquals(2, all().size());
  SmsAuto.Out again = SmsAuto.handle(a.db, "VM-HDFCBK", second, now);
  assertFalse("a repeated delivery of one message adds nothing", again.expense);
  assertEquals(2, all().size());
 }

 /** H-15: the dedupe key used to carry no time, so the phone already holds entries saved under the old key. A rescan
  *  of the inbox after the update reads those messages again, and they must not be added a second time. */
 @Test public void rescanAfterUpdateDoesNotReaddMessagesSavedUnderTheOldKey(){
  String m = "Rs.50.00 debited from A/c XX1234 to VPA tea@okhdfc. Avl bal INR 4,450.00";
  long when = now - 7200000L;
  assertTrue(SmsAuto.handle(a.db, "VM-HDFCBK", m, when).expense);
  assertEquals(1, all().size());

  /* The phone as the older version left it: the entry is there, and the only dedupe key is the old one. */
  a.db.getWritableDatabase().delete("prefs", "k LIKE 'smsTx:%' OR k LIKE 'smsTxAt:%' OR k LIKE 'smsTxUtr:%' OR k LIKE 'payRec:%'", null);
  SmsTx.T t = SmsTx.parse("VM-HDFCBK", m, null);
  assertNotNull(t);
  long account = acc("HDFC ••1234").id;
  String day = java.time.Instant.ofEpochMilli(when).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
  a.db.setPref("smsTx:" + SmsTx.pairKey(account, day, t.amount, t.who), "1");

  SmsAuto.Out again = SmsAuto.handle(a.db, "VM-HDFCBK", m, when);
  assertFalse("the rescan must not add the message again", again.expense);
  assertEquals("still one entry", 1, all().size());

  /* The old key must not swallow a different payment. */
  String other = "Rs.75.00 debited from A/c XX1234 to VPA tea@okhdfc. Avl bal INR 4,375.00";
  assertTrue("a different amount is still recorded", SmsAuto.handle(a.db, "VM-HDFCBK", other, when + 60000L).expense);
  assertEquals(2, all().size());
 }

 @Test public void duplicateSmsDoesNotDouble(){
  String m="Rs.500.00 debited from A/c XX1234 to VPA shop@okhdfc. Avl bal INR 4,500.00";
  SmsAuto.handle(a.db,"VM-HDFCBK",m,now);SmsAuto.Out o=SmsAuto.handle(a.db,"AX-HDFCBK",m,now+1000);
  assertEquals(1,all().size());assertFalse(o.expense);
 }
 @Test public void nonBankSenderIgnored(){
  SmsAuto.Out o=SmsAuto.handle(a.db,"+919876543210","Rs.500.00 debited from A/c XX1234. Avl bal INR 4,500.00",now);
  assertFalse(o.created||o.expense||o.balance);assertNull(acc("HDFC ••1234"));
  o=SmsAuto.handle(a.db,"VM-SHOPXY","Rs.500.00 debited from A/c XX1234. Avl bal INR 4,500.00",now);
  assertFalse(o.created);assertEquals(0,all().size());
 }
 @Test public void otpAndOffAreIgnored(){
  assertFalse(SmsAuto.handle(a.db,"VM-HDFCBK","Your OTP is 123456 for A/c XX1234 debit of Rs.500. Avl bal INR 4,500.00",now).created);
  a.db.setPref("smsEnabled","0");
  assertFalse(SmsAuto.handle(a.db,"VM-HDFCBK","Rs.500.00 debited from A/c XX1234. Avl bal INR 4,500.00",now).created);
 }
 @Test public void withoutAutoLinkNothingIsCreated(){
  a.db.setPref("smsAutoLink","0");
  SmsAuto.Out o=SmsAuto.handle(a.db,"VM-HDFCBK","Rs.500.00 debited from A/c XX1234. Avl bal INR 4,500.00",now);
  assertFalse(o.created);assertNull(acc("HDFC ••1234"));assertEquals(0,all().size());
 }
 @Test public void creditOnlyUpdatesBalance(){
  SmsAuto.Out o=SmsAuto.handle(a.db,"VM-HDFCBK","Rs.1,000.00 credited to A/c XX1234. Avl bal INR 6,000.00",now);
  assertTrue(o.balance);assertFalse(o.expense);assertEquals(600000L,a.db.balance(acc("HDFC ••1234")));
 }
 @Test public void receiverRunsInBackgroundPath(){
  android.content.Intent i=new android.content.Intent(android.provider.Telephony.Sms.Intents.SMS_RECEIVED_ACTION);
  assertNotNull(a.db);new BankSms().onReceive(a,i);
 }
}
