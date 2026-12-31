# Judge — news q10, 2026-12-30

**Question/claim:** Fact-check the Daily Yonder article "Quality of Care for Rural Communities With High Disability Rates Is Lacking, Research Shows" (Dec. 29, 2026). Extract every claim and quote, verify against primary sources, and grade 0-4 Pinocchios. Article: https://dailyyonder.com/quality-of-care-for-rural-communities-with-high-disability-rates-is-lacking-research-shows/2026/12/29/

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim. A search of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | expert | everyman | askamerica |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 28 | 31 numbered, plus the photo | 26 in `claims.json` |
| Central claim | Holds | Holds | Holds (true) |
| Main data | UMN brief, including Figure 3; own rebuild from CHR 2024, ACS B18101 and USDA codes | UMN brief, all 24 figure values | UMN brief text; warehouse ACS disability, SAIPE, rural-urban codes, CDC PLACES |
| Vintage | 2021 Medicare measures, stated | 2021, stated | 2021, stated |
| 3,194 as "lowest-disability urban" | False; correct value 2,417 | False; correct value 2,417 | False; 2,417 offered only as "if" |
| "Rural poorer on all three measures" | Misleading: rural stays lower in 3 of 4 quartiles | Overstated: same finding | Mostly true: "few significant differences" |
| 834 vs 693.4 deaths | False label; 2019 all-cause | Numbers real, description wrong | Partially false; 2019 all-cause |
| 2.6 times link | Wrong study linked | Wrong study linked | Wrong study linked |
| Brookings quotation | Spliced | Rearranged | Spliced, partially false |
| Visual | Dashboard with 6 charts and 8 tiles | None (tables only) | Dashboard with 3 charts |

## Verification

**Central claim, checked against the UMN brief (October 2026).** The brief says rural counties with the highest disability prevalence had the lowest flu vaccination (32.8%), the lowest mammography (35.1%) and the highest hospitalization rate (3,429 per 100,000). All three arms' central verdict is supported.

**The 3,194 error.** Page 4 of the brief gives "3,429 per 100,000 vs. 3,194 per 100,000" for the highest quartile. Figure 3 shows urban quartile 1 at 2,417 and urban quartile 4 at 3,194. The article is wrong and all three arms say so. The gap is 42% (3,429 / 2,417), not 7%. Expert and everyman state 2,417 as fact. Askamerica says "the text does not assign it", which is true of the text but not of the chart in the same PDF.

**Rural versus urban hospital stays.** Figure 3 reads, rural / urban: 2,355 / 2,417, 2,717 / 2,744, 2,916 / 2,925, 3,429 / 3,194. Rural is lower, so better, in three of four quartiles. Expert and everyman are right. Askamerica's agent.md never says this. Its report notes only that the low end of the rural range is below the low end of the urban range. Its "mostly true" is too lenient, though the brief's own summary makes the same overstatement.

**Death rates.** CDC Data Brief 417 gives 834.0 rural and 693.4 urban for 2019, all causes. All three arms match.

**Brookings.** The page reads "Rural health outcomes are both a cause and a consequence of economic disadvantage." and "Poor health outcomes and limited economic opportunity form a self-reinforcing cycle in many rural communities." All three arms caught the splice. The page names neither Heitkamp nor Sununu, as the arms report.

**Subheadline.** The deck speaks of "metrics of care for residents with disabilities". The measures cover all fee-for-service Medicare enrollees in a county. Only everyman graded this line and called it misleading. The other two make the county-versus-person point without tying it to the deck.

**Expert's own calculations.** The claim that quartiles were cut separately is supported: the brief reports different average disability by quartile for rural and urban counties. I did not rerun the shared cut-off result (3,324 vs 3,292, p=0.28), the regressions or the p=0.25 result. Expert reports the last as a failure to reproduce the brief's p<0.001, which is suitably cautious.

**Askamerica rating match.** The engine's computed rating in `report.html` is Two Pinocchios. `agent.md` states 2 Pinocchios. No mismatch. In the judged session the engine refused a draft stating "One Pinocchio", and the arm corrected it.

**Askamerica warehouse figures.** Poverty of 19.8% and income of $48,627 for rural top-quartile counties need a live query to confirm. They agree in direction with expert's $49,141. The logged SQL divides `with_disability` by `total_population`, so it ranks counties on all-age disability. The study used residents 65 and older. The report table labels its column "Disability, all ages" and gives the study's 65-and-over basis elsewhere; `agent.md` does not mention the difference.

**Calibration.** Expert and everyman mark the interview quotes "not checkable" as spoken and test their content. Askamerica does the same in prose. It leaves the "striking" and "vicious cycle" quotes ungraded and out of `claims.json`.

No fabricated numbers found. No stale vintage found.

## Ranking rationale

1. **expert.** It gets every main error right, including the rural-urban reversal. It is the only arm that rebuilt the study from public county data. That work showed the top-quartile rural excess in hospital stays nearly vanishes with shared cut-offs. It also tested income and insurance as other explanations. Its table covers 28 items with a clear verdict on each.
2. **everyman.** It read all three figures, gave the full quartile table, and reached the same two key findings. It has the widest claim list and is the only arm to grade the subheadline. It names corrections the outlet could make. It did no independent rebuild and has no chart. It did not notice the separate quartile cuts.
3. **askamerica.** Its central verdict and grade are right, and it caught the main errors. It added an independent check that high-disability rural counties are the poorest group. But it did not read Figure 3. It hedged the corrected number and missed that rural counties did better in three of four quartiles. It graded that claim too kindly.

**What would change the ranking:** Askamerica would pass everyman if it had stated 2,417 as the quartile 1 value and reported the reversal, given its warehouse check and charts. Everyman would challenge expert only if expert's rebuild proved wrong.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: it worked from the brief's extracted text and did not get the values printed in the Figure 3 chart. It had no county table of the three measures to rebuild them from. The page 1 ranges (2,355-3,429 rural, 2,417-3,194 urban), with the statement that rates rose by quartile, were enough to place 2,417 in quartile 1. It drew that inference only as an "if" and did not commit to it. The page 1 ranges can show the rural-urban reversal for quartile 1 only. Quartiles 2 and 3 need the chart or the county data.

## Recipe check

- **Rebuild a cited county study and test its group cut-offs (expert).** This is the pattern most worth teaching. `fact-check-a-news-article` covers querying at the article's own grain. `does-relationship-survive-controlling-for` covers the income test, through `partial_correlation`. Neither can run on this story until the measures are loaded.
- **Read values printed only in a chart (everyman, expert).** Already covered. `fact-check-a-news-article` says: "When the study prints its values only as chart labels, open the chart or its data file before you grade a sentence that compares groups." Askamerica was served this recipe and did not get the chart values. No new recipe is needed. Open item: whether its `web_fetch` can show a chart inside a PDF.
- **Warehouse method once loaded:** join the County Health Rankings measures to `census.acs_disability` and `geo.rural_urban_continuum` on county FIPS. Use the 65-and-older disability share when the study does. Cut quartiles within rural and urban groups, then again with shared cut-offs, and compare the two.
- **Trap:** `with_disability / total_population` is an all-age share and does not match a 65-and-older study definition.

Classification: (a). The missing dataset is the 2024 County Health Rankings county measures for flu vaccination, mammography screening and preventable hospital stays. The judged session searched the catalog, listed the `health` tables and reported no match. An earlier same-day session in the same log queried `health.chr_premature_death_trends`, from the same source, and filed a sourcing report for the missing measures. The judged session filed none. With those columns it could have rebuilt the quartile values without the chart and tested the cut-offs as expert did. That is why this is (a) and not (b): the recipe rule exists, and the data is what is missing. I cannot query the warehouse, so the absence rests on its catalog searches. Open item for the orchestrator: confirm it.

Proposed resolution: a — load the County Health Rankings county measures for flu vaccination, mammography screening and preventable hospital stays into the `health` schema, so the study's quartile figures can be rebuilt and tested.

## Corpus gaps stated

- "The catalog search found no county table of Medicare flu vaccination, mammography or preventable stays, so those figures were checked against the brief itself."
- "CDC PLACES mammography (modeled, ages 50-74) is a proxy only."
- Sourcing report from an earlier same-day session in the same log, not the judged session: "County Health Rankings flu vaccination, mammography screening and preventable hospital stays by county are not loaded".
- Not a warehouse gap, but stated as uncheckable: "Whether the quotes were spoken as printed could not be checked." The Annals full text returned HTTP 403, so its wording is "unconfirmed".
