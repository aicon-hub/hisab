package in.aicon.hisab;
import android.view.*;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ChatTreeDump {
 @Test public void dump() throws Exception {
  MainActivity a = ShotTest.start(false);
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "hi", ""});
  ChatPage.LOG.add(new String[]{"hisab", "Spent [AMT] this month", "note"});
  ChatPage.open(a);
  org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
  MainActivity.Layer l = a.layers.get(a.layers.size() - 1);
  l.panel.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
  l.panel.layout(0, 0, 1080, 2340);
  dump(l.panel, 0);
 }
 static void dump(View v, int d) {
  if (d > 6) return;
  String t = v instanceof TextView ? " text=" + ((TextView) v).getText().toString().replace("\n", " ") : "";
  System.out.println("  ".repeat(d) + v.getClass().getSimpleName() + " " + v.getWidth() + "x" + v.getHeight() + " tag=" + v.getTag() + t);
  if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) dump(g.getChildAt(i), d + 1); }
 }
}
