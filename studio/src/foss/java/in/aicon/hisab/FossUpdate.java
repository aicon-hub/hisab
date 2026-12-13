package in.aicon.hisab;

/** The foss build has no in-app updater: the store that ships it delivers updates, and it asks for no install permission. */
final class FossUpdate implements in.aicon.hisab.platform.AppUpdateProvider {
 public boolean canUpdate() { return false; }
 public void checkAndOffer(MainActivity a) { }
}
