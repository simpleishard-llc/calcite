# Judge — news q3 bridge-great-lakes-science-workforce-cut-25-percent, 2026-12-11

**Question/claim:** Fact-check Bridge Michigan (2026-12-09), "Report: Trump has cut 25% of federal workers supporting Great Lakes science" (IAGLR / U-M Water Center report).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; report not found | Report PDF read in full, BLS API, econ.federal_debt, JEC, NPR | Secondary summaries (CASRAI, phys.org, Fox2), Treasury API, FRED, JEC |
| Pinocchio grade | 1 (provisional, low confidence) | 1 | 2 |
| Claims graded | 9 (most "not checkable") | 12 in claims.json (11 article claims plus one related headline) | 9 |
| Central claim verdict | Partly checkable; figures not checkable | Mostly true (24% not 25%; counts resignations) | Supported at medium confidence (secondary) |
| Debt claim | Not examined | False: deficit mislabeled as debt; debt +12.7% | False: same finding; debt +12.6% |
| Buoys 17 to 3 | Not checkable | Unsupported (wrong, see below) | Supported |
| Visual | none | dashboard.png and report.html | dashboard png and html |

## Verification

- Central claim: the arms agree it is roughly right. The report, as read by askamerica, says about 1,800 (24%) terminated or resigned, Jan 2025 to Jan 2026. Expert's secondary sources match (1,632 net plus about 200 Army Corps). Askamerica's "mostly true" is the best calibrated verdict.
- Buoys: I checked this. WebFetch of phys.org (https://phys.org/news/2026-12-federal-severely-disrupted-great-lakes.html) returns: "In western Lake Erie, for instance, the number of harmful algal bloom monitoring buoys fell from 17 to three in 2025." So the figure has a source and expert is right. Askamerica graded it "unsupported" after searching only the report PDF and NOAA pages. This is a wrong verdict where evidence existed. Everyman said "no primary source found", which is also a miss.
- Debt: all arms that checked agree it is the FY2026 deficit ($1.992T, JEC, +12.23%), not debt. Orchestrator live check: econ.federal_debt tot_pub_debt_out_amt was 36,218,258,403,326 on 2025-01-21 and 40,826,500,329,547 on 2026-12-08. That is +12.72%. Askamerica's "$36.22T to $40.83T, +12.7%" matches after rounding. Expert's $36.21T (Jan 17) to $40.79T (Dec 9) also fits Treasury data. Everyman missed this claim entirely.
- Workforce: BLS CES9091000001, 3,010k to about 2,677k. Askamerica and expert agree (-333k vs -325k to -340k). Both true.
- EPA Region 5 569 (26%): askamerica read it in the report table, true. Expert called it unverified and noted that Fox2 describes 569 as EPA Great Lakes employees, not clearly Region 5. Everyman: not checkable. Askamerica has the primary evidence here.
- Askamerica engine rating vs agent.md: report.html states "Rating: 1 Pinocchio", the same as agent.md. No mismatch. Report honesty scores are 75/100 for the author claims and a separate line for a related headline claim.
- Calibration: everyman marked 6 of 9 claims "not checkable here" because it never reached the report. Askamerica's "not graded" items (private quotes, NYT 403) were reasonable.

## Ranking rationale

1. askamerica: read the primary report and verified the central claim, EPA 569, GLERL 35-40%, 214 survey with non-representativeness caveat, and budgets against it. It also caught the debt/deficit error with a warehouse query and verified headcount with BLS. Its one real error is the buoy "unsupported" verdict, and it flagged that as a source gap, not a falsehood.
2. expert: caught the debt error and the buoy sourcing, but could not read the primary report, so EPA 569 stayed unverified and the central claim rests on secondary summaries. A 2-Pinocchio grade for one wrong aside is harsher than the evidence in the other claims supports, but defensible.
3. everyman: never found the report, marked most claims not checkable, and missed the debt claim, which is the one clear error in the article. The 1-Pinocchio grade is provisional with low confidence.

What would change the ranking: if the buoy figure is judged a central claim, expert would move ahead of askamerica, since askamerica graded it unsupported where a source existed.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

The "fact-check-a-news-article" recipe exists and covers this. Askamerica followed it, including reading the linked primary PDF and using Treasury data. The one gap: for a claim attributed to a subject (the buoy count came via Shriberg), askamerica did not search for press coverage of the report (phys.org, Fox2, CASRAI) that restates it. A line in the recipe to search secondary coverage of the report before grading a report-derived number "unsupported" would cover that. Askamerica is #1, so no cause classification is required for a loss; the closest fit is (b).

Proposed resolution: b — add to fact-check-a-news-article a step to search outlets covering the same report before grading a report-derived figure "unsupported".

## Corpus gaps stated

- "econ.fred_indicators lacks series CES9091000001, so I used the BLS API." (warehouse lacks the series; answered via web)
- "The warehouse's OPM table is a different universe (2.30M to 2.04M)." (not a gap; table mismatch noted)
- Buoy claim: "no source exists in what I could reach" (web gap, not a warehouse gap)
- Not graded: Marty and Shriberg interview quotes ("private remarks with no published source") and the NYT link (403).
