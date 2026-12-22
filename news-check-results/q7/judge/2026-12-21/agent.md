# Judge — news q7 (ctmirror-connecticut-second-fewest-blue-sky-outages), 2026-12-21

**Question/claim:** Fact-check https://ctmirror.org/2026/12/17/ct-among-states-with-fewest-electric-outages-report-finds/ . Central claim: a PURA report shows Connecticut's grid is among the best in the country at avoiding outages (2nd behind Nebraska in blue-sky outages, 6th with storms).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim. No mention of "askamerica" in the everyman or expert answers.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | EIA Tables 11.2 and 11.3, web; PURA PDF not opened | warehouse EIA-861, PURA PDF, web | EIA Table 11.2, PURA PDF (Wayback), EIA-861 Table 10, web |
| Vintage | 2025 | 2025, with 2015-2025 series | 2025, with 2024 and 2013-25 series |
| Pinocchios | 0 | 1 | 1 |
| Claims graded | about 25 claim rows plus quote table | 35 in claims.json | 39 |
| Central claim | True | True | True |
| 6% municipal share | Not checkable | Partially false (share of territory) | False (share of territory) |
| 421,000 "outages" | Unit doubtful, unconfirmed | Partially false (customers, storms excluded) | False (same reason) |
| Rankings "published in report" | Mostly true | Partially false | Misleading |
| 29% claim | Not checkable | Unsupported | Misleading |
| Visual | none | report.html, dashboard | report, dashboard |

## Verification

**Central claim.** I fetched EIA Table 11.2 (https://www.eia.gov/electricity/annual/html/epa_11_02.html), 2025:

- Connecticut: all events SAIDI 185.8, SAIFI 0.935, CAIDI 198.7; without major event days 77.0, 0.656, 117.4; 99.5% of customers reported.
- Nebraska: 0.614 without major event days, 66.3% reported. DC: 0.309. U.S.: CAIDI 201.0 all events, 116.0 without.

This supports all three arms' "True". All three give the same values.

**Coverage.** Among states with at least 90% of customers reported, Connecticut is first on storm-excluded SAIFI (next is Illinois, 0.703). Expert's statement holds. Everyman's and expert's point that "2nd behind Nebraska" compares uneven samples is correct. `grep` for 66.3, 66%, "customers reported" and "reporting coverage" finds nothing in askamerica's report.html, claims.json or agent.md.

**Reporting standard.** EIA Table 11.3 (any method) gives Connecticut 0.653, New York 0.638, Nebraska 0.604. So Connecticut is 3rd among states. Everyman is right. The other two arms do not report this.

**PURA report** (copy saved in the expert directory, text extracted):

- p.15: "service interruptions for 421,000 Eversource customers", breakdown excludes major storms. askamerica and expert are right. Everyman inferred the unit but did not confirm it.
- p.26: "The remaining 6% of Connecticut territory is served by municipal utilities." askamerica and expert are right.
- p.28: the state comparison gives only storm-adjusted ranks (SAIDI 9th, SAIFI 2nd among states). askamerica and expert are right. Everyman's "Mostly true" is too soft.
- p.9: Eversource missed SAIDI and CAIDI targets and met SAIFI. askamerica and expert are right.
- p.12-13: CL&P storm-adjusted SAIFI 0.91 (2016), 0.65 (2024), 0.69 (2025); SAIDI 77 to 85. This supports the 29% analysis in askamerica and expert.

**Rating match.** askamerica's report.html Summary and agent.md both say 1 Pinocchio. The engine's own score is "Honesty 92/100" for author claims. No mismatch.

**Weak points by arm.**

- everyman: never opened the PURA report, so two real errors stayed unconfirmed and the grade fell to 0. It reproduced the ranks and added the storm-excluded restoration time (117.4 vs U.S. 116), which is slightly worse than average.
- askamerica: graded the Coleman and Reynolds lines, and Williams's "Trees are the main culprit", "true" while its own answer says the wording appears only in this story. Reynolds's "We are proud to contribute..." is a statement of pride, graded true on UI's figures. Its answer says positions are not testable, but claims.json holds no "not checkable" verdict. It says EIA's page refused the fetch, so its ranks rest on the warehouse copy; the values match EIA.
- expert: says UI improved "all-in SAIDI 122 to 35 min" and uses that to say Eversource drove the decline, although it flags the 35 as odd (below the storm-adjusted 39). askamerica reports that UI's EIA filing shows 73.3 all-in, which would weaken the "122 to 35" statement.

**Open items (need a live query).** askamerica's UI all-in 73.3 minutes; Eversource all-in 158.8 to 216.6; 1.005 vs 0.66 and 216 vs 111 (PURA prints 0.92 vs 0.46 and 227 vs 76); the all-in duration rank of 10th in 2024.

## Ranking rationale

1. **expert.** Correct central verdict and grade, with all the main errors found from primary documents. It tells the reader how much reporting coverage changes the ranking, which bears directly on the headline claim. It shows the statewide worsening from 2024 to 2025 and marks interview wording as not checkable.
2. **askamerica.** Same grade and the same core errors, well sourced. It adds two things: the causal line "As a result of those investments" tested on its own, and the PURA/EIA conflict on UI's figures. It ranks below expert because it omits the uneven coverage behind "2nd behind Nebraska" and grades some interview lines "true".
3. **everyman.** Ranks and context are good, but 0 Pinocchios is wrong: the 6% and 421,000 errors can both be checked in the PURA report it could not open.

The gap between expert and askamerica is small.

**What would change the ranking.** askamerica would move to first if it had stated the reporting coverage for Nebraska and the other states, especially if the live query also confirms the 73.3 figure against expert's "122 to 35". Everyman would pass neither without confirming the two errors.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Worth teaching:

- For a state ranking on SAIDI/SAIFI, report each state's customer coverage and re-rank among states with at least 90% (everyman and expert raised coverage; askamerica did not).
- Show the storm-excluded time per interruption beside the all-in one (everyman).
- Note that the any-method basis moves the rank (everyman).

`outage-trends-from-eia-861-need-both-reporting-standards` already asks for both reporting standards and for customer coverage against `energy.eia_utility_annual`. It is written for trends, and askamerica's one `find_recipe` call ("fact-check news article") did not serve it.

Broaden it to state rankings and comparisons. Warehouse method: from `energy.eia_utility_reliability`, compute per state and year the customer-weighted index using COALESCE(ieee_*, other_*) with the matching customer count; divide the covered customers by SUM of total customers from `energy.eia_utility_annual` (filtered so customers are not counted twice); report coverage next to each rank; re-rank among states with at least 90%; show IEEE-only and combined-standard ranks. `fact-check-a-news-article` should also tell the agent to call `find_recipe` again on the article's subject.

Proposed resolution: b — broaden the EIA-861 outage recipe to cover state rankings (coverage share, both standards) and have the fact-check recipe prompt a subject-level recipe lookup.

## Corpus gaps stated

none. ("EIA's table page refused the fetch (HTTP 403)" is a web fetch failure, not a missing table.)
