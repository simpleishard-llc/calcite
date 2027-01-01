# Judge — news q2, 2027-01-01

**Question/claim:** Fact-check FOX 9, "Twin Cities experienced warmest year on record in 2026" (Dec. 31, 2026). Extract and verify every claim, grade the piece 0-4 Pinocchios, and flag misleading framing. Article: https://www.fox9.com/news/minnesota-weather-twin-cities-experienced-warmest-year-record-2026

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. Neither unaided arm mentions AskAmerica or cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | ACIS station MSPthr, Minnesota DNR, CPC | weather.threadex_daily (same MSPthr record), daily normals, Drought Monitor, state rainfall, DNR, MPR | ACIS, NWS climate report, airport observations, Drought Monitor, NCEI, CPC, DNR, article graphics |
| Window | Says through Dec. 30; its means include Dec. 31 | Through Dec. 30, labelled | Through Dec. 31 |
| 2026 mean | 51.18 F | 51.24 F | 51.18 F |
| Central claim | True | True | True |
| Pinocchios | 1 | 1 | 1 |
| Claims graded | About 30 table rows, one marked not a checkable fact | 30 | 32 (27 text, 5 graphics) |
| Snow record "more than 100 years" | False (98) | Partially false (98) | False (98) |
| Late March near 80 "a couple of times" | Overstated (once) | Partially false (once) | False (once) |
| "Worsening drought" for much of the rest of the year | True; no mention of recovery | True; notes easing from November | Misleading: 80% of the state to 6% |
| El Nino and warming | Plausible; no attribution study found | True | Unproven; weak for fall |
| Article graphics | Not checkable | Not checked | Checked; three departures graded wrong |
| Visual | None | Four-panel board | Large board, seven chart panels and a scorecard |

## Verification

**Central claim.** I queried ACIS MSPthr. Annual means: 2026 51.18, 2024 50.92, 1931 50.88, 2012 50.85. The claim is true, and all three arms are right.

**51.24 against 51.18.** Both are correct for their windows. Dec. 31 averaged 30.0 F, which takes 51.24 through Dec. 30 down to 51.18 for the full year. askamerica states its cutoff. Its board shows "+0.32 F over 2024", which sets a 364-day mean beside a full year. The full-year margin is 0.26. The rank does not change.

**everyman's window label is wrong.** It says it had no complete Dec. 31 values, and labels December "through Dec. 30". Its 51.18 and 31.87 are the full-period values. Through Dec. 30, December averaged 31.93. The numbers are right and the caveat is wrong.

**Snow record.** The DNR page gives Dec. 3, 1928 for measurable snow and Nov. 21, 1953 for a trace, with records from fall 1884. All three arms match.

**Drought.** The US Drought Monitor file for Minnesota shows D1 27.26 and D2 47.90 on Sept. 1. On Nov. 10 they were 7.02 and 0.34, and on Dec. 29 they were 5.89 and 0.09. These columns are exclusive bands. The drought largely ended by early November. This supports expert's "misleading" on the "much of the rest of the year" wording. askamerica held the same pattern for Hennepin County and wrote it in its reason, but graded the claim "true" and set misleading framing to "does not apply". everyman cited only the August peak.

**Monthly departures.** ACIS gives December +9.87 F and +0.24 in. That matches expert's corrected values. I could not open the FOX 9 graphics, so the printed +9.7, +0.31 and -6.22 rest on expert's reading.

**February departure.** ACIS gives +6.36 F. everyman and expert show +6.4. askamerica's board shows +6.2. The likely cause is a Feb. 29 row in the averaged daily normals; its query has no filter for it. The sign and verdict are unaffected. Open item: confirm with a live query of weather.climate_normals_daily_1991_2020 for USW00014922.

**El Nino.** Expert's correlations (-0.13 for fall, +0.34 for December) were not recomputed here. askamerica's "true" on a causal claim is firmer than its source, which says "probably". The article does hedge.

**Statewide August rain.** askamerica and expert both give 2.03 in, 14th driest of 132. everyman relied on the DNR's "likely" wording.

**Engine rating.** `report.html` says 1 Pinocchio, with 27 true, 1 mostly true and 2 partially false. `agent.md` says 1 Pinocchio. No mismatch.

No fabricated numbers found. No stale table picks found.

## Ranking rationale

1. **expert.** Right on the central claim and both text errors. It is the only arm to grade the drought wording correctly and the only one to read the graphics. It used complete-year data. It tested the El Nino claim and stated the limits. Its "wrong" label on the December graphic is strict, since the story ran before the month ended.
2. **askamerica.** Same core findings, each tied to a table and query. It confirmed the February records and statewide August rank from data. It reported the November easing. It loses ground for grading the drought line "true" against its own evidence, for skipping the graphics, and for a "true" on the causal claim.
3. **everyman.** Close behind. It called the snow error plainly false, flagged the warm days after Christmas, and was better calibrated on El Nino. It missed the drought recovery entirely, relied on a search summary for the Feb. 13 record, mislabelled its data window, and gave no visual.

**What would change the ranking.** The gap between second and third is small. If the drought wording were ignored, everyman's El Nino grading could put it level with askamerica. askamerica could challenge for first by grading the drought line on the full weekly series and reading the graphics.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Persistence wording.** Expert tested "worsening" over the whole period the phrase covers. askamerica had weekly data to December and still graded on the summer rise. `fact-check-a-news-article` step 4 says to test a trend across every period the phrase spans, but names only streak and "lowest since" wording. `fact-check-record-rank-and-trend-claims` does not mention drought or a condition that reverses. Broaden the second one.
- **Warehouse method.** For "worsening", "persistent" or "much of the rest of the year", query weather.drought_monitor_weekly by state_abbr and week_date, from before the onset to the latest week. Sum d1_pct through d4_pct for area in drought, because the bands are exclusive. Weight counties by land area for a state figure. Report the start, peak and latest week. If the condition reversed inside the period named, grade no higher than "mostly true" and record the omission in `misleading_framing`.
- **Graphics.** `station-warmth-rank-and-departure-from-current-normals` step 5 already says to read embedded charts. askamerica said the images were not readable. I found no image-reading path in a keyword search of the engine source, so this is a secondary tool limit.
- **Normals.** The same recipe could add: exclude Feb. 29 when averaging daily normals for a non-leap year.

Cause class: (b). The data was loaded and queried; the grading step was missing.

Proposed resolution: b — broaden `fact-check-record-rank-and-trend-claims` so that wording about a lasting or worsening condition is tested on the full weekly or monthly series through the latest row, and a reversal inside the named period lowers the grade and goes in `misleading_framing`.

## Corpus gaps stated

- "Dec 31 was not loaded." (all 2026 values preliminary)
- "The two FOX 9 monthly chart images were not readable and were not checked."
- "Editorial judgments ("most remarkable", "far more impactful", "ironically") were not graded."
- "No DNR page read here states the annual ranking; it rests on the station computation and MPR News."

It stated no missing table, and the engine report shows 0 claims not gradable. One gap it did not state: the 81 F dew point was checked only on the DNR page. weather.asos_observations covers 15 stations and its table comment does not list MSP.
