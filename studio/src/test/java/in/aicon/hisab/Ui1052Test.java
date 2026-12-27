/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Screen fixes: animations-off respected everywhere, listening shown without motion, long text and big numbers, touch size, repaint of open screens. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Ui1052Test {
 private static void all(View v, List<View> out) { out.add(v); if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) all(((ViewGroup) v).getChildAt(i), out); }
 private static List<View> views(View v) { List<View> l = new ArrayList<>(); all(v, l); return l; }
 private static View byDesc(View root, String d) { for (View v : views(root)) if (d.equals(String.valueOf(v.getContentDescription()))) return v; return null; }
 private static TextView byText(View root, String t) { for (View v : views(root)) if (v instanceof TextView && t.contentEquals(((TextView) v).getText())) return (TextView) v; return null; }
 private static void touch(View v, int action) { v.dispatchTouchEvent(MotionEvent.obtain(0, 0, action, 5, 5, 0)); }
 private static String amountText(View root) { return ((TextView) root.findViewWithTag("entryAmount")).getText().toString(); }

 @Test public void aTapDoesNotShrinkTheTileWhenAnimationsAreOff() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   View v = new View(a); Ui.tap(v, () -> {});
   touch(v, MotionEvent.ACTION_DOWN); org.robolectric.shadows.ShadowLooper.idleMainLooper();
   assertEquals(1f, v.getScaleX(), 0f); assertEquals(1f, v.getScaleY(), 0f);
   touch(v, MotionEvent.ACTION_UP); org.robolectric.shadows.ShadowLooper.idleMainLooper();
   assertEquals(1f, v.getScaleX(), 0f);
  } finally { Ui.reduce = false; }
 }

 @Test public void theMicShowsItIsListeningEvenWithoutMotion() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   MicButton m = new MicButton(a); m.setListening(true);
   LinearLayout bars = null; for (int i = 0; i < m.getChildCount(); i++) if (m.getChildAt(i) instanceof LinearLayout) bars = (LinearLayout) m.getChildAt(i);
   assertNotNull(bars); assertEquals(1f, bars.getAlpha(), 0f);
   m.setListening(false); assertEquals(0f, bars.getAlpha(), 0f);
  } finally { Ui.reduce = false; }
 }

 @Test public void aToastClosesAtOnceWhenAnimationsAreOff() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   a.toast("Saved", null); assertNotNull(a.toastView); View t = a.toastView; a.dismissToast();
   assertNull(t.getParent()); assertNull(a.toastView);
  } finally { Ui.reduce = false; }
 }

 @Test public void anAmountStopsAtTenWholeDigitsAndSaysSo() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); a.openEntry("expense", null);
  View root = a.layers.get(a.layers.size() - 1).panel; View nine = byDesc(root, "9");
  assertNotNull(nine); for (int i = 0; i < 16; i++) nine.performClick();
  assertEquals("9999999999", amountText(root));
  View dot = byDesc(root, "."), five = byDesc(root, "5"); dot.performClick(); five.performClick();
  assertEquals("9999999999.5", amountText(root));
  assertTrue(EntrySheet.eval("9999999999.5") > 0);
 }

 @Test public void holdingDeleteClearsTheAmount() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); a.openEntry("expense", null);
  View root = a.layers.get(a.layers.size() - 1).panel;
  byDesc(root, "7").performClick(); byDesc(root, "8").performClick(); assertEquals("78", amountText(root));
  assertTrue(byDesc(root, "Delete digit").performLongClick()); assertEquals("0", amountText(root));
 }

 @Test public void aLongNoteIsCutAtTwoLinesAndTheAmountNeverWraps() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics();
  Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 123456789012L; t.day = java.time.LocalDate.now().toString(); t.account = a.db.accounts().get(0).id; t.cat = a.db.categories("expense").get(0).id;
  StringBuilder n = new StringBuilder(); for (int i = 0; i < 60; i++) n.append("long note ");
  t.note = n.toString().trim();
  View r = Kit.txRow(a, t, a.db.categoryMap(), Kit.accMap(a.db), Kit.peopleMap(a.db), true);
  TextView title = byText(r, t.note); assertNotNull(title); assertEquals(2, title.getMaxLines()); assertEquals(android.text.TextUtils.TruncateAt.END, title.getEllipsize());
  TextView amt = null; for (View v : views(r)) if (v instanceof TextView && ((TextView) v).getText().toString().startsWith("-")) amt = (TextView) v;
  assertNotNull(amt); assertEquals(1, amt.getMaxLines());
 }

 @Test public void listRowsCutLongTitlesAndKeepTheRightValueOnOneLine() throws Exception {
  MainActivity a = ShotTest.start(false);
  View r = Pages.row(a, "wallet", Ui.surface2, "A very long account name that goes on and on and on and on and on and on and on and on", "A long detail line that goes on and on and on and on and on and on and on and on and on", "₹ 99,99,99,999.00", Ui.ink, null);
  int cut = 0, one = 0; for (View v : views(r)) if (v instanceof TextView) { TextView t = (TextView) v; if (t.getMaxLines() == 2) cut++; if (t.getText().toString().startsWith("₹") && t.getMaxLines() == 1) one++; }
  assertEquals(2, cut); assertEquals(1, one);
 }

 @Test public void sectionActionsAndChipsAreAtLeastFortyFourDpTall() throws Exception {
  MainActivity a = ShotTest.start(false);
  TextView see = byText(Kit.sectionHead(a, "Recent", "See all", () -> {}), "See all"); assertNotNull(see); assertTrue(see.getMinHeight() >= Ui.dp(48));
  assertTrue(Ui.pill(a, "Spent", false).getMinHeight() >= Ui.dp(44));
  assertTrue(EntrySheet.infoChip(a).getMinimumHeight() >= Ui.dp(44));
 }

 @Test public void aLookChangeRepaintsTheOpenScreenBackground() throws Exception {
  MainActivity a = ShotTest.start(false); Settings.open(a);
  MainActivity.Layer l = a.layers.get(a.layers.size() - 1); assertFalse(l.sheet);
  a.db.setPref("appearance", "Dark"); a.restyle();
  l = a.layers.get(a.layers.size() - 1);
  assertBgIsCurrent(l);
  a.db.setPref("appearance", "Light"); a.restyle();
  assertBgIsCurrent(l);
  a.restyle(); l = a.layers.get(a.layers.size() - 1); assertBgIsCurrent(l);
 }

 @Test public void aThemeChangeFromTheSystemRepaintsOpenScreensToo() throws Exception {
  MainActivity a = ShotTest.start(false); Settings.open(a);
  a.db.setPref("appearance", "Dark"); a.onConfigurationChanged(a.getResources().getConfiguration());
  MainActivity.Layer l = a.layers.get(a.layers.size() - 1);
  assertBgIsCurrent(l);
 }
 /** The page background follows the theme: a plain colour, or the backdrop drawable which paints Ui.bg itself. */
 private static void assertBgIsCurrent(MainActivity.Layer l) {
  android.graphics.drawable.Drawable d = l.panel.getBackground();
  if (d instanceof android.graphics.drawable.ColorDrawable) { assertEquals(Ui.bg, ((android.graphics.drawable.ColorDrawable) d).getColor()); return; }
  assertTrue("page backdrop follows the theme", d instanceof Bg.Back || d instanceof Ui.Wash);
 }
 @Test public void aTallSheetStaysBelowTheStatusBar() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); a.openEntry("expense", null);
  MainActivity.Layer l = a.layers.get(a.layers.size() - 1); assertTrue(l.sheet);
  assertEquals(a.topInset, ((android.widget.FrameLayout.LayoutParams) l.panel.getLayoutParams()).topMargin);
  a.updateInsets(Ui.dp(40), Ui.dp(20), 0);
  assertEquals(Ui.dp(40), ((android.widget.FrameLayout.LayoutParams) l.panel.getLayoutParams()).topMargin);
 }
 @Test public void tappingTheLabelOfASwitchRowFlipsTheSwitch() throws Exception {
  MainActivity a = ShotTest.start(false);
  LinearLayout row = Ui.row(a); row.addView(Ui.text(a, "Pure black in dark mode", 15, Ui.ink, true), Ui.weight(1));
  android.widget.Switch sw = Ui.toggle(a); row.addView(sw); a.root.addView(row);
  assertFalse(sw.isChecked()); row.performClick(); assertTrue(sw.isChecked()); row.performClick(); assertFalse(sw.isChecked());
 }

 @Test public void aRowThatAlreadyDoesSomethingWhenTappedKeepsItsOwnTap() throws Exception {
  MainActivity a = ShotTest.start(false); final int[] hit = {0};
  LinearLayout row = Ui.row(a); row.addView(Ui.text(a, "Open it", 15, Ui.ink, true), Ui.weight(1));
  android.widget.Switch sw = Ui.toggle(a); row.addView(sw); Ui.tap(row, () -> hit[0]++); a.root.addView(row);
  row.performClick(); assertEquals(1, hit[0]); assertFalse(sw.isChecked());
 }
 @Test public void ledgerHeaderButtonsAreAtLeastFortyFourDpWide() throws Exception {
  MainActivity a = ShotTest.start(false); a.showTab(1, false);
  View page = a.tabHost.getChildAt(0);
  for (String d : new String[]{"Previous month", "Next month", "Calendar view", "More filters"}) {
   View b = byDesc(page, d); assertNotNull(d, b); android.view.ViewGroup.LayoutParams lp = b.getLayoutParams(); assertTrue(d, lp.width >= Ui.dp(44) && lp.height >= Ui.dp(44));
  }
 }
 @Test public void withAnimationsOffAPressStillLooksPressed() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   View v = new View(a); Ui.tap(v, () -> {});
   touch(v, MotionEvent.ACTION_DOWN); assertEquals(Ui.PRESSED_ALPHA, v.getAlpha(), 0.001f); assertEquals(1f, v.getScaleX(), 0f);
   touch(v, MotionEvent.ACTION_UP); assertEquals(1f, v.getAlpha(), 0f);
   v.setAlpha(0.5f); touch(v, MotionEvent.ACTION_DOWN); touch(v, MotionEvent.ACTION_CANCEL); assertEquals(0.5f, v.getAlpha(), 0.001f);
  } finally { Ui.reduce = false; }
 }

 @Test public void reduceMotionCanBeFoundInTheLookSection() throws Exception {
  MainActivity a = ShotTest.start(false); a.settingsSection = "look"; Settings.open(a);
  View page = a.layers.get(a.layers.size() - 1).panel;
  TextView item = byText(page, "Touch and motion"); assertNotNull(item);
  Settings.touchAndMotion(a); View sub = a.layers.get(a.layers.size() - 1).panel;
  assertNotNull(byText(sub, "Reduce motion"));
 }
}
