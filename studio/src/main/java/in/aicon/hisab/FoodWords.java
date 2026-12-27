/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.*;

/** Words that mean food or drink, in Malayalam, Manglish and English. Used to file an entry under Food when no other rule fits. Plain invented list, no user data. */
final class FoodWords {
 private FoodWords() { }

 static final String MALAYALAM = "ചോറ് ചോറു കഞ്ഞി കഞ്ഞിയും പുട്ട് ദോശ ഇഡ്ഡലി ഇഡലി അപ്പം ആപ്പം പത്തിരി ചപ്പാത്തി പൊറോട്ട പൊറോട്ടയും ബിരിയാണി ബിരിയാണിയും ഉപ്പുമാവ് പഴംപൊരി ഉഴുന്നുവട പരിപ്പുവട വട സമോസ ബോണ്ട ബജി ഉണ്ണിയപ്പം കൊഴുക്കട്ട അട ഇലയട "
  + "സാമ്പാർ രസം അവിയൽ തോരൻ ഓലൻ കൂട്ടുകറി പുളിശ്ശേരി മോര് മോരും കറി മീൻകറി ചിക്കൻകറി ബീഫ് ബീഫും കോഴി കോഴിക്കറി മീൻ മീനും പൊരിച്ച ഫ്രൈ കപ്പ കപ്പയും കപ്പബിരിയാണി ചമ്മന്തി അച്ചാർ പപ്പടം പായസം പായസവും ലഡു ജിലേബി ഹൽവ മധുരം ബേക്കറി ഐസ്ക്രീം "
  + "ചായ ചായയും ചായക്കട കാപ്പി കട്ടൻ ജ്യൂസ് സർബത്ത് നാരങ്ങാവെള്ളം ഷേക്ക് സോഡ ലസ്സി കരിക്ക് കരിക്കിൻ വെള്ളം പാൽച്ചായ ഊണ് ഊണും സദ്യ നാസ്ത പ്രഭാതഭക്ഷണം ഉച്ചഭക്ഷണം അത്താഴം അത്താഴവും ചായക്കടി പലഹാരം പലഹാരങ്ങൾ ലഘുഭക്ഷണം തട്ടുകട ഹോട്ടൽ റെസ്റ്റോറന്റ് മെസ് കാന്റീൻ കാന്റീനിൽ ഭക്ഷണം";

 static final String LATIN = "choru chor soru kanji kanchi puttu dosa dosai idli idly appam palappam pathiri chapati chapathi roti parotta porotta paratha biriyani biryani briyani uppumavu upma pazhampori pazhamporri ulli vada vadai uzhunnuvada parippuvada samosa bonda bajji unniyappam kozhukatta ada "
  + "sambar sambhar rasam avial aviyal thoran olan kootucurry pulissery moru curry meencurry fishcurry chickencurry beef kozhi meen fish fry kappa tapioca chammanthi pickle achar pappadam papad payasam payasa ladoo laddu jalebi halwa sweets sweet bakery icecream "
  + "chaya chai coffee kappi kattan tea juice sarbath sherbet lime shake soda lassi karikku coconutwater oonu ooonu sadya sadhya meals meal lunch dinner breakfast brunch snack snacks tiffin nashta thattukada hotel restaurant canteen mess cafe food eat eating "
  + "pizza burger sandwich shawarma alfaham mandi kuzhimandi fries noodles pasta momos rolls roll cake pastry puff cutlet nuggets chicken mutton egg omelette bread bun samoosa dessert mithai biscuit biscuits chips namkeen chocolate chocolates candy popcorn dosha kothu kothuparotta thattu "
  + "swiggy zomato takeaway parcel dine cream";

 private static final Set<String> EXACT = new HashSet<>(Arrays.asList(SpokenNumber.norm(MALAYALAM + " " + LATIN).split(" ")));

 /** True when a word is a food word, or a Malayalam word that starts with a food stem of 3 or more letters (for endings like ചോറും, ചായയ്ക്ക്). */
 static boolean isFood(String word) {
  if (word == null || word.isEmpty()) return false;
  word = SpokenNumber.norm(word); if (word.isEmpty()) return false;
  if (EXACT.contains(word)) return true;
  if (!isMalayalam(word)) return false;
  for (String stem : EXACT) if (stem.length() >= 3 && isMalayalam(stem) && word.length() > stem.length() && word.startsWith(stem)) return true;
  return false;
 }

 private static boolean isMalayalam(String w) { return w.codePointAt(0) >= 0x0D00 && w.codePointAt(0) <= 0x0D7F; }
}
