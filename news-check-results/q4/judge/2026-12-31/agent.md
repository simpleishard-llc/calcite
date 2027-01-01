# Judge — news q4, 2026-12-31

**Question/claim:** Fact-check Canary Media, "Where the US stands on clean energy, in 10 charts" (30 December 2026, https://www.canarymedia.com/articles/clean-energy/10-charts-us-energy-transition). Lead claims: renewables beat natural gas over a month for the first time in March 2026, and solar beat coal over a month for the first time in May 2026.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A search for "askamerica" in the everyman and expert answers found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 2 | 2 | 2 (1 if judged at first publication, 3 on the lead milestone alone) |
| Claims graded | 37 rows | 40 (39 scored, 1 not checkable) | 43 |
| Main data | EIA Electric Power Monthly; trade press for much of the rest | Warehouse EIA generation, Form 860, queue and gasoline tables; EIA Monthly Energy Review | EIA Electric Power Monthly and Monthly Energy Review, Ember's current file, EIA-860M unit data |
| Window | March-May 2026 | Jan 2025-Oct 2026; two older months; capacity 2021-2025 | 1973-Sep 2026; capacity 2020-H1 2026 |
| March: renewables vs gas | 122.7 vs 128.0 TWh; contradicted | 122.7 vs 128.0 TWh; mostly false | 34.2% vs 35.7%; false |
| "First time" over gas | Not tested before 2026 | False: May 1984 and May 1997 | False: 141 earlier months, last in Feb 1999 |
| First solar-over-coal month | April (40.7 vs 39.7 TWh) | April (40.7 vs 39.7 TWh) | April (same), plus why the date moved |
| ">90% in recent years" | "Mostly true"; 2023 near 84% from an older headline | 80.5, 77.3, 75.0, 92.8, 90.6% (2021-2025) | Same, plus 77.7% (2020) and 90.2% (H1 2026) |
| Central verdict | Contradicted by EIA | Both lead "firsts" fail; wider trend holds | Both lead "firsts" are false on current data |
| Visual | None | Three-panel board, clear | Six panels plus tiles; right-hand tiles are cut off |

## Verification

**Central claim, checked against EIA.** I read Electric Power Monthly Table 1.1. March 2026 gas is 127,968 thousand MWh. Hydro 26,826, other renewables 57,422 and utility solar 29,523 sum to 113,771. Adding 8,892 of small-scale solar gives 122,663. Gas led. All three arms are right.

**Solar and coal.** The same table gives April solar 40,743 and coal 39,661, then May 47,039 and 45,049. April came first. All three arms are right.

**"For the first time."** I recomputed this from Monthly Energy Review Table 7.2a. Renewables exceeded gas in 141 months from 1973, the last in February 1999. That matches expert exactly. May 1984 (32.8 vs 25.3 TWh) and May 1997 (41.0 vs 37.6) match askamerica exactly. Everyman did not test the earlier record, so it missed the plainest error in the lead.

**Why the March claim fails.** Expert reports that Ember's current file now has gas ahead, 35.6% to 34.0%. This would show that the article's own source was revised. I did not open that file. Askamerica and everyman both tried an Ember file, found it too large, and said so.

**Capacity shares.** Askamerica and expert reached the same yearly figures by separate routes: the warehouse Form 860 table and an EIA-860M mirror. Askamerica's two warehouse capacity figures (29.6 of 57.7 GW solar in 2025) sit beside expert's 29.7 of 57.8.

**"Much the same" as rooftop solar.** The article says EV results "were much the same as for rooftop solar". I confirmed the wording. Only expert tested it. It reports Q1 spending down 23% for EVs and 6% for home solar and storage, then Q3 at -42% and +12%. Askamerica had fetched the EV spending chart but did not list or grade the sentence. Everyman did not either.

**Heat pump "best year".** AHRI's December 2022 release gives 4,334,479 heat pumps for 2022. Expert used that year. Askamerica measured the forecast against 2024 (4.12 million), the highest year in the article's chart. Its stated gap of about 670,000 is therefore too small; against 2022 it is about 884,000. Its conclusion that a unit record is hard to reach still stands.

**Other checks.**
- Askamerica graded "the biggest concern many people have" about batteries true on one news report. It disclosed that no poll was used. "Unsupported" or "mostly true" fits better. Everyman's "plausible; I found no survey" is better calibrated.
- Askamerica compares 65 GW of module capacity with 43 GW installed. The other two use about 48 GWdc from the Clean Investment Monitor. The verdict does not change.
- Askamerica cites 888 miles of new high-voltage line in 2024. The other two have the newer 2025 figure, 435 miles. This is a stale vintage.
- Everyman alone gave the coalition's stated basis with its figure (58% share, tying 2024) as the main reading. Expert also noted it. Askamerica only said the coalition "may mean market share".
- Everyman and expert flagged that solar cells cover only about 41% of deployment, and that leased rooftop systems keep a business credit. Askamerica missed both.
- No arm fabricated a number that I could find.

**Engine rating against stated grade.** `report.html` says 2 Pinocchios; `agent.md` says 2. They match. The report shows honesty 75/100, capped by the central claim (86 before the cap).
The verdict counts in `claims.json` match `agent.md`: 28 true, 7 mostly true, 1 partially false, 2 mostly false, 1 false, 1 not checkable.

## Ranking rationale

1. **expert.** It has the right central verdict with the fullest proof. It counted every earlier month that breaks the "first", and explained that the source data were revised. It alone caught the EV and rooftop comparison. It used the correct best year for heat pumps, and said how the grade would move under other readings. Weak points: some sources were seen only as search excerpts, and the board is crowded and clipped.
2. **askamerica.** It has the right central verdict and caught the false "first time" with two dated examples. It computed capacity shares for each year and carried the generation series to October 2026. Its sources are mostly primary. It missed the "much the same" sentence, used the wrong best year, and used an older transmission figure.
3. **everyman.** It is right on March and April, and its notes on cells, leased systems and the coalition's basis are good. It never tested whether renewables had beaten gas before 2026. Its capacity check leans on an earlier headline. More of its evidence is secondary, and it has no chart.

**What would change the ranking.** Askamerica would challenge for first if it had graded the EV and rooftop comparison and measured heat pumps against 2022. Everyman would pass askamerica only if the pre-2000 record were judged irrelevant, which the article's unlimited wording does not allow.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Comparison between two topics (expert found it, askamerica did not).** Sentences such as "the results were much the same as for X" link two sections and are easy to skip. `fact-check-a-news-article` step 14 asks for a sweep of every sentence, but does not name this type. Add it: list each "same as", "like" or "also" comparison as its own claim, put both measures on one basis and period, and grade the gap. Use a warehouse series for each side when `search_catalog` finds one, and the source's own release otherwise.
- **"Best year" or "record" benchmark (expert found it, askamerica did not).** Broaden `fact-check-record-rank-and-trend-claims`. Never take the best year from the article's chart, which may start late. Find the peak in the full published series, then apply step 13(b) to the remaining months.
- **"First time" beyond the table's first year (askamerica did this well).** Expert went further and counted all months. Method for the same recipe: `energy.eia_electricity_generation` with `geo_level='national'`, `sector_code='99'`, codes `NG`, `REN`, `DPV`, `SUN`, `COW`. Run `data_coverage` for the first year held. For earlier years read Monthly Energy Review Table 7.2a and count every month that crosses. `REN` leaves out small-scale solar, so add `DPV` and show both totals.
- **Early estimate later revised.** Same recipe: when a milestone rests on an early estimate, compare the figure as first published with the source's current file and with the agency's current table.

Cause: (b). The missed sentence needed no missing table, and the fuller AHRI record is public.

Proposed resolution: b — broaden `fact-check-record-rank-and-trend-claims` to require grading cross-topic "much the same as" comparisons on one basis, and to take any "best year" benchmark from the full published series, not the article's chart.

## Corpus gaps stated

- "The warehouse was searched and held no table for battery failures, EV spending, heat pump shipments, power-line miles or solar factory capacity." Stated reason: catalog search found none; those claims rest on outside sources and the article's chart data.
- Graded "not checkable here": "America's dying coal industry, which is likely to continue its decline". Stated reason: "figurative language and a forecast". This is not a data gap.
- Outside the warehouse: "Ember's current monthly data file was too large to read", and SEIA's pages refused access.

Open item for the orchestrator: confirm by live query the Jan-Oct 2026 changes (renewables +9.9%, coal -6.4%, gas +3.2%) and the gas queue counts (2,233 withdrawn, 1,004 operational). I could not run these.
