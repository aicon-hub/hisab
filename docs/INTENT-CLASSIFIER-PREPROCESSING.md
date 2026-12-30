# Preprocessing the app must reproduce exactly

The model is a single MatMul + Add over a hashed feature vector. If the app builds the
vector exactly as below, its scores will match the Python reference bit for bit; if it
differs anywhere, the label can change.

## Step by step

1. Take the raw user message, lower-case it with the default locale-independent rule
   (`String.toLowerCase(Locale.ROOT)`), and wrap it in one leading and one trailing
   space: `s = " " + text.lower() + " "`.
2. Build the gram list, in this order (order does not affect the vector, only the count):
   - every 2-character substring of `s`
   - every 3-character substring of `s`
   - every 4-character substring of `s`
   - for each token from `s.split("\\s+")`, if the token's length is greater than 1,
     the string `"w:" + token`
   Substrings are taken over characters. Malayalam is BMP, so Java `char` slicing and
   Python code-point slicing agree; they would differ only for text outside the BMP
   (emoji), which this model does not need.
3. For each gram, compute `crc32(gram.getBytes(UTF_8))` as an unsigned 32-bit value and
   take `idx = crc % 65536`.
4. Allocate `x = float[65537]` zeroed. For each gram, `x[idx] += 1`.
5. Set `x[65536] = L`, the total number of grams from step 2 (before hashing).
6. Run the ONNX model with input name `x`, shape `[1, 65537]`, dtype float32.
7. `scores` is `[1, 12]` float32. Take the index of the maximum and read the label from
   `labels.json`, which is ordered:
   `add_expense, add_income, gave_money, got_money, query_spend, query_income, query_person, open_screen, delete_entry, update_entry, clarify, unsupported`
   Highest score wins. Ties: lowest index wins (argmax semantics).

## Reference in Java

```java
static float[] features(String text) {
  String s = " " + text.toLowerCase(java.util.Locale.ROOT) + " ";
  java.util.List<String> grams = new java.util.ArrayList<>();
  for (int n = 2; n <= 4; n++)
    for (int i = 0; i + n <= s.length(); i++) grams.add(s.substring(i, i + n));
  for (String w : s.trim().split("\\s+")) if (w.length() > 1) grams.add("w:" + w);
  float[] x = new float[65537];
  for (String g : grams) {
    java.util.zip.CRC32 c = new java.util.zip.CRC32();
    c.update(g.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    x[(int) (c.getValue() % 65536)] += 1f;
  }
  x[65536] = grams.size();
  return x;
}
```

## Worked example

`"delete the petrol entry"` becomes
`" delete the petrol entry "`; its 2-grams start `" d", "de", "el", "le", "et", "te" ...`
and it contributes word grams `w:delete`, `w:the`, `w:petrol`, `w:entry`.
The bundle's `test_vectors.json` holds 100 real messages with the expected label and the
top three scores, so the app can assert on those before trusting anything else.

## What the scores mean

They are unnormalised log-likelihoods, not probabilities. Only the argmax is meaningful.
Do not display them as confidence without a calibration step.

## Known weakness the app should compensate for

`clarify` scores 0.336. A message that is missing an amount or a person looks exactly
like an ordinary `add_expense` or `gave_money` to a bag-of-grams model. The app already
knows which slots an intent requires, so the reliable rule is: take the label, then if a
required slot is absent, show the clarify card instead of trusting the label.
