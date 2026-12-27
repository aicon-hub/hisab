/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Small home screen widgets: a 1x1 add button, and 2x1 tiles for today and this month. All figures come from the phone's own ledger. */
final class SmallWidgets {
 private SmallWidgets() { }

 /** One tap opens the new expense sheet. */
 public static class Add extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
   for (int id : ids) {
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_add);
    v.setOnClickPendingIntent(R.id.widgetPlus, quickAdd(c)); mgr.updateAppWidget(id, v);
   }
  }
 }

 /** Today's spending. */
 public static class Today extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) { amount(c, mgr, ids, "Today", false); }
 }

 /** This month's spending. */
 public static class Month extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) { amount(c, mgr, ids, "This month", true); }
 }

 static PendingIntent quickAdd(Context c) {
  Intent tap = new Intent(c, MainActivity.class).putExtra("quick", "expense").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
  return PendingIntent.getActivity(c, 11, tap, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
 }

 /** The money text for a tile: spending today, or since the first of this month. */
 static String figure(Store db, boolean month) {
  java.time.LocalDate d = java.time.LocalDate.now();
  return Fmt.money(db.expenseSum(month ? d.withDayOfMonth(1).toString() : d.toString(), d.toString()));
 }

 private static void amount(Context c, AppWidgetManager mgr, int[] ids, String label, boolean month) {
  Store db = new Store(c); String text = figure(db, month); db.close();
  for (int id : ids) {
   RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_amount);
   v.setTextViewText(R.id.widgetLabel, L.t(label)); v.setTextViewText(R.id.widgetToday, text);
   v.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(c, 12, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
   mgr.updateAppWidget(id, v);
  }
 }

 /** Redraws every small widget after a ledger change. */
 static void refresh(Context c) {
  try {
   AppWidgetManager mgr = AppWidgetManager.getInstance(c);
   int[] a = mgr.getAppWidgetIds(new ComponentName(c, Add.class)), t = mgr.getAppWidgetIds(new ComponentName(c, Today.class)), m = mgr.getAppWidgetIds(new ComponentName(c, Month.class));
   if (a.length > 0) new Add().onUpdate(c, mgr, a);
   if (t.length > 0) new Today().onUpdate(c, mgr, t);
   if (m.length > 0) new Month().onUpdate(c, mgr, m);
  } catch (Exception e) { CrashLog.note(c, "SmallWidgets.refresh", e); }
 }
}
