# Judge — news q3, 2026-12-26

**Question/claim:** Fact-check of the Daily Caller, "Car Loan Delinquency Rates Even Worse Than During Financial Crisis" (Dec. 22, 2026). Article: https://dailycaller.com/2026/12/22/car-buyers-reckon-with-record-delinquent-debt

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search for "askamerica" in the everyman and expert answers, and in expert's HTML report, found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 25 | 24, plus 1 not checkable | 22 |
| Central claim | "True for the stock, not the flow" | "Mostly true, overreaches" | "Misleading without qualification" |
| Data | NY Fed PDF and workbook, BLS via FRED, Philadelphia Fed paper, ACS 2024 | Warehouse NY Fed, FRED and CPI tables, ACS 2020-2024, BEA, WSJ archive capture | NY Fed, BLS, BEA, FRED, Philadelphia Fed paper, ACS 2025 1-year, Brown tracker files |
| Headline figures | 5.66 vs 5.27; flow 3.02 vs 3.48; 30+ flow 7.96 vs 10.85 | same | same, plus all-debt 4.96 vs 11.90 |
| False claims | core inflation; year of the 5.0% | those two, plus $297,000,000 | core inflation; year of the 5.0% |
| Visual | one stock/flow line chart | three-panel board and report | multi-panel board and report |

## Verification

**Central claim, checked against the NY Fed workbook (HHD_C_Report_2026Q3.xlsx), downloaded for this judging.**
- Auto 90+ day share: 5.66 in 26:Q3, the series maximum. 10:Q4 was 5.27. 09:Q2 was 4.47.
- Flow into 90+ days: 3.02 in 26:Q3 against a peak of 3.48 in 09:Q2. 25:Q3 was 2.99.
- Flow into 30+ days: 7.96 against 10.85 in 09:Q2.
- Mean flow into 90+ days over 07:Q4-09:Q2 is 3.04. askamerica's "about equal to the recession average" holds.

All three arms have the right numbers and the same grade. The record holds for the stock and fails for new delinquency. "True for the stock, not the flow" and "misleading without qualification" say this more exactly than "mostly true".

**Why stock and flow differ.** The Philadelphia Fed paper (April 2026) says the record headline rate "is being driven by the accumulation of borrowers who entered delinquency in prior periods and have not yet exited through charge-offs or repossessions." It uses a 60+ day measure. expert reports this accurately. everyman quotes the stock-versus-flow finding and the account-management explanation. askamerica does not mention the paper or slower exits. It says only that the stock "includes charged-off and repossessed accounts still on credit reports".

**Other checks.**
- $297,000,000: the article's HTML prints it in a RELATED link whose URL says 297 billion. askamerica is right. everyman said it did not assess the link. expert does not mention it. It is a side link, not part of the article's argument.
- Renter burden, US 30%+: the Census 1-year table gives 48.3% of all renters and 51.8% of computable for 2025, and 48.2% and 51.8% for 2024. expert used the freshest year. askamerica used the pooled 2020-2024 file (47.6% and 51.1%), an older vintage than the 1-year release. The verdict barely moves.
- Claim 2 (the "total outstanding balance" sentence, credited to the NY Fed): askamerica graded it "true" on its own rate-times-balance product. It did not note that the sentence is garbled or that the agency makes no such comparison in its text, as far as expert read it. everyman wrote "true, but muddled". expert wrote "misleading / garbled".
- Claims 4 and 12: askamerica gave "mostly true" to the debt-explains-delinquency claim and to the rising repair borrowing trend. For the second, its own note says no measured trend was found. everyman wrote "unproven explanation" and "not independently measured". Those are better calibrated.
- Engine rating: `report.html` states "Verdict: Two Pinocchios" in the summary and computes Honesty 75/100 (capped by the central claim), Bias +43/100. It computes no separate Pinocchio number. The stated grade matches `agent.md`.
- askamerica's time chart plots Q4 of each year only. It hides the 09:Q2 flow peak of 3.48 that the text and the bar panel cite.
- expert's $1,357 rebuild from the Brown tracker files was not re-run here. expert's inflation-adjusted debt panel draws auto and card debt at 10x, which is hard to read.
- No fabricated figures found in the items checked.

## Ranking rationale

**1. expert.** It explains the central claim best: stock against two flows, all-debt delinquency, and the Philadelphia Fed finding on slow exits. It adds inflation-adjusted debt and debt against income, uses the 2025 ACS, and labels WSJ-dependent items "secondhand only". It flags the garbled NY Fed attribution. It misses the $297,000,000 error and covers the fewest claims.

**2. everyman.** It gets the central verdict right and supplies the outside explanation for the stock/flow split. Its grades on the causal and trend claims are careful. It is weaker than askamerica on coverage: no real-dollar computation, no check of the related link, no WSJ text. Some of its support for side claims is thin (a blog post, a business listing).

**3. askamerica.** It has the widest coverage and some finds of its own: the $297,000,000 error, inflation-adjusted household debt, the archived WSJ opening, and the likely source of the 3.8% mix-up. It also puts the stock/flow split ahead of its claim table and marks the headline as overreach. It ranks below everyman for two reasons: it omits the Philadelphia Fed finding that accumulated old delinquencies drive the stock, and it grades claims 4 and 12 "mostly true" on weak support. The gap with everyman is narrow.

**What would change the ranking.** If askamerica had stated that the stock is high largely because old delinquencies are not exiting, with the Philadelphia Fed source, it would pass everyman. A judge who weighs claim coverage above central-claim context would already put it second.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Concrete cause: askamerica did not surface the published dissent on the central measure. The run was served `surface-known-dissent-on-contested-claims` early, yet neither the answer nor the claims file shows the Philadelphia Fed analysis, and no search for one is visible in the logged calls or the claims file (the log holds connector calls only). A second, smaller cause is lenient grading of claims 4 and 12. The "mostly true" headline grade was within the current recipe (rule 45 caps a too-wide headline at that level), so that is partly a recipe limit. The warehouse data was right.

## Recipe check

- Worth teaching (from everyman and expert): when a "record delinquency" claim rests on a share of balances, find out whether new entry or accumulation drives it, and search for published work on that measure before grading.
- Existing coverage: `fact-check-a-news-article` and `surface-known-dissent-on-contested-claims`. `recipes.json` has no mention of `household_debt_credit`. The second recipe is general and was not acted on. Broaden the first.
- Direct reason: the arm called `find_recipe` on "auto loan delinquency rate compared with financial crisis, stock vs flow" and got the general fact-check recipe and two unrelated ones. It saw the issue, asked for guidance, and none existed.
- Worth keeping from askamerica: check figures printed in related-story links, and test nominal debt comparisons in real terms.
- Proposed warehouse method (process only):
  1. From `econ.household_debt_credit`, pull the full series for the loan type: `pct_balance_90plus_delinquent`, `flow_into_early_delinquency_30plus` and `flow_into_serious_delinquency_90plus`. For all-debt context, pull `balance_share_by_delinquency_status` separately; it is not split by loan type.
  2. Compare the current value with the past peak of each, not only the one the article names.
  3. Data trap: the 90+ stock includes severely derogatory balances that stay on reports after charge-off. A stock at a record with flows below peak is not evidence of record new distress.
  4. Before grading, web_search the measure with "stock versus flow" or "overstate" for a Federal Reserve analysis, and name it in the headline claim's reason.
  5. Tighten rule 45 for this case: grade a "worse than" delinquency claim that holds for the stock only, and fails for new entry, below "mostly true", and name the measures where it fails.

Cause class: (b).

Proposed resolution: b — broaden `fact-check-a-news-article` with a stock-versus-flow step for delinquency records, including a required search for published work on whether the stock overstates current distress.

## Corpus gaps stated

- "AskAmerica warehouse data was checked first; primary or other outside sources were used where no table exists." No specific table is named.
- Massad quote, "not checkable here": "Figurative speech from a shop manager describing his customers, so no evidence can test it; the wording, name and title match a Main Street Independent column, and the Journal original was not read past its opening." The claim's `searched`/`measure` fields show the warehouse was searched for delinquency terms. This is not a warehouse gap.

No "no table", "coverage gap" or "not in the warehouse" statement was made for a specific dataset.

**Seen in the call log, not stated in the answer (tool defect candidate):** `describe_table` on `census.acs_rent_burden_by_income` failed because the data server listed no column metadata.

**Open items for the orchestrator (need a live query):**
- `claims.json` gives October 2026 headline PCE as 3.90% "as since revised", while the release figure and askamerica's own chart show 3.8%. Check `econ.fred_indicators` PCEPI.
- Check whether the warehouse holds 2025 ACS 1-year rent burden, or only the 2020-2024 pooled figures used.
