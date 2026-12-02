# Judge — news q4, WBNG on NY Comptroller health premiums report (2026-12-01), 2026-12-02

**Question/claim:** Fact-check WBNG's report of the NY Comptroller's premiums study: NY 2025 employer premiums highest in the nation for single coverage ($10,913 vs $9,025) and second for family ($29,752 vs $26,281); 17% above the national average; 2016-2025 growth 65% single, 54% family vs 48% national, 39% NY median earnings, 26% Northeast inflation; employee contributions $2,231 single and $7,075 family, "the third-highest amount in the nation"; KFF marketplace figures; Essential Plan enrollment down nearly 259,000. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. The askamerica answer judged here is a rerun on the engine-dev jar carrying today's broadened `fact-check-a-news-article` item 2 (an earlier askamerica pass is kept outside the results tree). Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. The article's wording "Those with family coverage paid $7,075, the third-highest amount in the nation." was confirmed by a fresh fetch today.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (provisional) | 1 (says the false rank alone merits about 2) | 1 |
| Premium levels and ranks | consistent via secondary sources | true, AHRQ 2025 state tables (Alaska $10,630 single, first in family) | true, AHRQ MEPS-IC |
| "Third-highest" family contribution | not checked | false: 23rd of 51, below US $7,314 | false: 23rd of 51, below US $7,314 |
| 17% above national | discrepancy (20.9% single) | mostly true: blends 20.9% single and 13.2% family | not separately graded |
| Northeast inflation 26% | not checkable | unsupported; says the warehouse has no Northeast CPI series | about 31% from BLS; premium growth still exceeds it |
| Median earnings 39% | not checkable | unsupported | not checkable (Census API key) |
| Marketplace 41% | not checkable | mostly true: 34/29/72 by tier | not reproduced: 34/29/72 by tier |
| Essential Plan -259,000 | not checkable | unsupported (only gross 450,000 found) | real; omits QHP +46,320, net -212,609 |
| DiNapoli quotes | none seen | not graded (opinion) | match press release |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Both askamerica and expert rank the family employee contribution 23rd of 51 from AHRQ MEPS-IC and set it below the US average of $7,314; this is the piece's one false claim, inherited from the Comptroller's chart. Their premium figures agree with each other.

Askamerica's statement that the warehouse has no Northeast CPI series is wrong: `econ.regional_cpi` carries the Northeast all-items series (CUUR0100SA0). It therefore left the 26% inflation claim unsupported where expert computed about 31% from BLS, which shows the article understated inflation while its conclusion still holds. Askamerica also left the Essential Plan decline unsupported, while expert reproduced it from the report's tables and found the offsetting QHP rise. `census.acs_earnings_by_education` (state median earnings, through 2024) could have tested the 39% earnings claim; neither persona used an equivalent.

Askamerica's distinct contributions: the employer-versus-worker split of the family premium cost, and the breakdown of the unexplained 17% figure into its single and family gaps.

Claim shape: the article's figures are `author_claims`; the two DiNapoli quotes are statements of opinion with no figure to test. Compliant.

## Ranking rationale

1. **expert** — finds the false rank, reproduces the inflation and Essential Plan figures from primary data, checks the quotes, and identifies the net enrollment omission.
2. **askamerica** — finds the false rank and adds two framing points, but leaves two checkable claims unsupported, one on a wrong statement that the warehouse lacks a series it holds.
3. **everyman** — never reached the report; most claims unchecked.

What would change it: if askamerica had used `econ.regional_cpi` and the report's enrollment tables, it would match expert on every claim and lead on framing.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Today's item 2 change was exercised: the rank claim was extracted and tested across every state. The remaining gap (asserting a series is absent without a search_catalog for it) is a catalog-navigation miss on one run, not yet a repeated pattern; no further change.
