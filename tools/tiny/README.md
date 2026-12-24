# Hisab Tiny: the slot model and its runtime

An experimental model that phrases answers Hisab has already worked out. It is 14.9 MB, it runs offline on the
phone in plain Java, and it never sees or writes a figure.

## What it is

- Base model: `slvDev/esp32-ai-tinystories` on Hugging Face, MIT licence, trained from scratch on TinyStories.
  28,869,920 parameters: a 25.2M per-layer embedding table, a 3.1M token embedding, and a 556,416-parameter dense
  core (d_model 96, 6 layers, 4 heads, 256-token window).
- Stored as int4 with fp16 group scales (group 128), the format the reference C runtime reads. It is not a GGUF, so
  llama.cpp cannot load it; `TinyModel.java` in the app is its runtime.
- Reference implementation and format: `slvDev/esp32-ai`, MIT, Copyright (c) 2026 Viacheslav Sierbov
  (see LICENSE-esp32-ai). `model.py` here is that repository's `src/model.py`, unchanged.

## The design that makes a 556K core safe

The model is never given a number and never writes one. The app computes every figure, shows the model the kind of
answer wanted, and the model writes a sentence with `[AMT]` and `[AMT2]` where the figures go. `TinySlots.java`
fills them, but only when the sentence is the kind of sentence the question asked for, carries no digit of its own,
and names the right category. Anything else is refused and Hisab's own sentence is shown.

Malayalam is refused before the model is touched: measured, it gets no figure right in Malayalam at all.

## Measured

Held-out English phrasings (not in training), 108 questions over Hisab's nine question shapes, run through the
Java runtime: gate passed 97 of 108 (89.8%), model wrote a digit of its own in 27 of 108 (all refused), right
placeholder count in 105 of 108. Malayalam: 54 of 54 blocked before the model. Port check: Java logits match the
Python reference to 0.000015 over all 25,353 outputs; tokenizer agrees on 141 strings with no mismatch.

## Rebuilding the weights

    pip install torch tokenizers numpy
    python3 load_bin.py            # checks the base file's header and tensors
    python3 gen_data.py            # prints the training and test set sizes
    python3 train.py --steps 150   # repeat; each call continues from the checkpoint
    python3 export_bin.py          # writes model-slot.bin, golden logits, size and sha256
    python3 build_tokenizer.py     # tokenizer.json to tok.bin for the app's assets

`Eval.java` runs the same checks headlessly:

    javac -encoding UTF-8 -d out TinyBpe.java TinyModel.java TinySlots.java Eval.java
    java -cp out in.aicon.hisab.Eval golden model-slot.bin golden.txt
    java -cp out in.aicon.hisab.Eval tok tok.bin pairs.tsv
    java -cp out in.aicon.hisab.Eval ask model-slot.bin tok.bin items_en.tsv

## Publishing

The weights are not in this repository. The models entry points at a release asset of the next build
(`hisab-tiny-slot-int4.bin`), the same way the engine files are shipped. Until that asset is published the download
fails, and nothing else in the app changes.
