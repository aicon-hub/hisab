/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds web addresses in text and makes the whole address tappable, so a tap opens the page. */
final class Links {
 private Links() {}

 /** http, https and www addresses, stopping before trailing punctuation so the span covers the address only. */
 static final Pattern URL = Pattern.compile("(?i)\\b((?:https?://|www\\.)[^\\s<>\"'()\\[\\]]*[^\\s<>\"'()\\[\\].,;:!?])");

 /** Wraps every address in the text in a tap target that opens it. The span is the whole address, so any tap on it works. */
 static CharSequence tappable(CharSequence text) { return tappable(text, Ui.dark ? 0xFF84CC16 : 0xFF4F46E5); }

 /** The same, with the link colour given: a green bubble needs the bubble's own ink, not the page link colour. */
 static CharSequence tappable(CharSequence text, int color) {
  if (text == null) return "";
  Spannable sp = text instanceof Spannable ? (Spannable) text : new SpannableStringBuilder(text);
  Matcher m = URL.matcher(sp);
  List<int[]> hits = new ArrayList<>(); List<String> urls = new ArrayList<>();
  while (m.find()) { hits.add(new int[]{m.start(1), m.end(1)}); urls.add(m.group(1)); }
  for (int i = 0; i < hits.size(); i++) sp.setSpan(new Open(urls.get(i), color), hits.get(i)[0], hits.get(i)[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  return sp;
 }

 /** Call on the TextView that holds tappable text: without it the spans are drawn as links but a tap does nothing. */
 static TextView attach(TextView tv) {
  tv.setMovementMethod(LinkMovementMethod.getInstance());
  tv.setLinksClickable(true);
  tv.setHighlightColor(0x3384CC16);
  return tv;
 }

 /** One address. A tap opens it in the browser; if no browser can take it, a toast says so instead of crashing. */
 static final class Open extends ClickableSpan {
  final String url; final int color;
  Open(String raw, int color) { this.url = raw.regionMatches(true, 0, "www.", 0, 4) ? "https://" + raw : raw; this.color = color; }

  @Override public void onClick(View v) {
   Context c = v.getContext();
   try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
   catch (Exception e) { Toast.makeText(c, "No app on this phone can open that link", Toast.LENGTH_SHORT).show(); }
  }

  @Override public void updateDrawState(TextPaint ds) {
   ds.setColor(color);
   ds.setUnderlineText(true);
  }
 }
}
