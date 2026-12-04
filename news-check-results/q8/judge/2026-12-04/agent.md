# Judge — news q8, KFF Health News "Alcohol and suicide" (Aneri Pattani, 2026-12-03), 2026-12-04

**Question/claim:** Fact-check KFF Health News's claims that the U.S. suicide rate has mostly risen for over 20 years, peaking at 14.2 per 100,000 in 2018 and 2022; that alcohol is involved in about a third of suicides; that alcohol groups spent over $28.5 million on lobbying; and its account of federal alcohol policy (the CDC alcohol program closed, the January 2026 dietary guidance, the NCAA ad deal, the Great American Recovery Initiative). Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (provisional) | 0 | 0 |
| 14.2 in 2018 and 2022 | not checked | true (NCHS); warehouse crude rate 1999-2020 peaks 2018 | true (NCHS, NIMH) |
| "About a third" alcohol | not checked | mostly true: NVDRS 38.4% of tested decedents, only 50.3% tested; presence is not cause | true: 30-40% of tested, presence is not cause |
| $28.5M lobbying | not checked | unsupported (OpenSecrets 403) | not checkable (blocked) |
| Policy claims | CDC program, dietary guidance | all true, including EO 14379 and the NCAA wording caveat | all true |
| Other findings | causation caveat | rate fell to 13.7 in 2024; Marshall quote worded two ways in one article | rate 13.7 in 2024; CDC finds no significant change 2017-2024 |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica and expert agree on every figure they both checked. The NCHS values (14.2 in 2018 and 2022, 13.7 in 2024) are the published age-adjusted rates.

One catalog miss: askamerica read `health.cdc_wonder_cause_of_death` (D76, 1999-2020, crude rate) and said the warehouse does not cover 2022. The health schema also holds `cdc_wonder_cause_of_death_2018_2024` and a 1999-2024 union. It is a longer-coverage sibling it did not find, though it reached the right 2022 figure from NCHS on the web, so no graded claim was affected.

Claim shape: KFF's own assertions are `author_claims`, figures the piece attributes to studies or OpenSecrets are `fidelity` audits, and Mike Marshall is `subject_claims` with speaker. Compliant. Engine rating (0) matches the summary.

Gap audit: the alcohol lobbying total depends on OpenSecrets's proprietary industry coding (raw LDA filings carry no industry code), and NVDRS toxicology microdata are restricted-access. Neither is a public dataset to file against. Nothing filed.

## Ranking rationale

1. **askamerica** — read the article directly and checked every claim the two stronger arms checked, with more specific evidence: the NVDRS testing share that shows "a third" understates the tested rate, the precise executive order, the loose NCAA "$300 million" wording, and the inconsistent quote. Its one miss, the 2018-2024 table, did not change a grade.
2. **expert** — the same verdicts and a useful CDC trend-significance point, but it read the article through a summarizing fetch and gave less specific evidence on the alcohol share.
3. **everyman** — checked the policy claims only.

What would change it: this is close. Expert's trend-significance point is as valuable as any of askamerica's extras, and a reader who weighs it more could tie the two.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Watch item, not yet a recipe: askamerica stopped at the 1999-2020 cause-of-death table when a 2018-2024 sibling exists. If this recurs, the table comment on `cdc_wonder_cause_of_death` should point to the union view for years after 2020.
