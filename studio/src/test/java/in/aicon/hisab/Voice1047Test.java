/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.speech.SpeechRecognizer;
import java.nio.file.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Voice failure messages, the speech service entry in the manifest, pie colour settings and the small widgets. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Voice1047Test {
 private static String manifest() throws Exception {
  for (String p : new String[]{"src/main/AndroidManifest.xml", "studio/src/main/AndroidManifest.xml"}) if (Files.exists(Paths.get(p))) return new String(Files.readAllBytes(Paths.get(p)), "UTF-8");
  throw new IllegalStateException("manifest not found from " + Paths.get("").toAbsolutePath());
 }
 @Test public void manifestLetsHisabSeeTheSpeechService() throws Exception {
  String m = manifest(); assertTrue(m.contains("<queries>")); assertTrue(m.contains("android.speech.RecognitionService"));
 }
 @Test public void manifestListsTheSmallWidgets() throws Exception {
  String m = manifest(); for (String n : new String[]{"SmallWidgets$Add", "SmallWidgets$Today", "SmallWidgets$Month"}) assertTrue(n, m.contains("in.aicon.hisab." + n));
 }
 @Test public void everyVoiceErrorGivesAReasonAndItsCode() {
  int[] codes = {SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT, SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE, SpeechRecognizer.ERROR_AUDIO, SpeechRecognizer.ERROR_CLIENT, 99};
  java.util.Set<String> seen = new java.util.HashSet<>();
  for (int c : codes) { String t = Voice.errorText(c, false); assertTrue(t, t.endsWith("(error " + c + ")")); assertTrue(t.length() > 20); seen.add(t); }
  assertTrue("distinct reasons", seen.size() >= 9);
 }
 @Test public void firstMicTapRunsAfterTheGrant() throws Exception {
  MainActivity a = ShotTest.start(false); boolean[] ran = {false}; a.afterMic = () -> ran[0] = true;
  a.onRequestPermissionsResult(6, new String[]{android.Manifest.permission.RECORD_AUDIO}, new int[]{android.content.pm.PackageManager.PERMISSION_GRANTED});
  assertTrue(ran[0]); assertNull(a.afterMic);
  a.afterMic = () -> ran[0] = false;
  a.onRequestPermissionsResult(6, new String[]{android.Manifest.permission.RECORD_AUDIO}, new int[]{android.content.pm.PackageManager.PERMISSION_DENIED});
  assertTrue("not run when refused", ran[0]);
 }
 @Test public void pieColoursSaveLoadResetAndIgnoreBadValues() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db;
  assertArrayEquals(PieColors.DEFAULTS, PieColors.load(db));
  int[] mine = PieColors.DEFAULTS.clone(); mine[0] = PieColors.CHOICES[6]; mine[3] = PieColors.CHOICES[7];
  PieColors.save(db, mine); assertArrayEquals(mine, PieColors.load(db));
  db.setPref(PieColors.PREF, "zz,123456,4F8EF7"); int[] bad = PieColors.load(db);
  /* Only a value that is not a colour falls back. Colours from an older palette are kept, so an update does not repaint them. */
  assertEquals(PieColors.DEFAULTS[0], bad[0]); assertEquals(0xFF123456, bad[1]); assertEquals(0xFF4F8EF7, bad[2]);
  PieColors.reset(db); assertArrayEquals(PieColors.DEFAULTS, PieColors.load(db));
 }
 @Test public void pieSheetOpensAndPicksAColour() throws Exception {
  MainActivity a = ShotTest.start(false); PieColors.open(a); a.db.setPref(PieColors.PREF, "");
  int[] c = PieColors.load(a.db); c[2] = PieColors.CHOICES[5]; PieColors.save(a.db, c); assertEquals(PieColors.CHOICES[5], PieColors.load(a.db)[2]);
 }
 @Test public void smallWidgetFiguresSeparateTodayFromTheMonth() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  java.time.LocalDate d = java.time.LocalDate.now(); long acc = db.accounts().get(0).id;
  for (String[] x : new String[][]{{d.toString(), "10000"}, {d.withDayOfMonth(1).toString(), "20000"}}) { Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = Long.parseLong(x[1]); t.day = x[0]; t.account = acc; t.note = "n"; db.save(t); }
  if (d.getDayOfMonth() == 1) return;
  assertEquals(Fmt.money(10000), SmallWidgets.figure(db, false)); assertEquals(Fmt.money(30000), SmallWidgets.figure(db, true));
 }
 @Test public void profileChipNamesBothProfilesAndHintsWhenUnnamed() {
  MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).get();
  String s = HomePage.profileChipText(a, 2, 0);
  org.junit.Assert.assertTrue(s, s.contains("Now in Profile 3") && s.contains("Tap for Personal") && s.contains("Name this profile"));
  String n = HomePage.profileChipText(a, 0, 1);
  org.junit.Assert.assertFalse(n, n.contains("Name this profile"));
 }
}
