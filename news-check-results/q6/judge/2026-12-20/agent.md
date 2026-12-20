# Judge — news q6 crosstown-la-traffic-deaths-exceed-homicides (LAist / Crosstown, 2026-12-14), 2026-12-20

**Question/claim:** Fact-check the LAist republication of Crosstown: LA traffic deaths (293 in 2026, up 14%) will exceed murders (190 through Nov. 24, down nearly 12%) for the fourth year in a row.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). Grep of the everyman and expert answers for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only. Article text not read (summary only). MyNewsLA for homicides. | Warehouse (FARS `transport.fatal_crashes`, FBI Return A `crime.cde_reta`) plus read of Crosstown, KTLA, the 130-page Vision Zero PDF | Web, LAPD open data (ends Mar 2025), KPMG PDF, Crosstown archive |
| Window | 2026 YTD; 2022-2024 from warehouse | 2022-2024 warehouse series; 2025-26 from press | 2023-24 from Crosstown; 2025-26 unverified |
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 13 rows, 9 marked "not checkable" | 13, 1 "unsupported" | 11 rows plus one quote, 5 "not checkable" |
| Central verdict | "Plausible", directionally right | True. Streak starts 2023 (341 vs 324; 308 vs 245); 2022 murders were higher (356 vs 387) | "Plausible", corroborated by KTLA only, not verified from primary data |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

- Central claim. I fetched KTLA's copy of the Crosstown analysis: it gives 293 traffic deaths (+14%), 190 homicides through Nov. 24 (nearly 12% lower), and "fourth consecutive year". LAPD's 2026 figures are not published in an open dataset, so no agency table confirms 2026. The warehouse series for 2023 and 2024 is primary (FARS, FBI Return A) and supports the streak. Only askamerica produced that evidence. It also showed 2022 had more murders (387) than traffic deaths (356), so the streak begins in 2023. That fits "fourth year" for 2023-2026.
- Murder decline. askamerica computed Return A Jan-Nov 2025 205 vs 2026 197, about -4%, against the article's "nearly 12%". The implied 2025 base is about 216 (my KTLA read agrees). Neither other arm found this. everyman cited MyNewsLA: 189 vs 212, -10.8%, which is close to the article and conflicts with Return A. This is an open item: the orchestrator should check the Return A 2025 months with a live query.
- Sepulveda/Roscoe. I fetched Crosstown Oct 15 2025: Slauson/Figueroa is first with 66 serious collisions; Sepulveda/Roscoe has 65. The article says Sepulveda/Roscoe was "the top one". expert flagged this correctly. askamerica graded it "true" and recorded 65 collisions without noticing it ranked second. This is an askamerica miss.
- Vision Zero report. expert says the evaluation is a KPMG report dated Dec 1 2023 that recommended relaunching the program. askamerica read the same 130-page PDF, noted the 125-page claim is off and "effectively ended" is a gloss, and cited the April 2025 relaunch recommendations. Both reach nearly the same conclusion. expert's "Not supported" for "last year" is harsher than the evidence needs, because the city released its report in April 2025.
- 345 in 2023. expert caught an inconsistency with Crosstown's Jan 2025 headline of 337. askamerica gave "mostly true" with FARS 341 and Fehr & Peers 336, and did not note the 337.
- 78th hit-and-run death: everyman "not checkable", askamerica "unsupported" (single source), expert did not list it. Calibrated.
- askamerica "true" verdicts for 151 pedestrians, 19 DUI, 18 cyclists and the hit-and-run counts rest on KTLA repeating Crosstown. askamerica states this in its framing section ("fidelity, not independent confirmation"), but "true" overstates what a copy shows. expert and everyman called the same items "not checkable". expert's calibration is better on those rows.
- Engine rating vs agent.md: report.html says "Rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch. claims.json holds 13 claims, 1 central.
- Pedestrian context (2026 YTD 151 is below 2023-24 full years) is a useful addition only askamerica made.

## Ranking rationale

1. askamerica. Only arm with primary data for the central claim (FARS and Return A, 2022-2024). It found the 12% vs 4% discrepancy, read the primary PDF, and marked one claim unsupported. Weaknesses: the Sepulveda/Roscoe error, "true" on press-copy numbers, and no 337/345 check.
2. expert. Best calibration, found the Sepulveda ranking error and the 337/345 conflict, and checked LAPD open-data end dates (collision data ends 2025-03-08, so ">19 months" is understated). But it could not verify the central claim and left the 190 and 12% figures "not checkable" although a warehouse series exists.
3. everyman. Never read the article text, so it graded a summary. It checked the homicide figure with a news outlet and the Vision Zero audit. Nine of 13 rows are "not checkable", and it adds no primary-source check of the central claim.

What would change the ranking: if a live query shows Return A is wrong for LAPD 2025 (so the -4% finding is a data defect), askamerica's best differentiator drops and expert could rank first, since it also caught the Sepulveda ranking error that askamerica missed.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- everyman: nothing worth teaching.
- expert: two patterns askamerica did not use. (1) Check each ranked claim ("the top one") against the cited source's own list order, not only the count. (2) Cross-check a quoted prior-year total against the same outlet's earlier headline (337 vs 345). Both fit `fact-check-a-news-article`, which askamerica was served (calls.jsonl seq 1-2). They are checking-discipline points, not new data paths.
- askamerica did well: used FARS and Return A for the multi-year series, read the primary PDF, flagged a rate discrepancy, and marked a single-source claim unsupported. Warehouse-native method for rankings: `crime.cde_reta` and `transport.fatal_crashes` already used. Related recipe: `crime-series-reporting-coverage-instability`.
- askamerica is #1, so no cause classification is needed beyond the note below.

Proposed resolution: b — add to `fact-check-a-news-article` a step to re-read ordinal claims ("top", "most", "first") against the cited source's ranked list, and to grade press-copy-only figures "single source, not independently confirmed" rather than "true".

## Corpus gaps stated

- "The 2026 traffic count is not in the warehouse. FARS ends in 2024." (reason: FARS lag).
- 78th hit-and-run death: "unsupported" — "the warehouse (FARS ends 2024) has no 2026 hit-and-run deaths (search_catalog 'Los Angeles hit-and-run fatalities 2026' returned FARS only)".
- Traffic +14%: "Year-to-date 2026 data are not in the warehouse (FARS ends 2024)."
- DUI 19 vs 6: "not in warehouse for 2026."
- Limits section: "Return A months for 2026 may be incomplete or revised."
- LAPD traffic collision data: catalog search "LAPD traffic collision data" run (seq 19); no table named in the answer.
