# Hisab Studio 1.0.41 test build (Stage 4, part 1)

Changes (review IDs): P1 indexes, P2 timing proof on 20,000 invented rows, P4 Reduce motion, P6 Drive write limits, Q8 CHANGELOG.

NOT done: P1-P3 moving queries off the main thread, P7 R8 and resource shrinking (no APK size report), U1/U2/Q3 in-place refresh of the close-and-reopen screens, Q1 long-method splits, Q6 top-level cleanup, Stage 3b leftovers (A3, A4, M3, M6).
Reason: each touches many screens and needs phone checks. They go in the next build, one at a time.

Timing (JVM, not a phone, 20,000 invented rows): month total 8 ms, category totals 27 ms, account page 4 ms, category count 4 ms, deleted list 7 ms.
Open question for Stage 4: what daily cap and gap suit you? Defaults are 5 min and 24 a day.
