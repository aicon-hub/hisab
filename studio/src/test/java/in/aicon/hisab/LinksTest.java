/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import android.text.Spanned;
import android.text.style.ClickableSpan;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class LinksTest {
 static List<ClickableSpan> spans(CharSequence s) {
  List<ClickableSpan> out = new ArrayList<>();
  if (s instanceof Spanned) for (ClickableSpan c : ((Spanned) s).getSpans(0, s.length(), ClickableSpan.class)) out.add(c);
  return out;
 }
 static List<String> urls(CharSequence s) {
  List<String> out = new ArrayList<>();
  for (ClickableSpan c : spans(s)) out.add(((Links.Open) c).url);
  return out;
 }

 /** The whole address is the span, and the full stop after it is not. */
 @Test public void theWholeAddressIsTheSpan() {
  String text = "See https://example.com/a/b?c=1 now.";
  CharSequence out = Links.tappable(text);
  Spanned sp = (Spanned) out;
  ClickableSpan[] c = sp.getSpans(0, out.length(), ClickableSpan.class);
  assertEquals(1, c.length);
  assertEquals("https://example.com/a/b?c=1", ((Links.Open) c[0]).url);
  assertEquals("See ".length(), sp.getSpanStart(c[0]));
  assertEquals(text.length() - " now.".length(), sp.getSpanEnd(c[0]));
 }

 /** A bare www address is opened over https. */
 @Test public void wwwGetsHttps() {
  assertEquals("[https://www.example.com/help]", urls(Links.tappable("go to www.example.com/help.")).toString());
 }

 /** Two addresses in one message are both tappable, and ordinary words are not. */
 @Test public void twoLinksAndPlainText() {
  CharSequence out = Links.tappable("a https://one.example/x and http://two.example/y b");
  assertEquals(2, spans(out).size());
  assertEquals(0, spans(Links.tappable("no links here, just words and 12.5 rupees")).size());
 }

 /** Markdown that already has spans keeps them, and the link is added on top. */
 @Test public void keepsMarkdownSpans() {
  CharSequence md = ChatText.md("**bold** and https://example.com/x", 0);
  CharSequence out = Links.tappable(md);
  assertEquals(1, spans(out).size());
  assertTrue(((Spanned) out).getSpans(0, out.length(), android.text.style.StyleSpan.class).length >= 1);
 }
}
