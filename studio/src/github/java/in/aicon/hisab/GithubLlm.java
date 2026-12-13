package in.aicon.hisab;

/** The github build may download the optional AI engine (llama.cpp, MIT) from Hisab's own release. */
final class GithubLlm implements in.aicon.hisab.platform.LlmEngineProvider {
 public boolean downloadAllowed() { return true; }
 public String note() { return ""; }
}
