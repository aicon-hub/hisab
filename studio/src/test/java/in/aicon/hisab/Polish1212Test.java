/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

/**
 * The 12 December UI/UX polish pass, checked by measurement rather than by eye.
 * Every test here fails if a fix is reverted: the entry pills fit the phone, the
 * category labels stop truncating, the Ledger search bar is open and quiet, the
 * duplicate subtitle is gone, the calendar caption follows the theme, the status
 * bar fade only appears once a page scrolls, and amounts use tabular figures.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class Polish1212Test {

 static void layout(MainActivity a) {
  View v = a.getWindow().getDecorView(); int w = 1080, h = 2340;
  v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
  v.layout(0, 0, w, h);
 }

 static View findTag(View v, String tag) {
  if (v == null) return null;
  if (tag.equals(v.getTag())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = findTag(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; }
  return null;
 }

 static TextView findText(View v, String part) {
  if (v == null) return null;
  if (v instanceof TextView) { CharSequence c = ((TextView) v).getText(); if (c != null && c.toString().contains(part)) return (TextView) v; }
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { TextView r = findText(((ViewGroup) v).getChildAt(i), part); if (r != null) return r; }
  return null;
 }

 static void collect(View v, List<TextView> out) {
  if (v instanceof TextView) out.add((TextView) v);
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
 }

 /** The five entry kinds have to sit across a 360dp phone, so the last one cannot be cut to "Borrowe". */
 @Test public void entryKindPillsFitThePhone() throws Exception {
  MainActivity a = ShotTest.start(false);
  a.openEntry("expense", null); layout(a);
  View pill = findTag(a.getWindow().getDecorView(), "borrowed");
  assertNotNull("the Borrowed pill is missing", pill);
  ViewGroup row = (ViewGroup) pill.getParent();
  View scroll = (View) row.getParent();
  int right = pill.getLeft() + pill.getWidth();
  assertTrue("Borrowed runs past the visible row: " + right + " > " + scroll.getWidth(), right <= scroll.getWidth());
  TextView t = (TextView) pill;
  assertNotNull(t.getLayout());
  assertEquals("the Borrowed label is truncated", 0, t.getLayout().getEllipsisCount(0));
 }

 /** Category names wrap to a second line instead of being cut to "Shoppin". */
 @Test public void categoryLabelsAreNotTruncated() throws Exception {
  MainActivity a = ShotTest.start(false);
  a.openEntry("expense", null); layout(a);
  List<TextView> all = new ArrayList<>();
  collect(a.getWindow().getDecorView(), all);
  int checked = 0;
  for (TextView t : all) {
   if (t.getLayout() == null) continue;
   if (t.getTag() != null) continue;
   if (!(t.getParent() != null && t.getParent().getParent() != null && t.getParent().getParent().getParent() instanceof HorizontalScrollView)) continue;
   if (t.getText().length() == 0) continue;
   assertEquals("label clipped: " + t.getText(), 0, t.getLayout().getEllipsisCount(0));
   assertTrue("label wrapped past two lines: " + t.getText(), t.getLayout().getLineCount() <= 2);
   checked++;
  }
  assertTrue("no category labels were checked", checked >= 5);
 }

 /** Ledger shows a search bar, not a search button, and does not pop the keyboard on open. */
 @Test public void ledgerSearchStartsOpenAndUnfocused() throws Exception {
  MainActivity a = ShotTest.start(false);
  a.showTab(1, false); layout(a);
  LiveSearch ls = (LiveSearch) findTag(a.getWindow().getDecorView(), "liveSearch");
  assertNotNull(ls);
  assertTrue("search should start open", ls.isOpen());
  EditText q = (EditText) findTag(a.getWindow().getDecorView(), "q");
  assertNotNull(q);
  assertEquals("Search entries...", q.getHint().toString());
  assertFalse("the field must not take focus by itself", q.hasFocus());
  assertTrue("the search bar should fill the row", ls.getWidth() > Ui.dp(150));
 }

 /** A row with no note already uses the category as its title, so the subtitle must not repeat it. */
 @Test public void subtitleDoesNotRepeatTheCategory() throws Exception {
  MainActivity a = ShotTest.start(false);
  Store db = a.db;
  Store.Cat other = null;
  for (Store.Cat c : db.categories("expense")) if (c.name.equalsIgnoreCase("Other")) other = c;
  assertNotNull("the sample data has no Other category", other);
  Store.Tx t = new Store.Tx();
  t.kind = "expense"; t.amount = 5000; t.day = LocalDate.now().toString(); t.cat = other.id; t.account = db.accounts().get(0).id; t.note = "";
  LinearLayout row = (LinearLayout) Kit.txRow(a, t, db.categoryMap(), Kit.accMap(db), Kit.peopleMap(db), false);
  LinearLayout mid = (LinearLayout) row.getChildAt(1);
  String title = ((TextView) mid.getChildAt(0)).getText().toString();
  String sub = ((TextView) mid.getChildAt(1)).getText().toString();
  assertEquals("Other", title);
  assertFalse("subtitle repeats the category: " + sub, sub.startsWith("Other"));
  assertTrue("the account should still be shown: " + sub, sub.length() > 0);
  // with a note the category is the useful part, so it stays
  t.note = "Tea";
  LinearLayout row2 = (LinearLayout) Kit.txRow(a, t, db.categoryMap(), Kit.accMap(db), Kit.peopleMap(db), false);
  LinearLayout mid2 = (LinearLayout) row2.getChildAt(1);
  assertTrue("the category should stay when there is a note", ((TextView) mid2.getChildAt(1)).getText().toString().startsWith("Other"));
 }

 /** More spending reads as brighter in dark mode, so the caption has to say brighter there and darker in light. */
 @Test public void calendarCaptionFollowsTheTheme() throws Exception {
  MainActivity a = ShotTest.start(false);
  a.showTab(3, false); layout(a);
  assertNotNull("light mode should say darker", findText(a.getWindow().getDecorView(), "Darker days had more spending"));
  a.db.setPref("appearance", "Dark"); a.restyle(); a.showTab(3, false); layout(a);
  assertNotNull("dark mode should say brighter", findText(a.getWindow().getDecorView(), "Brighter days had more spending"));
  assertNull("dark mode still says darker", findText(a.getWindow().getDecorView(), "Darker days had more spending"));
 }

 /** The fade over the status bar stays clear at the top of a page and covers the inset once the page scrolls. */
 @Test public void statusBarFadeAppearsOnlyOnScroll() throws Exception {
  MainActivity a = ShotTest.start(false);
  a.topInset = Ui.dp(30); a.build(); layout(a);
  View scrim = findTag(a.getWindow().getDecorView(), "topScrim");
  assertNotNull("no status bar fade", scrim);
  assertEquals("fade should cover the status bar inset", Ui.dp(30), scrim.getHeight());
  assertEquals("fade should be clear at rest", 0f, scrim.getAlpha(), 0.01f);
  View page = a.tabHost.getChildAt(0);
  assertTrue(page instanceof ScrollView);
  ((ScrollView) page).scrollTo(0, Ui.dp(40));
  assertEquals("fade should be solid once scrolled", 1f, scrim.getAlpha(), 0.01f);
  ((ScrollView) page).scrollTo(0, 0);
  assertEquals("fade should clear again at the top", 0f, scrim.getAlpha(), 0.01f);
 }

 @Test public void amountsUseTabularFigures() throws Exception {
  MainActivity a = ShotTest.start(false);
  assertEquals(Ui.NUM, Ui.big(a, "₹1,234", 20, Ui.ink).getFontFeatureSettings());
  assertEquals(Ui.NUM, Ui.text(a, "₹1,234", 13, Ui.ink, false).getFontFeatureSettings());
 }

 /** Every new user-facing string has a Malayalam entry, as the house rule requires. */
 @Test public void newStringsAreTranslated() {
  String was = L.language;
  L.language = "മലയാളം";
  try {
   for (String s : new String[]{"Search entries...", "No spending in these 7 days", "Digital",
    "Digital covers bank, card and wallet. Read from the account each entry uses - UPI itself is not tracked.",
    "Darker days are where you spent more. Tap a day.", "Brighter days are where you spent more. Tap a day."})
    assertNotEquals("no Malayalam for " + s, s, L.t(s));
   String caption = L.t("Brighter days had more spending. Highest: ₹4,766 in one day.");
   assertNotEquals("the bright caption has no Malayalam rule", "Brighter days had more spending. Highest: ₹4,766 in one day.", caption);
   assertTrue("the caption lost its amount: " + caption, caption.contains("₹4,766"));
  } finally { L.language = was; }
 }
}
