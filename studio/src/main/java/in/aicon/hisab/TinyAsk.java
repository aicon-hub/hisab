/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Answers a money question with Hisab's tiny slot model. The model never sees a figure and never writes one: it
 * writes the sentence, TinySlots fills Hisab's own figures into the two places the sentence leaves for them, and
 * anything that does not match the question type falls back to Hisab's own sentence.
 *
 * Malayalam is refused before the model is touched. The model cannot answer a question about a figure in
 * Malayalam (measured: no correct answer on any such item), so the app's own Malayalam sentence is shown instead.
 */
final class TinyAsk {
 private TinyAsk() {}
 private static volatile TinyModel model;
 private static volatile TinyBpe bpe;
 private static volatile String loaded = "";

 /** True when this model file is on the phone and its runtime is in the app. */
 static boolean ready(Context c, AiModels.M m) { return AiModels.installed(c, m); }

 private static synchronized boolean open(Context c, AiModels.M m) {
  if (model != null && m.id.equals(loaded)) return true;
  try (InputStream t = c.getAssets().open("tiny/tok.bin")) {
   bpe = TinyBpe.load(t);
   model = TinyModel.load(new FileInputStream(AiModels.file(c, m)));
   loaded = m.id;
   return true;
  } catch (Throwable e) {
   model = null; bpe = null; loaded = "";
   return false;
  }
 }

 /** Frees the model's memory; the next question loads it again. */
 static synchronized void close() { model = null; bpe = null; loaded = ""; }

 /** The question type the model is asked for, or -1 when this intent is not one of the shapes it was trained on. */
 static int type(String intent, boolean hasCategory) {
  if (intent == null) return -1;
  if (intent.equals("account balances")) return TinySlots.BALANCE;
  if (intent.startsWith("spending")) return hasCategory ? TinySlots.SPEND_CAT : TinySlots.SPEND;
  if (intent.equals("compare with last month")) return TinySlots.COMPARE;
  if (intent.equals("money left")) return TinySlots.LEFT;
  if (intent.equals("budgets")) return TinySlots.BUDGET;
  if (intent.equals("income") || intent.startsWith("income ")) return TinySlots.INCOME;
  if (intent.equals("top categories or biggest expenses")) return TinySlots.TOP;
  if (intent.equals("daily average")) return TinySlots.AVERAGE;
  return -1;
 }

 /**
  * The filled sentence, or null when the model must not answer this one. r carries the figures Hisab itself
  * computed for its own sentence, so the model's wording and Hisab's answer can never disagree on a number.
  */
 static String answer(Context c, AiModels.M m, String question, ChatBrain.Reply r, String[] categories) {
  if (question == null || r == null || r.figures == null) return null;
  if (ml(question)) return null;
  int type = type(r.intent, r.label != null && !r.label.isEmpty());
  if (type < 0) return null;
  int need = TinySlots.slots(type);
  if (r.figures.length < need) return null;
  if (!open(c, m)) return null;
  try {
   int[] ids = bpe.encode("Q: " + question.trim() + "\nF: " + TinySlots.fact(type, r.label) + "\nA: ");
   if (ids.length > 200) return null;
   String text = bpe.decode(model.generate(ids, 40)).trim();
   String[] figs = new String[need];
   for (int i = 0; i < need; i++) figs[i] = Fmt.money(r.figures[i]);
   return TinySlots.fill(type, text, figs, r.label, categories);
  } catch (Throwable e) {
   return null;
  }
 }

 /** True when the text is written in Malayalam script, which this model cannot answer about a figure. */
 static boolean ml(String s) {
  for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); if (ch >= 0x0D00 && ch <= 0x0D7F) return true; }
  return false;
 }
}
