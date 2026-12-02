# Judge — news q9, Insurance Journal / Bloomberg on US screwworm cases in November (2026-12-01), 2026-12-02

**Question/claim:** Fact-check the Bloomberg piece: more than 100 New World screwworm cases confirmed in the US in November, triple October and over half of all US cases since the outbreak began in June; far below the 95,000 cases of 1972; a larger Texas sterile-fly plant slated to become operational in April, with hiring begun last month; Mexico has more than 1,500 active cases; USDA will not halt Mexican cattle imports. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| >100 in November, over half | supported: 104 of 191 (TPR citing USDA) | true: 104, 191; 191 confirmed by USDA's Nov 30 post | verified: 104, 191; first case June 3 |
| Triple October | plausible, October count not found | mostly true: 104/36 = 2.9x | 2.9x |
| 1972: 95,000 | right order of magnitude (Texas ~90,000) | unsupported: NAL gives 90,000 for Texas alone | Texas 90,000 only; also a part-year count under a sterile-fly program set against a peak year |
| Plant "operational in April" | probably overstated: construction done April 2027, production mid-2027 | mostly true: construction finishes April 2027, production starts 2027 | misleading: April 2027 is construction completion; USDA targets 100M flies/week by November 2027 |
| Mexico >1,500 active | not checkable | unsupported (dashboard returned nothing) | supported by a secondary report |
| Omitted context | sterile-fly shortage is the main constraint | 94 of 191 cases are inactive; more surveillance raises detections | comparison and timing framing above |
| Visual | none | report.html | agent-report.html, agent-dashboard.png |

## Verification

All three take the US counts from the same Texas Public Radio report of USDA's snapshot (104 in November, 36 in October, 191 total); askamerica adds USDA's own Nov 30 post for the total. The warehouse has no animal-disease detection data (filed today as govdata-ops #1847), so no persona could test the counts against a government table.

The plant claim is the main point of difference. USDA's Nov 10 release (read by askamerica) states construction completes April 2027 and production begins in 2027; expert found USDA's 100-million-flies-per-week target for November 2027. "Operational in April" therefore overstates how soon relief arrives, which both unaided personas flagged and askamerica graded as mostly true. Askamerica's finding that 94 of the 191 cases are already inactive is useful context the others lack.

Claim shape: Bloomberg's own assertions, all `author_claims`; the USDA quote ("tightly monitored") carries no figure. Compliant.

## Ranking rationale

1. **expert** — matches the counts, finds the Mexico figure, and makes the two framing points that matter most to a reader: the plant's real production date and the unfair 1972 comparison.
2. **askamerica** — the best primary sourcing (USDA's release and post) and the inactive-case context, but too lenient on the plant timing and left the Mexico figure open.
3. **everyman** — right on the counts and the plant, from search summaries only.

What would change it: if the inactive-case share is weighed above the plant timing, askamerica would lead; the two are close.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Evidence from both unaided personas: a facility's "operational" date should be graded against the agency's stated production date, not construction completion. One instance; not yet a recipe. The data side of the loss (no APHIS detection table) is filed as #1847.
