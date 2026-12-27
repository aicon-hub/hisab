/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

/** Ten colour themes from Salman's palettes (six shades each, dark to light). "Default" keeps the normal look and the accent colour chosen in Look. */
final class Palettes {
 private Palettes() { }

 static final String DEFAULT = "Default";
 static final String[] NAMES = {"Midnight Emerald", "Sunset Coral", "Arctic Ice", "Royal Sapphire", "Champagne Gold", "Dusty Rose", "Cyber Lime", "Teal Ocean", "Amethyst", "Burnt Copper"};
 private static final int[][] SHADES = {
  {0x071D16, 0x0E3B2E, 0x174D38, 0x2E7D5B, 0x5EBE97, 0xD6F7E8},
  {0x351016, 0xA52E36, 0xE25454, 0xFF806A, 0xFFB29D, 0xFFE5DE},
  {0x0B2A3D, 0x104E6F, 0x1E7EA0, 0x4DB6D6, 0xA9E4F7, 0xE6F8FF},
  {0x091747, 0x0D2C8E, 0x1746A2, 0x3B82F6, 0x7DB2FF, 0xE6F0FF},
  {0x2E1A05, 0x5C3311, 0xA66B2E, 0xD1A450, 0xF2D7A4, 0xFFF5E1},
  {0x381A27, 0x6E2D40, 0x98546D, 0xC27C92, 0xE7A9BA, 0xF7E4E9},
  {0x0B1405, 0x1F3D0D, 0x4A7C0E, 0x8FD728, 0xC7F45B, 0xEAFED6},
  {0x062C30, 0x0B6B6E, 0x0FA3A8, 0x2ED4C7, 0x82ECE4, 0xD9FAF6},
  {0x24103D, 0x4B1E7A, 0x7038A5, 0xA56DE2, 0xD6B6F5, 0xF3E8FF},
  {0x3B1F0E, 0x6A2E14, 0xA14E22, 0xD2693C, 0xE8A067, 0xFCE9D8}};

 /** The colours a person can change, in the order paint() reads them. Changes are saved per theme and per light or dark mode. */
 static final String[] PARTS = {"Background", "Surface", "Cards", "Text", "Soft text", "Lines", "Accent"};

 static String key(String name, boolean dark, int part) { return "palOv_" + name + (dark ? "_d_" : "_l_") + part; }

 static int[] overrides(Store db, String name, boolean dark) {
  int[] o = new int[PARTS.length]; boolean any = false;
  for (int i = 0; i < o.length; i++) { String v = db.pref(key(name, dark, i), ""); if (!v.isEmpty()) { o[i] = MainActivity.parseHex(v); any = true; } }
  return any ? o : null;
 }

 static void reset(Store db, String name) { for (int i = 0; i < PARTS.length; i++) { db.setPref(key(name, true, i), ""); db.setPref(key(name, false, i), ""); } }

 static int[] shades(String name) {
  for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return SHADES[i];
  return null;
 }

 static String[] choices() {
  String[] o = new String[NAMES.length + 1]; o[0] = DEFAULT; System.arraycopy(NAMES, 0, o, 1, NAMES.length); return o;
 }

 static int blend(int a, int b, float t) {
  int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
  return 0xFF000000 | (r << 16) | (g << 8) | bl;
 }

 /** The seven colours of a theme in PARTS order: background, surface, cards, text, soft text, lines, accent. Null for Default. Dark mode: shade 1 is the backdrop and the light shades are text and accent. Light mode: shade 6 is the backdrop and shade 1 is the text. */
 static int[] colours(String name, boolean dark, boolean pureBlack, int[] ov) {
  int[] s = shades(name); if (s == null) return null;
  int s0 = 0xFF000000 | s[0], s1 = 0xFF000000 | s[1], s2 = 0xFF000000 | s[2], s3 = 0xFF000000 | s[3], s4 = 0xFF000000 | s[4], s5 = 0xFF000000 | s[5];
  int[] c = dark
   ? new int[]{pureBlack ? 0xFF000000 : s0, blend(s0, s1, 0.45f), blend(s0, s1, 0.9f), s5, blend(s4, s0, 0.2f), blend(s1, s2, 0.4f), s4}
   : new int[]{s5, blend(s5, 0xFFFFFFFF, 0.6f), blend(s5, s4, 0.45f), s0, blend(s0, s5, 0.3f), blend(s5, s4, 0.7f), s1};
  if (ov != null && ov.length == c.length) for (int i = 0; i < c.length; i++) if (ov[i] != 0) c[i] = ov[i];
  return c;
 }

 static void paint(String name, boolean dark, boolean pureBlack, int[] ov) {
  int[] c = colours(name, dark, pureBlack, ov); if (c == null) return;
  Ui.bg = c[0]; Ui.surface = c[1]; Ui.surface2 = c[2]; Ui.ink = c[3]; Ui.muted = c[4]; Ui.line = c[5]; Ui.accent = c[6];
  Ui.onAccent = onAccent(Ui.accent);
  Ui.onAccentSub = Ui.withAlpha(Ui.onAccent, 0xCC); Ui.onAccentFaint = Ui.withAlpha(Ui.onAccent, 0x99); Ui.onAccentTrack = Ui.withAlpha(Ui.onAccent, 0x2E);
  Ui.accentOnDark = Ui.accentOnDarkFor(Ui.accent); Ui.onAccentOnDark = onAccent(Ui.accentOnDark);
 }

 /** Text colour for buttons on the accent: whichever of dark or off-white reads better. */
 static int onAccent(int accent) { int dk = 0xFF0A0A0A, lt = 0xFFFFFFFF; return contrast(dk, accent) >= contrast(lt, accent) ? dk : lt; }

 static double contrast(int a, int b) {
  double la = rel(a), lb = rel(b); return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
 }

 private static double rel(int c) {
  double[] v = {(c >> 16) & 255, (c >> 8) & 255, c & 255}; for (int i = 0; i < 3; i++) { double x = v[i] / 255; v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4); }
  return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
 }
}
