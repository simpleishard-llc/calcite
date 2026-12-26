# Judge — news q3 (HousingWire: homeowner credit strength and no recession), 2026-12-25

**Question/claim:** Fact-check "Homeowner credit strength helps explain why there's been no recession in 2026" (HousingWire, Dec 22 2026), grade it 0-4 Pinocchios and flag misleading framing.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
Neither unaided arm cites askamerica.ai (no "askamerica" match in the everyman or expert answers).

## Answers in brief

| | expert | askamerica | everyman |
|---|---|---|---|
| Pinocchios | 2 | 1 (engine score) | 2 |
| Claims graded | 37 | 34 in the table | 34 rows |
| Central claim | Unproven (causal link never tested) | True (hedged) | No grade on the causal part; "central point holds", "headline implies cause" |
| Data | NY Fed, FHFA NMDB file, MBA, FRED, the article's embedded chart data | Warehouse (NY Fed household debt, FRED, ACS), NY Fed workbook, Cotality, CoreLogic, NAR, Fed stability report | NY Fed releases, MBA via press, third-party tables, NAR, BLS |
| "Not even 2005 or 2019" | Misleading (early stress worse) | Mostly true | Contradicted on delinquency |
| 86% LTV in 2011 | Unsupported, likely wrong | Mostly false (CoreLogic 70.3%) | Not checkable here |
| 44.2% LTV today | Stale (FHFA now 45.5%) | True (Cotality 44%) | Supported, end of 2025Q4 |
| Visual | Dashboard and HTML report | Report with charts, dashboard | None |

## Verification

**Central claim, primary check.** The NBER cycle-date page shows the latest peak and trough at February and April 2020. "No recession" holds. No release or table can test that homeowner credit strength is why. Expert's "Unproven" is the best calibrated. Everyman says the same in prose but gives the headline no grade. Askamerica grades it "true" while its own reason says "no test isolates this channel".

**NY Fed 2026Q3 workbook (I downloaded it).**

| Measure | 2005Q3 | 2019Q3 | 2019Q4 | 2026Q3 |
|---|---|---|---|---|
| Mortgage balance 90+ days late, stock % (p.12) | 0.91 | 0.97 | 1.07 | 1.13 |
| Mortgage flow into 90+ % (p.14) | 1.31 | 0.99 | 1.10 | 1.60 |
| Mortgage flow into 30+ % (p.13) | 4.69 | 3.42 | 3.50 | 3.97 |
| New foreclosures, thousands (p.17) | 157.9 | 64.6 | 71.4 | 61.9 |

- All three arms quote these correctly. The stock (1.13) and the flow (1.60) are different measures, not a conflict.
- "Not even 2005 or 2019": true for foreclosures, false for 90+ delinquency on stock and flow. Askamerica's "mostly true" is lenient; expert and everyman are closer. The article's chart for that sentence is very likely the foreclosure chart, which softens the point.
- "Early stress took four years to build": 30+ flow was 5.38 (2003Q1), 4.75 (2005Q1), 4.69 (2005Q3). Askamerica's "partially false" is supported. Expert's "roughly true" rests on foreclosures, which are not an early-stress measure.
- "No forced selling in over 14 years": 2012Q4 foreclosures were 209.7k. Askamerica and expert are right to fault it. Everyman's "reasonable judgment" is soft.
- Auto 90+ at 5.66% is the series high. All-debt 90+ is 3.26% against 3.06% in 2007Q3. Both check out. Only askamerica reported them.

**Embedded Flourish charts (I fetched the article's raw HTML).**
- The LTV chart starts at 70.3 (2013Q1), has no value near 86, lists 2024Q3 twice and ends at 44.2 labelled 2025Q4. Expert is right. Askamerica marked 44.2% "true" by matching Cotality, which is not the chart's FHFA series and not the current FHFA quarter. Everyman named the right series and quarter (FHFA, end of 2025Q4, read secondhand) but did not flag it as out of date. I did not open FHFA's file, so the 45.5% figure rests on expert.
- The new-listings chart carries 32,770. Expert confirmed it matches the publisher's chart. Askamerica and everyman could not see it.
- Existing-home sales from the chart: lower at the trough than at the start in 6 of 8 recessions since 1970. Expert's figures reproduce. Askamerica's 5 of 7 uses new-home sales only, a narrower series.

**CoreLogic Q4 2011.** The release's US row shows 70.3% LTV for mortgaged properties. Askamerica's number is real. Only askamerica found a 2011-dated comparison.

**Debt to GDP.** Askamerica's 86.8% to 57.8% is NY Fed consumer debt divided by GDP, built by query. The article's own chart and both other arms use the published series (67.6% now; expert gives a 99.7% peak). The direction agrees. Askamerica's answer does not say its ratio is a different definition.

**Askamerica weak spots.**
- "Most people have a 30-year fixed loan" is graded "true" on two secondary pages. Many owners have no mortgage and renters have none. Expert (overgeneralised) and everyman (misleading) are right. This raises askamerica's score.
- FHA delinquency (11.74%, up over the year), which both other arms report, is missing. The "FHA has the highest default rates" row gives no figure.
- The summary says 6 claims could not be confirmed. The table has 7 "Unsupported" rows: the engine's 6 counts one claim group and leaves out the Fed "tracks this" claim.

**Rating match.** `report.html` and `agent.md` both say 1 Pinocchio, so no mismatch. `calls.jsonl` seq 64 shows the model drafted "two Pinocchios" and the engine refused it in favour of its computed 1. Both other arms gave 2. The errors listed (LTV starting point, splice of two underwater series, early stress, real wages, loan-share claim) read closer to 2.

## Ranking rationale

1. **expert.** Read the article's chart data, so it graded the charts the piece leans on, including the bank-loan delinquency chart the others could not identify. Used FHFA and MBA files. Best treatment of the causal headline. Caught the stale 44.2%, the sales-in-recessions error on the right series and the 30-year overreach. Weaknesses: missed auto and student-loan stress, did not retrieve a 2011 LTV comparison, and leans on its own correlation test.
2. **askamerica.** More primary evidence than everyman (NY Fed workbook, CoreLogic US row, warehouse series), and two better calls (early-stress build-up, forced selling), plus the auto and card stress point. Costs: central claim graded "true", 30-year claim graded "true", lenient 2005/2019 grade, 44.2% matched to the wrong series, 1 Pinocchio.
3. **everyman.** Clear and careful on FHFA attribution, real wages, FHA and the 2019 comparison, and tied 44.2% to the correct series and quarter. Thinner sourcing (a third-party table for 2005, press copies for MBA), no grade on the causal headline, soft on forced selling, and it could not test the 86% figure.

**What would change the ranking.** Askamerica and everyman are close. If the central grade and the overall Pinocchio number are weighted above coverage and primary evidence, everyman moves to second. Askamerica would not pass expert without reading the chart data.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Expert's pattern askamerica did not reach:** fetch the article's embedded charts and grade each "chart below" sentence on the plotted series. Existing recipe `fact-check-a-news-article` already says to check the author's own chart for bands and to fetch a report's data file, so the step is partly covered. It cannot run here: the engine's fetch of the article listed three links and none of the Flourish embeds, and askamerica stated the charts did not come through.
- **Secondary pattern (broaden `fact-check-a-news-article`):** for "most people have X" claims, take the base as all households or owners, not only holders of the product. For household credit stress, set the latest quarter in `econ.household_debt_credit` beside every benchmark year the piece names, on both the stock metric (`pct_balance_90plus_delinquent`) and the flow metrics (`flow_into_early_delinquency_30plus`, `flow_into_serious_delinquency_90plus`), for each `loan_type`. When building a debt-to-GDP ratio from that table, say it differs from the published household-debt-to-GDP series.
- **Data observed:** `housing.cfpb_mortgage_performance` returned no column metadata on describe_table (`calls.jsonl` seq 21), after a query failed on a guessed column name.
- **Open items for the orchestrator:** (1) does `econ.fred_indicators` or another table carry HDTGPDUSQ163N; (2) is any FHFA NMDB table (LTV, negative equity, loan term) in the warehouse; (3) can the engine's `web_fetch` read a `flo.uri.sh/visualisation/<id>/embed` page when given the address; (4) confirm the missing column metadata on `housing.cfpb_mortgage_performance` live.

Cause class for not being first: (c). A recipe alone cannot fix charts the fetch tool never shows.

Proposed resolution: c — in McpServer.java, make `web_fetch` list embedded chart addresses (such as `flourish.studio/visualisation/<id>`) and return their plotted data, so the fact-check reads the series before grading chart sentences.

## Corpus gaps stated

- "the warehouse holds existing-home sales for one year" (home sales in recessions, tested on new-home sales only).
- "web searches on historical NAR inventory and the warehouse did not supply one" (2-2.5 million normal inventory).
- "used where the warehouse lacks the measure" (general note in `agent.md` on outside sources; FHFA underwater share read from a republisher, 30-year loan share from secondary pages).
- "not checkable here": the COVID counterfactual ("a belief about a counterfactual history that no evidence can test") and the "doomers" remark ("a personal attack"). Neither is a data gap.
