# Judge — news q5, Empire Center "Taxes: How New York Compares With Other States, 2026" (2026-12-02), 2026-12-04

**Question/claim:** Fact-check the Empire Center's comparison of New York taxes with other states. The claims: state income tax of $3,060 per resident in FY2025, 3rd in the nation; state-and-local income tax of $3,475 (first counting local); corporate collections up from $5.1B in FY2021 to $26.8B in FY2025; a combined 8.54% sales tax, 10th; property tax of $3,538 per resident, 3rd; a $6,706 median homeowner bill, 4th; and the CBC's 17.44% combined NYC corporate rate. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 (provisional) | 0 | 0 |
| Claims assessed | about 10, two outside checks | 12 graded | 47 |
| $3,060, 3rd | "conflict" with a Fox TV figure of $4,399 | true from the Census FY2025 STC flat file (web); 3rd over Oregon by about $0.8 | reproduced with the full top-15 ranking and the US average of $1,517 |
| State+local $3,475 | not checked | true, from `fiscal.govt_finance_by_unit` | reproduced |
| Corporate $5.1B to $26.8B | not checked | true, from `fiscal.state_corporate_income_tax_collections` | partly; history before FY2025 not reproduced |
| Property tax $3,538, 3rd | not checked | unsupported: unit-file sum gives $3,277 (sample year) | not reproduced |
| Small errors found | none confirmed | "46 states" should be 45 | "46 states" should be 45; PA's $1,823 / 28% not reproduced; NY vs CT median inside the MOE |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's warehouse reads are sound where the warehouse has the series. Corporate collections match `fiscal.state_corporate_income_tax_collections` exactly. State+local income tax of $3,474.5 comes from summing T40 in `fiscal.govt_finance_by_unit` against `census.pep_population_estimates`. Its property tax per resident ($3,277) comes from the same unit file, which in FY2024 is a sample, so the shortfall against the article's $3,538 is a data-basis problem, and askamerica correctly declined to call the article wrong. The income-tax rank came from Census's own STC file on the web, because the warehouse holds only the corporate item of that survey.

Everyman's "conflict" rests on a TV station figure ($4,399) that measures something else. It is not a real contradiction, and it drove a provisional grade of 2.

Claim shape: the piece has no quoted third party; all claims are `author_claims`. Compliant. Engine rating (0) matches the summary.

Gap audit: no warehouse table for the Census state tax collections beyond corporate, and none for the published state-and-local finance aggregates by state. Filed as govdata-ops #1935 (type:sourcing, kind:gap, schema:fiscal, status:open), verified open.

## Ranking rationale

1. **expert** — reproduced 15 claims from raw Census files, including the full income-tax ranking, and checked 47 claims in all. It found the same small errors askamerica did plus two more, and was frank about what it could not reproduce.
2. **askamerica** — accurate on everything it graded, with the right data-basis caution on property tax and the sharp point that NY's 3rd place is a statistical tie. It covered about a quarter as many claims.
3. **everyman** — raised a false conflict from a mismatched source and checked little else.

What would change it: breadth decides the order between expert and askamerica. With STC and state aggregates in the warehouse, askamerica could have reproduced the rankings directly in a few queries.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Resolution (askamerica not #1)

The loss traces to a real data gap: missing Census state tax collections (all items) and state-and-local aggregates. Askamerica had to fall back to the sample unit file, which cannot reproduce published state totals in non-census years. Resolution: govdata-ops #1935 filed.

## Recipe check

Worth noting for a future recipe once #1935 lands: state per-resident tax ranks should come from the published aggregates, not from summing `govt_finance_by_unit` in a sample year. Askamerica already recognised the problem unprompted, so no recipe now.
