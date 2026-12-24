"""Synthetic Hisab question data for the slot model. No digits in any target:
the model writes a sentence with [AMT]/[AMT2] placeholders and the app fills them."""
import random

CATS = ["Food", "Travel", "Transport", "Groceries", "Shopping", "Bills", "Rent", "Health",
        "Entertainment", "Education", "Fuel", "Other"]

# fact key -> answer variants. [AMT] is the primary figure, [AMT2] the secondary.
ANSWERS = {
 "balance": ["You have [AMT] across your accounts.", "Your balance is [AMT].", "There is [AMT] in your accounts.", "You have [AMT] in total."],
 "spend this month": ["You spent [AMT] this month.", "This month you spent [AMT].", "Your spending this month is [AMT].", "So far this month you spent [AMT]."],
 "spend by category": ["You spent [AMT] on {c} this month.", "{c} cost you [AMT] this month.", "This month you spent [AMT] on {c}.", "You put [AMT] into {c} this month."],
 "compare months": ["You spent [AMT] this month and [AMT2] last month.", "This month is [AMT] and last month was [AMT2].", "Last month was [AMT2], this month is [AMT]."],
 "left this month": ["You have [AMT] left this month.", "This month you have [AMT] left.", "There is [AMT] left for this month."],
 "budget": ["You have spent [AMT] of your [AMT2] {c} budget.", "Of the [AMT2] {c} budget you used [AMT].", "Your {c} budget is [AMT2] and you spent [AMT]."],
 "income this month": ["You received [AMT] this month.", "Your income this month is [AMT].", "This month you got [AMT] in."],
 "top category": ["Your biggest spending was on {c} at [AMT].", "{c} was your top category at [AMT].", "Most of it went to {c}, [AMT]."],
 "daily average": ["You spend about [AMT] a day.", "That is about [AMT] a day.", "Your daily average is [AMT]."],
}
SLOTS = {"balance": 1, "spend this month": 1, "spend by category": 1, "compare months": 2,
         "left this month": 1, "budget": 2, "income this month": 1, "top category": 1, "daily average": 1}
NEEDS_CAT = {"spend by category", "budget", "top category"}

Q = {
 "balance": [
  "what is my balance", "how much money do i have", "account balance", "what is in my accounts",
  "balance", "how much do i have in my accounts", "tell me my balance", "whats my account balance",
  "how much cash do i have", "my balance please", "total balance", "how much is in my wallet",
  "what is my total balance", "do i have money in my account"],
 "spend this month": [
  "how much did i spend this month", "what did i spend this month", "total spend this month",
  "how much have i spent this month", "this month spending", "spending this month",
  "how much went out this month", "what are my expenses this month", "total expenses this month",
  "how much did i spend so far this month", "this months spending", "my spending this month"],
 "spend by category": [
  "how much did i spend on {c}", "how much on {c}", "{c} spending", "how much did {c} cost me",
  "what did i spend on {c} this month", "spending on {c}", "how much went to {c}",
  "how much did i spend for {c}", "{c} this month", "total on {c}"],
 "compare months": [
  "compare this month with last month", "is this month more than last month", "this month versus last month",
  "how does this month compare to last month", "spending this month against last month",
  "difference between this month and last month", "this month compared with last month",
  "am i spending more than last month"],
 "left this month": [
  "how much is left this month", "what is left", "how much do i have left",
  "what is remaining this month", "how much is remaining", "money left this month",
  "how much can i still spend", "what is left of my money this month"],
 "budget": [
  "how is my {c} budget", "{c} budget", "how much of my {c} budget is used",
  "am i over my {c} budget", "how much is left in my {c} budget", "{c} budget status",
  "did i cross my {c} budget", "how much did i use of my {c} budget"],
 "income this month": [
  "how much did i earn this month", "income this month", "what is my income this month",
  "how much money came in this month", "how much did i receive this month", "total income this month",
  "what did i earn this month"],
 "top category": [
  "where did my money go", "top categories", "what did i spend the most on",
  "biggest expense category", "where did i spend the most", "which category cost me most",
  "top spending category this month", "what was my largest category"],
 "daily average": [
  "how much do i spend a day", "daily average spending", "average spend per day",
  "how much per day", "what is my daily average", "how much do i spend on average each day"],
}
# Held-out phrasings, disjoint from the training pools above.
QTEST = {
 "balance": ["how much do i have right now", "give me my account total", "whats in the bank"],
 "spend this month": ["what have i spent this month", "month spending so far", "how big are my expenses this month"],
 "spend by category": ["how much have i put into {c}", "whats my {c} spend", "how much has {c} taken this month"],
 "compare months": ["is this month bigger than last month", "how do this month and last month compare", "month on month spending"],
 "left this month": ["how much is still there this month", "what remains for this month", "how much more can i spend this month"],
 "budget": ["how far into my {c} budget am i", "is my {c} budget still ok", "how much of the {c} budget is left"],
 "income this month": ["how much came in this month", "what is my total earning this month", "how much did i get this month"],
 "top category": ["which category ate the most", "where did the most money go", "what is my number one category"],
 "daily average": ["what do i spend in a day", "average per day spending", "how much a day do i spend"],
}
MLTEST = {
 "balance": ["എന്റെ ബാലൻസ് എത്ര", "അക്കൗണ്ടിൽ എത്ര പണമുണ്ട്"],
 "spend this month": ["ഈ മാസം എത്ര ചെലവായി", "ഈ മാസം എത്ര ചിലവ് വന്നു"],
 "spend by category": ["ഭക്ഷണത്തിന് എത്ര ചെലവായി", "{c} ന് എത്ര ചെലവായി"],
 "compare months": ["ഈ മാസവും കഴിഞ്ഞ മാസവും താരതമ്യം ചെയ്യൂ", "കഴിഞ്ഞ മാസത്തേക്കാൾ കൂടുതലാണോ"],
 "left this month": ["ഈ മാസം ബാക്കി എത്ര", "ഇനി എത്ര ബാക്കിയുണ്ട്"],
 "budget": ["എന്റെ {c} ബജറ്റ് എങ്ങനെ", "{c} ബജറ്റിൽ എത്ര ബാക്കി"],
 "income this month": ["ഈ മാസം എത്ര വരവുണ്ടായി", "ഈ മാസത്തെ വരുമാനം എത്ര"],
 "top category": ["ഏറ്റവും കൂടുതൽ ചെലവ് എവിടെ", "ഏറ്റവും വലിയ വിഭാഗം ഏതാണ്"],
 "daily average": ["ഒരു ദിവസം എത്ര ചെലവാകുന്നു", "പ്രതിദിന ശരാശരി എത്ര"],
}

def prompt(q, fact):
    return "Q: %s\nF: %s\nA: " % (q, fact)

def fact_for(kind, cat=None):
    return kind if cat is None else "%s, %s" % (kind, cat)

def answer_for(kind, cat, rng):
    t = rng.choice(ANSWERS[kind])
    return t.replace("{c}", cat) if cat else t

def items(kind, rng, n, pool=Q, with_cat=None):
    out = []
    for _ in range(n):
        cat = rng.choice(CATS) if (kind in NEEDS_CAT or with_cat) else None
        q = rng.choice(pool[kind])
        if cat and "{c}" in q:
            q = q.replace("{c}", cat)
        elif cat is None:
            pass
        if "{c}" in q:
            cat = rng.choice(CATS); q = q.replace("{c}", cat)
        out.append((prompt(q, fact_for(kind, cat)), answer_for(kind, cat, rng)))
    return out

def train_set(seed=7, per=450):
    rng = random.Random(seed); out = []
    for kind in ANSWERS:
        out += items(kind, rng, per)
    rng.shuffle(out)
    return out

def test_set(lang="en", seed=11):
    rng = random.Random(seed); out = []
    pool = QTEST if lang == "en" else MLTEST
    for kind in ANSWERS:
        out += items(kind, rng, 12 if lang == "en" else 6, pool=pool)
    return out

if __name__ == "__main__":
    tr = train_set(); te = test_set("en"); ml = test_set("ml")
    print(len(tr), len(te), len(ml))
    for p, a in tr[:3]: print(repr(p + a))
    for p, a in te[:2]: print(repr(p + a))
    for p, a in ml[:2]: print(repr(p + a))
