/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.Locale;

/** Turns a chat sentence into one setting change. Lock, PIN, fingerprint, backup password and the Drive account are never handled here. */
final class ChatSettings {
 private ChatSettings() { }

 static final class Change {
  String key, value, en, ml; boolean theme;
 }

 private static boolean any(String s, String... w) { for (String x : w) if (s.contains(x)) return true; return false; }

 /** True when the sentence is about a setting that must stay in Settings. */
 static boolean protectedTopic(String low) {
  return low.matches("(?s).*\\bpin\\b.*") || any(low, "passcode", "app lock", "unlock", "fingerprint", "biometric", "backup password", "encrypt", "drive account", "google account", "പിൻ", "ലോക്ക്");
 }

 private static Boolean onOff(String low) {
  boolean off = any(low, " off", "disable", "stop ", "turn off", "switch off", "no more", "ഓഫ്"), on = any(low, " on", "enable", "turn on", "switch on", "start ", "ഓൺ");
  if (off) return false; return on ? Boolean.TRUE : null;
 }

 private static Change flag(String key, String label, String labelMl, boolean on) {
  Change c = new Change(); c.key = key; c.value = on ? "1" : "0"; c.en = label + ": " + (on ? "on" : "off"); c.ml = labelMl + ": " + (on ? "ഓൺ" : "ഓഫ്"); return c;
 }

 private static Change pick(String key, String label, String labelMl, String value, boolean theme) {
  Change c = new Change(); c.key = key; c.value = value; c.theme = theme; c.en = label + ": " + value; c.ml = labelMl + ": " + value; return c;
 }

 /** Returns the change the sentence asks for, or null when it is not a settings request or has no clear value. */
 static Change parse(String text) {
  String low = " " + text.toLowerCase(Locale.ROOT).trim() + " ";
  if (!any(low, "set ", "change ", "turn ", "switch ", "make ", "use ", "enable", "disable", "mode", "മാറ്റ")) return null;
  if (protectedTopic(low)) return null;
  if (any(low, "dark mode", "dark theme", "night mode")) return pick("appearance", "Appearance", "രൂപം", "Dark", true);
  if (any(low, "light mode", "light theme")) return pick("appearance", "Appearance", "രൂപം", "Light", true);
  if (any(low, "system theme", "follow system", "auto theme")) return pick("appearance", "Appearance", "രൂപം", "System", true);
  if (any(low, "text size", "font size")) {
   if (any(low, "large", "big", "larger", "bigger")) return pick("textScale", "Text size", "അക്ഷര വലുപ്പം", "Large", true);
   if (any(low, "compact", "small", "smaller")) return pick("textScale", "Text size", "അക്ഷര വലുപ്പം", "Compact", true);
   if (any(low, "standard", "normal", "medium", "default")) return pick("textScale", "Text size", "അക്ഷര വലുപ്പം", "Standard", true);
  }
  if (any(low, " font")) for (String f : new String[]{"Inter", "Lora", "Poppins", "System"}) if (low.contains(" " + f.toLowerCase(Locale.ROOT))) return pick("font", "Font", "ഫോണ്ട്", f, true);
  if (any(low, "grouping", "number format")) for (String g : new String[]{"Indian", "International", "None"}) if (low.contains(g.toLowerCase(Locale.ROOT))) return pick("grouping", "Number grouping", "അക്കങ്ങളുടെ ഗ്രൂപ്പിംഗ്", g, true);
  if (any(low, "currency")) for (String c : Fmt.CURRENCIES) if (low.contains(" " + c.toLowerCase(Locale.ROOT) + " ") || low.contains(" " + c.toLowerCase(Locale.ROOT) + ".")) return pick("currency", "Currency", "കറൻസി", c, true);
  Boolean on = onOff(low);
  if (any(low, "daily limit", "daily spending limit", "spending limit per day")) {
   java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d{1,2})?)").matcher(low);
   long paise = m.find() ? Ledger.parse(m.group(1)) : (on != null && !on ? 0 : -1);
   if (paise < 0) return null;
   Change c = new Change(); c.key = "dailyLimit"; c.value = "" + paise; c.en = "Daily spending limit: " + (paise == 0 ? "off" : Fmt.money(paise)); c.ml = "ദിവസ ചെലവ് പരിധി: " + (paise == 0 ? "ഓഫ്" : Fmt.money(paise)); return c;
  }
  if (on == null) return null;
  if (any(low, "vibration", "haptic")) return flag("haptics", "Vibration on every tap", "ഓരോ ടാപ്പിലും വൈബ്രേഷൻ", on);
  if (any(low, "reduce motion")) return flag("reduceMotion", "Reduce motion", "ചലനം കുറയ്ക്കുക", on);
  if (any(low, "animation")) return flag("reduceMotion", "Reduce motion", "ചലനം കുറയ്ക്കുക", !on);
  if (any(low, "wifi only", "wi-fi only", "wifi-only")) return flag("driveWifiOnly", "Upload on Wi-Fi only", "വൈഫൈയിൽ മാത്രം അപ്‌ലോഡ്", on);
  if (any(low, "screenshot", "screen recording")) return flag("secureScreen", "Block screenshots and screen recording", "സ്ക്രീൻഷോട്ടും റെക്കോർഡിംഗും തടയുക", on);
  if (any(low, "hide all balances", "hide balances", "hide my balances")) return flag("hideAll", "Hide all balances", "എല്ലാ ബാലൻസും മറയ്ക്കുക", on);
  if (any(low, "backup nudge", "backup reminder")) return flag("backupNudge", "Weekly backup nudge on Home", "ഹോമിലെ ആഴ്ചതോറും ബാക്കപ്പ് ഓർമ്മപ്പെടുത്തൽ", on);
  return null;
 }
}
