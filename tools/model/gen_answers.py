"""Training data for the Hisab answer model.

One example is the prompt the app already builds - "Q: <question>\\nF: <fact>\\nA: " - and the sentence the model
should write. The model never sees a figure and never writes one: every answer carries [AMT] (and [AMT2] for the
two-figure kinds) exactly where Hisab fills in the number it computed itself.

Question phrasings are written per language and a few per kind are held out, so the held-out score measures
phrasings the model never saw. Answer wordings stay in-distribution: the app needs a valid sentence, not one
particular wording.
"""
import json, random, sys, itertools

# The app's own categories, English and Malayalam, in the words the app uses (L.java, L2.java).
CATS = [("Food", "ഭക്ഷണം"), ("Groceries", "പലചരക്ക്"), ("Transport", "യാത്രാചെലവ്"), ("Fuel", "ഇന്ധനം"),
        ("Shopping", "വാങ്ങലുകൾ"), ("Bills", "ബില്ലുകൾ"), ("Health", "ആരോഗ്യം"), ("Pharmacy", "മരുന്നുകട"),
        ("Rent", "വാടക"), ("Education", "വിദ്യാഭ്യാസം"), ("Travel", "യാത്ര"), ("Gifts", "സമ്മാനങ്ങൾ")]

PERIODS = {"en": ["today", "yesterday", "this week", "this month", "last month", "this year"],
           "ml": ["ഇന്ന്", "ഇന്നലെ", "ഈ ആഴ്ച", "ഈ മാസം", "കഴിഞ്ഞ മാസം", "ഈ വർഷം"]}

# fact() strings, copied from TinySlots.fact so the prompt is byte-identical to the app's.
def fact(kind, cat_en):
    return {"balance": "balance", "spend": "spend this month", "spend_cat": "spend by category, " + cat_en,
            "compare": "compare months", "left": "left this month", "budget": "budget, " + cat_en,
            "income": "income this month", "top": "top category, " + cat_en, "average": "daily average"}[kind]

# ---------------------------------------------------------------- questions
# {c} category, {p} period. Last HELD_OUT of each list is held out.
HELD_OUT = 3
Q = {
"balance": {
 "en": ["how much money do I have", "what is my balance", "what's my total balance", "how much is in my accounts",
        "show my balance", "total balance please", "how much cash do I have", "what is my net worth",
        "balance?", "how much do I have in the bank", "tell me my balance", "whats my balance now",
        "how much money is there", "my accounts total"],
 "ml": ["എന്റെ ബാലൻസ് എത്ര", "എത്ര പണം ഉണ്ട്", "എന്റെ അക്കൗണ്ടിൽ എത്ര ഉണ്ട്", "ആകെ ബാലൻസ് എത്രയാണ്",
        "ബാലൻസ് കാണിക്കൂ", "കയ്യിൽ എത്ര പണം ഉണ്ട്", "എന്റെ പണം എത്ര", "അക്കൗണ്ടുകളിൽ ആകെ എത്ര",
        "ബാലൻസ് എത്രയുണ്ട്", "എന്റെ കൈയിൽ എത്രയുണ്ട്", "ആകെ പണം എത്ര", "ബാലൻസ് പറയൂ"]},
"spend": {
 "en": ["how much did I spend {p}", "what did I spend {p}", "total spending {p}", "how much went out {p}",
        "{p} how much did I spend", "spending {p}", "how much have I spent {p}", "what is my spending {p}",
        "how much did I spend in total {p}", "spend total {p}", "tell me my spending {p}", "how much did I blow {p}",
        "total expenses {p}", "how much went {p}"],
 "ml": ["{p} ഞാൻ എത്ര ചെലവാക്കി", "{p} എത്ര ചെലവായി", "{p} ആകെ ചെലവ് എത്ര", "{p} എത്ര ചിലവായി",
        "എന്റെ ചെലവ് എത്ര {p}", "{p} ചെലവ് പറയൂ", "{p} ആകെ എത്ര ചെലവാക്കി", "{p} ചെലവ് എത്രയാണ്",
        "{p} ഞാൻ എത്ര ചിലവിട്ടു", "{p} ചെലവുകൾ എത്ര", "{p} എത്ര പോയി", "{p} ആകെ ചെലവാക്കിയത്"]},
"spend_cat": {
 "en": ["how much did I spend on {c} {p}", "what did I spend on {c} {p}", "{c} spending {p}",
        "how much went to {c} {p}", "how much did {c} cost me {p}", "total spent on {c} {p}",
        "how much on {c} {p}", "{p} how much did I spend on {c}", "spending on {c} {p}",
        "{c} expenses {p}", "how much for {c} {p}", "what did {c} cost {p}"],
 "ml": ["{p} {c} എത്ര ചെലവാക്കി", "{p} {c} ചെലവ് എത്ര", "{p} {c} എത്ര ചെലവായി",
        "{p} {c} എത്ര ചിലവായി", "{c} ചെലവ് എത്ര {p}", "{p} {c} എത്ര ചെലവ് വന്നു",
        "{p} {c} എത്ര പോയി", "{p} {c} ചെലവ് പറയൂ", "{p} {c} എത്ര ചെലവുണ്ടായി"]},
"compare": {
 "en": ["compare this month with last month", "am I spending more than last month", "how does this month compare",
        "is this month better than last month", "this month versus last month", "compare my spending months",
        "am I spending less this month", "how much more did I spend than last month", "compare months",
        "this month against last month"],
 "ml": ["ഈ മാസം കഴിഞ്ഞ മാസവുമായി താരതമ്യം ചെയ്യൂ", "ഈ മാസം കഴിഞ്ഞ മാസത്തേക്കാൾ കൂടുതലാണോ",
        "കഴിഞ്ഞ മാസത്തേക്കാൾ എത്ര കൂടുതൽ ചെലവായി", "ഈ മാസവും കഴിഞ്ഞ മാസവും തമ്മിൽ എന്ത് വ്യത്യാസം",
        "ഈ മാസം ചെലവ് കൂടിയോ", "കഴിഞ്ഞ മാസവുമായി താരതമ്യം", "ഈ മാസം കുറവാണോ ചെലവ്",
        "മാസങ്ങൾ തമ്മിൽ താരതമ്യം ചെയ്യൂ"]},
"left": {
 "en": ["how much is left {p}", "how much do I have left {p}", "what is left {p}", "money left {p}",
        "how much can I still spend {p}", "how much remains {p}", "remaining {p}", "what's my balance left {p}",
        "how much left to spend {p}"],
 "ml": ["{p} എത്ര ബാക്കി", "{p} ബാക്കി എത്ര", "{p} എത്ര ബാക്കിയുണ്ട്", "{p} മിച്ചം എത്ര",
        "{p} ഇനി എത്ര ചെലവാക്കാം", "{p} ബാക്കി പറയൂ", "{p} എത്ര ശേഷിക്കുന്നു"]},
"budget": {
 "en": ["how is my {c} budget", "how much of my {c} budget is left", "{c} budget status",
        "am I over my {c} budget", "how much did I spend of my {c} budget", "my {c} budget",
        "how much is left in my {c} budget", "{c} budget left"],
 "ml": ["എന്റെ {c} ബജറ്റ് എങ്ങനെയുണ്ട്", "{c} ബജറ്റിൽ എത്ര ബാക്കി", "{c} ബജറ്റ് എത്ര",
        "{c} ബജറ്റ് കഴിഞ്ഞോ", "എന്റെ {c} ബജറ്റിൽ എത്ര ചെലവായി", "{c} ബജറ്റ് പറയൂ"]},
"income": {
 "en": ["how much did I receive {p}", "what was my income {p}", "income {p}", "how much income {p}",
        "how much came in {p}", "what did I earn {p}", "total income {p}", "how much did I get {p}",
        "how much salary did I get {p}"],
 "ml": ["{p} എത്ര വരുമാനം", "{p} എത്ര കിട്ടി", "{p} വരവ് എത്ര", "{p} എന്റെ വരുമാനം എത്ര",
        "{p} ശമ്പളം എത്ര കിട്ടി", "{p} എത്ര വന്നു", "{p} ആകെ വരുമാനം എത്ര"]},
"top": {
 "en": ["what did I spend the most on {p}", "top category {p}", "biggest expense {p}", "where did my money go {p}",
        "which category did I spend most on {p}", "largest spending {p}", "top spending {p}",
        "what was my biggest spending {p}"],
 "ml": ["{p} ഏറ്റവും കൂടുതൽ ചെലവ് എവിടെ", "{p} ഏറ്റവും വലിയ ചെലവ് എന്ത്", "{p} ഏത് വിഭാഗത്തിൽ ആണ് കൂടുതൽ ചെലവ്",
        "{p} പണം എവിടെയാണ് പോയത്", "{p} ഏറ്റവും കൂടുതൽ ചെലവാക്കിയത് എന്തിന്", "{p} പ്രധാന ചെലവ് എന്ത്"]},
"average": {
 "en": ["what is my daily average {p}", "how much do I spend a day {p}", "average spending per day {p}",
        "how much per day {p}", "daily average {p}", "how much do I spend each day {p}",
        "average spend a day {p}"],
 "ml": ["{p} ദിവസം ശരാശരി എത്ര ചെലവ്", "{p} ഒരു ദിവസം എത്ര ചെലവാക്കുന്നു", "{p} ശരാശരി ചെലവ് എത്ര",
        "{p} ദിവസം എത്ര ചെലവ്", "{p} ഒരു ദിവസത്തെ ശരാശരി ചെലവ് എത്ര"]},
}

# ---------------------------------------------------------------- answers
# [AMT] is always the first figure; [AMT2] the second, for compare and budget only.
A = {
"balance": {
 "en": ["You have [AMT] across your accounts.", "There is [AMT] in your accounts.", "Your total balance is [AMT].",
        "You have a total of [AMT] in your accounts."],
 "ml": ["നിങ്ങളുടെ അക്കൗണ്ടുകളിൽ [AMT] ഉണ്ട്.", "ആകെ ബാലൻസ് [AMT] ആണ്.", "നിങ്ങളുടെ കൈവശം [AMT] ഉണ്ട്."]},
"spend": {
 "en": ["You spent [AMT] {p}.", "{P} you spent [AMT].", "You spent [AMT] in total {p}."],
 "ml": ["{p} [AMT] ചെലവായി.", "{p} ആകെ ചെലവ് [AMT].", "{p} നിങ്ങൾ [AMT] ചെലവാക്കി."]},
"spend_cat": {
 "en": ["You spent [AMT] on {c} {p}.", "{P} you spent [AMT] on {c}.", "{c} cost you [AMT] {p}."],
 "ml": ["{p} {c} ചെലവ് [AMT].", "{p} {c} എന്നതിനായി [AMT] ചെലവായി.", "{p} {c} എന്നതിന് [AMT] ചെലവാക്കി."]},
"compare": {
 "en": ["You spent [AMT] this month, [AMT2] less than last month.",
        "You spent [AMT] this month, [AMT2] more than last month.",
        "This month you spent [AMT], which is [AMT2] less than last month.",
        "This month you spent [AMT], which is [AMT2] more than last month."],
 "ml": ["ഈ മാസം [AMT] ചെലവായി, കഴിഞ്ഞ മാസത്തേക്കാൾ [AMT2] കുറവ്.",
        "ഈ മാസം [AMT] ചെലവായി, കഴിഞ്ഞ മാസത്തേക്കാൾ [AMT2] കൂടുതൽ.",
        "ഈ മാസം ചെലവ് [AMT], കഴിഞ്ഞ മാസത്തേക്കാൾ [AMT2] കുറവാണ്."]},
"left": {
 "en": ["You have [AMT] left {p}.", "There is [AMT] left {p}.", "[AMT] is left {p}."],
 "ml": ["{p} [AMT] ബാക്കി.", "{p} [AMT] ബാക്കിയുണ്ട്.", "{p} ബാക്കി [AMT]."]},
"budget": {
 "en": ["You have spent [AMT] of your [AMT2] {c} budget.", "Of your [AMT2] {c} budget you have spent [AMT].",
        "Your {c} budget has [AMT] spent out of [AMT2]."],
 "ml": ["{c} ബജറ്റിൽ [AMT2] ൽ [AMT] ചെലവായി.", "{c} ബജറ്റിന്റെ [AMT2] ൽ [AMT] ചെലവാക്കി.",
        "{c} ബജറ്റിൽ [AMT2] ഉള്ളതിൽ [AMT] ചെലവായി."]},
"income": {
 "en": ["You received [AMT] {p}.", "{P} your income was [AMT].", "Income {p} was [AMT]."],
 "ml": ["{p} [AMT] വരുമാനം ലഭിച്ചു.", "{p} വരവ് [AMT].", "{p} ആകെ വരുമാനം [AMT]."]},
"top": {
 "en": ["Your biggest spending {p} was on {c}, [AMT].", "You spent the most on {c} {p}, [AMT].",
        "The top category {p} was {c} at [AMT]."],
 "ml": ["{p} ഏറ്റവും കൂടുതൽ ചെലവ് {c} വിഭാഗത്തിൽ, [AMT].", "{p} {c} എന്നതിനാണ് കൂടുതൽ ചെലവായത്, [AMT]."]},
"average": {
 "en": ["You spent about [AMT] a day {p}.", "{P} you spent [AMT] a day on average.", "Your daily average {p} was [AMT]."],
 "ml": ["{p} ഒരു ദിവസം ഏകദേശം [AMT] ചെലവായി.", "{p} ദിവസം ശരാശരി [AMT] ചെലവ്."]},
}

CAT_KINDS = {"spend_cat", "budget", "top"}
PERIOD_KINDS = {"spend", "spend_cat", "left", "income", "top", "average"}


def fill(t, cat, period, cap=False):
    s = t.replace("{c}", cat).replace("{p}", period)
    s = s.replace("{P}", period[:1].upper() + period[1:])
    return s


def build(seed=7):
    rng = random.Random(seed)
    train, held = [], []
    for kind in Q:
        for lang in ("en", "ml"):
            qs = Q[kind][lang]
            cut = len(qs) - HELD_OUT
            ans = A[kind][lang]
            for i, qt in enumerate(qs):
                bucket = held if i >= cut else train
                for _ in range(48 if i < cut else 12):
                    cat_en, cat_ml = rng.choice(CATS)
                    cat = cat_en if lang == "en" else cat_ml
                    period = rng.choice(PERIODS[lang]) if kind in PERIOD_KINDS else ""
                    q = fill(qt, cat, period)
                    a = fill(rng.choice(ans), cat, period)
                    bucket.append({"kind": kind, "lang": lang, "q": q,
                                   "f": fact(kind, cat_en), "a": a, "cat": cat_en})
    rng.shuffle(train); rng.shuffle(held)
    return train, held


def prompt(ex):
    return "Q: " + ex["q"] + "\nF: " + ex["f"] + "\nA: "


if __name__ == "__main__":
    train, held = build()
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/hisab-model"
    import os
    os.makedirs(out, exist_ok=True)
    with open(out + "/train.jsonl", "w", encoding="utf-8") as f:
        for e in train:
            f.write(json.dumps(e, ensure_ascii=False) + "\n")
    with open(out + "/heldout.jsonl", "w", encoding="utf-8") as f:
        for e in held:
            f.write(json.dumps(e, ensure_ascii=False) + "\n")
    # corpus for the tokenizer: prompts and answers, both languages
    with open(out + "/corpus.txt", "w", encoding="utf-8") as f:
        for e in train + held:
            f.write(prompt(e) + e["a"] + "\n")
    from collections import Counter
    c = Counter((e["kind"], e["lang"]) for e in held)
    print("train", len(train), "held", len(held))
    print("held per kind/lang", sorted(c.items())[:6], "...")
    print("example:\n" + prompt(train[0]) + train[0]["a"])
    print("example ml:\n" + prompt([e for e in train if e["lang"] == "ml"][0]) + [e for e in train if e["lang"] == "ml"][0]["a"])
