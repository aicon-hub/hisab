/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Locale;

/** hisab-brain on the phone: when the chat rules do not understand a sentence, a tiny offline model names the action and the amount, category or setting, and the sentence is rewritten into one the rules already handle. Every change still goes to the Confirm card. Deleting is never rewritten: the model does not start deletes. Nothing leaves the phone. */
final class Brain {
 private Brain() { }

 static final double MIN_CONFIDENCE = 0.7;
 private static volatile BrainModel model;

 static boolean enabled(Store db) { return db.flag("brainOn", true); }

 private static BrainModel model(Context c) {
  BrainModel m = model;
  if (m == null) {
   synchronized (Brain.class) {
    if (model == null) { try (InputStream in = c.getAssets().open("brain/intent.txt")) { model = BrainModel.load(in); } catch (Exception e) { return null; } }
    m = model;
   }
  }
  return m;
 }

 /** The sentence the rules can handle for this action, or null when the model is unsure or the action has no safe form. */
 static String canonical(BrainModel.Result res, BrainSlots.Slots s, String raw) {
  if (res == null || res.confidence < MIN_CONFIDENCE) return null;
  String low = raw.toLowerCase(Locale.ROOT), cat = s.category;
  long rupees = s.amountPaise > 0 ? s.amountPaise / 100 : 0; String when = period(low);
  switch (res.label) {
   case "help": return "help";
   case "query_balance": return "what is left " + (when.isEmpty() ? "this month" : when);
   case "query_spend": return "how much did I spend" + (cat == null ? "" : " on " + cat) + " " + (when.isEmpty() ? "this month" : when);
   case "add_expense": return rupees > 0 && cat != null ? "add " + cat + " " + rupees + (when.equals("yesterday") ? " yesterday" : "") : null;
   case "add_income": return rupees > 0 ? "add salary " + rupees : null;
   case "set_setting": return setting(s);
   default: return null;
  }
 }

 private static String setting(BrainSlots.Slots s) {
  if (s.setting == null) return null;
  switch (s.setting) {
   case "theme": return "dark".equals(s.value) ? "set dark mode" : "set light mode";
   case "reduce_motion": return "turn on reduce motion";
   default: return null;
  }
 }

 private static String period(String low) {
  if (low.contains("yesterday") || low.contains("ഇന്നലെ") || low.contains("innale")) return "yesterday";
  if (low.contains("last month") || low.contains("കഴിഞ്ഞ മാസം")) return "last month";
  if (low.contains("today") || low.contains("ഇന്ന്") || low.contains("innu")) return "today";
  if (low.contains("this month") || low.contains("ഈ മാസം")) return "this month";
  return "";
 }

 /** Keeps the rules' own answer when they understood; otherwise tries the model once. */
 static ChatBrain.Reply rescue(MainActivity a, ChatBrain.Reply first, String raw, LocalDate today) {
  if (!first.intent.isEmpty() || !first.act.isEmpty() || first.direct || raw == null || raw.trim().isEmpty() || !enabled(a.db)) return first;
  BrainModel m = model(a); if (m == null) return first;
  String canon = canonical(m.predict(raw), BrainSlots.extract(raw), raw); if (canon == null) return first;
  ChatBrain.Reply second = ChatBrain.ask(a.db, canon, today);
  return !second.intent.isEmpty() || !second.act.isEmpty() ? second : first;
 }
}
