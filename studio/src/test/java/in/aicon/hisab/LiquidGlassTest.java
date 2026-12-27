/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

/** 1.0.56: the liquid glass kit. SDF math, springs, and each of the nine controls wired into Hisab. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class LiquidGlassTest {

 // ----- the math behind the goo -----

 @Test public void sminMergesCloseShapesAndLeavesFarOnesAlone() {
  // two circles 10 apart, radius 5 each: gap point is exactly between them
  float a = 5f, b = 5f; // distances at a point that is 5 outside each circle
  assertEquals(5f, Glass.smin(a, b, 0f), 0.001f); // k=0 is a plain min
  float merged = Glass.smin(2f, 2f, 10f); // inside the blend zone the field dips below both
  assertTrue("smin must dip below min inside the blend zone", merged < 2f);
  float far = Glass.smin(50f, 2f, 10f);
  assertEquals("far shapes keep the smaller distance", 2f, far, 0.6f);
 }

 @Test public void springConvergesAndSettles() {
  Glass.Spring s = new Glass.Spring(170, 13);
  s.snap(0);
  float v = 0;
  for (int i = 0; i < 600 && !s.settled(100); i++) v = s.step(100, 1f / 60f);
  assertTrue("spring settles", s.settled(100));
  assertEquals(100f, v, 0.5f);
 }

 @Test public void springNeverDividesOnLargeDeltas() {
  Glass.Spring s = new Glass.Spring(200, 10);
  s.snap(0);
  float v = s.step(100, 10f); // a stalled frame clamps dt
  assertTrue(Float.isFinite(v));
 }

 // ----- the controls -----

 @Test public void liquidCopyRunsTheActionAndSaysCopied() throws Exception {
  MainActivity a = ShotTest.start(false);
  final int[] hits = {0};
  LiquidCopy v = new LiquidCopy(a, "copy", "Copy UPI ID", "Copied", () -> hits[0]++);
  a.root.addView(v);
  v.go();
  ShadowLooper.idleMainLooper();
  assertEquals(1, hits[0]);
  assertEquals(L.t("Copied"), String.valueOf(v.getContentDescription()));
 }

 @Test public void holdDeleteNeverFiresOnATapButCompleteFiresOnce() throws Exception {
  MainActivity a = ShotTest.start(false);
  final int[] hits = {0};
  HoldDelete v = new HoldDelete(a, "Delete forever", () -> hits[0]++);
  a.root.addView(v);
  v.performClick(); ShadowLooper.idleMainLooper();
  assertEquals("a tap must not delete", 0, hits[0]);
  v.complete(); v.complete();
  ShadowLooper.idleMainLooper();
  android.os.SystemClock.sleep(400); ShadowLooper.idleMainLooper();
  assertEquals("the hold fires exactly once", 1, hits[0]);
  assertEquals(L.t("Deleted"), String.valueOf(v.getContentDescription()));
 }

 @Test public void slideConfirmClickConfirmsOnce() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   final int[] hits = {0};
   SlideConfirm v = new SlideConfirm(a, "Slide to confirm", () -> hits[0]++);
   a.root.addView(v);
   v.performClick(); v.performClick();
   ShadowLooper.idleMainLooper();
   assertEquals(1, hits[0]);
  } finally { Ui.reduce = false; }
 }

 @Test public void voicePillStartsAndStops() throws Exception {
  MainActivity a = ShotTest.start(false);
  VoicePill v = new VoicePill(a); a.root.addView(v);
  assertFalse(v.live());
  v.start(); assertTrue(v.live()); assertEquals(View.VISIBLE, v.getVisibility());
  v.stop(); assertFalse(v.live());
 }

 @Test public void elasticSliderClampsAndReports() throws Exception {
  MainActivity a = ShotTest.start(false);
  final int[] last = {-1};
  ElasticSlider v = new ElasticSlider(a);
  v.setMax(255); v.setOnValue(x -> last[0] = x);
  v.setValue(300); assertEquals(255, v.getValue());
  v.setValue(-5); assertEquals(0, v.getValue());
  v.setValue(128); assertEquals(128, v.getValue());
 }

 @Test public void shareBloomRunsTheActionWithoutMotion() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   final int[] hits = {0};
   ShareBloom v = new ShareBloom(a, "Share", () -> hits[0]++);
   a.root.addView(v);
   v.go(); ShadowLooper.idleMainLooper();
   assertEquals(1, hits[0]);
  } finally { Ui.reduce = false; }
 }

 @Test public void liveSearchKeepsTheTagsTheLedgerNeeds() throws Exception {
  MainActivity a = ShotTest.start(false);
  final String[] q = {null};
  LiveSearch v = new LiveSearch(a, "Search notes, tags, amounts", "", x -> q[0] = x);
  a.root.addView(v);
  assertNull("no clear button before there is a query", v.findViewWithTag("clearSearch"));
  v.expand(false);
  EditText f = (EditText) v.findViewWithTag("q");
  assertNotNull("the search field keeps the tag q", f);
  f.setText("tea");
  ShadowLooper.idleMainLooper();
  assertEquals("tea", q[0]);
  v.syncClear();
  assertNotNull("clear appears once there is a query", v.findViewWithTag("clearSearch"));
  // a non-empty initial query opens expanded, like the Ledger after a rebuild
  LiveSearch v2 = new LiveSearch(a, "Search notes, tags, amounts", "tea", x -> {});
  assertTrue(v2.isOpen());
  assertNotNull(v2.findViewWithTag("clearSearch"));
 }

 @Test public void countStepperStaysInsideItsRange() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   final int[] last = {0};
   CountStepper v = new CountStepper(a, 2, x -> last[0] = x);
   v.setRange(2, 4); a.root.addView(v);
   v.step(-1); assertEquals(2, v.count());
   v.step(1); assertEquals(3, v.count()); assertEquals(3, last[0]);
   v.step(1); v.step(1); v.step(1); assertEquals(4, v.count());
  } finally { Ui.reduce = false; }
 }

 @Test public void themeSwitchFlipsAndReportsOnlyForTaps() throws Exception {
  MainActivity a = ShotTest.start(false); Ui.reduce = true;
  try {
   final int[] hits = {0};
   ThemeSwitch v = new ThemeSwitch(a, false, on -> hits[0]++);
   a.root.addView(v);
   assertFalse(v.isOn());
   v.performClick(); ShadowLooper.idleMainLooper();
   assertTrue(v.isOn()); assertEquals(1, hits[0]);
   v.setOn(false); assertFalse(v.isOn()); assertEquals("setOn is quiet", 1, hits[0]);
  } finally { Ui.reduce = false; }
 }

 // ----- the wiring -----

 @Test public void chatConfirmCardSlidesToConfirm() throws Exception {
  MainActivity a = ShotTest.start(false);
  a.db.setPref("chatAsked", "1"); a.db.setPref("chatWrite", "1");
  ChatPage.open(a);
  ChatPage.submit(a, "tea 20");
  assertNotNull(ChatPage.pending);
  View card = a.root.findViewWithTag("slideConfirm");
  assertNotNull("the confirm card has the slide control", card);
  assertEquals("ChatPage.confirm still runs the pending action", "add", ChatPage.pending.act);
 }

 @Test public void trashRowsHoldToDeleteAndKeepBulkTags() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 100; t.day = "2026-05-01"; t.account = db.accounts().get(0).id; t.note = "x";
  long id = db.save(t); db.trashTx(id);
  Trash.open(a);
  assertNotNull("row delete is the hold control", a.root.findViewWithTag("holdDelete"));
  assertNotNull(a.root.findViewWithTag("trashEmpty"));
  assertNotNull(a.root.findViewWithTag("trashRestoreAll"));
 }

 @Test public void coffeePageCopiesWithLiquidCopy() throws Exception {
  MainActivity a = ShotTest.start(false);
  Brand.supportPage(a);
  View copy = a.root.findViewWithTag("copyUpi");
  assertNotNull(copy);
  assertTrue(copy instanceof LiquidCopy);
 }

 // ----- 1.0.57: the glass look across the app -----

 @Test public void glassIsOnTheDockAndSheetsAndCardsStayFlat() throws Exception {
  MainActivity a = ShotTest.startGlass(false);
  boolean was = Glass.ui;
  try {
   Glass.ui = true;
   // 1.0.64: the refracting glass lives on the dock and the sheets, where it is seen over a background.
   // Cards, pills and buttons keep the flat 1.0.63 surface so text stays readable and frames stay cheap.
   assertTrue("the dock carries a frost view", a.dockFrost != null);
   assertFalse(Ui.card(a).getBackground() instanceof Glass.Panel);
   assertFalse(Ui.pill(a, "x", true).getBackground() instanceof Glass.Panel);
   assertTrue("the page backdrop is the background drawable", Glass.backdrop() instanceof Bg.Back);
   Glass.ui = false;
   assertTrue("the backdrop still paints the chosen background", Glass.backdrop() instanceof Bg.Back);
  } finally { Glass.ui = was; }
 }

 @Test public void glassPanelIsTranslucentAndDrawsWithoutError() throws Exception {
  ShotTest.start(false);
  android.graphics.drawable.Drawable d = Glass.panel(24);
  d.setBounds(0, 0, 400, 200);
  assertEquals(android.graphics.PixelFormat.TRANSLUCENT, d.getOpacity());
  android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(400, 200, android.graphics.Bitmap.Config.ARGB_8888);
  d.draw(new android.graphics.Canvas(bm)); // shaders are not rasterised by Robolectric; this checks the paint path runs
  d.setBounds(0, 0, 0, 0); d.draw(new android.graphics.Canvas(bm));
  Glass.tinted(20, 0xFF3B82F6, true).draw(new android.graphics.Canvas(bm));
  Glass.backdrop().draw(new android.graphics.Canvas(bm));
 }

 @Test public void glassLookIsOffByDefaultAndIsOptIn() throws Exception {
  MainActivity a = ShotTest.start(false);
  assertTrue("glass must start off", a.db.pref("glassUi", "0").equals("0"));
  assertFalse(Glass.ui);
  a.db.setPref("glassUi", "1"); Glass.ui = a.db.flag("glassUi", false);
  assertTrue("the switch in Look turns it on", Glass.ui);
 }

}
