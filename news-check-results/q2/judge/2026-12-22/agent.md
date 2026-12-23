# Judge — news q2 Cardinal News, ODU report and warning signs in the Virginia economy, 2026-12-22

**Question/claim:** Fact-check https://cardinalnews.org/2026/12/22/odu-report-8-warning-signs-about-the-virginia-economy/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
Neither everyman nor expert mentions "askamerica" (case-insensitive grep), so neither unaided arm leans on askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | about 40 table rows, many "Not checkable here" | 47 (30 author, 17 source audit) | 48, none "Not checkable" |
| Central claim (economy and growth slowing) | holds | true | holds; 2026 forecast looks high |
| Federal jobs sentence | False | False | Misleading; offset conclusion false |
| "Since 2023", 7 of 11 metros lose income | Not checkable here | Partially false (year span only; list accepted) | False (year span, and the count itself) |
| Without Northern Virginia, state gains income | Not checkable here | Partially false | True |
| Slowest growth since 1933 | Conflicts with data | Unsupported (not tested) | Contradicted |
| Data and vintage | FRED, Census, BLS; ODU PDF not read | warehouse (CES to Nov 2026, IRS 2022-23), ODU PDF, Census V2026 | FRED/ALFRED, ODU PDF, IRS 2022-23 and 2023-24, ACS, QCEW |
| Visual | none | report and dashboard | report and dashboard |

askamerica rating match: `agent.md` and `report.html` both say 2 Pinocchios. The engine's computed score in the report is Honesty 74/100 ("mixed"), Bias +26. I found no engine-computed Pinocchio figure, so no mismatch.

## Verification

**Central claim.** I pulled FRED VARGSP: 580,316.6 / 565,467.8 (2022, +2.6%), 601,700.7 (+3.7%), 617,640.8 (+2.6%), 631,975.3 (+2.3%). This supports all three arms' "slowing" verdict.

**Jobs.** FRED VANA: Nov 2026 4,248.3 against 4,262.7 a year earlier (-14.4); Oct 2026 4,245.1 against 4,253.0 (-7.9, revised). Federal (SMS51000009091000001): 174.8 to 169.8 (-5.0) for November; 195.7 (Jan 2025) to 169.8 (-25.9). All three arms match. The BLS November release (bls.gov/news.release/laus.nr0.htm) lists no state with a statistically significant decrease over the year. Only everyman says the November drop is not significant. askamerica and expert call Virginia worst of 50 without that caveat. I did not recompute the 50-state rank.

**Slowest since 1933.** FRED VAPOP growth: 1933 +0.33%, 1945 -1.69%, 1947 -0.34%, 1954 -0.06%, 2026 +0.14%. The claim is contradicted on this series. everyman and expert are right. askamerica graded it "unsupported" and says the historical series was not retrieved, It requested this series (seq 52); the log does not show whether data came back.

**Income flows by metro.** I downloaded the IRS 2022-23 county inflow and outflow files and summed the "Total Migration-US and Foreign" rows (96/000) by metro, using my own county lists for the Virginia parts.
- Only Northern Virginia (-$1,613.7M), Hampton Roads (-$146.5M) and Blacksburg (-$19.1M) lost income. That is 3 of 11, as expert says.
- The other 8 gained. So "seven of 11" is not borne out. askamerica graded #17 as a relay of ODU Table 5, where the seven and the four exceptions do match, and expert says the same. The fault is that askamerica never tested ODU's count against IRS totals and told readers "The list is right" with no such caveat. expert is correct on the count.

**Without Northern Virginia.** Same files. Rest of Virginia: +$675.9M all migration; +$192.5M counting only other states (97/003). askamerica says "the rest of the state still lost about $100 million to other states" and grades the column's true statement "partially false". This is wrong in sign. Its query summed county-pair rows (-$627M Northern Virginia, -$100M rest), which leave out suppressed flows. The two add to -$727M, while askamerica's own report quotes -$911.7M for the state from the IRS state files. It did not notice the gap. expert says +$215M for the rest (out-of-state and foreign) and about +$699M in all; my figures are close.

**Federal comparison, long window.** askamerica: federal about -26,700, total about -30,400 (to Oct 2026). FRED gives -26.6 and -30.4. Correct.

**Other points.**
- expert grades income "False / misleading". The CPS series went $101,400, $99,930, $100,000, so "has fallen" is true against 2023 and not significant. askamerica's "partially false" is better calibrated.
- askamerica grades the aging and birth-rate claim (#47) "true" on one ODU sentence, while its `agent.md` says the birth-rate and retirement parts were not checked. expert's "partly supported" is better.
- IRS 2023-24 county files exist (HTTP 200 today). askamerica used 2022-23 and did not mention a newer year. 2022-23 is what ODU used, so the grades of ODU relays stand. I did not rerun expert's 4-of-11 figure for 2023-24.

**Coverage.** everyman could not read the ODU PDF. It left the quotes, the metro income claims and several others unchecked, and left the metro labor claim unconfirmed because it used a different period. askamerica and expert verified both.

## Ranking rationale

1. **expert.** Read ODU's report, checked its tables against IRS files, and found the largest error in the piece (the metro count) Got 1933 right. Both expert and askamerica found the state-row error in ODU Table 5 (-$91.2M printed, about -$911.7M in IRS files). Its weak spots are a harsh income grade and confidence that rests partly on a diagnosis of ODU's method that ODU has not confirmed.
2. **askamerica.** Wide coverage, quotes checked against the PDF, Table 10 checked, current jobs vintage, clear jobs verdicts. But it passed ODU's metro count to readers untested, marked a true claim "partially false" with a wrong-sign figure, and did not test 1933.
3. **everyman.** Correct on the central verdict, jobs, migration wording and 1933, and honest about limits. It is third because much of the piece went unchecked. It made fewer wrong statements than askamerica.

**What would change the ranking.** If the IRS total rows did not show 3 of 11 and a gain for the rest of the state, askamerica would be close to expert. If everyman had read the ODU PDF and graded the quotes and Table 10, it would pass askamerica, because it had none of the income-flow errors.

## Severity invariant

No flag. askamerica ranks above everyman, on coverage; it made the more serious errors of the two.

## Recipe check

- **IRS migration net flows (from expert, not reached by askamerica).** Do not get an area's net income by summing county-pair rows. Small flows are suppressed, and the sum can have the wrong sign. Use the total-migration rows, and reconcile the state sum with a published state figure before grading. No recipe covers this: grep of recipes.json for `county_migration_flows` finds nothing, and `the-unit-of-aggregation-is-a-choice-that-changes-the-answer` is about which grain to choose, not about pair rows that do not add to the published total. `report-what-an-exclusion-changed-not-only-that-you-made-one` is near but does not address rows missing from the source. A new recipe is warranted. Warehouse method: in `fiscal.county_migration_flows`, `describe_table` and select the distinct origin and destination codes; use the total rows (IRS codes 96/97/98) if present. If absent, state that pair sums omit suppressed flows and do not grade a sign or a count of areas from them.
- **"Since <year>" superlatives (from everyman and expert).** Test on the long annual series before grading "unsupported". `fact-check-a-news-article` covers the task and could be broadened. Warehouse method: `econ.fred_indicators`, series VAPOP, if loaded; this needs a live check.
- **Open items for the orchestrator (live queries):** (1) does `fiscal.county_migration_flows` hold 96/97/98 total rows for 2023; (2) is VAPOP in `econ.fred_indicators`; (3) does the table stop at 2023 although IRS 2023-24 is out; (4) is state federal employment really absent from the payroll tables.

askamerica is not #1. The main cause is that its warehouse query returned only county-pair flows. The evidence: it filtered only on state FIPS other than 51, so rows coded 96/97/98 would have passed and made the sums far larger; its -$727M equals expert's sum of ODU's own metro and nonmetro rows (-$727.4M); and the IRS 97/003 rows give about -$914.6M, close to the state file's -$911.7M. A live query should confirm it.

Proposed resolution: a — `fiscal.county_migration_flows` appears to lack the IRS total-migration rows, so metro and state net flows summed from it omit suppressed flows (if a live query shows the rows are there, reclassify as b).

## Corpus gaps stated

- "Not in the warehouse, so checked against primary or independent sources: the ODU report, Census Vintage 2026 state file, IRS state migration files, Virginia Works, and news reports for the policy items."
- "Federal employment by state is not in AskAmerica's payroll table below the government total, so it comes from Virginia Works, ODU and BLS metro series."
- On 1933: "the historical series was not retrieved" / "we could not retrieve the pre-2020 series to test the 1933 comparison".
- On "aging out": "county flow data carry no age, and no age evidence was offered or found in ODU's tables."
- No claim was graded "not checkable here" for a data gap.
