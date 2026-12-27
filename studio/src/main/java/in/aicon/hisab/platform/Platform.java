/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.platform;

import android.content.Context;
import in.aicon.hisab.MainActivity;
import in.aicon.hisab.Store;

/** Holds the three flavour providers. Flavors.install() fills them in at startup; the defaults below are safe no-ops. */
public final class Platform {
 private Platform() {}
 private static CloudBackupProvider backup = new NoBackup();
 private static AppUpdateProvider update = new NoUpdate();
 private static LlmEngineProvider llm = new NoLlm();

 public static void install(CloudBackupProvider b, AppUpdateProvider u, LlmEngineProvider l) {
  if (b != null) backup = b;
  if (u != null) update = u;
  if (l != null) llm = l;
 }
 public static CloudBackupProvider backup() { return backup; }
 public static AppUpdateProvider update() { return update; }
 public static LlmEngineProvider llm() { return llm; }

 static final class NoBackup implements CloudBackupProvider {
  public boolean available(Context c) { return false; }
  public boolean enabled(Store db) { return false; }
  public String toggleValue(Store db) { return "Off"; }
  public void toggle(MainActivity a) { }
  public String backupNowValue(Store db) { return ""; }
  public void backupNow(MainActivity a, boolean quiet) { }
  public void restoreNow(MainActivity a) { }
  public boolean images(Store db) { return false; }
  public void imagesSwitch(MainActivity a) { }
  public boolean encrypted(Store db) { return false; }
  public void encryptSwitch(MainActivity a) { }
  public void openLimits(MainActivity a) { }
  public void auto(MainActivity a) { }
  public void clearCache(Context c) { }
  public void dataChanged(Store db) { }
  public void signIn(MainActivity a, Runnable onSignedIn) { }
  public String givenName(Context c) { return null; }
  public String photoUrl(Context c) { return null; }
 }
 static final class NoUpdate implements AppUpdateProvider {
  public boolean canUpdate() { return false; }
  public void checkAndOffer(MainActivity a) { }
 }
 static final class NoLlm implements LlmEngineProvider {
  public boolean downloadAllowed() { return false; }
  public String note() { return ""; }
 }
}
