"""Byte-level BPE over the model's own prompts and answers, so Malayalam and English share one vocabulary."""
import sys
from tokenizers import Tokenizer, models, trainers, pre_tokenizers, decoders, processors

def main(corpus, out, vocab=4096):
    tok = Tokenizer(models.BPE(unk_token="[UNK]"))
    tok.pre_tokenizer = pre_tokenizers.ByteLevel(add_prefix_space=False)
    tok.decoder = decoders.ByteLevel()
    tok.post_processor = processors.ByteLevel(trim_offsets=False)
    tr = trainers.BpeTrainer(vocab_size=vocab, min_frequency=1, show_progress=False,
                             special_tokens=["[PAD]", "[UNK]", "[BOS]", "[EOS]"],
                             initial_alphabet=pre_tokenizers.ByteLevel.alphabet())
    tok.train([corpus], tr)
    tok.save(out)
    t = Tokenizer.from_file(out)
    print("vocab", t.get_vocab_size(), "->", out)
    for s in ["Q: how much did I spend this month\nF: spend this month\nA: You spent [AMT] this month.",
              "Q: ഈ മാസം എത്ര ചെലവായി\nF: spend this month\nA: ഈ മാസം [AMT] ചെലവായി."]:
        ids = t.encode(s, add_special_tokens=False).ids
        print(len(ids), "tokens;", len(s), "chars; roundtrip", t.decode(ids) == s)

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], int(sys.argv[3]) if len(sys.argv) > 3 else 4096)
