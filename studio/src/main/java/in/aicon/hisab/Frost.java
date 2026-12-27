/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Real frosted glass: snapshot what is behind a surface, then blur and bend it.
 *  Android 13+ : GPU lens shader (9-tap blur + edge refraction), see Glass.FrostView.
 *  Android 12  : RenderEffect blur on the same snapshot.
 *  Android 8-11: software stack blur here.
 *  Low-memory phones or the glass look off: no frost, flat translucent glass. */
final class Frost {
  private Frost() {}

  static final int TIER_OFF = 0, TIER_SOFT = 1, TIER_EFFECT = 2, TIER_LENS = 3;

  /** Which frost path a phone takes. Pure function, unit-tested. */
  static int tier(int sdk, boolean lowRam, boolean glassOn) {
    if (!glassOn || lowRam) return TIER_OFF;
    if (sdk >= 33) return TIER_LENS;
    if (sdk >= 31) return TIER_EFFECT;
    return TIER_SOFT;
  }

  static int tier(android.content.Context c) {
    return tier(android.os.Build.VERSION.SDK_INT, Ui.lowRam(c), Glass.ui);
  }

  /** Snapshot the area of content covered by behind (content coordinates), downscaled. The page backdrop is drawn first so empty areas still show the glow. */
  static Bitmap snapshot(View content, Rect behind, int downscale) { return snapshot(content, behind, downscale, null); }

  /** Same as snapshot, reusing the given bitmap when its size matches: steady-state ticks allocate nothing. */
  static Bitmap snapshot(View content, Rect behind, int downscale, Bitmap reuse) {
    int bw = Math.max(1, behind.width() / downscale), bh = Math.max(1, behind.height() / downscale);
    Bitmap b = (reuse != null && reuse.getWidth() == bw && reuse.getHeight() == bh) ? reuse : Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
    b.eraseColor(Ui.bg);
    Canvas cv = new Canvas(b);
    cv.scale(1f / downscale, 1f / downscale);
    Drawable bg = Glass.backdrop();
    bg.setBounds(0, 0, content.getWidth(), content.getHeight());
    bg.draw(cv);
    cv.save();
    cv.clipRect(behind);
    cv.translate(-behind.left, -behind.top);
    // every glass surface draws nothing while this pass runs, so the page cannot sample its own glass
    boolean was = Glass.capturing;
    Glass.capturing = true;
    try { content.draw(cv); }
    catch (Throwable t) { Glass.noteSampleFail("capture", t); }
    finally { Glass.capturing = was; }
    cv.restore();
    return b;
  }

  /** In-place box-stack blur on ARGB pixels (two passes). radius 0 is a no-op; a uniform field stays uniform. */
  static void stackBlur(int[] pix, int w, int h, int radius) {
    if (radius < 1 || pix == null || w <= 1 || h <= 1) return;
    int[] line = new int[Math.max(w, h)];
    for (int pass = 0; pass < 2; pass++) {
      for (int y = 0; y < h; y++) {
        System.arraycopy(pix, y * w, line, 0, w);
        blurLine(line, w, radius);
        System.arraycopy(line, 0, pix, y * w, w);
      }
      for (int x = 0; x < w; x++) {
        for (int y = 0; y < h; y++) line[y] = pix[y * w + x];
        blurLine(line, h, radius);
        for (int y = 0; y < h; y++) pix[y * w + x] = line[y];
      }
    }
  }

  /** One horizontal sliding-window box blur over a scanline, edges clamped. */
  private static void blurLine(int[] line, int n, int r) {
    int div = r * 2 + 1;
    long sa = 0, sr = 0, sg = 0, sb = 0;
    for (int i = -r; i <= r; i++) {
      int c = line[Math.min(n - 1, Math.max(0, i))];
      sa += c >>> 24; sr += (c >> 16) & 255; sg += (c >> 8) & 255; sb += c & 255;
    }
    int[] out = new int[n];
    for (int x = 0; x < n; x++) {
      out[x] = ((int) (sa / div) << 24) | ((int) (sr / div) << 16) | ((int) (sg / div) << 8) | (int) (sb / div);
      int ca = line[Math.min(n - 1, x + r + 1)], cs = line[Math.max(0, x - r)];
      sa += (ca >>> 24) - (cs >>> 24);
      sr += ((ca >> 16) & 255) - ((cs >> 16) & 255);
      sg += ((ca >> 8) & 255) - ((cs >> 8) & 255);
      sb += (ca & 255) - (cs & 255);
    }
    System.arraycopy(out, 0, line, 0, n);
  }

  /** AGSL lens: a solid slab of glass, after the model in MuhammadaliMS/liquid-glass (MIT).
   *  The crown magnifies what is behind, the rim bends it inward so edges flip and smear,
   *  each channel bends a little differently, the light that bounced inside shows as a second
   *  image just inside the rim, and the edge facing the light carries the specular line.
   *  Coordinates are view pixels; the content shader's local matrix maps them into the snapshot. */
  static final String LENS =
      "uniform shader content;\n"
    + "uniform float2 size;\n"
    + "uniform float rad;\n"
    + "uniform float rim;\n"
    + "uniform float dome;\n"
    + "uniform float depth;\n"
    + "uniform float chroma;\n"
    + "uniform float2 light;\n"
    + "uniform half4 tint;\n"
    + "half4 main(float2 p) {\n"
    + "  float2 hs = max(size * 0.5, float2(1.0));\n"
    + "  float2 c = p - hs;\n"
    + "  float2 q = abs(c) - (hs - rad);\n"
    + "  float sd = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - rad;\n"
    + "  float t = clamp(-sd / max(1.0, rim), 0.0, 1.0);\n"
    + "  float near = 1.0 - t;\n"
    + "  float rn = clamp(length(c / hs), 0.0, 1.0);\n"
    + "  float crown = 1.0 + dome * (1.0 - rn * rn);\n"
    + "  float2 uv = hs + c / crown;\n"
    + "  float2 dir = normalize(c + float2(0.0001, 0.0001));\n"
    + "  float bend = rim * 0.9 * depth * near * near;\n"
    + "  float2 at = uv + dir * bend;\n"
    + "  float2 off = dir * bend * chroma;\n"
    + "  half4 cr = content.eval(at - off);\n"
    + "  half4 cg = content.eval(at);\n"
    + "  half4 cb = content.eval(at + off);\n"
    + "  half4 col = half4(cr.r, cg.g, cb.b, 1.0);\n"
    + "  half4 flip = content.eval(uv - dir * bend * 1.9);\n"
    + "  col = mix(col, flip, 0.30 * near * near);\n"
    + "  float fres = near * near * near * near;\n"
    + "  float spec = fres * max(0.0, dot(dir, light));\n"
    + "  col.rgb += spec * 0.55;\n"
    + "  col.rgb = mix(col.rgb, tint.rgb, tint.a * (0.30 + 0.55 * near));\n"
    + "  return col;\n"
    + "}\n";
}
