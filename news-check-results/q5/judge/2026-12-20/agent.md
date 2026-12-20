# Judge — news q5 axios-raleigh-building-permits-triangle (Axios Raleigh, 2026-12-17), 2026-12-20

**Question/claim:** Fact-check "Where building permits grew across the Triangle in 2026" (Axios Raleigh, 2026-12-17). Central claim: Raleigh-metro permits rose 6.7% to 16,173 through October versus the same period in 2025.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). A grep for "askamerica" in the everyman and expert answers (agent.md and agent-report.html) found no hit. No unaided arm cites askamerica.ai.

Access: the article returned HTTP 403 to all three arms. No arm found a readable copy. The expert's scratch file axios.html is a Cloudflare "Just a moment" challenge page. askamerica also tried /amp/ and found no syndicated copy. All three worked from headline and search-summary figures. Coverage is limited for every arm to the figures in that summary. Only the expert flagged a claim (the east/south single-family shift) that the others did not list.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Census BPS county YTD files (Oct 2026, Oct 2025); FRED side check | Same Census files; warehouse annual table `housing_permits_by_county` for context only | Same Census files |
| Window | Jan–Oct 2026 vs Jan–Oct 2025 | Same | Same |
| Pinocchio grade | 0 (provisional) | 0 (provisional) | 0 |
| Claims graded | 7 rows (6 data claims graded true, 1 generic caveat not checkable) | 7 (6 true, 1 not checkable) | 9 numeric claims, all matched; plus context items |
| Central claim verdict | True: 16,173 vs 15,154, +6.7% | True: same figures | True: same figures |
| Headline figures | Orange 728 (+89.6%), Granville 431 (+100.5%), Chatham 476 (+1.9%), Person 99 (−20.2%), Wake +9.5%, Durham +27.7% | Same, plus Johnston −10.1%, metro multifamily +947 of +1,019 (about 93%) | Same, plus Durham-Chapel Hill MSA 6,970 vs 5,412 (+28.8%), Johnston −10.1%, Durham single-family −23.1%, 120 imputed Orange units |
| Visual | None | `dashboard.png` and `report.html` | `agent-dashboard.png` and `agent-report.html` |

The engine put a "Provisional rating: 0 Pinocchios" line in the `report.html` summary paragraph. It matches the 0 Pinocchios in `agent.md`. No mismatch. (There is no separate structured Pinocchio line; treated as engine behaviour per the note.)

## Verification

I downloaded the two Census files (co2610y.txt, co2510y.txt) and summed 1-unit, 2-unit, 3-4-unit and 5+-unit units per county.

- Wake 13,061 + Johnston 2,323 + Franklin 789 = 16,173 (2026). Wake 11,924 + Johnston 2,585 + Franklin 645 = 15,154 (2025). Change +6.72%. This supports the central claim in all three arms.
- Orange 728 vs 384 (+89.6%). Granville 431 vs 215 (+100.5%). Chatham 476 vs 467 (+1.9%). Person 99 vs 124 (−20.2%). All match.
- Wake 13,061 vs 11,924 (+9.5%). Durham 5,667 vs 4,437 (+27.7%). Both match everyman and askamerica.
- Expert's Durham-Chapel Hill figure: 5,667 + 728 + 476 + 99 = 6,970; 4,437 + 384 + 467 + 124 = 5,412; +28.8%. Correct.
- Expert's Durham single-family: 1,967 vs 2,558 = −23.1%. Correct. Expert's imputed Orange units: (334 − 257) + (392 − 351) + 2 = 120. Correct.
- Wake 5+ units 5,861 vs 4,478 and Orange 5+ 392 vs 130 (everyman): match.
- No figure in any arm failed a substring check against the Census files.
- everyman's FRED side note (about 15,788 vs 15,332, +3.0%) is not reconciled with the county-file sum. The arm says so and offers possible causes. I did not check FRED. It is an open item but not a graded claim.
- everyman cites an Axios Dec. 7 piece (apartment openings down 66.1% to 3,278 units). I did not check this. askamerica fetched that URL (call 13) but says it did not read its claims.
- askamerica's "Durham annual units 2,905 (2024) to 4,772 (2025)" comes from the warehouse query (call 12, `housing.housing_permits_by_county`). I cannot query the warehouse. Open item for the orchestrator.
- askamerica's agent.md names the table `housing.building_permits` as "annual and ends in 2025." The query it ran used `housing.housing_permits_by_county`, the county rollup of that table. `claims.json` lists `housing.building_permits (annual only)` as the claim-1 table, but no figure for claim 1 came from it. Minor mislabel.
- askamerica did not retrieve the 2025 Chatham base (467), though the co2510y.txt data it fetched held it. It graded Chatham "true" on the level alone. everyman and expert computed the percent.

The primary-source check supports all three arms' verdict on the central claim: true, 0 Pinocchios, with limited coverage because the article text was unreadable. No arm graded a claim true or false where no evidence was possible. The expert caught a claim the others did not list (east/south single-family shift, graded "partly supported" with Johnston +4.8%, Franklin +22.3%, Granville +18.6%, which I did not recompute). The headline "grew" hides Johnston −10.1% and Person −20.2%: askamerica and expert stated Johnston; everyman did not.

## Ranking rationale

1. **expert.** Same verdict and exact numbers. It recomputed the full set, split single-family and multifamily at metro level, and found the claim the others did not list. It added checked context a reader needs: small bases, Granville with zero 2025 multifamily, 120 imputed Orange units, Durham single-family −23.1%, Johnston −10.1%. It labelled confidence: high on numbers, medium on completeness. Short and calibrated.
2. **askamerica.** Same verdict and numbers. It quantified the metro multifamily share (about 93% of the gain) and flagged Johnston −10.1% as extra context. It stated plainly that the warehouse table is annual and cannot test Jan–Oct 2026, and it said what it did not read. It lost ground for not computing the Chatham 2025 base, for the table-name mislabel in the claims file, and for adding fewer checks than expert (no imputation, no single-family county split). It did not use the warehouse for the claims.
3. **everyman.** Same verdict and numbers. It computed every county base including Chatham. It gave only a Wake-level multifamily breakdown rather than the metro split, did not mention Johnston's decline, and added an unresolved FRED discrepancy. The Dec. 7 context point is useful but unchecked by me.

The gaps between 2 and 3 are small. A reader could place them the other way on the strength of everyman's Chatham base.

**What would change the ranking:** a readable copy of the article showing a claim (a quote, a county-level comparison) that one arm checked and others did not; a warehouse check showing the Durham annual figures (2,905 and 4,772) are wrong, which would drop askamerica; or a finding that expert's "partly supported" call on the east/south shift is wrong.

## Severity invariant

No flag. askamerica ranks above everyman, narrowly.

## Recipe check

- The recipe `fact-check-a-news-article` exists and was served (call 2). The arm followed the Census-first method from it.
- Worth teaching from expert: report imputed versus reported units (the Census "rep" columns), and break single-family and multifamily out at county level, since both change how big percentage gains read. Worth teaching from everyman and expert: compute the prior-year base for every percentage claim (askamerica skipped Chatham). The existing recipe should be broadened with these two points.
- Warehouse-native method: for annual context use `housing.housing_permits_by_county` (columns `total_units`, `single_family_units`, `multifamily_units`). For Jan–Oct 2026 the warehouse has no year-to-date or monthly county permit series, so the claim check needs the Census county YTD files.
- askamerica is not #1. Cause: the warehouse holds county permits only as annual rollups through 2025, so the central claim cannot be tested there. Askamerica did the same web check as the others.

Proposed resolution: a — the warehouse lacks a monthly or year-to-date county building-permits table (Census BPS county YTD files), so the 2026 claim could only be checked from the web.

## Corpus gaps stated

- askamerica agent.md: "AskAmerica's housing.building_permits table is annual and ends in 2025, so it cannot test January-October 2026."
- askamerica claim 7 ("An approved permit doesn't guarantee a project gets built"): "not checkable here" — "A generic caveat, not a measurable statement of fact."
- askamerica: "I did not see its wording on Wake, Durham or Johnston counties, and I did not read the Dec. 7 RentCafe apartment-openings claims." (article text blocked, not a warehouse gap)
- askamerica claim 3 (Chatham): "the 2025 base (implied 467) was not retrieved, so the 1.9% is consistent but not recomputed."
