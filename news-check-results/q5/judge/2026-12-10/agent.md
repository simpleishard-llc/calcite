# Judge — news q5 ihe-nsc-six-year-completion-fall-2020-cohort, 2026-12-10

**Question/claim:** Inside Higher Ed (2026-12-09): the national six-year completion rate rose to 64.3% for the fall 2020 entering cohort, the highest of 12 cohorts tracked (National Student Clearinghouse Research Center), with community colleges driving the gain.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" returned nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article and NSC page via summarizing fetch, one search | NSC page, Methodological Notes, Data Appendix (NT1, NT2, NT4, NT13) recomputed; warehouse IPEDS fall enrollment | Article and NSC page via summarizing fetch; Dec 2025 NSC release |
| Vintage | NSC 2026 release | NSC 2026 release; IPEDS 2019-2020 | NSC 2026 release plus Dec 2025 release |
| Headline figures | 64.3%, 61.2-61.5%, 65.3%, +5.0, 73.2/60.2, 70.2/38.4, 52.8/77.7 | Same, plus recomputed 64.2 (rounded shares), 2.342M to 2.102M (-10.2%), IPEDS -8.7%, 2010 gap 28.1 | Same figures; flags 61.1% for fall 2019 in Dec 2025 |
| Pinocchio grade | 1 | 0 | 0 |
| Claims graded | 12 | 13 (claims.json) | about 10 (table in report) |
| Central claim verdict | Supported | True | Verified |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked against the NSC Yearly Progress and Completion page: fall 2020 six-year completion is 64.3%, the highest of twelve cohorts; 2016-2019 ranged 61.2% to 61.5%; public two-year rose 5.0 points and public PAB 4.8 points. All three arms are consistent with this. The NSC page also says about 10% fewer students entered in fall 2020. The page does not say what drove the gain, so the "community colleges driving" point rests on the NSC researcher's interview quote in the article, which the NSC page cannot confirm.

The article text (my fetch) contains every claim the arms list, including the Holsapple "driving all of the improvement" and "stubbornly consistent" quotes, the ~10% enrollment drop, and the "nearly 30 points 12 years ago" income-gap statement.

- everyman: all figures match. Two flaws. It gives 1 Pinocchio although it found nothing wrong. Its "possibly misleading" section says the pandemic-composition caveat may be missing and that it "could not confirm whether the article addresses this"; the article does raise it (askamerica quotes the article carrying that caveat, and the fetch summary shows the article stating the enrollment drop). Marking the Holsapple quote and the 30-point figure "not checkable" is calibrated given a summarizing fetch.
- askamerica: recomputed shares from the NSC appendix counts (NT1: 53.4+10.8 = 64.2 vs reported 64.3; 2009 eight-year 45.3+13.7 = 59.0, so 65.3 - 59.0 = 6.3). Found the 2010 income gap of 28.1 to test "nearly 30". Quantified the "all of the improvement" overstatement (about 1.7 of the 2.8-point rise from community college sectors). Used the warehouse for the one claim it could test (IPEDS first-time entrants 3,015,364 to 2,753,192, -8.7%) and noted NSC's own -10.2%. Reported the private nonprofit flat result (75.0 to 74.8) as an omission; the fetch summary does not show the article mentioning it, so that is plausible but I did not confirm it from full text. One open item for the orchestrator: the IPEDS SQL (efalevel 4, years 2019 and 2020) can only be confirmed by a live query. Not separately graded in claims.json: the "stubbornly consistent" quote (a characterization, minor).
- expert: all figures match; 0 Pinocchios. Flagged the Dec 2025 report's 61.1% for fall 2019 versus 61.2-61.5% now, a useful revision note. Marked the Holsapple quote not checkable and the 30-point comparison not checkable; both were checkable in the NSC appendix (askamerica did so). Correctly said the composition caveat is in the article.

askamerica engine rating versus agent.md: report.html says "0 Pinocchios (accurate)"; agent.md says "0 Pinocchios". No mismatch.

Stale vintage or wrong-table picks: none. No arm graded a claim true or false without evidence.

## Ranking rationale

1. askamerica. Correct central verdict, widest claim coverage, primary-source evidence at the table level (appendix counts recomputed), a quantified answer on the one contestable claim ("all" overstated), a warehouse cross-check, and calibrated use of "not checkable" for pure speculation only.
2. expert. Correct central verdict and grade, one useful revision flag, correct about the article's caveat. Thinner coverage, and it left two claims "not checkable" that the appendix could settle. Read NSC through a summarizing fetch only.
3. everyman. Correct central verdict and the most claims after askamerica, but the 1 Pinocchio grade is not supported by its own findings, and its misleading-points section speculates about a caveat the article already carries.

What would change the ranking: if the IPEDS live query does not return 3,015,364 and 2,753,192, askamerica loses its warehouse cross-check but still leads on the appendix recomputation. If the full article text lacks the private nonprofit omission claim being true, that sentence in askamerica's answer is a small overreach, not a rank change.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica served the existing recipe fact-check-a-news-article (and surface-known-dissent-on-contested-claims) and followed it. It reached the NSC appendix workbook through web_fetch with sheet selection, which neither unaided arm did. The Dec 2025 versus 2026 revision flag from expert (61.1% vs 61.2-61.5%) is a small pattern worth a line in fact-check-a-news-article: when an agency republishes a series, compare the prior release for revisions. askamerica did not check the prior release. This is minor and does not need a new recipe.

Proposed resolution: d — askamerica ranked first; no actionable cause (optional note: compare the prior release when checking a republished series).

## Corpus gaps stated

- "The warehouse has no table of National Student Clearinghouse (NSC) cohort completion. The edu schema holds only IPEDS and College Scorecard, so that source was used for the cohort figures." (agent.md)
- "No NSC table in warehouse; verified on NSC appendix counts." (claims.json, central claim)
- "Warehouse (College Scorecard) has no cohort time series by sector for this." (claims.json, Holsapple community-college claim)
- "not checkable here" for Holsapple's speculation on academic preparation and neighborhood income: "Explicitly speculative hypothesis in an interview; no published data on the academic background of entrants." (claims.json)
