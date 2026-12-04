# Judge — news q2, Climate Central "U.S. record highs vs. lows, 2026" (2026-12-02), 2026-12-04

**Question/claim:** Fact-check Climate Central's claims that 247 U.S. cities set 2,272 daily record highs against 262 record lows in 2026 (nearly 9x), that climate change made 92% of the highs more likely, that 82% of 25,559 nationwide records were highs, and its city-level extremes (Fayetteville, Palm Springs, Phoenix, Fairbanks, Laredo, Central PA). Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 0-1 (low confidence) | 1 | 1 |
| Ratios (8.7x, 4.5x, 82%, 47%) | arithmetic only | arithmetic, and flagged that the headline uses 8.7x not the national 4.5x | arithmetic, both ratios |
| City extremes | not checked | temperatures matched in `weather.ghcnd_daily`; counts matched against Climate Central's own spreadsheet | record status checked in NOAA ACIS station histories for 7 cities |
| Laredo / Central PA counts | not checked | matched the publisher's spreadsheet | could not reproduce from any station tested |
| 92% attribution | not checkable | matched the publisher's spreadsheet; explained the CSI ≥ 1 threshold | not checkable; explained the threshold |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's warehouse reads confirm the temperatures (Palm Springs 118°F, Phoenix 117°F, Fairbanks -49°F), but a temperature is not a record: whether a day set a record depends on the station's full history, and `weather.ghcnd_daily` starts in 2010. Its count matches (Laredo 6/7, Central PA 8/7, 2,090 of 2,272 for the 92%) come from Climate Central's own spreadsheet, so they confirm transcription, not the underlying finding. Expert's ACIS reads test the record status itself against long station histories for seven cities, which is the independent check the claims call for. Its one near-miss (McAllen 30 vs 29) and the unreproduced Laredo/Central PA counts are disclosed with the plausible cause (unnamed station choice).

Claim shape: every graded claim is the piece's own assertion (Climate Central reporting its own analysis); all `author_claims` plus two `fidelity` audits. Compliant. Engine rating (1) matches the summary.

## Ranking rationale

1. **expert** — the only arm that tested whether the named days were actually records, from station histories independent of the publisher.
2. **askamerica** — broadest claim coverage (16 graded) and the sharpest framing points (headline ratio choice, CSI threshold, publisher grading its own model, March concentration), but its count checks are circular against the publisher's own file, and the warehouse could not test record status.
3. **everyman** — arithmetic and one NOAA confirmation only.

What would change it: this is close. If record-status verification is weighed below breadth and framing, askamerica moves to first. With pre-2010 station series in the warehouse it would very likely have done expert's check itself.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Resolution (askamerica not #1)

The loss traces to a real data gap: no long-record city station series for record-rank claims. That gap is already tracked as govdata-ops #1866 (NOAA ACIS ThreadEx tables), merged 2026-12-03 and awaiting their first production weather load. No duplicate filed; no recipe change, since the recipe would have no table to point at until #1866 loads.

## Recipe check

Once `weather.threadex_*` loads, a recipe for "record high/low" claims should direct askamerica to rank the day against the station's full ThreadEx history rather than reading the temperature alone. Deferred until the tables exist.
