# Judge — news q1 Yahoo Finance, property tax bills since 2019, 2026-12-24

**Question/claim:** Fact-check https://finance.yahoo.com/personal-finance/taxes/article/property-taxes-increased-by-30-in-recent-years-which-states-are-feeling-it-the-most-130006583.html

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A search of the everyman and expert answers and of expert's HTML for "askamerica" found no hits, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | expert | everyman | askamerica |
|---|---|---|---|
| Data | ACS 1-year 2019 and 2025 (B25103, B25077 and others), CPI-U, Zillow, state agency pages | ACS 1-year 2019 and 2025, CPI-U, Zillow, state and institute pages | Same Census files by web, warehouse CPI-U, Zillow, ATTOM, Lincoln Institute |
| National figures | $2,578 to $3,344, +29.7%, real +3.0% | Same | Same |
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | About 20 table lines plus all state rows | About 20 lines plus all state rows | 13 author claims plus 10 relayed claims in `claims.json` |
| Central claim | True, missing context | True, nominal only | True; about 3% after inflation |
| Zillow "nearly 17%" | Not reproduced (18.5%) | Inaccurate (18.5%) | Mostly true (18.5%) |
| Visual | Six-panel board and HTML page | None | Board (two charts, two tiles) and report page |

## Verification

**Central claim.** I checked it against Census.
- data.census.gov ACS 2019 1-year B25103, US: 2578.
- ACS 2025 1-year summary file, row 0100000US: 3344 (margin 8).
- 3,344 / 2,578 = 1.297. All three verdicts are supported.

**State rows spot-checked.**
- 2019: MT 2,108, SC 980, OK 1,278, AL 609, FL 2,035.
- 2025: MT 2,947, SC 1,367, OK 1,781, AL 946, FL 3,180.
- These give MT +39.8, SC +39.5, OK +39.4. The near-tie for tenth place that all arms report is real.

**Zillow.** The CSV US row has 306,273 (Nov 2021), 309,439 (Dec 2021) and 362,784 (Nov 2026). The changes are +18.5% and +17.2%. All arms quote the figures correctly. "Not reproduced, understated" is the best calibrated wording. "Mostly true" is defensible. "Inaccurate" is a little harsher than the evidence needs, since the article names no start month.

**Article text.** The page does contain "unavoidable for most homeowners", the county assessor and property tax attorney advice, the AP photo caption, the SALT teaser and the home insurance teaser.
- everyman graded all of them.
- expert graded the advice and caption, not the teasers or "unavoidable".
- askamerica graded the appeal sentence but not "unavoidable" or the attorney and process-outline sentence. It did not list the caption as not checkable. It listed the teasers as not graded.

**SALT teaser.** everyman says the $40,000 cap was the 2025 figure and 2026 is $40,400. A search supports this. It is a teaser, not the article's own reporting.

**ATTOM (askamerica only).** The ATTOM page shows 1.1% (2020), 0.86% (2024) and 0.9% (2025), Illinois highest and Hawaii lowest. Its statements match.

**Engine rating.** `report.html` computes Honesty 94/100 and Bias +33/100. The "1 Pinocchio" there is in the summary text the arm wrote. I found no separate computed Pinocchio grade, so there is no mismatch to report.

**Single-state evidence.** For general advice and mechanics, all three arms rest on one state or a few: askamerica on Massachusetts and Minnesota, everyman mainly on Maryland and Florida, expert on New Jersey and New York. This does not separate them.

**Engine wording.** The heading "somewhat biased and accurate" and the Bias +33 label are engine scores. Bias rests on three "mostly true" items, one marked "errs toward their own case", although this explainer argues no case. This is an engine issue, not the arm's.

**Report link.** askamerica's report page link is a local address that stops working when the process ends.

**No fabricated figures found.** Vintages are current. askamerica correctly did not put the warehouse's 5-year 2024 table in place of the 1-year 2025 figures.

**Open items for a live query** (minor, report appendix only): 52 areas in `census.acs_real_estate_taxes` for 2024, lowest state median 788 (AL), PR 646, DC 4,312.

## Ranking rationale

**1. expert.** Correct central verdict. All 30 state rows with margins of error, real and dollar change for the growth states, and tax as a share of home value across all states (fell in 48 of 50). It graded the advice and caption lines and marked the caption not checkable. The board is the fullest visual. Weak point: several state-law sources are search summaries only, which it says.

**2. everyman.** Correct central verdict and the widest claim coverage, including "unavoidable", the attorney advice, the caption and both teasers. All state rows are shown, with real growth and home value growth per state. Behind expert because it gives little sampling error, its arithmetic is by hand, one Alaska point rests on a secondary site, and it has no visual.

**3. askamerica.** Correct central verdict and grade. It adds useful points: the Zillow window does not match the tax window, sampling ties against inflation, and ATTOM effective rates. But it did not grade "unavoidable" or the attorney advice and did not record the caption. Its short answer omits the state rows: the growth percentages are in `claims.json` and the report, while the low-tax check is only asserted ("All ten values and percentages reproduce"). The missed lines are minor. They still count under the stated criteria of coverage and shown evidence, and everyman places second on those. askamerica's Zillow grade is better calibrated than everyman's and it has a visual. Listing the teasers as other articles' teasers, with a reason, is sound and is not counted against it.

**What would change the ranking.** askamerica would pass everyman if it recorded the missed lines and showed the state rows. The gap between the two is narrow: the central verdict and grade are identical.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Cause: incomplete claim extraction and a thinner row-level display. It skipped "unavoidable for most homeowners" and the sentence on the county assessor's appeal process and a tax attorney, did not record the photo caption, and did not show the low-tax rows. These are minor lines and the margin is narrow. It was not a wrong table, a wrong number or a skipped web search.

## Recipe check

- `fact-check-a-news-article` covers this. It already says to extract every assertion of fact, one per claim, so the missed lines are a reachable pattern not used.
- Patterns from the other arms worth teaching: compute tax divided by home value for every state, not only the nation; show dollar change beside percent change in the table itself; give margins of error for close ranks.
- A missing 1-year table did not cost the rank. The arm read the same Census files and reached correct figures.

Proposed broadening of `fact-check-a-news-article` (process only):
1. Sweep the text for advice, FAQ and photo caption lines, and give each a claim. Grade a factual line that cannot be confirmed, such as a caption's place and date, as "unsupported" with the search named, or list it as ungraded with a reason. Keep "not checkable here" for opinions and personal attacks, as step 6 requires.
2. For state property tax claims: query `census.acs_real_estate_taxes` for the warehouse's 5-year context. When the piece uses 1-year figures, read the 1-year B25103 and B25077 files, and report percent, dollar, inflation-adjusted and tax-to-value changes per state. `adjust_inflation` supplies the CPI step.
3. Put each checked table's rows in the report, not only a statement that all rows match.

Separate note for the engine, not the chosen resolution: a Bias score on a non-advocacy explainer, with items marked "toward their own case", reads as a claim the evidence does not support.

Proposed resolution: b — broaden `fact-check-a-news-article` so that every advice, FAQ and caption line is recorded and each checked table's rows are shown in the report.

## Corpus gaps stated

- "AskAmerica's warehouse holds only the ACS 5-year property tax table, through 2024." (answer)
- "The warehouse did not yet hold the 1-year 2025 real estate tax table, so the 2025 figures were read from the Census summary file and the 2019 figures from data.census.gov." (report)
- "AskAmerica's warehouse holds the ACS 5-year version of this table through 2024. That is a different measure (a five-year average)" (report)
- Filed by the arm, sourcing: "No ACS 1-year median real estate taxes (B25103) table, state and US, 2005-2025".
- Filed by the arm, defect: "describe_table returns no columns for census.acs_real_estate_taxes".
