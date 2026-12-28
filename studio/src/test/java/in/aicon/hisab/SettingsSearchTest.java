/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** His ask, 28 Dec: a search option in Settings that finds a row by what it says. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class SettingsSearchTest {
 MainActivity a;

 @Before public void start() {
  a = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics(); a.db.setPref("sample", "0");
  a.settingsSection = "";
  Settings.open(a);
 }

 private ViewGroup hub() { return (ViewGroup) a.getWindow().getDecorView().findViewWithTag("settingsHub"); }
 private EditText field() { return (EditText) a.getWindow().getDecorView().findViewWithTag("settingsSearch"); }
 private View none() { return a.getWindow().getDecorView().findViewWithTag("settingsNone"); }

 /** The row that holds this exact text, one level under the hub. */
 private View row(String text) {
  ViewGroup hub = hub(); if (hub == null) return null;
  for (int i = 0; i < hub.getChildCount(); i++) { View r = hub.getChildAt(i); if (find(r, text) != null) return r; }
  return null;
 }
 private static View find(View v, String text) {
  if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return v;
  if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { View r = find(g.getChildAt(i), text); if (r != null) return r; } }
  return null;
 }
 private void type(String q) { field().setText(q); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

 @Test public void theFieldIsOnTheSettingsPage() {
  assertNotNull("there is a search field", field());
  assertNotNull("and the hub it filters", hub());
  assertEquals("No settings match", ((TextView) none()).getText().toString());
 }

 @Test public void aQueryKeepsTheMatchingRowAndHidesTheRest() {
  assertNotNull("Money is on the page before searching", row("Money"));
  type("money");
  assertEquals("the matching row stays", View.VISIBLE, row("Money").getVisibility());
  assertEquals("an unrelated row goes", View.GONE, row("About").getVisibility());
  assertEquals("and the empty line stays hidden", View.GONE, none().getVisibility());
 }

 @Test public void theSubtitleIsSearchedToo() {
  type("fingerprint");
  assertEquals("Language and privacy matches on its subtitle", View.VISIBLE, row("Language and privacy").getVisibility());
  assertEquals("About does not", View.GONE, row("About").getVisibility());
 }

 @Test public void nothingMatchingSaysSo() {
  type("zzzz");
  assertEquals("the page says so", View.VISIBLE, none().getVisibility());
  assertEquals("and every row is gone", View.GONE, row("Money").getVisibility());
 }

 @Test public void clearingTheFieldBringsEveryRowBack() {
  type("money");
  type("");
  assertEquals(View.VISIBLE, row("Money").getVisibility());
  assertEquals(View.VISIBLE, row("About").getVisibility());
  assertEquals(View.GONE, none().getVisibility());
 }

 @Test public void theNewStringsHaveTheirMalayalam() {
  assertNotNull(L.ML.get("Search settings"));
  assertNotNull(L.ML.get("No settings match"));
  assertTrue(L.DUPLICATES.isEmpty());
 }
}
