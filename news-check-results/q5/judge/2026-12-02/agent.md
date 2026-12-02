# Judge — news q5, Hawaii News Now on UHERO special-education achievement report (2026-11-30), 2026-12-02

**Question/claim:** Fact-check the story on UHERO's report: Hawaii students with IEPs rank last in the nation on NAEP (about 3% proficient in reading; about 85% below basic in reading and 80% in math); Hawaii has some of the nation's most favorable special-education staffing ratios; results near the bottom for two decades; Hawaii students with IEPs use NAEP accommodations less; states that separate accommodations from modifications on IEPs do better; a quote from the report's author. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| 3.0% / 2.5% proficient, 51 of 51 | supported | true | true |
| Below basic 85% / 80% | supported | true (15.0% and 19.6% at basic) | true (85.0%, 80.4%) |
| Staffing "some of the most favorable" | supported | true; report says the most favorable, slight understatement | rank 1 of 51 |
| Non-IEP students on par | supported (report) | tested in warehouse: Hawaii all-student 2024 NAEP within about 2 points of national in all four tests | report |
| Accommodations | possible factor, not proven | lowest math accommodation rate of 51; matching the median would close only about 40% of the reading gap (~1.5 pts) | possible factor, association only |
| Bond-Smith quote | found in the UH news release | not graded | not found in the report text |
| Context added | 3% averages grades and cycles; fewest IEP students | 3% averages grades and cycles; lowest IEP enrollment (11% vs 15% median); single source, no DOE response | averaged figures; not peer reviewed; author is a parent representative on the state Special Education Advisory Council |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

All three agree on every headline figure, and all three take them from UHERO's report; none pulled NAEP's own disability-status tables. The warehouse's NAEP tables are all-students only (filed today as govdata-ops #1842), so askamerica could test only the non-IEP comparison against warehouse data, which it did: Hawaii's all-student 2024 scores sit near the national mean, consistent with the report's claim.

Askamerica's quantification of the accommodations effect (closing about 40% of the gap) is a figure it derived from the report's own rates; it is labeled as such. Expert's disclosure of the author's advisory-council role is a material context point neither other persona raised. Everyman's location of the quote in the UH news release resolves what expert could not find in the report itself.

Claim shape: the article relays the report's findings as fact; all claims are `author_claims`. The one quote (Bond-Smith) is a characterization of the finding, not a separate figure. Compliant.

## Ranking rationale

1. **askamerica** — every claim checked against the report it read directly, the one warehouse-testable claim tested, and the two most decision-relevant context points (small, selectively identified IEP population; accommodations explain only part of the gap) quantified.
2. **expert** — same verification with a precise figure set and the author-role disclosure; did not test anything outside the report.
3. **everyman** — accurate, found the quote's source, but worked from an article summary.

What would change it: weighting the author-role disclosure above askamerica's quantified context would put expert first; the difference is small.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing to teach: askamerica already used the warehouse for the one claim it could, and the missing subgroup data is a sourcing gap (#1842), not a method gap.
