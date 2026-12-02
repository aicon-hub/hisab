"""Exports the hisab-brain naive Bayes intent model to one text file for the app.
Usage: python tools/brain_export.py <hisab-brain checkout> <train.jsonl> <out intent.txt>
Line 1: labels joined by tab. Line 2: row counts per label. Line 3: vocabulary size.
Then one line per gram: gram, tab, counts per label joined by spaces (0 omitted as 0).
Training data is synthetic. Nothing here touches user data."""
import sys, json
sys.path.insert(0, sys.argv[1] + "/train")
import train_intent as t
m = t.train(t.load(sys.argv[2]))
labs = sorted(m["cnt"])
vocab = sorted(set(g for c in m["cnt"].values() for g in c))
with open(sys.argv[3], "w", encoding="utf-8", newline="\n") as f:
    f.write("\t".join(labs) + "\n")
    f.write(" ".join(str(m["prior"][l]) for l in labs) + "\n")
    f.write(str(len(vocab)) + "\n")
    for g in vocab:
        assert "\t" not in g and "\n" not in g
        f.write(g + "\t" + " ".join(str(m["cnt"][l].get(g, 0)) for l in labs) + "\n")
