/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Palette1055Test {
 @Test public void tenPalettesWithSixExactShades() {
  assertEquals(10, Palettes.NAMES.length);
  assertArrayEquals(new int[]{0x071D16, 0x0E3B2E, 0x174D38, 0x2E7D5B, 0x5EBE97, 0xD6F7E8}, Palettes.shades("Midnight Emerald"));
  assertArrayEquals(new int[]{0x351016, 0xA52E36, 0xE25454, 0xFF806A, 0xFFB29D, 0xFFE5DE}, Palettes.shades("Sunset Coral"));
  assertArrayEquals(new int[]{0x0B2A3D, 0x104E6F, 0x1E7EA0, 0x4DB6D6, 0xA9E4F7, 0xE6F8FF}, Palettes.shades("Arctic Ice"));
  assertArrayEquals(new int[]{0x091747, 0x0D2C8E, 0x1746A2, 0x3B82F6, 0x7DB2FF, 0xE6F0FF}, Palettes.shades("Royal Sapphire"));
  assertArrayEquals(new int[]{0x2E1A05, 0x5C3311, 0xA66B2E, 0xD1A450, 0xF2D7A4, 0xFFF5E1}, Palettes.shades("Champagne Gold"));
  assertArrayEquals(new int[]{0x381A27, 0x6E2D40, 0x98546D, 0xC27C92, 0xE7A9BA, 0xF7E4E9}, Palettes.shades("Dusty Rose"));
  assertArrayEquals(new int[]{0x0B1405, 0x1F3D0D, 0x4A7C0E, 0x8FD728, 0xC7F45B, 0xEAFED6}, Palettes.shades("Cyber Lime"));
  assertArrayEquals(new int[]{0x062C30, 0x0B6B6E, 0x0FA3A8, 0x2ED4C7, 0x82ECE4, 0xD9FAF6}, Palettes.shades("Teal Ocean"));
  assertArrayEquals(new int[]{0x24103D, 0x4B1E7A, 0x7038A5, 0xA56DE2, 0xD6B6F5, 0xF3E8FF}, Palettes.shades("Amethyst"));
  assertArrayEquals(new int[]{0x3B1F0E, 0x6A2E14, 0xA14E22, 0xD2693C, 0xE8A067, 0xFCE9D8}, Palettes.shades("Burnt Copper"));
  assertNull(Palettes.shades(Palettes.DEFAULT));
 }

 @Test public void textIsReadableOnEveryPaletteInBothModes() {
  for (String n : Palettes.NAMES) for (boolean dark : new boolean[]{true, false}) {
   int[] c = Palettes.colours(n, dark, false, null);
   assertTrue(n + " text " + dark, Palettes.contrast(c[3], c[0]) >= 7);
   assertTrue(n + " text on surface " + dark, Palettes.contrast(c[3], c[1]) >= 7);
   assertTrue(n + " text on cards " + dark, Palettes.contrast(c[3], c[2]) >= 4.5);
   assertTrue(n + " soft text " + dark + " " + Palettes.contrast(c[4], c[0]), Palettes.contrast(c[4], c[0]) >= 4.5);
   assertTrue(n + " soft text on cards " + dark + " " + Palettes.contrast(c[4], c[2]), Palettes.contrast(c[4], c[2]) >= 3);
   assertTrue(n + " button text " + dark, Palettes.contrast(Palettes.onAccent(c[6]), c[6]) >= 4.5);
   assertTrue(n + " accent on background " + dark + " " + Palettes.contrast(c[6], c[0]), Palettes.contrast(c[6], c[0]) >= 3);
  }
 }

 @Test public void defaultLookIsUntouched() {
  android.content.Context c = RuntimeEnvironment.getApplication();
  Ui.theme(c, true, false, "Lime", "Inter"); int bg = Ui.bg, ac = Ui.accent;
  Ui.theme(c, true, false, "Lime", "Inter", 1f, 0xFFC7F23A, Palettes.DEFAULT, null);
  assertEquals(bg, Ui.bg); assertEquals(ac, Ui.accent); assertEquals(0xFF0D0E11, Ui.bg); assertEquals(0xFFC7F23A, Ui.accent);
 }

 @Test public void paletteChangesTheScreenColoursAndOverridesWin() {
  android.content.Context c = RuntimeEnvironment.getApplication();
  Ui.theme(c, true, false, "Lime", "Inter", 1f, 0xFFC7F23A, "Teal Ocean", null);
  assertEquals(0xFF062C30, Ui.bg); assertEquals(0xFF82ECE4, Ui.accent); assertEquals(0xFFD9FAF6, Ui.ink);
  Ui.theme(c, true, false, "Lime", "Inter", 1f, 0xFFC7F23A, "Teal Ocean", new int[]{0xFF101010, 0, 0, 0, 0, 0, 0xFFFF0000});
  assertEquals(0xFF101010, Ui.bg); assertEquals(0xFFFF0000, Ui.accent); assertEquals(0xFFD9FAF6, Ui.ink);
  Ui.theme(c, false, false, "Lime", "Inter", 1f, 0xFFC7F23A, "Teal Ocean", null);
  assertEquals(0xFFD9FAF6, Ui.bg); assertEquals(0xFF062C30, Ui.ink); assertEquals(0xFF0B6B6E, Ui.accent);
  Ui.theme(c, true, true, "Lime", "Inter", 1f, 0xFFC7F23A, "Teal Ocean", null); assertEquals(0xFF000000, Ui.bg);
 }

 @Test public void changesAreSavedPerThemeAndModeAndCanBeReset() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe();
  assertNull(Palettes.overrides(db, "Amethyst", true));
  db.setPref(Palettes.key("Amethyst", true, 6), "#FF0000");
  int[] o = Palettes.overrides(db, "Amethyst", true); assertEquals(0xFFFF0000, o[6]); assertEquals(0, o[0]);
  assertNull("light mode keeps its own", Palettes.overrides(db, "Amethyst", false)); assertNull("other theme keeps its own", Palettes.overrides(db, "Dusty Rose", true));
  Palettes.reset(db, "Amethyst"); assertNull(Palettes.overrides(db, "Amethyst", true));
 }

 @Test public void theAppAppliesTheSavedThemeAndItsChanges() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.setPref("appearance", "Dark"); a.db.setPref("palette", "Amethyst"); a.applyTheme();
  assertEquals(0xFF24103D, Ui.bg); assertEquals(0xFFD6B6F5, Ui.accent);
  a.db.setPref(Palettes.key("Amethyst", true, 6), "#00FF00"); a.applyTheme(); assertEquals(0xFF00FF00, Ui.accent);
  Settings.customiseTheme(a); Settings.colourSheet(a, "Accent", 0xFF00FF00, col -> { });
  a.db.setPref("palette", Palettes.DEFAULT); a.applyTheme(); assertEquals(0xFF0D0E11, Ui.bg);
 }
}
