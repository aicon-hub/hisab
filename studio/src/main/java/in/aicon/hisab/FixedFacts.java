/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.Locale;

/** Questions about Hisab itself are answered from built-in text, never by the model, so nothing is invented. */
final class FixedFacts {
 static final String NOTE = "Built-in answer from Hisab. The AI model was not used.";

 private static boolean has(String q, String... words) { for (String w : words) if (q.contains(w)) return true; return false; }

 /** Null when the question is not about Hisab itself. */
 static String answer(MainActivity a, String text) {
  String q = text.toLowerCase(Locale.US).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
  if (q.isEmpty()) return null;
  boolean mine = has(q, "hisab", "this app", "the app", "you", "your", " app");
  if (q.matches("^(hi|hii|hello|hey|hai|namaskaram|good (morning|afternoon|evening))( there)?[!. ]*$")) return greeting();
  if (mine && has(q, "creator", "creater", "who made", "who created", "who built", "who developed", "developer", "who owns", "owner", "author", "made by", "built by", "company", "behind")) return creator();
  if (has(q, "licence", "license", "open source", "opensource", "gpl", "is hisab free", "is it free", "source code")) return licence();
  if (has(q, "your duty", "your role", "your job", "your purpose", "why are you here")) return capabilities(a);
  if (q.matches("why( not| cant you| can t you| is that| so)?")) return why();
  if (has(q, "your capabilit", "what can you do", "what you can do", "what do you do", "what hisab can do", "what can hisab", "what all can you", "capabilities", "your features", "what are your features", "how can you help", "help me", "what else can you", "what can i ask", "what can i do here")) return capabilities(a);
  if (has(q, "who are you", "what are you", "tell me about yourself", "introduce yourself", "what is hisab", "about hisab")) return about(a);
  if (has(q, "where is my data", "where are my entries", "is my data safe", "do you upload", "send my data", "my data private", "privacy")) return privacy(a);
  return null;
 }

 static String greeting() {
  return "Hello. I am the AI chat inside Hisab. Ask me about your spending, or ask anything else - a small model runs on this phone, so general answers can be simpler than a big online one.";
 }

 static String bulkDelete() {
  return L.isMl()
   ? "ഒരുപാട് എൻട്രികൾ ഒരുമിച്ച് ചാറ്റിൽ നിന്ന് ഇല്ലാതാക്കാൻ എനിക്ക് ഇപ്പോൾ കഴിയില്ല. അവസാന എൻട്രി മാത്രം \"delete last entry\" എന്ന് പറഞ്ഞാൽ Confirm കാർഡോടെ ഇല്ലാതാക്കാം. ബാക്കിയുള്ളവ Entries ടാബിൽ നിന്ന് ഇല്ലാതാക്കാം. ഒന്നും മാറ്റിയിട്ടില്ല."
   : "I cannot delete many entries at once from chat yet. I can delete your last entry: say \"delete last entry\" and a Confirm card shows first. For the others, open the Entries tab and delete them there. Nothing was changed.";
 }

 static String why() {
  return L.isMl()
   ? "ചാറ്റിന് ഇപ്പോൾ എൻട്രി ചേർക്കാനും അവസാന എൻട്രിയുടെ തുക മാറ്റാനും അവസാന എൻട്രി ഇല്ലാതാക്കാനും മാത്രമേ കഴിയൂ. ഒരുപാട് എൻട്രികൾ ഒരുമിച്ച് മാറ്റാനോ ക്രമീകരണങ്ങൾ മാറ്റാനോ കഴിയില്ല. ഇത് ആപ്പിന്റെ പരിധിയാണ്, നിങ്ങളുടെ ചോദ്യത്തിലെ പിഴവല്ല. പൂർണ്ണ പട്ടികയ്ക്ക് \"what can you do\" എന്ന് ചോദിക്കൂ."
   : "Chat can add an entry, change the amount of the last entry, delete the last entry and delete many entries by category or period after a Confirm card. It can also change simple settings (look, text size, currency, vibration, reduce motion and similar) after a Confirm card. App lock, PIN, backup password and the Drive account stay in Settings. This is a limit of the app, not a mistake in your request. Ask \"what can you do\" for the full list.";
 }

 static String creator() {
  return "About Hisab\n\n"
   + "Muhammed Salman CC is an electronics enthusiast and an MSc Electronics student at CUSAT. He started AiCoN to share free, verified tech tools, scholarships and government schemes with students and everyday users in Kerala and India.\n\n"
   + "Creator:  Muhammed Salman CC\n"
   + "Made as part of:  AiCoN\n"
   + "AiCoN website:  https://aicon-hub.github.io\n"
   + "GitHub:  https://github.com/salman-cc\n"
   + "Portfolio:  https://salman-cc.github.io\n"
   + "Licence:  GPL-3.0, free and open source\n"
   + "Source:  https://github.com/aicon-hub/hisab\n\n"
   + "I am only the AI chat inside the app. I did not make it.";
 }

 static String licence() { return "Hisab is free and open source under the GPL-3.0 licence. It is made by Muhammed Salman CC under AiCoN. Your entries stay on your phone, or in your own Google Drive if you turn on backup. There is no Hisab server."; }

 static String about(MainActivity a) { return "I am the AI chat inside Hisab, a free money app made by Muhammed Salman CC under AiCoN. I run on a small model on your phone, so my general answers can be wrong. " + (ChatPage.read(a) ? "Read is on, so I can use your Hisab entries." : "Read is off, so I cannot see your entries."); }

 static String privacy(MainActivity a) { return "Your entries stay on this phone. If you turn on Google Drive backup, a copy goes to the hidden app-data folder of your own Google Drive, and you can encrypt it with a password. Hisab has no server. The AI model runs on this phone and nothing you type to it is sent anywhere."; }

 static String capabilities(MainActivity a) {
  boolean r = ChatPage.read(a), w = ChatPage.write(a);
  StringBuilder s = new StringBuilder("What Hisab AI can do for each part of the app, with your current switches:\n\n");
  s.append("Entries (Home, Ledger)\n");
  s.append(r ? "- Ask: recent entries, how many, spending, income, daily average, money left, top categories, compare with last month.\n" : "- Ask: needs Read. It is OFF, so I cannot see your entries.\n");
  s.append(w ? "- Change: add an entry, change the amount of the last entry, delete the last entry, delete many entries by category or period (or everything), change a simple setting. Each one shows a Confirm card first.\n" : "- Change: needs Write. It is OFF, so nothing can be added, changed or deleted from chat.\n");
  s.append("Accounts and budgets\n").append(r ? "- Ask for account balances and how your budgets are doing.\n" : "- Needs Read, which is OFF.\n");
  s.append("People\n").append(r ? "- Ask who owes you and whom you owe.\n" : "- Needs Read, which is OFF.\n");
  s.append("Insights\n").append(r ? "- Ask for the numbers behind them: spending by category and period.\n" : "- Needs Read, which is OFF.\n");
  s.append("Settings, backup, categories, goals, repeats, import and export\n- Not controlled from chat yet. Open them from Settings and the screens.\n\n");
  s.append("Switches: Settings, Hisab AI. For general questions I am a small model on your phone and can be wrong.");
  return s.toString();
 }
}
