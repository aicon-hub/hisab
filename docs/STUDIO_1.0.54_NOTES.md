# Studio notes 1.0.54: Hisab brain on the phone
Source: github.com/aicon-hub/hisab-brain (Apache-2.0, synthetic data only).
## Files touched
Brain.java, BrainModel.java, BrainSlots.java, SeqMatch.java (new); ChatPage.java (one line in run); Settings.java (one switch); L3.java (one string); tools/brain_export.py; assets/brain/intent.txt (1.73 MB, about 300 KB inside the APK); tests BrainParityTest, BrainRescueTest; brain_parity.tsv.
## Design
- Port to Java, same stack as the app. No Python, no new library, no network.
- Model: naive Bayes over 2 to 4 character pieces and words, trained with the brain repo's own recipe (seeds in its CI) and exported to one text file by tools/brain_export.py. No pruning, so answers match the Python model exactly.
- Slots: BrainSlots is a line by line port of slot_extract.py. SeqMatch is a port of Python difflib's ratio.
- Use: only when the normal chat rules found no intent. Confidence of at least 0.7. The intent and slots are rewritten into a sentence the rules already understand ("add tea 30", "set dark mode", "what is left this month") and run once. Add, edit and setting changes go to the same Confirm card as before. Delete is never started. Out of scope, low confidence and missing amount or category give the old answer.
- Switch: Settings > Hisab AI, on by default.
## Checks
- 400 synthetic commands (clean, noisy, Manglish) were run through Python; Java gives the same label, the same confidence (1e-6) and the same slots on all 400.
- Python numbers (brain repo eval, same training): 100% on the clean sets, 99.3% and 99.75% on the noisy ones.
## NOT done
- No delete or edit rewriting. No language setting change (the rules have no such command). Categories outside the brain's eight (food, tea, travel, bills, groceries, fuel, rent, medicine) are not found. Amounts as words only for the few phrases in the brain's list.
- Real phrasing was never in the training data. Accuracy on real messages is unknown.
- Model load time and memory on a real phone not measured.
