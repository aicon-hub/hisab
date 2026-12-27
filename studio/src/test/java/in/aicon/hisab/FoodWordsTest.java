/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;

/** Eval set: Malayalam, Manglish and English food words must land in Food, and non-food words must not. */
public class FoodWordsTest {
 @Test public void foodWordsLandInFood() {
  String[] must = {"ചോറ്", "കഞ്ഞി", "ചോറും", "കഞ്ഞിയും", "ദോശ", "ഇഡ്ഡലി", "പുട്ട്", "പൊറോട്ട", "ബിരിയാണി", "സാമ്പാർ", "പായസം", "സദ്യ", "ഊണ്", "ചായയ്ക്ക്", "ജ്യൂസ്", "ബീഫ്", "മീൻകറി", "കപ്പ",
   "choru", "kanji", "puttu", "appam", "parotta", "porotta beef", "sadya", "payasam", "shawarma", "alfaham", "mandi", "kuzhimandi", "kothuparotta", "idli", "vada", "samosa", "pazhampori", "lunch with team", "dinner", "swiggy", "zomato", "pizza", "burger", "ice cream", "icecream", "chicken", "biriyani", "thattukada", "oonu", "meals", "sarbath", "lassi", "karikku"};
  for (String m : must) assertEquals(m, "food", CategoryIcons.suggest(m));
 }
 @Test public void nonFoodStaysOut() {
  for (String n : new String[]{"petrol", "rent", "ബസ്", "bus ticket", "electricity bill", "salary", "ഫോൺ", "movie", "shoes", "zzz"}) assertNotEquals(n, "food", CategoryIcons.suggest(n));
  assertEquals("other", CategoryIcons.suggest("zzz"));
 }
}
