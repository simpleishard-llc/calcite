# Judge — news q5, Governing "The growing statehouse power of Democratic women" (2026-11-25), 2026-11-29

**Question/claim:** Fact-check the article: women will hold more than 2,500 state legislative seats, a record; Democratic women gain about 300 and Republican women lose about 200; women hold at least half the seats in six states; about twice the 1990 level; Texas Democrats' first House majority since 2002; Georgia, New Mexico and Texas "firsts"; Paxton dropped lawsuits after the election; quotes from Debbie Walsh and Sean Rankin. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | CAWP projection (via search); news coverage | Stateline syndicated copy of CAWP figures; NPR; Texas Tribune; CBS Austin; court filings coverage. Warehouse: nothing applicable | CAWP figures via snippets; 2026 news coverage |
| Overall grade | 1 (provisional) | 0 | 1 |
| Claims graded | about 12 | 13 (11 author, 2 subject quotes) | 16 |
| Record 2,559 | supported | true | verified |
| D +300 / R −200 | CAWP D 1,590 to 1,862 (+272), R 867 to 675 (−192) | R −192 true; D "about +260" by arithmetic, mostly true | partly verified |
| Since 2002 | not raised | mostly true (sources say 2003) | nuance (2003) |
| Paxton suits | dropped suits found date to 2025; unverified | CAIR suit and two doctor suits dropped in November; abortion-pill suits unsupported | CAIR and NCAA suits dropped; gender-care case unverified |
| Thompson speaker | overstated: vote is Jan 12 | not graded | likely first Black woman speaker |
| Visual | none | report.html | agent-dashboard.png, agent-report.html |

## Verification

The arms agree on the record (2,559 projected, prior record 2,488) and Republican women (867 to 675). On Democratic women, everyman reached CAWP's own figure (+272); askamerica could not read CAWP (403) and derived about +260 from totals, which is consistent (2,559 − 2,488 = 71 total; 71 + 192 = 263, with independents and others explaining the rest). Both support "about 300" as a modest overstatement.

All three found the article's "since 2002" should be 2003 or left it unraised. Askamerica and expert both confirmed the CAIR suit was dropped; everyman did not find it, so its "unverified" on Paxton is a search miss rather than a finding.

Askamerica rated the piece 0 while leaving four claims unsupported (1990 comparison, abortion-pill suits, both quotes) and one mostly-true overstatement. Expert rated 1 on a similar evidence base. With the "conservative retreat" framing resting partly on the unconfirmed abortion-pill suits, 1 is the better calibrated grade.

The warehouse contributed nothing on any claim: `officials` covers Congress, governors and federal races, not state legislatures. Gap filed: #1653 (state legislator roster/composition by party and gender).

Shape: Walsh and Rankin quotes are `subject_claims` with speakers. Compliant.

## Ranking rationale

1. expert. Most claims checked (16), confirmed the dropped suits, caught 2002 vs 2003, flagged the unconfirmed speakers, and gave a calibrated 1.
2. askamerica. Close to expert on content: named the six states, gave the Republican before/after counts, reasoned through the Democratic figure, caught 2003. Weaker on calibration (0 with four unsupported claims). No data advantage: nothing in the warehouse applies. If its arithmetic and source-trail are weighted above the grade label, it ties expert.
3. everyman. Found CAWP's exact Democratic figure and a fair Thompson caveat, but missed the November suit dismissals and graded the central framing claim unverified on a search miss.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check and resolution

askamerica is not #1. Cause: no state-legislature data in the warehouse, so the connector added nothing and the arms competed on web research; plus a lenient overall grade. Resolution (one): govdata-ops #1653, a sourcing gap for state legislator composition. No recipe change: the grade leniency is a single instance and the engine computes the rating from claim verdicts.
