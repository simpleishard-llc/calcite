# Judge — news q3, LendingTree "Childcare for 2 Kids Costs More Than Rent in 93 of the 100 Largest US Metros" (updated 2026-11-30), 2026-12-03

**Question/claim:** Fact-check LendingTree's study that child care for an infant and a 4-year-old costs more than a two-bedroom rent in 93 of the 100 largest metros ($2,412 against $1,736 a month), and that rent rose 10.5% from January 2017 to January 2025 while child care rose 40.3%. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 2 |
| Rent "rose 10.5%" | looks low, from memory | false: BLS CPI rent +41.5% | false: BLS CPI rent +41.6% |
| 93-of-100 and 13-of-100 counts | not checkable | recounted from the article's own table | not checked |
| Metro rents | not checked | set beside FY2026 Fair Market Rents for three metros | not checked |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

FRED series CUUR0000SEHA reads 303.467 for January 2017 and 429.506 for January 2025, a rise of 41.5%. Askamerica's index values match exactly. Expert's values (305.286 and 432.193) match neither the seasonally adjusted nor the unadjusted series, though the percentage is nearly the same.

One statement in the askamerica answer is wrong: it says BEA regional price parities are not in the warehouse. They are, in the econ schema (tables SARPP and MARPP). It did not use them, and no graded claim depends on them.

`housing.fair_market_rents` ends at FY2026, as the answer says. Filed as a defect. No child care price table exists. Filed as govdata-ops #1867.

Claim shape: the study's own figures are `author_claims` and Matt Schulz is a `subject_claims` speaker. Compliant. The stated rating matches the engine's.

## Ranking rationale

1. **askamerica** — caught the one real error with the exact index values, showed that it reverses the rent comparison the article draws, and recounted the metro table.
2. **expert** — caught the same error and drew the same conclusion, with less of the piece tested and index values that do not match the published series.
3. **everyman** — suspected the rent figure but did not check it.

What would change it: expert's grade of 2 for that error is defensible. If it had also tested the metro counts the two would be nearly level.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing new. Both stronger answers compared a stated price change with the published index, which the article-check recipe already covers.
