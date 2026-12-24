# Judge — news q8 Canary Media, local restrictions on solar and wind, 2026-12-23

**Question/claim:** Fact-check https://www.canarymedia.com/articles/clean-energy/local-solar-wind-development-bans-rural

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers (and expert's report) finds no mention of "askamerica". Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Flourish chart data, EPA eGRID 2023, EIA, web pages | EIA plant and national tables, USDA county codes, Sabin download | Sabin download, eGRID 2023, EIA-923 2025 via PUDL, Census delineations |
| 2025 rural share | "unknown from this analysis" | 62.8% (2023: 65.8%) | 62.7% (chart is 175 TWh short of 2025) |
| Restriction counts | not recounted | 696 in effect, about 762 adopted | 696, 762, 888 all years |
| 55% rural localities | not checkable | unsupported (join not run) | counties 54.9%, localities 50.7% |
| Claims graded | 22 rows plus 6 quotes | 22 | 35 |
| Grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Central claim | broad story holds; 66% is 2023 data | core holds; 66% partially false | trend real; 66% false as to year |
| Visual | none | dashboard, two tiles and three charts | dashboard, eight tiles and four panels |

askamerica rating check: `report.html` prints no engine-computed Pinocchio number. The "one Pinocchio" line is the agent's own summary, and it matches `agent.md`. The engine's computed scores are Honesty 86/100 and Bias +27/100 on the author's claims. The report title says "1 claim could not be confirmed", but `claims.json` has three "unsupported" verdicts and one "not checkable here". `agent.md` notes that the headline undercounts.

## Verification

- **Generation data year.** EIA (todayinenergy 67367) gives 2025 wind of about 464 TWh and utility-scale solar of about 296 TWh, about 760 TWh together. The article's chart, per all three arms, totals 584.7 TWh. It cannot be 2025 data. This supports all three verdicts on the 66% figure.
- **2025 share.** askamerica's 62.8% (warehouse) and expert's 62.7% (EIA-923 via PUDL) were reached separately and agree. everyman did not compute it.
- **Restriction trend.** pv magazine on the Sabin report gives 888 restrictions (865 local, 23 state) and new adoptions of 165, 112 and at least 70 for 2023-2025. This agrees with expert's all-adopted series. askamerica's 150, 103, 70 is the in-effect series, which expert also reports. Not a conflict. Michigan 13, 8, 6 (askamerica) against 15, 9, 6 (expert) appears to be the same basis difference.
- **New York.** Search results (court decisions, law-firm notes) confirm that Executive Law 94-c, enacted 2020, let the state set aside unreasonably burdensome local laws. All three arms are right.
- **Not checked by me:** the 696 and 762 counts and the rural-county split come from the Sabin download, which I did not reopen. Two arms agree on 696 and 762.
- No fabricated number found.
- **Calibration.**
  - the 55% figure was testable from the Sabin download plus county codes. askamerica says it did not run that join, so its "unsupported" reflects an unrun test, not absent evidence. The `fact-check-a-news-article` recipe reserves "not checkable here" for opinions and personal attacks, so the label itself followed instructions.
  - askamerica graded two Webb interview quotes "true" on substance while saying the wording rests on the article.
  - everyman marked the 58% surge, the Illinois and Michigan decline and the New York trend "not checkable here", although the data was public and both other arms used it.
- **Coverage.** askamerica's `claims.json` has no entry for the headline, the subheading or the misinformation-growth claim.
- **Side defect in the askamerica run:** `describe_table` on `energy.eia_plant_generation` failed because its column metadata is missing (calls.jsonl seq 29). The agent recovered with a one-row select. Worth a check by the orchestrator. It did not affect the ranking.

## Ranking rationale

1. **expert.** Correct on the data year and on New York. It is the only arm that tested the 55% figure and showed that it matches counties, not localities. It is the only arm that compared Michigan's 60% fall with the same fall in all other states, which shows that the article's before-and-after reading says nothing about the laws. It also has the widest coverage. Its "Wrong unit" call on 55% rests on a reconstruction of Canary's method, which it says.
2. **askamerica.** Correct central verdict, with its own 2025 figure and its own counts for "nearly 700", the 58% surge, the slowdown and the state trends. That is much more primary evidence than everyman. Its weaknesses are real: the 55% figure left untested, "gradual decline" graded mostly true with no comparison to other states, "not materially misleading" for a chart labelled 2025 that shows 2023 data, and a 1 Pinocchio grade that is lenient next to that. It does not say the chart is about 175 TWh short.
3. **everyman.** It did some things better than askamerica: it said in plain words that 64% of solar on the article's own chart is non-rural, showed that a tract-based definition moves rural solar to 75%, named SEIA as a trade group, and gave a 2 Pinocchio grade that matches expert. It still ranks last because it did not measure the 2025 share and left the trend claims unchecked. It also disclosed that it read the article only as extracts.

**What would change the ranking:** askamerica would rank level with or above expert if it had run the county join for the 55% figure and compared the reform states with all others. everyman would pass askamerica if askamerica's 2025 share or Sabin counts failed a re-run.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Reform-state comparison (expert only).** For "X declined since the law passed", compute the same change for all other units over the same years before grading. I searched the `fact-check-a-news-article` body for before-and-after and comparison-group wording and found none. Broaden that recipe and cross-reference `assignment-change-natural-experiment`, which already asks for before-and-after change against unchanged units, but is written for causal questions, not for grading an article's claim. `use-adjacent-cross-state-county-pairs-for-state-policy-effects` covers a heavier causal design, not this quick screen. Method here: the same year-by-state counts for reform states and all other states; for warehouse topics, one query grouped by state group and year.
- **Chart label against national total (all three, expert most fully).** When a chart claims a year, compare its column totals with the national totals for that year (`energy.eia_electricity_generation`, national, sector 99). askamerica reached the data but did not state the gap.
- **Outlet's own analysis.** When the outlet names its data and method and the data can be downloaded, recompute the figure before grading it "unsupported". This belongs in the same recipe.
- **55% join.** The warehouse has `geo.rural_urban_continuum` but no table of local restrictions. askamerica filed a sourcing request for the Sabin database. With that table the test is one join.

Cause of not ranking first: the decisive misses could be worked from data the arm had already downloaded, namely the state counts for the comparison. The missing Sabin table made the 55% join harder but is already requested.

Proposed resolution: b — broaden `fact-check-a-news-article` so that a "declined since the reform" claim is compared with the change in all other states over the same years before it is graded.

## Corpus gaps stated

- "The warehouse has no table of local siting restrictions. Those counts come from the Sabin Center's download. A data request for it has been sent."
- 55% rural localities, unsupported: "Canary's own analysis. We did not match the restriction list to county classes, so the figure is neither confirmed nor contradicted."
- Developer input into the criteria, unsupported: "The 2026 report PDF returned 403. The about page does not say this. The 2021 edition cites a developer view on setback limits but describes no consultation."
- Laeser's causal explanation, unsupported: "No test linking development levels to restrictions was found or run."
- Laeser on trade-offs, not checkable here: "This is a personal judgment about how to hold a public conversation, which no evidence can test."
