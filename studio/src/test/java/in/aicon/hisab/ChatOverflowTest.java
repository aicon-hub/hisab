/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The mic button un-clips its ancestors for its rings. That must not reach the message list, or old bubbles draw over the title and the input. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ChatOverflowTest {
 static ScrollView find(View v) {
  ScrollView last = v instanceof ScrollView ? (ScrollView) v : null;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { ScrollView s = find(((ViewGroup) v).getChildAt(i)); if (s != null) last = s; }
  return last; /* the last one is on the top layer, the chat page */
 }
 @Test public void messageListIsStillClippedToItsOwnBounds() throws Exception {
  MainActivity a = ShotTest.start(false); ChatPage.open(a);
  assertNotNull("mic is on the page", a.root.findViewWithTag("micButton"));
  ScrollView list = find(a.root);
  assertNotNull(list);
  assertTrue("the view that holds the message list must clip its children", ((ViewGroup) list.getParent()).getClipChildren());
 }
 @Test public void homeScrollViewsStillClipSoTextNeverDrawsOverTheStatusBar() throws Exception {
  MainActivity a = ShotTest.start(false); android.view.View home = HomePage.build(a); a.root.addView(home);
  assertNotNull("mic is on Home", home.findViewWithTag("micButton"));
  android.view.ViewParent p = home.findViewWithTag("micButton").getParent();
  while (p != null && !(p instanceof ScrollView)) p = p.getParent();
  assertNotNull("Home content sits in a scroll view", p);
  assertTrue("that scroll view must clip to its bounds", ((ViewGroup) p).getClipChildren());
 }
}
