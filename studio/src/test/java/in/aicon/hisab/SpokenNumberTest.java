/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Malayalam, Manglish and English amounts in words, and the quick-add line "ബിരിയാണി 40" (food word plus amount). */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class SpokenNumberTest {
 private static long amt(String s) { SpokenNumber.Hit h = SpokenNumber.find(s); return h == null ? -1 : h.amount; }

 @Test public void malayalamWords() {
  assertEquals(20, amt("ഇരുപത്")); assertEquals(100, amt("നൂറ്")); assertEquals(150, amt("നൂറ്റി അമ്പത്"));
  assertEquals(150, amt("നൂറ്റിയമ്പത്")); assertEquals(2000, amt("രണ്ടായിരം")); assertEquals(40, amt("നാല്പത് രൂപ"));
  assertEquals(250, amt("ഇരുന്നൂറ്റി അമ്പത്")); assertEquals(1500, amt("ആയിരത്തി അഞ്ഞൂറ്"));
  assertEquals(20, amt("ഇരുപത്\u200d".replace("\u200d", "")));
 }
 @Test public void spokenVariantsOfFortyTwentyAndJoinedNumbers() {
  for (String w : new String[]{"നാൽപത്", "നാല്പത്", "നാൽപ്പത്", "നാല്പ്പത്", "നാല്പതു", "നാൽപ്പതു"}) assertEquals(w, 40, amt(w + " രൂപ"));
  assertEquals(20, amt("ഇരുപതു")); assertEquals(20, amt("ഇരുപത് രൂ")); assertEquals(20, amt("ഇരുപത് ഉറുപ്പിക"));
  assertEquals(25, amt("ഇരുപത്തിയഞ്ച്")); assertEquals(21, amt("ഇരുപത്തിയൊന്ന്")); assertEquals(100, amt("നൂറു")); assertEquals(500, amt("അഞ്ഞൂറു"));
  assertEquals(1500, amt("ആയിരത്തിഅഞ്ഞൂറ്")); assertEquals(60, amt("അറുപത്")); assertEquals(75, amt("എഴുപത്തിയഞ്ച്"));
 }
 @Test public void manglishAndEnglishWords() {
  assertEquals(20, amt("irupathu")); assertEquals(150, amt("nooru anpathu")); assertEquals(2000, amt("randayiram"));
  assertEquals(150, amt("one hundred fifty")); assertEquals(2500, amt("two thousand five hundred")); assertEquals(30, amt("thirty rupees"));
  assertEquals(100000, amt("one lakh"));
 }
 @Test public void plainWordsAreNotNumbers() {
  for (String s : new String[]{"ചായ", "ബിരിയാണി", "petrol", "bus ticket", "ഓട്ടോ", "lunch"}) assertNull(s, SpokenNumber.find(s));
 }
 @Test public void restKeepsTheNoteWords() {
  SpokenNumber.Hit h = SpokenNumber.find("ചായ ഇരുപത് രൂപ"); assertEquals(20, h.amount); assertEquals("ചായ", h.rest);
 }
 @Test public void quickAddMalayalamWordWithDigits() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics();
  for (String line : new String[]{"ബിരിയാണി 40", "ബിരിയാണി ൪൦", "biriyani 40", "ബിരിയാണി ഇരുപത് രൂപ".replace("ഇരുപത്", "നാല്പത്")}) {
   Store.Tx t = HomePage.parse(a.db, line); assertNotNull(line, t);
   assertEquals(line, 4000, t.amount);
   String cat = ""; for (Store.Cat c : a.db.categories("expense")) if (c.id == t.cat) cat = c.name;
   assertEquals(line, "Food", cat);
  }
 }
}
