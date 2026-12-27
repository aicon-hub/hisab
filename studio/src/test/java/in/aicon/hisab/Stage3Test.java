/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Stage 3: every screen text has Malayalam, and tappable things have spoken labels. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Stage3Test {
 MainActivity a;
 @Before public void start() {
  new Store(org.robolectric.RuntimeEnvironment.getApplication()).setPref("language", "മലയാളം");
  a = Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  L.language = "മലയാളം";
 }
 static boolean hasMl(String s) { for (char c : s.toCharArray()) if (c >= 0x0D00 && c <= 0x0D7F) return true; return false; }
 static boolean needsMl(String s) {
  String t = s.trim(); if (t.length() < 3) return false;
  int letters = 0; for (char c : t.toCharArray()) if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) letters++;
  return letters >= 3 && !hasMl(t);
 }
 static void walk(View v, Set<String> out) {
  if (v instanceof TextView) {
   String s = ((TextView) v).getText().toString(); if (needsMl(s) && !allowed(s.trim())) out.add(s.trim() );
  }
  CharSequence d = v.getContentDescription(); if (d != null && needsMl(d.toString()) && !allowed(d.toString().trim())) out.add("[desc] " + d);
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) walk(((ViewGroup) v).getChildAt(i), out);
 }
 /** Names and brand words that stay in English on purpose. */
 static final Set<String> ALLOWED = new HashSet<>(Arrays.asList("Hisab AI", "Ask Hisab AI", "DIRECTION", "MiniCPM-V 4.7-1B", "SmolLM2 135M Instruct", "TinyChat V14.1", "Amethyst", "Apricot", "Aqua", "Arctic Ice", "Black and White", "Burnt Copper", "Butter", "Champagne Gold", "Coral", "Cyber Lime", "Dusty Rose", "Ice", "Lavender", "Lilac", "Lime", "Midnight Emerald", "Mint", "Peach", "Periwinkle", "Rose", "Royal Sapphire", "Sage", "Sand", "Sky", "Sunset Coral", "Teal", "Teal Ocean", "Hisab", "Airtel Thanks", "Amazon Pay", "Axis Mobile", "Axis Pay", "BHIM", "CRED", "FedMobile", "Freecharge", "Google Pay", "HDFC Bank", "ICICI iMobile", "IDFC FIRST", "Kotak", "MobiKwik", "Navi", "PayZapp", "Paytm", "PhonePe", "SBI YONO", "SBI YONO Lite", "super.money", "AiCoN", "Hisab by AiCoN", "GPL-3.0", "WhatsApp", "SMS", "PDF", "CSV", "UPI", "AI", "Google Drive", "OK", "Wi-Fi", "INR", "USD", "EUR", "GBP", "AED", "SAR", "SGD", "MYR", "CAD", "AUD", "QAR", "KWD", "OMR", "BHD", "JOD", "EGP", "CNY", "JPY", "CHF", "LKR", "THB", "TRY", "NZD", "NOK", "Inter", "Anu", "Rahul", "Sana", "Dinner out", "Lunch", "Tea", "Metro card", "Phone plan", "Trip fund", "Part payment", "Side work", "Lent for books", "New laptop", "Borrowed for fuel", "Clothes", "Movie", "Auto", "Electricity", "Books", "Misc", "Snacks", "Gym", "Doctor", "Course"));
 static boolean allowed(String s) { return ALLOWED.contains(s) || s.matches("(?s)[A-Za-z0-9. ,:\\n]+") && s.matches("(?s).*(Qwen|Llama|Gemma).*") || s.matches(".*(Qwen|Llama|Gemma).* Instruct"); }

 interface Screen { void show() throws Exception; }
 Set<String> audit() {
  Set<String> miss = new TreeSet<>();
  List<Screen> ss = new ArrayList<>();
  for (int t = 0; t < 5; t++) { final int tab = t; ss.add(() -> a.showTab(tab, false)); }
  ss.add(() -> { a.settingsSection = ""; Settings.open(a); });
  for (String sec : new String[]{"look", "ai", "general", "money", "remind", "data", "about"}) ss.add(() -> { a.settingsSection = sec; Settings.open(a); });
  ss.add(() -> Pages.accounts(a)); ss.add(() -> Pages.budgets(a)); ss.add(() -> Pages.goals(a)); ss.add(() -> Pages.recurring(a));
  ss.add(() -> Pages.categories(a)); ss.add(() -> Pages.addGoal(a)); ss.add(() -> Pages.split(a));
  ss.add(() -> ModelsPage.open(a)); ss.add(() -> YearReview.open(a)); ss.add(() -> OcrImport.open(a)); ss.add(() -> BankSms.open(a)); ss.add(() -> UpiPage.open(a)); ss.add(() -> UpiPage.apps(a)); ss.add(() -> UpiPage.rules(a)); ss.add(() -> UpiPage.review(a));
  ss.add(() -> AutoRemind.open(a)); ss.add(() -> ChatPage.open(a));
  int idx = 0; for (Screen s : ss) { idx++; Set<String> one = new TreeSet<>(); try { s.show(); walk(a.root, one); for (String o : one) miss.add(o + (o.length() < 40 ? " @screen" + idx : "")); } catch (Throwable e) { miss.add("[screen failed] " + e); } }
  return miss;
 }
 @Test public void everyScreenTextHasMalayalam() throws Exception {
  Set<String> miss = audit();
  java.nio.file.Files.write(java.nio.file.Paths.get("/tmp/ml-missing.txt"), String.join("\n", miss).getBytes("UTF-8"));
  assertTrue(miss.size() + " texts lack Malayalam: " + miss, miss.isEmpty());
 }

 static double lum(int c) {
  double[] v = {(c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0};
  for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
  return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
 }
 static double ratio(int a, int b) { double x = lum(a), y = lum(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); }

 @Test public void coloursMeetFourPointFiveToOne() {
  List<String> bad = new ArrayList<>();
  for (boolean dark : new boolean[]{false, true}) for (boolean black : new boolean[]{false, true}) {
   if (!dark && black) continue;
   for (String name : Ui.ACCENT_NAMES) {
    Ui.theme(a, dark, black, name, "Inter");
    String where = name + (dark ? " dark" : " light") + (black ? " black" : "");
    if (ratio(Ui.accent, Ui.onAccent) < 4.5) bad.add(where + " text on accent " + String.format("%.2f", ratio(Ui.accent, Ui.onAccent)));
    if (ratio(Ui.accentOnDark, Ui.onAccentOnDark) < 4.5) bad.add(where + " text on dark accent");
   }
   Ui.theme(a, dark, black, "Lime", "Inter");
   String t = (dark ? "dark" : "light") + (black ? " black" : "");
   int[] bgs = {Ui.bg, Ui.surface, Ui.surface2};
   for (int b : bgs) {
    if (ratio(Ui.ink, b) < 4.5) bad.add(t + " ink " + Integer.toHexString(b));
    if (ratio(Ui.muted, b) < 4.5) bad.add(t + " muted on " + Integer.toHexString(b) + " " + String.format("%.2f", ratio(Ui.muted, b)));
    if (ratio(Ui.pos, b) < 4.5) bad.add(t + " income green on " + Integer.toHexString(b) + " " + String.format("%.2f", ratio(Ui.pos, b)));
    if (ratio(Ui.neg, b) < 4.5) bad.add(t + " spending red on " + Integer.toHexString(b) + " " + String.format("%.2f", ratio(Ui.neg, b)));
   }
  }
  assertTrue(bad.size() + " contrast failures: " + bad, bad.isEmpty());
 }

 static void clickables(View v, String where, List<String> bad) {
  if (v.hasOnClickListeners() && v.getVisibility() == View.VISIBLE) {
   CharSequence d = v.getContentDescription();
   boolean named = (d != null && d.toString().trim().length() > 0) || !Ui.spoken(v).isEmpty();
   if (!named) bad.add(where + ": " + v.getClass().getSimpleName() + " tag=" + v.getTag());
  }
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) clickables(((ViewGroup) v).getChildAt(i), where, bad);
 }
 @Test public void everyTappableThingHasASpokenName() {
  List<String> bad = new ArrayList<>();
  for (int t = 0; t < 5; t++) { a.showTab(t, false); clickables(a.root, "tab" + t, bad); }
  Pages.accounts(a); clickables(a.root, "accounts", bad); Pages.categories(a); clickables(a.root, "categories", bad);
  a.settingsSection = ""; Settings.open(a); clickables(a.root, "settings", bad);
  assertTrue(bad.size() + " tappable views have no spoken name: " + bad, bad.isEmpty());
 }
 @Test public void errorsAndTheConfirmCardAreAnnounced() {
  a.alert("Backup failed. Check your connection and sign-in");
  assertEquals(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE, a.toastView.getAccessibilityLiveRegion());
  a.toast("Saved", null);
  assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, a.toastView.getAccessibilityLiveRegion());
 }
 @Test public void signedAmountsNeverRelyOnColourAlone() {
  assertTrue(Fmt.money(-500).contains("-") || Fmt.money(-500).contains("\u2212"));
 }
}
