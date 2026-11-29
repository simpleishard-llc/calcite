# Judge — news q1, WDTV "West Virginia has nation's highest smoking rate, second-highest rate of new lung cancer cases" (2026-11-25), 2026-11-29

**Question/claim:** Fact-check the article, which restates the American Lung Association's 2026 "State of Lung Cancer" report for West Virginia: smoking 17.8% (48 of 48), new cases 75.8 per 100,000 (50 of 51), survival, screening, early diagnosis, surgery, radon, biomarker coverage, and a quote from Shannon Baker. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321 (composer-generated); askamerica ran the production news-check prompt verbatim. I grepped the everyman and expert agent.md files for "askamerica": no hits.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | ALA West Virginia page and key-findings page; ALA 2025 release | ALA state page, key-findings page, Hawaii News Now copy; warehouse `health.cdc_brfss` (state current-smoker share) | ALA pages; ALA 2025 edition for comparison |
| Overall grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio |
| Claims graded | 13 | 13 in claims.json (11 author, 1 fidelity, 1 subject quote), all "true" | about 12 grouped items |
| 75.8 vs 75.9 | caught | caught, graded immaterial | caught |
| 24 vs 25 states (biomarker) | caught | caught, graded immaterial | caught |
| Baker quote | not checkable; notes 2025 release quoted a different director | graded true on content, says speaker not confirmed | not checkable |
| Extra context | radon 28.5% is share of tests above action level, not homes | smoking fell from 20.4% (2025 edition) to 17.8%; screening "average", not better; BRFSS 2023 WV 20.4% highest of all states | smoking drop from 20.4% (51 of 51); only 48 states ranked; Kentucky 83.9 is the one higher |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

All three arms read the same primary source (ALA pages) and agree on every figure. The two mismatches (75.8 vs 75.9 new cases per 100,000; 24 vs 25 states without biomarker coverage) appear in all three answers, so they are consistent findings, not one arm's error.

Askamerica's warehouse figure: BRFSS 2023 West Virginia current-smoker share 20.4%, Oklahoma next at 15.8%. This is the only check in any arm that does not rest on the ALA's own numbers. It also lines up with the 20.4% the 2025 ALA edition printed, which both askamerica and expert cite as the prior value. I did not rerun the query; it is logged in calls.jsonl.

Calibration issues:
- Askamerica graded the Baker quote and "ninth annual, released Nov. 17" as "true" while its own prose says it did not confirm the speaker or open the 2026 release. Everyman and expert graded the quote "not checkable here", which is the correct label for an unconfirmed attribution. This is askamerica's main weakness on this story.
- Askamerica graded the biomarker claim "true" despite its own note that the ALA page says 25. "Mostly true" fits better. The overall 0 vs 1 Pinocchio difference turns on these slips and is defensible either way.
- Everyman's radon catch (28.5% is the share of test results at or above the EPA action level, not of homes) is a real wording correction neither other arm made.

Askamerica missed a warehouse table: `health.cdc_wonder_cancer_incidence` exists, but it stated "the warehouse has no cancer ... tables". That table holds only all-sites counts, so it could not have tested the lung rate. The miss did not change the answer. Gap filed: govdata-ops #1648 (site-specific USCS incidence with age-adjusted rates).

## Ranking rationale

1. askamerica. Same figures and same two mismatches as the others, plus the only independent data check (BRFSS shows WV highest), plus the most useful framing notes (smoking fell; screening is average, not better). Weak on labelling: an unconfirmed quote graded true.
2. expert. Same coverage, better calibrated grade and quote handling, useful context (48-state ranking, Kentucky above WV). No data beyond the ALA's own pages. Close to askamerica; if grade labelling is weighted above independent corroboration, expert moves to first.
3. everyman. Correct and well calibrated, with the radon catch, but no context on the smoking decline and no data beyond ALA pages.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

The engine served `fact-check-a-news-article`. The one teachable item is a labelling rule already in that recipe's spirit: a quote whose speaker the agent could not confirm is "not checkable here", not "true on content". Both unaided arms did this correctly. This is a single instance; no recipe change today. Askamerica is #1, so no loss resolution applies. Gap filed: #1648.
