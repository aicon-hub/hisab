/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

/**
 * Live Search: a collapsed smoked-glass search button that expands into a
 * full search field with a clear button. The expand is a gooey spring cross
 * fade. The EditText keeps the tag "q" and the clear button keeps
 * "clearSearch", so the Ledger rebuild loop and its tests work unchanged.
 */
final class LiveSearch extends FrameLayout {
 interface OnQuery { void changed(String query); }

 private final MainActivity a;
 private final String hint;
 private final OnQuery listener;
 private FrameLayout collapsed, expanded;
 private EditText field;
 private boolean open;

 LiveSearch(MainActivity a, String hint, String initial, OnQuery listener) {
  super(a); this.a = a; this.hint = hint; this.listener = listener;
  setClipChildren(false); setClipToPadding(false);
  build(initial == null ? "" : initial);
  if (initial != null && !initial.isEmpty()) expand(false);
  setTag("liveSearch");
 }

 private void build(String initial) {
  collapsed = new FrameLayout(a);
  collapsed.setBackground(Ui.capsule(22));
  ImageView s = Ui.icon(a, "search", 20, Ui.ink);
  collapsed.addView(s, new LayoutParams(Ui.dp(20), Ui.dp(20), Gravity.CENTER));
  collapsed.setContentDescription(L.t("Search"));
  Ui.tap(collapsed, () -> expand(true));
  addView(collapsed, new LayoutParams(Ui.dp(44), Ui.dp(44)));

  expanded = new FrameLayout(a);
  LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
  row.setBackground(Ui.capsule(24)); row.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(6), Ui.dp(2));
  row.addView(Ui.icon(a, "search", 20, Ui.muted));
  field = new EditText(a); field.setHint(L.t(hint)); field.setHintTextColor(Ui.muted); field.setTextColor(Ui.ink); field.setTextSize(15);
  field.setTypeface(Ui.body); field.setBackground(null); field.setSingleLine(true); field.setText(initial);
  field.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
  field.setPadding(Ui.dp(10), Ui.dp(12), Ui.dp(10), Ui.dp(12));
  field.setTag("q");
  row.addView(field, Ui.weight(1));
  expanded.addView(row, new LayoutParams(-1, -2));
  expanded.setVisibility(GONE);
  addView(expanded, new LayoutParams(-1, -2));

  final boolean[] ignore = {true};
  field.addTextChangedListener(new TextWatcher() {
   public void beforeTextChanged(CharSequence x, int i, int j, int k) {}
   public void afterTextChanged(Editable ed) {}
   public void onTextChanged(CharSequence x, int i, int j, int k) {
    if (ignore[0]) { ignore[0] = false; if (x.toString().equals(initial)) return; }
    listener.changed(x.toString());
   }
  });
  refreshClear();
 }

 /** Adds or removes the clear button so it exists exactly when the query is not empty. */
 private void refreshClear() {
  LinearLayout row = (LinearLayout) expanded.getChildAt(0);
  View old = row.findViewWithTag("clearSearch");
  if (old != null) row.removeView(old);
  String q = field.getText().toString();
  if (!q.isEmpty()) {
   FrameLayout clr = Ui.badge(a, "close", 40, Ui.surface2, Ui.ink);
   clr.setContentDescription(L.t("Clear search")); clr.setTag("clearSearch");
   Ui.tap(clr, () -> { field.setText(""); listener.changed(""); });
   row.addView(clr, Ui.lpm(Ui.dp(40), Ui.dp(40), 0, 0, 6, 0));
  }
 }

 boolean isOpen() { return open; }
 EditText field() { return field; }

 /** Opens the field straight away, with no animation and no focus, so a screen can show a search bar instead of a search button and no keyboard appears on its own. */
 void startOpen() {
  open = true; collapsed.setVisibility(GONE); expanded.setVisibility(VISIBLE); refreshClear();
 }

 /** Opens the field. With motion the pill cross fades with a spring overshoot. */
 void expand(boolean focus) {
  if (open) return;
  open = true;
  expanded.setVisibility(VISIBLE);
  refreshClear();
  if (Ui.motion(this)) {
   collapsed.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(160).withEndAction(() -> collapsed.setVisibility(GONE)).start();
   expanded.setAlpha(0f); expanded.setScaleX(0.7f); expanded.setPivotX(0); expanded.setPivotY(expanded.getHeight() / 2f);
   expanded.animate().alpha(1f).scaleX(1f).setDuration(300).setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
  } else {
   collapsed.setVisibility(GONE);
  }
  if (focus) field.post(() -> { field.requestFocus(); field.setSelection(field.getText().length()); });
 }

 /** Called by the owning page after a rebuild so the clear button matches the query. */
 void syncClear() { if (open) refreshClear(); }
}
