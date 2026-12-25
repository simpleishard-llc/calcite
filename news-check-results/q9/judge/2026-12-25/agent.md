# Judge — news q9 (FreightWaves: US rail traffic up 11.3%), 2026-12-25

**Question/claim:** Fact-check FreightWaves, "US Rail Traffic Up 11.3%: Coal and Intermodal Surprises".

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided answer cites askamerica.ai (no match for "askamerica" in the everyman or expert answer, or in expert's HTML report).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 3 Pinocchios (says it is between 2 and 3) | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 32 table rows | 28 | 35 |
| Central claim (11.3%) | True | True | True |
| Data used | AAR releases, STB data via USDA AgTransport, NS report, NWS, press | AAR, STB EP 724 (warehouse), UP, CSX and NS carrier reports, NWS, STB decision, press | AAR releases for five weeks, NS report, BNSF 2025 report, NWS, press |
| Ex-coal carload gain | 12.2% | 12.2% | 12.2% |
| Base-effect test | prior-year week down across the board; two-year changes | two-year changes; UP vs BNSF coal | against Dec 13 and Dec 6, 2025 |
| Intermodal record sentence | False | False | False |
| "Court-ordered" | False | Partially false | False |
| UP 73%, UP 13.1%, CSX | not checkable | True (14,519 vs 8,394; 83,597 vs 73,898; CSX +10.3%) | not checkable |
| BNSF 12.2% | not checkable | Unsupported | not checkable |
| Visual | none | three-panel board and HTML report | seven-panel board and HTML report |

askamerica engine rating vs stated grade: `report.html` shows Honesty 54/100 (mixed) and Bias +38/100 (somewhat biased) for the author's claims. The Pinocchio figure there is labelled "My rating: Two Pinocchios". It matches `agent.md`. The engine computes no Pinocchio score.

## Verification

**Central claim.** The AAR release for the week ending Dec 19, 2026 gives 542,076 units, up 11.3%; carloads 234,088 (+13.3%); intermodal 307,988 (+9.8%); North America 742,670 (+11.4%). I fetched it. This supports all three arms.

**Coal and "Other".** The AAR sheet gives coal 60,041 (+16.5%) and Other 10,037 (+869.8%). The Dec 20, 2025 sheet gives coal 51,534 and Other 1,044. Removing coal alone gives (234,088 - 60,041) / (206,674 - 51,534) = +12.2%, not 6.4%. All three arms are right that the summary bullet is false.

**Prior-year week.** The Dec 20, 2025 sheet shows total -7.0%, carloads -10.5%, chemicals -10.4%, intermodal -4.3%. everyman's statement is correct. askamerica's `agent.md` gives the two-year comparison for carloads and coal only. Its report and board also chart intermodal and total against 2024 and say the one-year jump is largely a comparison with a weak week. It does not state the base week's own declines.

**Wind.** The NWS page lists 101 mph at Rapid City, South Dakota, and 85 mph at 1 NE Echeta, Wyoming.
- everyman and askamerica read this correctly.
- expert says the NWS Basin-area readings are 74 mph (Gillette) and 71 mph (near Wright), and credits 85 mph only to a BNSF search excerpt. That misses the Echeta entry on the same page, and its chart panel F repeats the omission.
- askamerica adds "other reports cite Wyoming gusts up to 144 mph". The source it used places that gust in western Wyoming, with the derailment it describes near Cheyenne. Neither is the Powder River Basin, so the line is irrelevant to the claim.

**Coal drop by railroad.** everyman (USDA AgTransport) and askamerica (warehouse) got the same STB figures independently: UP 15,447 to 8,387, BNSF 24,502 to 22,442. No live query is needed for these.

**Carrier figures (open item).** My fetches of the UP and CSX files, and of one mirror for each, returned 403. I could not verify askamerica's 14,519 vs 8,394, 83,597 vs 73,898 or CSX +10.3%. They are not shown to be wrong: the two UP ratios reproduce the article's 73% and 13.1%, and the 8,394 base is within 7 cars of the STB figure. `calls.jsonl` logs the calls but not the page text. The first publish attempt refused an unread host and did not name the UP or CSX files; that they were read is my inference. The orchestrator should re-fetch the two cited files.

**Letters.** askamerica grades the "authorization and relevancy issues" bullet "mostly true". everyman and expert found no source for "relevancy" and graded it partly wrong or misleading. askamerica's own note covers the nine position changes but does not address "relevancy". "Court-ordered" is wrong outright, since a board is not a court; "partially false" is soft.

**BNSF grade.** askamerica grades BNSF 12.2% and "all four double-digit" as "unsupported" after failed fetches. The product rules call for that label, and it is not scored. The report still counts it in "11 fell short" and tags it "errs toward their own case", which reads a retrieval failure against the author. The other arms' "not checkable" is better calibrated here.

**Headline tone.** askamerica's title calls the piece "somewhat biased". The errors found look like summary slips, and no arm shows intent.

**Report text.** askamerica's report carries an internal "Data note" saying columns `pct` and `pct_vs_2024` were flagged `broken_field` because they hold negative percent changes. A negative percent change is valid. The first publish attempt refused the report until this diagnostic was mentioned.

**Unchecked.** expert's and askamerica's 2018 record figures, everyman's "October 2026 had the best week on record", and askamerica's Powder River Basin unit-train chart were not checked by me. No arm used a stale AAR vintage.

## Ranking rationale

**1. askamerica.** Central verdict correct. It is the only arm that graded the UP 73%, UP 13.1% and CSX figures, and it did so from carrier reports. It separated UP (-46%) from BNSF (-8%), ran the two-year comparison, and caught the weekly/annual mix-up, the 12.2% error, "top two" and "near-uniform double-digit". Faults: the 144 mph line, soft grades on "court-ordered" and "relevancy", "unsupported" for a fetch failure, and the diagnostic text in the report. The carrier figures carry the open item above.

**2. expert.** Widest claim list and clear separation of "false" from "not checkable". Its base-week test against Dec 13 is useful, and it alone raised AAR's later 14.36M figure for 2018 as a reason the record may already be matched. Faults: it misses the Echeta reading, has no two-year comparison, does not split the coal drop between BNSF and UP, and leaves three carrier figures open.

**3. everyman.** Strong on the base effect: it shows the whole prior-year week was weak and gives two-year changes. It reads the wind data correctly and has the UP/BNSF split. Faults: it has no row for "near-uniform double-digit gains", which both others caught; carrier figures open. Its 3 Pinocchios is the outlier for a piece whose totals are exact, though it states that the call is between 2 and 3.

askamerica against everyman: everyman has more table rows (32 to 28), including ones for "small other category" and Stephens' title. askamerica's coverage edge is narrower: UP 73%, UP 13.1%, CSX and "near-uniform double-digit". everyman's advantage is that it states the base week's own declines outright. askamerica's lead rests mostly on the three carrier figures, which I could not open.

**What would change the ranking.** If the UP or CSX files do not contain the figures askamerica quotes, it drops to last, because those would be "True" grades with no evidence. That would also make it a severity defect. expert and everyman are close: a claim-for-claim weighting that favoured the base-effect analysis and the Echeta reading would swap them.

## Severity invariant

No flag. askamerica ranks above everyman, subject to the open item on the carrier figures.

## Recipe check

- `fact-check-a-news-article` already requires the two-years-earlier comparison. askamerica followed it, and everyman and expert added no method it lacks in substance.
- One useful extension from everyman: read the base-period release's own year-earlier changes for every headline series, not only the series the article blames. That shows whether the base was weak across the board. It could be added to the same recipe's base-period step: open the release for the comparison week and record its change for each series the piece reports.
- No recipe matched by my keyword grep names `transport.rail_service_performance` for coal carloads. askamerica found and used it without one, so none is needed on this evidence.
- Tool behaviour worth a look, separate from the ranking: the `broken_field` diagnostic treats negative values in computed percent-change columns as out of domain, and publishing then forces a caveat about it into the reader-facing report.

askamerica is ranked first, so there is no loss to classify.

Proposed resolution: d — no loss to resolve; re-fetch the two carrier files, and consider the `broken_field` false positive on negative percent changes as a separate tool fix.

## Corpus gaps stated

- "The AAR, carrier, weather, merger-docket and 2018-record figures come from outside sources, not the warehouse." (`agent.md`, Evidence basis)
- "The warehouse verifies the 2025 base week, not the cause." (`report.html`)

The BNSF 12.2% "unsupported" grade is a failed web fetch ("weekly page was stale and the dated PDF URLs returned 404"), not a stated corpus gap.

## Orchestrator note: open item closed

Both carrier files were re-read through the engine's `web_fetch`. Union Pacific: coal 14,519 against 8,394 (73%), total intermodal 83,597 against 73,898 (13%). CSX: total intermodal 67,841 against 61,513 (10.3%). All match askamerica's figures, so the ranking stands.
