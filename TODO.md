# TODO - Optimize analyzers for real program performance

- [x] Build a fast lookup for printing (Map playerId -> PlayerRecord) to remove O(N) scans during printing.
- [x] Update SequentialAnalyzer to print by iterating selected IDs rather than scanning all records.
- [x] Update ParallelAnalyzer to print the same optimized way.
- [x] Remove redundant printedAlready logic (since sets already dedupe).
- [ ] Optional: speed up CsvLoader with a non-regex CSV tokenization if runtime is still dominated by loading.
- [x] Compile and run both analyzers to verify behavior and compare timings.


