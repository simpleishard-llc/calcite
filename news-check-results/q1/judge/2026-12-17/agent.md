# Judge — news q1 texastribune-texas-population-growth-slowest-since-1988, 2026-12-17

**Question/claim:** Texas Tribune (Dec 17, 2026): Texas grew about 0.6% (+188,429 to 31.9 million), the slowest since 1988, as net international migration turned negative (-26,836). Fact-check the piece and grade it on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers (and the expert report) for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; Vintage 2025 as context. Census V2026 not reached. | Census V2026 release CB26-206, NST-EST2026-COMP.xlsx, NST-EST2026-ALLDATA.csv, 1980-1990 intercensal table; warehouse census.pep_components_of_change (ends at 2025) for context | Vintage 2025 ALLDATA CSV only. V2026 not reached. |
| Vintage / window | V2025 context; 2026 unverified | V2026 (Jul 2025 to Jul 2026), plus 1980s series | V2025 context; 2026 unverified |
| Headline figures | Arithmetic check only (188,429 / 31.7M = 0.59%) | 188,429; 31,931,417; 0.59%; NIM -26,836; CA -59,737; natural 151,800; domestic 63,990 vs 75,311 | Same arithmetic check; sum 188,954 vs 188,429 |
| Overall Pinocchio grade | 0 (provisional, large caveat) | 0 | 0-1 (low confidence) |
| Claims graded | 9 rows (8 "not checkable" or "consistent", 1 framing) | 11 claims in claims.json (9 true, 2 mostly true) | 8 claims, all "not checkable" or plausible |
| Verdict on central claim ("slowest since 1988") | Not checkable | True: 0.59% vs 1987-88 0.27%; 1988-89 0.84% | Not checkable |
| Visual | none | report.html and dashboard.png | agent-report.html and agent-dashboard.png |

## Verification

Central claim checked against the Census press release (census.gov/newsroom/press-releases/2026/net-international-migration-historic-low.html, fetched via WebFetch). It states Texas grew by 188,429 people, from 31,742,988 to 31,931,417, the largest numeric gain of any state, at a growth rate of 0.6%. It also says Texas grew "over three times faster (2.0% compared to 0.6%)" in 2024. This confirms the 188,429, 31.9 million and 0.6% figures that askamerica verified. The page gave no Texas-specific NIM figure, so -26,836, the California -59,737 ranking and the "since 1988" series are supported only by askamerica's reading of NST-EST2026-COMP and the 1980-1990 table. I could not re-fetch those files. They are consistent with the press release and internally consistent (151,800 + 63,990 - 26,836 = 188,954; residual -525, which all three arms noted). Open item for the orchestrator: confirm the 1987-88 0.27% and 1988-89 0.84% rates and the California -59,737 value against the Census tables.

The askamerica figures match the primary source where I could check them. The everyman and expert arms never reached V2026, so they graded nothing true or false on the key figures. That is correct calibration, but it leaves the article's central claim unchecked.

Prior-year domestic migration: article says 75,311. Expert flagged that V2025 published 67,299 and raised it as a possible discrepancy. askamerica found the same 67,299 in the warehouse and resolved it by reading 75,311 in V2026 ALLDATA (Census revises the series). The expert flag was reasonable but unresolved.

Everyman's remark that the 0.6% versus 1.2% comparison mixes vintages is sound. askamerica made the same point for the 1980s series.

claims.json versus report.html: report.html states "Rating: 0 Pinocchios"; agent.md states "Rating: 0 Pinocchios". No mismatch. claims.json holds 11 claims; report.html lists them with 9 true and 2 mostly true (COVID-era growth; crackdown causal link). Claim 4 ("slowest since the 1980s") duplicates claim 3 in substance.

Stale or wrong-table check: the warehouse table census.pep_components_of_change ends at data year 2025 and carries the older vintage, so askamerica correctly used it only for context and went to the Census files for 2026. No wrong-table pick.

## Ranking rationale

1. askamerica. It reached the primary Census V2026 files, graded every numeric claim with exact matches, tested "since 1988" against the 1980s series, ranked all states for the "second-largest loss" claim, and separated the causal framing from the data. Its two "mostly true" grades are well reasoned. It also checked the article's three links. The 0 Pinocchio grade is supported by my check of the press release.
2. expert. It stated plainly that the V2026 figures were not checkable and gave a low-confidence 0-1 grade. It noticed the 67,299 versus 75,311 gap and the residual. Its calibration is a little tighter than everyman's, but it checked nothing about the central claim.
3. everyman. Same failure to reach V2026. It gave a firm "0 Pinocchios" label with a caveat, which is slightly less calibrated than expert's 0-1 low-confidence grade. Its context (national NIM 2.7M to 1.3M) is useful but unsourced to a 2026 table.

What would change the ranking: if the 1980s rates or the California -59,737 figure that askamerica reports prove wrong against the Census tables, askamerica's lead narrows. The expert and everyman order is close and could swap on taste.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica followed `fact-check-a-news-article` (served at seq 2 of calls.jsonl). It correctly recognised that the warehouse vintage was older than the article and went to primary Census files. The recipe `first-print-revision-rate-from-vintage-tables` covers the vintage-revision point (V2025 67,299 versus V2026 75,311). Neither unaided arm did anything askamerica did not reach.

askamerica is #1, so no loss classification applies. One minor note: the warehouse has no V2026 vintage yet, which is a freshness gap on release day, not a defect.

Proposed resolution: d — askamerica ranked first; no actionable cause.

## Corpus gaps stated

- "The warehouse table census.pep_components_of_change ends at data year 2025, so it could only check prior-year context." (agent.md). Reason: V2026 not loaded on release day.
- report.html verdict key lists "Stale vintage: Cites a release this corpus has not loaded", but no claim was graded with it.
- No claim was graded "not checkable here" by askamerica.
