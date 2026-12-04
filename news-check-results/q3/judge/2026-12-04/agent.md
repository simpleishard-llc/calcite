# Judge — news q3, American Farm Bureau Federation "Net Farm Income to Come in Below Expectations" (2026-12-02), 2026-12-04

**Question/claim:** Fact-check AFBF's reading of USDA's December 2026 farm income forecast: net farm income $144B, down 11.8% and $15B below September; record $498B expenses; $44B federal payments, "one-third" of income excluding payments; crop receipts $253.7B; egg receipts down 68.5%; real-terms comparisons. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 0 |
| Headline income, expenses, payments | match ERS pages | match `ag.ers_farm_income` (Dec 2 release) | match ERS data |
| Crop receipts $253.7B vs $257B | not noticed | flagged: warehouse $257.4B, $253.7B looks like the September figure | not noticed |
| "One-third" payment share | not noticed | partially false: 44% of income excluding payments, 30.4% of net farm income | noted 30% of net farm income only |
| "$18.1B revised upwards" | not noticed | partially false: a year-over-year rise, not a revision | not noticed |
| Real-terms claims | not checked | recomputed with the table's GDP deflator (-28.4%, -14.8%; fuel highest since 2014) | consistent by derivation |
| Record expenses | not checkable | true (record $497.9B) | not confirmed as a record |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

A direct query of `ag.ers_farm_income` (state='US', category 'Net income', subcategory 'Farm income') returns 162,767,630 for 2025 and 143,577,781 for 2026, in thousands of dollars: $162.8B to $143.6B, -11.8%. That matches all three arms. Askamerica's September and February vintages came from Farm Policy News and AgDaily coverage, which it disclosed. The warehouse keeps only the latest release.

Claim shape: the piece is AFBF's own analysis with no quoted third party, so all claims are `author_claims`. Compliant. The engine rating (1) matches the summary.

Gap audit: prior ERS forecast releases are not kept in the warehouse, so revision claims ("$15B below September") need secondary sources. Filed as govdata-ops #1932 (type:sourcing, kind:gap, schema:ag, status:open), verified open.

## Ranking rationale

1. **askamerica** — the only arm that found the piece's internal errors: the inconsistent crop-receipt figure, the wrong "one-third" share, and the year-over-year rise mislabelled as a revision. It also recomputed the real-terms claims from the deflator column instead of accepting them.
2. **expert** — every headline figure matched to ERS, with useful context, but it missed all three internal errors and graded 0 as a result.
3. **everyman** — same headline matches with less depth, no errors found, and claims taken from fetch summaries.

What would change it: little. The three errors are small, but only one arm caught them, and catching them is the point of the exercise.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing new. Askamerica read the release table directly and checked internal consistency without prompting.
