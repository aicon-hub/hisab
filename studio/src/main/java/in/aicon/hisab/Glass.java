package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

/**
 * Smoked optical glass kit: spring motion, glass painters and the gooey merge
 * used by the liquid glass controls. Shapes are circles merged with a
 * smooth-min of their signed distance fields, the same 2D SDF math the
 * reference technique uses. On Android 13+ the merge runs on the GPU in an
 * AGSL shader; on older phones it falls back to a blur-and-threshold bitmap,
 * which merges the same shapes at control sizes. Everything is drawn in code.
 */
final class Glass {
 private Glass() {}

 /** Spring integrated per frame, for liquid-feeling motion. */
 static final class Spring {
  float value, vel;
  private final float stiffness, damping;
  Spring(float stiffness, float damping) { this.stiffness = stiffness; this.damping = damping; }
  /** Advances the spring toward target by dt seconds. */
  float step(float target, float dt) {
   if (dt > 0.05f) dt = 0.05f;
   float a = -stiffness * (value - target) - damping * vel;
   vel += a * dt; value += vel * dt;
   return value;
  }
  boolean settled(float target) { return Math.abs(value - target) < 0.4f && Math.abs(vel) < 4f; }
  void snap(float v) { value = v; vel = 0f; }
 }

 /** Smooth-min of two distances: shapes closer than k melt into each other. */
 static float smin(float a, float b, float k) {
  if (k <= 0f) return Math.min(a, b);
  float h = Math.max(0f, Math.min(1f, 0.5f + 0.5f * (b - a) / k));
  return b + (a - b) * h - k * h * (1f - h);
 }

 /** Runs a per-frame callback while the view is attached. */
 static ValueAnimator loop(View v, FrameCallback cb) {
  final long[] last = {System.nanoTime()}; final int[] frame = {0};
  ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
  anim.setDuration(1000000L);
  anim.addUpdateListener(x -> {
   long now = System.nanoTime(); float dt = (now - last[0]) / 1e9f; last[0] = now;
   cb.frame(frame[0]++, dt);
  });
  anim.start();
  return anim;
 }
 interface FrameCallback { void frame(int frame, float dt); }

 /** Stops an animator safely. */
 static void stop(ValueAnimator a) { if (a != null) a.cancel(); }

 // ----- glass palette -----

 static int glassFillTop() { return Ui.dark ? 0x59FFFFFF : 0x8AFFFFFF; }
 static int glassFillBottom() { return Ui.dark ? 0x2EFFFFFF : 0x4DFFFFFF; }
 static int glassEdge() { return Ui.dark ? 0x47FFFFFF : 0x66FFFFFF; }
 static int glassInk() { return Ui.dark ? 0xFFF2F0EA : 0xFF15161A; }

 /** A still smoked-glass capsule drawable, for controls that are not animating. */
 static android.graphics.drawable.GradientDrawable pill(float radiusDp) {
  android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
   android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{glassFillTop(), glassFillBottom()});
  g.setCornerRadius(Ui.dp(radiusDp)); g.setStroke(Math.max(1, Ui.dp(1)), glassEdge());
  return g;
 }

 // ----- gooey merge -----

 /** Up to four circles merged with smin, drawn as one smoked-glass shape. */
 static final class Goo {
  final float[] x = new float[4], y = new float[4], r = new float[4];
  int n; float k = Ui.dp(18);
  private int w = -1, h = -1;
  private Paint shaderPaint;
  private RuntimeShader shader;
  private Bitmap bmp; private Canvas bc; private Paint blobPaint, mergePaint;
  private boolean useShader;

  private static final String AGSL =
   "uniform float2 size; uniform float4 b0; uniform float4 b1; uniform float4 b2; uniform float4 b3;" +
   "uniform float k; uniform float4 top; uniform float4 bottom; uniform float4 edge; uniform float4 spec;" +
   "float sd(float2 p, float4 b){ return length(p - b.xy) - b.z; }" +
   "float smin2(float a, float b, float kk){ float h = clamp(0.5 + 0.5 * (b - a) / kk, 0.0, 1.0); return mix(b, a, h) - kk * h * (1.0 - h); }" +
   "half4 main(float2 p){" +
   " float d = 100000.0;" +
   " if (b0.w > 0.5) d = min(d, sd(p, b0));" +
   " if (b1.w > 0.5) d = smin2(d, sd(p, b1), k);" +
   " if (b2.w > 0.5) d = smin2(d, sd(p, b2), k);" +
   " if (b3.w > 0.5) d = smin2(d, sd(p, b3), k);" +
   " if (d > 3.0) return half4(0.0);" +
   " float aa = 1.0 - smoothstep(0.0, 1.5, d);" +
   " float t = clamp(p.y / size.y, 0.0, 1.0);" +
   " half4 col = mix(top, bottom, t);" +
   " float rim = 1.0 - smoothstep(0.0, 2.5, abs(d));" +
   " col.rgb = mix(col.rgb, edge.rgb, edge.a * rim);" +
   " col.a = max(col.a, edge.a * rim);" +
   " float gl = (1.0 - smoothstep(-16.0, -3.0, d)) * (1.0 - smoothstep(0.0, 0.45, t));" +
   " col.rgb += spec.rgb * spec.a * gl;" +
   " return half4(col.rgb, col.a * aa); }";

  private void build(int w, int h) {
   this.w = w; this.h = h;
   useShader = Build.VERSION.SDK_INT >= 33;
   if (useShader) {
    try {
     shader = new RuntimeShader(AGSL);
     shader.setFloatUniform("size", w, h);
     shaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
     shaderPaint.setShader(shader);
    } catch (Throwable t) { useShader = false; shader = null; shaderPaint = null; }
   }
   if (!useShader) {
    bmp = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
    bc = new Canvas(bmp);
    blobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    blobPaint.setColor(0xFFFFFFFF);
    blobPaint.setMaskFilter(new BlurMaskFilter(Math.max(2f, k * 0.55f), BlurMaskFilter.Blur.NORMAL));
    // one pass does both jobs: the alpha row hardens the blur into a merged
    // silhouette, the colour rows tint it like smoked glass
    int fill = glassFillTop();
    float fr = ((fill >> 16) & 255), fg = ((fill >> 8) & 255), fb = (fill & 255), fa = ((fill >> 24) & 255) / 255f;
    ColorMatrix m = new ColorMatrix(new float[]{
     0,0,0,0,fr,
     0,0,0,0,fg,
     0,0,0,0,fb,
     0,0,0,22 * fa,-22 * fa * 140});
    mergePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    mergePaint.setColorFilter(new ColorMatrixColorFilter(m));
   }
  }

  private static float[] argb(int c) { return new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, ((c >> 24) & 255) / 255f}; }

  void draw(Canvas c, int w, int h) {
   if (n <= 0) return;
   if (w != this.w || h != this.h) build(w, h);
   if (useShader && shader != null) {
    String[] names = {"b0", "b1", "b2", "b3"};
    for (int i = 0; i < 4; i++) {
     boolean on = i < n && r[i] > 0f;
     shader.setFloatUniform(names[i], on ? x[i] : 0f, on ? y[i] : 0f, on ? r[i] : 0f, on ? 1f : 0f);
    }
    shader.setFloatUniform("k", k);
    float[] top = argb(glassFillTop()), bottom = argb(glassFillBottom()), edge = argb(glassEdge()), spec = argb(Ui.dark ? 0x2EFFFFFF : 0x47FFFFFF);
    shader.setFloatUniform("top", top[0], top[1], top[2], top[3]);
    shader.setFloatUniform("bottom", bottom[0], bottom[1], bottom[2], bottom[3]);
    shader.setFloatUniform("edge", edge[0], edge[1], edge[2], edge[3]);
    shader.setFloatUniform("spec", spec[0], spec[1], spec[2], spec[3]);
    c.drawRect(0, 0, w, h, shaderPaint);
    return;
   }
   if (bmp == null) return;
   bmp.eraseColor(0);
   for (int i = 0; i < n; i++) if (r[i] > 0f) bc.drawCircle(x[i], y[i], r[i], blobPaint);
   c.drawBitmap(bmp, 0, 0, mergePaint);
  }
 }

 /** Glass tint and rim inside a rounded rect, for static capsules. */
 static void shadeRect(Canvas c, float l, float t, float r, float b, float radius) {
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  p.setShader(new LinearGradient(0, t, 0, b, glassFillTop(), glassFillBottom(), Shader.TileMode.CLAMP));
  c.drawRoundRect(new android.graphics.RectF(l, t, r, b), radius, radius, p);
  p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1, Ui.dp(1))); p.setColor(glassEdge());
  c.drawRoundRect(new android.graphics.RectF(l, t, r, b), radius, radius, p);
 }

 /** Small white specular streak near the top of a glass shape. */
 static void specular(Canvas c, float cx, float top, float w) {
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  p.setShader(new LinearGradient(cx - w / 2, 0, cx + w / 2, 0, 0x00FFFFFF, Ui.dark ? 0x38FFFFFF : 0x59FFFFFF, Shader.TileMode.CLAMP));
  p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(Ui.dp(2.4f));
  c.drawLine(cx - w / 2, top, cx + w / 2, top, p);
 }

 // ----- liquid glass look for the whole app -----

 /** Whether cards, pills, buttons and page backdrops use the smoked glass look. Set from Settings, on by default. */
 static boolean ui = true;

 /** Page backdrop: the theme background with two soft accent glows, so translucent glass has something to catch. */
 static android.graphics.drawable.Drawable backdrop() {
  if (!ui) return new android.graphics.drawable.ColorDrawable(Ui.bg);
  return new Backdrop();
 }

 static final class Backdrop extends android.graphics.drawable.Drawable {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  @Override public void draw(Canvas c) {
   android.graphics.Rect b = getBounds(); c.drawColor(Ui.bg);
   float w = b.width(), h = b.height(); if (w <= 0 || h <= 0) return;
   int a1 = Ui.dark ? 0x4A : 0x38, a2 = Ui.dark ? 0x30 : 0x26;
   p.setShader(new android.graphics.RadialGradient(w * 0.15f, h * 0.08f, Math.max(w, h) * 0.7f, Ui.withAlpha(Ui.accent, a1), 0x00000000, Shader.TileMode.CLAMP));
   c.drawRect(b, p);
   p.setShader(new android.graphics.RadialGradient(w * 0.95f, h * 0.92f, Math.max(w, h) * 0.65f, Ui.withAlpha(Ui.accent, a2), 0x00000000, Shader.TileMode.CLAMP));
   c.drawRect(b, p);
   p.setShader(null);
  }
  @Override public void setAlpha(int a) { }
  @Override public void setColorFilter(android.graphics.ColorFilter f) { }
  @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
 }

 /** A smoked glass panel: tinted translucent body, lighter top, specular rim that fades down, and a bright hairline along the top edge. tint 0 means neutral smoke. */
 static final class Panel extends android.graphics.drawable.Drawable {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final android.graphics.RectF r = new android.graphics.RectF();
  private final float radius; private final int tint; private final boolean strong;
  private final android.graphics.Path path = new android.graphics.Path();
  Panel(float radiusDp, int tint, boolean strong) { radius = Ui.dp(radiusDp); this.tint = tint; this.strong = strong; }
  @Override public void draw(Canvas c) {
   android.graphics.Rect b = getBounds(); if (b.width() <= 0 || b.height() <= 0) return;
   float s = Math.max(1f, Ui.dp(1f)); r.set(b.left + s / 2, b.top + s / 2, b.right - s / 2, b.bottom - s / 2);
   float rad = Math.min(radius, Math.min(r.width(), r.height()) / 2f);
   float h = r.height();
   int base = tint != 0 ? tint : (Ui.dark ? Ui.surface : 0xFFFFFFFF);
   int topA = tint != 0 ? (strong ? 0xF2 : 0xC9) : (Ui.dark ? 0x73 : 0xE0);
   int botA = tint != 0 ? (strong ? 0xA6 : 0x8A) : (Ui.dark ? 0x40 : 0x9E);
   // body: light top to darker bottom, so the glass reads as a thick lozenge
   p.setStyle(Paint.Style.FILL);
   p.setShader(new LinearGradient(0, r.top, 0, r.bottom,
    new int[]{Ui.withAlpha(MicButton.lift(base, tint != 0 ? 0.30f : 0.08f), topA), Ui.withAlpha(base, (topA + botA) / 2), Ui.withAlpha(MicButton.shade(base, tint != 0 ? 0.78f : 0.92f), botA)},
    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
   c.drawRoundRect(r, rad, rad, p);
   // sheen band on top, inner shade at the bottom, both clipped to the shape
   path.reset(); path.addRoundRect(r, rad, rad, android.graphics.Path.Direction.CW);
   c.save(); c.clipPath(path);
   p.setShader(new LinearGradient(0, r.top, 0, r.top + h * 0.42f, Ui.dark ? 0x4DFFFFFF : 0x80FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
   c.drawRect(r.left, r.top, r.right, r.top + h * 0.42f, p);
   p.setShader(new LinearGradient(0, r.bottom - h * 0.26f, 0, r.bottom, 0x00000000, Ui.dark ? 0x33000000 : 0x14000000, Shader.TileMode.CLAMP));
   c.drawRect(r.left, r.bottom - h * 0.26f, r.right, r.bottom, p);
   c.restore();
   // specular rim: hot at the top, fading down the sides; tinted glass glows with its own colour
   p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s);
   int rimTop = tint != 0 ? 0xE6FFFFFF : (Ui.dark ? 0xB3FFFFFF : 0xFFFFFFFF);
   int rimMid = tint != 0 ? Ui.withAlpha(MicButton.lift(tint, 0.45f), 0x73) : (Ui.dark ? 0x33FFFFFF : 0x59FFFFFF);
   int rimBot = tint != 0 ? Ui.withAlpha(MicButton.shade(tint, 0.70f), 0x59) : (Ui.dark ? 0x17FFFFFF : Ui.withAlpha(Ui.line, 0x8C));
   p.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{rimTop, rimMid, rimBot}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
   c.drawRoundRect(r, rad, rad, p);
   // bright hairline along the top edge
   float inset = Math.max(rad * 0.7f, Ui.dp(10));
   if (r.width() > inset * 2.4f) {
    p.setShader(new LinearGradient(r.left + inset, 0, r.right - inset, 0, new int[]{0x00FFFFFF, Ui.dark ? 0x80FFFFFF : 0xCCFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
    p.setStrokeWidth(Math.max(1f, Ui.dp(1.2f)));
    c.drawLine(r.left + inset, r.top + s * 1.6f, r.right - inset, r.top + s * 1.6f, p);
   }
   p.setShader(null); p.setStyle(Paint.Style.FILL);
  }
  /** Rounded outline so elevation casts a soft depth shadow around the glass. */
  @Override public void getOutline(android.graphics.Outline o) {
   android.graphics.Rect b = getBounds();
   o.setRoundRect(b, Math.min(radius, Math.min(b.width(), b.height()) / 2f));
  }
  @Override public void setAlpha(int a) { }
  @Override public void setColorFilter(android.graphics.ColorFilter f) { }
  @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
 }

 static android.graphics.drawable.Drawable panel(float radiusDp) { return new Panel(radiusDp, 0, false); }
 static android.graphics.drawable.Drawable tinted(float radiusDp, int tint, boolean strong) { return new Panel(radiusDp, tint, strong); }

 // ----- real frosted glass (1.0.58) -----

 /** A FrameLayout that stretches its FrostView children to its full size at layout time.
  *  Frost surfaces report 0 in the measure pass so a wrap-content host (dock, sheet) sizes
  *  itself by its real content; the frost then fills the final bounds here. */
 static android.widget.FrameLayout frostHost(android.content.Context c) {
  return new android.widget.FrameLayout(c) {
   @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
    super.onLayout(changed, l, t, r, b);
    for (int i = 0; i < getChildCount(); i++) {
     android.view.View ch = getChildAt(i);
     if (ch instanceof FrostView) ch.layout(0, 0, r - l, b - t);
    }
    android.view.View cap = findViewWithTag("dockCap");
    if (cap != null) {
     android.graphics.Rect tgt = capTarget(this);
     if (tgt != null) cap.layout(tgt.left, tgt.top, tgt.right, tgt.bottom);
    }
   }
  };
 }

 /** Bounds of the view tagged "dockOn", in this frame's coordinates. Null when there is no active tab. */
 static android.graphics.Rect capTarget(android.widget.FrameLayout frame) {
  android.view.View on = frame.findViewWithTag("dockOn");
  if (on == null) return null;
  int x = 0, y = 0; android.view.View v = on;
  while (v != null && v != frame) { x += v.getLeft(); y += v.getTop(); v = (android.view.View) v.getParent(); }
  if (v != frame) return null;
  return new android.graphics.Rect(x, y, x + on.getWidth(), y + on.getHeight());
 }


 /** A surface that shows a blurred, lens-bent snapshot of whatever is behind it.
  *  The snapshot comes from Frost.snapshot and is refreshed by the caller.
  *  Android 13+ blurs and bends in a GPU shader, 12 blurs with RenderEffect,
  *  8-11 blur in software. The OFF tier never builds this view. */
 static class FrostView extends android.widget.FrameLayout {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final android.graphics.Path path = new android.graphics.Path();
  private final float[] radii;
  private final int tier; private final boolean strong;
  private final android.widget.ImageView iv; private final LensView lens;
  private Bitmap snap;

  FrostView(android.content.Context c, int tier, float radiusDp, boolean topOnly, boolean strong) {
   super(c); this.tier = tier; this.strong = strong; setWillNotDraw(false);
   float r = Ui.dp(radiusDp);
   radii = topOnly ? new float[]{r, r, r, r, 0, 0, 0, 0} : new float[]{r, r, r, r, r, r, r, r};
   if (tier == Frost.TIER_LENS && Build.VERSION.SDK_INT >= 33) {
    lens = new LensView(c, this); iv = null;
    addView(lens, new android.widget.FrameLayout.LayoutParams(-1, -1));
   } else {
    lens = null; iv = new android.widget.ImageView(c) {
     @Override protected void onMeasure(int w, int h) { setMeasuredDimension(0, 0); }
    };
    iv.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
    addView(iv, new android.widget.FrameLayout.LayoutParams(-1, -1));
    if (tier == Frost.TIER_EFFECT && Build.VERSION.SDK_INT >= 31) {
     try { iv.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(20, 20, Shader.TileMode.CLAMP)); } catch (Throwable t) { }
    }
   }
  }

  /** The lens/image child reports 0 in the wrap pass so a wrap-content parent (dock, sheet) keeps its own size; layout then stretches the child to fill us. */
  @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
   super.onLayout(changed, l, t, r, b);
   android.view.View c0 = getChildAt(0);
   if (c0 != null) c0.layout(0, 0, r - l, b - t);
  }

  /** New snapshot of what is behind. The software tier blurs it here; the shader tier re-binds it on the next draw. */
  void setSnapshot(Bitmap b) {
   if (b == null) return;
   if (tier == Frost.TIER_SOFT) {
    int w = b.getWidth(), h = b.getHeight();
    int[] px = new int[w * h]; b.getPixels(px, 0, w, 0, 0, w, h);
    Frost.stackBlur(px, w, h, 4); b.setPixels(px, 0, w, 0, 0, w, h);
   }
   snap = b;
   if (iv != null) iv.setImageBitmap(b);
   if (lens != null) lens.invalidate();
  }

  @Override protected void dispatchDraw(Canvas c) {
   int w = getWidth(), h = getHeight();
   if (w <= 0 || h <= 0) { super.dispatchDraw(c); return; }
   android.graphics.RectF r = new android.graphics.RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f);
   path.reset(); path.addRoundRect(r, radii, android.graphics.Path.Direction.CW);
   c.save(); c.clipPath(path);
   c.drawColor(Ui.dark ? Ui.surface : 0xFFFFFFFF);
   super.dispatchDraw(c);
   int top = strong ? Ui.withAlpha(Ui.surface, Ui.dark ? 0xB3 : 0xD9) : glassFillTop();
   int bot = strong ? Ui.withAlpha(Ui.surface, Ui.dark ? 0x8C : 0xB3) : glassFillBottom();
   p.setShader(new LinearGradient(0, 0, 0, h, top, bot, Shader.TileMode.CLAMP));
   c.drawRect(0, 0, w, h, p);
   p.setShader(new LinearGradient(0, 0, 0, h * 0.40f, Ui.dark ? 0x33FFFFFF : 0x4DFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
   c.drawRect(0, 0, w, h * 0.40f, p);
   p.setShader(new LinearGradient(0, h * 0.78f, 0, h, 0x00000000, Ui.dark ? 0x2E000000 : 0x10000000, Shader.TileMode.CLAMP));
   c.drawRect(0, h * 0.78f, w, h, p); p.setShader(null);
   c.restore();
   p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, Ui.dp(1f)));
   p.setShader(new LinearGradient(0, r.top, 0, r.bottom, Ui.dark ? 0xA6FFFFFF : 0xFFFFFFFF, Ui.dark ? 0x1AFFFFFF : Ui.withAlpha(Ui.line, 0xB0), Shader.TileMode.CLAMP));
   c.drawPath(path, p); p.setShader(null); p.setStyle(Paint.Style.FILL);
   specular(c, w / 2f, Math.max(1f, Ui.dp(1f)) * 1.6f, Math.max(0, w - Ui.dp(34)));
  }

  /** GPU lens: AGSL blur plus a refraction bend, fed by the snapshot. API 33+ only; falls back to the plain stretched snapshot if the shader will not compile. */
  private static final class LensView extends View {
   private final FrostView host; private final Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG);
   private RuntimeShader rs; private boolean failed;
   LensView(android.content.Context c, FrostView h) { super(c); host = h; }
   /** A bare View measured AT_MOST reports the whole spec size, which would balloon a wrap-content parent (the dock, sheet panels) to full screen. Report zero here; FrameLayout's second pass stretches this match-parent child to the final size. */
   @Override protected void onMeasure(int w, int h) { setMeasuredDimension(0, 0); }
   @Override protected void onDraw(Canvas c) {
    Bitmap s = host.snap; int w = getWidth(), h = getHeight();
    if (s == null || w <= 0 || h <= 0) return;
    if (!failed) {
     try {
      android.graphics.BitmapShader bs = new android.graphics.BitmapShader(s, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
      android.graphics.Matrix m = new android.graphics.Matrix();
      m.setScale(s.getWidth() / (float) w, s.getHeight() / (float) h); bs.setLocalMatrix(m);
      if (rs == null) { rs = new RuntimeShader(Frost.LENS); rs.setFloatUniform("radius", 30f); }
      rs.setFloatUniform("size", w, h);
      rs.setInputShader("content", bs);
      lp.setShader(rs); c.drawRect(0, 0, w, h, lp); lp.setShader(null);
      return;
     } catch (Throwable t) { failed = true; rs = null; lp.setShader(null); }
    }
    c.drawBitmap(s, null, new android.graphics.RectF(0, 0, w, h), lp);
   }
  }
 }
}
