package in.aicon.hisab;

import in.aicon.hisab.platform.Platform;

/** github build: Google Drive backup, in-app updates from GitHub, optional AI engine. */
final class Flavors {
 private Flavors() {}
 static void install() { Platform.install(new GithubBackup(), new AppUpdater(), new GithubLlm()); OcrEngine.alt = new MlKitOcr(); }
}
