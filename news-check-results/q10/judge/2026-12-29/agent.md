# Judge — news story q10, 2026-12-29

**Question/claim:** Fact-check "Local Leaders Are Cheering Chesapeake Pollution Grades. Scientists Say It's Not So Simple" (Inside Climate News, 26 Dec 2026). Central claim: the Bay's record C+ is real, but weather helped, so it is not proof of lasting recovery.
Article: https://insideclimatenews.org/news/26122026/local-leaders-are-cheering-chesapeake-pollution-grades-scientists-say-its-not-so-simple/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Unaided arms citing askamerica.ai: none (grep of both answers and expert's HTML report found no match).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 39 claims plus 15 quotes | 33 (25 true, 6 mostly true, 1 unsupported, 1 not checkable) | 59 (27 confirmed, 11 need context, 6 partly or unverified, 15 not checkable) |
| Central claim | Well supported | Mostly true (loose headline wording) | Supported; both weather and restoration |
| Main data | Agency releases and news; several figures from search excerpts | Report card PDF, council and state releases, STAC report, warehouse streamflow | Report card PDF and score file 1986-2025, USGS daily flow, state releases, STAC report |
| Window | 2025, some 2026 | Flow 2010-2025; scores 2024-2025 | Scores and flow 1986-2025, plus monthly flow |
| Dry-year test | None computed; cites about 69,000 cfs against 79,300 | 46,892 cfs in 2025, 23% below the 2010-2024 mean, 13% below the median | 78% of the 1986-2025 mean, but May-July at 167%, 197%, 147% |
| Main fault found | Bay-wide shortfall (57% nitrogen, 90% phosphorus) | Same shortfall | 2025 grade set beside 2026 drought; dissolved oxygen score fell |
| Visual | None | Three-panel dashboard | Six charts plus stat tiles |

## Verification

**Central claim.** I checked it myself.
- The UMCES page gives 56%, C+, dated 13 Oct 2026, and calls it the highest score ever for the Bay.
- The report card text saved by expert credits restoration and says 2025 was "a relatively dry year".
- All three verdicts are right.

**Dissolved oxygen.** The report card says dissolved oxygen got an A (85%) despite falling from the year before, and that every other indicator rose. The article does not report the fall. Only expert caught it (90 to 85). askamerica fetched the same PDF and marked the 85% claim true with no comment. everyman could not load the PDF.

**Was 2025 a simple dry year?** No.
- The Maryland DNR release of 3 Dec 2025 gives 1.28 cubic miles of low-oxygen water against a 0.94 average, rank 31 of 41 from best to worst. It says pre-summer flows were about 20% above average and May was the wettest in 131 years.
- expert has all of this and shows the monthly flow. everyman has the wet May, the flow and the above-average hypoxia, without figures for hypoxia.
- askamerica has none of it. Its annual flow figure is right, but it leaves the reader with "relatively dry" and no warning about early summer.

**Two different years.** DNR's drought remark concerns 2026 (0.72 cubic miles, 22% below average, sixth best of 42). All three arms flag this.

**Bay-wide shortfall.** A search of Bay Program results confirms 57% nitrogen, 90% phosphorus, 100% sediment. The program's page refused my fetch. everyman and askamerica both lead with it. expert never gives these figures; it says only that the 2025 targets were missed. This is expert's largest omission.

**Streamflow.** askamerica's 46,892 cfs for 2025 equals expert's 46,892.36 from USGS files. Other years match too (2018: 109,786 and 109,785.55). My arithmetic on the yearly values gives 23% below the mean and 13% below the median, as stated. No live query is needed.

**Station percentages.** The state draft report text gives 73.4% (91 of 124) and 57.2% (71 of 124) through 2024, with 2.4% and 8.1% worse. askamerica and expert both have this. No arm found the article's 77.4% and 58.1% in print, and none called them false. That is the right call.

**Other differences.**
- The Blue Convergence grant: askamerica found the funder's project page and graded the claim true. expert confirmed the grant only. everyman said no record was found, so it missed available evidence.
- askamerica alone saw that "applauded the move" follows the walkout but refers to the 2025 action.
- everyman and expert both reported the 1 July 2026 due date for the tribal recommendation. Only expert reported that it was moved to the December meeting. askamerica has neither.
- askamerica graded two claims a little high. It marked the tribes' conservation work true while saying reforestation was not confirmed. It marked "no mention of the tribal membership" true without reviewing the recording. Both caveats are stated.

**Use of "not checkable here".** expert and everyman log reporter-only remarks as claims and mark them not checkable; askamerica puts them in a "Not graded" list outside its 33 claims. Both unaided arms overuse the grade in places. expert marks the tribes' conservation work not checkable, though askamerica found fisheries and wetland work in the Baltimore Sun. It also marks Boesch's targeting and animal-agriculture point as opinion, though askamerica matched it to the STAC report. everyman marks the Blue Convergence grant not checkable, though the funder's page exists. This narrows expert's lead but does not change the order.

**Engine rating against stated grade (askamerica).** The engine's own overall rating is the suffix it added to the title: "are accurate, with misleading framing". The title the arm passed in did not have it. "Rating: 1 Pinocchio" appears once in `report.html`, in the Summary text; the call log does not show whether the arm or the engine wrote it. `agent.md` carries the same headline and the same grade, and 1 Pinocchio fits an accurate piece with a framing fault. No mismatch. The verdict counts in `claims.json` match the lists in `agent.md`.

**Fabrication check.** No invented number found in any arm.

## Ranking rationale

1. **expert.** It read the publisher's score file and daily river flow, and tested the article's main argument instead of only matching it to releases. It found the oxygen decline, the wet May-July and the one-point record margin (55 in 2002 and 2023). It covers the most claims and marks reporter-only remarks as not checkable. Its flow model is stated as association only. It loses some credit for leaving out the 57% nitrogen figure.
2. **askamerica.** It read the primary documents for nearly every claim, ran its own flow test, and confirmed more claims from source than everyman. It gives the Bay-wide shortfall and the worsening stations. It falls behind expert because it missed the oxygen decline printed in a document it had open, and stopped at annual flow.
3. **everyman.** Its context is good: the shortfall, the wet May, the above-average 2025 hypoxia and the softened tribal dispute. On the dry-year point it beats askamerica. But the report card percentages, the STAC finding, the 6-34% range and the station counts rest on search excerpts, as it says openly. It computed nothing, missed the grant record and has no visual.

The gap between second and third is small.

**What would change the ranking.** askamerica would challenge for first with the oxygen decline and the monthly flow. everyman would pass askamerica if it had loaded the report card and the STAC report, since its account of 2025 weather is fuller.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Seasonal split (expert, and everyman in part).** An annual mean hid a very wet early summer. askamerica had daily flow in `environment.streamflow` and grouped it only by year.
- **Each indicator against last year (expert).** The overall score rose while the indicator the article praised fell. The scorecard says so in its text.
- **askamerica's own good habit.** It set one state's result beside the whole program's result.

Existing recipes: `fact-check-a-news-article` covers partial-period comparisons, drivers of an aggregate, and reading the report itself. It has no step for a wet-year or dry-year cause, and none for a sub-score that moved against the overall grade. No recipe in the file mentions streamflow. Broaden that recipe, or add a short one.

Proposed method:
1. When a piece credits a dry or wet year for a result, query `environment.streamflow` for the main gauges feeding that water body.
2. Average `discharge_cfs` by `site_no`, year and month of `obs_date`. Check the day count for each month. Sum the gauges only for months where all of them report.
3. Compare each month, and the season that drives the outcome, with the same months in all loaded years. Report the annual figure and the seasonal figure together.
4. State the first loaded year from `data_coverage`. Do not call a rank a record beyond that window.
5. When a piece quotes a scorecard, compare every quoted sub-score with the prior edition. Add a claim for any that moved against the overall grade.

Data trap: a few gauges are not total inflow, and calendar-year and water-year means differ.

Cause class: (b). The table was loaded and queried, and the scorecard was already open.

Proposed resolution: b — broaden `fact-check-a-news-article` so a dry-year or wet-year cause is tested by month in `environment.streamflow`, and each quoted sub-score is compared with the prior edition.

## Corpus gaps stated

- Report card scores, Bay load estimates and Maryland station trends: "I found no warehouse table for report card scores, Bay load estimates or the Maryland station trends". Those and all other claims were checked against outside sources.
- Streamflow "was the only measure tested in the AskAmerica warehouse".
- Boesch, "The 2040 deadline is actually not that far away": "not checkable here". Reason: a judgment no evidence can test. This is an opinion, not a data gap.
- DNR's 77.4% and 58.1% for 1999-2025: graded "unsupported", because no published source was found. This is not stated as a warehouse gap.

Open item for the orchestrator: check by live catalog search whether any `environment` table holds Chesapeake water-quality monitoring data. The call log shows the search ran but not what it returned.
