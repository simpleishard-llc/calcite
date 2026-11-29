# Judge — news q4, Hechinger Report "These maps show how expensive state schools can be for low-income students" (2026-11-24), 2026-11-29

**Question/claim:** Fact-check the reporter's IPEDS analysis: at 291 of 553 public four-year colleges, families under $30,000 paid a net price of $10,000+ in 2023-24; in 34 states the flagship costs low-income students at least a third of household income; flagship examples (Alabama, Penn State, Michigan "just over $1,000", Illinois/North Carolina "roughly $2,000", NH/NJ/OR/IA); household income and share figures; a University of Alabama spokesman's figures. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Search snippets; College Navigator; Census ACS figures | IPEDS 2022-23 SFA files fetched from NCES; ACS 2024 medians; household-share figures | IPEDS 2022-23 (2023-24 file 404); ACS 2024; KFF |
| Overall grade | 1 | 1 | 1 |
| 291 of 553 | not checkable | 287 of 572 at $10,000+ (2022-23), about half | 302 of 668 (45%), different college set |
| 34 states | not checkable | unsupported: 28 of 48 flagships by its count | not checkable |
| Michigan / IL / NC | not checked | $4,926 / $3,883 / $3,165 vs article's ~$1,000 / ~$2,000; Michigan partially false | same three figures; Michigan gap flagged |
| Household shares (1 in 6, 1 in 4) | not checked | true | not retrieved |
| Spokesman figures | oddity noted (~$18,000 vs $19,000) | unsupported (al.com 403, no 2024-25 IPEDS) | not checkable |
| Framing | net price is aided-only, mixes years | one-third measured at top of bracket understates burden; single-year swings | modeled average, disclosed |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Askamerica and expert independently pulled the same IPEDS 2022-23 file and report identical flagship figures for Michigan ($4,926), Illinois ($3,883) and North Carolina ($3,165). Two arms reaching the same three numbers from the primary file is strong support that the article's "just over $1,000" and "roughly $2,000" do not match 2022-23, while leaving open that 2023-24 differs. Both say so.

Their headline replications differ (287/572 vs 302/668) because they used different college sets; both land near half, consistent with the article's direction. Askamerica alone attempted the 34-state count (28 of 48) and stated why it may differ (year, flagship list). Askamerica also checked the household-share claims and the loan-gap arithmetic, which expert did not.

The warehouse could not help: `edu.ipeds_student_financial_aid` has no net price by income band. Gap filed: #1652 (the columns are in the SFA file already ingested). Askamerica fetched NCES files with the client tools instead, which is the right fallback.

Shape: the spokesman's statement is `subject_claims` with speaker; household figures are `fidelity` (attributed to Census); the rest `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Replicated from the primary file, attempted every count including the 34-state figure, checked the income-share claims, and added a substantive framing point (bracket-top denominator). Grade calibrated.
2. expert. Same primary-file figures and same discrepancies, clearly caveated, but more claims left not checkable (34 states, household shares). Close to askamerica.
3. everyman. Census figures right; nothing replicated from IPEDS; most of the article's central claims left unchecked.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Nothing new to teach: when the warehouse lacks the cut, askamerica went to the primary federal file instead of secondary coverage. Gap filed: #1652. Askamerica is #1, so no loss resolution applies.
