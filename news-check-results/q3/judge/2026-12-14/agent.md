# Judge — news q3 — Chalkbeat New York, "NYC charter school funding gap grows, IBO report finds", 2026-12-14

**Question/claim:** Fact-check https://www.chalkbeat.org/newyork/2026/12/07/nyc-charter-school-funding-gap-grows-ibo-report-finds/ . Central claim: NYC charters get thousands of dollars less per student than district schools, and the gap has widened. Disputed sub-claims: "about 5% less" (the $1,200 residual gap) and "real growth about 24% since 2016-17".

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. A grep of the everyman and expert answers for "askamerica" found no match, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Chalkbeat via WebFetch summary, NY1, search snippets | The 74 republication, IBO disability PDF, Chalkbeat 2015/2016/2023/2025/2026 pieces, warehouse edu.f33_district_finance, CPI-U | The 74, NY Post via DNYUZ, search summaries |
| Vintage | 2024-25 | 2024-25 (IBO), F-33 2015-2024 | 2024-25 |
| Pinocchio grade | 1 (provisional, low confidence) | 1 | 0 (with framing caveat) |
| Claims graded | 11 rows | 14 in claims.json | 8 bullets |
| Central claim verdict | Not independently verified; gap matches NY1 | Mostly true, widening backed by Chalkbeat 2016 IBO figures ($29 gap in 2014-15 vs $5,300-$10,500 now) | Accurate; secondary corroboration only |
| "5% less" | Not checkable here | Wrong base: 3.8% of $31,700, "only works against an unstated, smaller base" | Verified (The 74 matches) |
| "Real +24%" | Matches a search summary, not independent | Not reproducible (F-33 about +11% real); graded unsupported | Corroborated by The 74 |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

claims.json verdicts: 7 mostly true, 1 true, 4 unsupported, 2 not checkable here. The report.html rating line reads "Rating: 1 Pinocchio" and agent.md states 1 Pinocchio. No mismatch.

## Verification

Central claim and the two disputed claims, checked today against The 74 republication and the Chalkbeat article (WebFetch; the IBO PDF itself was not reachable, as all three arms also found).

- 24% real growth. The 74: district per-student funding "has increased roughly 24% since the 2016-17 school year"; Chalkbeat: "Adjusted for inflation, per-student funding at traditional public schools has increased roughly 24%", charter growth under half. The article reports IBO's figure and gives no IBO deflator. It holds as an accurate report of IBO. askamerica's check used Census F-33 for NYC DOE, 2017 to 2024, nominal +42% and about +11% real with CPI-U. That is a different series (all-fund district spending per enrolled pupil, different years, different deflator) and cannot confirm or refute an IBO general-education figure. Calling the 24% "unsupported" is defensible only as "not independently reproducible". Using it as a deduction is a miscalibration. expert's "corroborated" is also weak: The 74 is a republication, not a second source.
- 5% less. The 74: "Excluding pension and facilities costs, charter schools receive about $1,200 less per general education student", "or about 5% less". $1,200 / $31,700 = 3.8%. $1,200 / 5% = $24,000, which is about $31,700 minus pensions ($4,080) minus a facilities share. So 5% is consistent with a district base net of pensions and facilities, which is the natural base for a like-for-like comparison. The article does not state the base; that is a framing gap, not an error. askamerica was right that the base is unstated and right that 3.8% is the figure on the full base. It was wrong to treat that as evidence against the 5%. The arm that holds up here is expert (verified against The 74), with askamerica's note as a fair framing caveat. everyman's "not checkable" is wrong: The 74 states the figure, and everyman did not read it.
- Central claim (gap exists and widened). Numbers reconcile: 21,200/31,700 = 33.1% less; 26,400/31,700 = 16.7% less; 4,080/5,300 = 77%. All three arms did the first check or cited it. Only askamerica tested "widened" against earlier IBO figures (Chalkbeat 2016). That supports the direction. Verdict supported by the sources: mostly true to true, with the unstated bases as the only framing issue.
- Other items. The 60% state reimbursement of charter rent subsidies appears in the Chalkbeat article itself; askamerica graded it unsupported for lack of an independent source, which is fair. The charter share 16% vs 8% in 2014: askamerica found Chalkbeat's 2025 piece saying 6% a dozen years ago; this is a real inconsistency only the askamerica arm caught. everyman noted NY1's 148,000 vs "over 150,000"; expert cited NY Post at 152,000. These are minor and year-dependent.
- Stale vintage / wrong table: none. Warehouse use (F-33) was labelled as a different, broader measure.
- Open item for the orchestrator: askamerica's warehouse numbers (NYC DOE leaid 3620580, 995,192 in 2015 to 845,509 in 2024; spending per pupil $21,980 in 2015) can only be checked by a live query. Not checked here.

Which arm's verdicts on the two claims hold: on "5% less", expert holds (verified), askamerica's base observation holds as a caveat but its implied doubt does not, everyman fails. On "real 24%", all three report the same IBO number; expert and everyman are right that it matches the sources; askamerica's "not reproducible" is true but not a defect in the article.

## Ranking rationale

1. askamerica. Widest coverage (14 claims), the only arm that read The 74 verbatim and a second IBO document, the only one to test the "widened" claim against earlier IBO figures, and the only one to catch the 6%/8% charter-share conflict. Honest about access limits. Weaknesses: the 5% and 24% treatment above, and the Pinocchio 1 leans on them, so the grade is somewhat harsh.
2. expert. Clean and correct on both disputed claims, correct on the arithmetic, caught that NY Post's "20% to 50%" is looser than Chalkbeat. Thin coverage, no historical test of "widened", and "corroborated" rests on republications. Grade 0 is reasonable for the numbers.
3. everyman. Never reached The 74, so marked the 5% claim and most others "not checkable" when a source existed. Honest and calibrated about its limits, but the least evidence.

What would change the ranking: a live check showing the askamerica F-33 figures are wrong would drop it below expert. If the IBO report shows the 5% base differently from $24,000, expert's "verified" would weaken.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- everyman/expert did nothing askamerica missed. askamerica's own pattern worth keeping: testing the 5% base by arithmetic. Its weak step was comparing a publisher's real-dollar growth figure with a differently scoped F-33 series and then grading it unsupported.
- Existing recipes: `fact-check-a-news-article`, `deflate-multi-year-dollar-comparisons`, `reconcile-diverging-real-dollar-adjustments`. The last one covers this case if it says: when a source's real-growth figure differs from a warehouse series with different scope, grade "not reproducible, different measure", not "unsupported". A small broadening of that recipe is warranted, plus a rule in fact-check-a-news-article that a percent with an unstated base is first tested against the net-of-exclusions base the text implies (here $31,700 minus pensions minus facilities) before being marked inconsistent.
- askamerica is #1, so no cause classification is required beyond the note above.

Proposed resolution: b — broaden `reconcile-diverging-real-dollar-adjustments` and `fact-check-a-news-article` to test an implied net base for unstated-base percentages and to grade scope-mismatched series as not reproducible rather than unsupported.

## Corpus gaps stated

- "The warehouse has no charter-level funding table, so the only warehouse check is NYC DOE district data in edu.f33_district_finance."
- IBO funding report: "returned HTTP 403" (access, not corpus).
- Autism charter share of 6%: "sits in a chart I could not extract as text".
- Two claims graded "not checkable here" in claims.json (Merriman and Gendar quotes, "opinion, so ungradable"; wording appears only in the article and its republication).
- Four claims graded "unsupported": real +24% growth ("F-33 shows +42% nominal and about +11% real ... a different and broader measure"), the $19,000 state formula figure, the 60% rent reimbursement, and the Charter Center commissioning the report ("No independent source was found").
