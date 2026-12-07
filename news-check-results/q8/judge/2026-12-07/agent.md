# Judge — news q8 wolfstreet-credit-card-delinquency-lowest-since-q2-2023, 2026-12-07

**Question/claim:** The 30+ day credit card delinquency rate at commercial banks fell to 2.83% in Q3 2026, the lowest since Q2 2023, vs 2.95% a year earlier and 3.10% two years earlier (Wolf Richter, citing Fed/NY Fed/Equifax/Fitch data).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). A grep of the everyman and expert answers for "askamerica" found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | NY Fed release (via summarizing fetch), a secondary news summary of Fed data | Warehouse econ.fred_indicators (DRCCLACBS), econ.household_debt_credit; NY Fed release and PDF; Fed Payments Study; Wolf Street prior pieces | FRED DRCCLACBS, NY Fed release and PDF, Fed Payments Study, Wolf Street Q2 piece |
| Vintage/window | Q3 2026 | Q3 2026, quarterly series back to 2022 | Q3 2026, series incl. Q2 2023 to Q3 2026 |
| Central claim verdict | "Mostly true"; 2.83 only corroborated by a secondary summary; "lowest since" and comparisons not verified | True; 2.75 in Q2 2023, every later quarter higher | Verified, high confidence; same series values |
| Comparisons (2.95, 3.10) | Not verified | 2.95 mostly true (warehouse 2.98); 3.10 partially false (Q3 2024 = 3.20, 3.10 is Q4 2023) | Mismatch on both, same values; suggests possible revised vintage |
| $79B balance error | Caught | Caught, and traced $79B to the auto-loan row | Caught |
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | about 8 bullets (several grouped) | 12 individual claims | 11 table rows |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

- Central claim: I could not confirm the Q3 2026 value from a web search. The search returned FRED with Q2 2026 at 2.85 (Q2 2025 at 3.04, Q1 2026 at 2.91). No Q3 2026 point showed up. Both askamerica (warehouse query, SQL logged in claims.json) and expert (FRED) report 2.83 for Q3 2026 and 2.75 for Q2 2023, and they agree with each other. This is consistent with the article's 2.83 and "lowest since Q2 2023". Open item for the orchestrator: a live query of DRCCLACBS for 2026-07-01 and 2023-04-01 to confirm 2.83 and 2.75.
- Both direct-series arms agree the year-ago figure is 2.98 (article 2.95) and the two-year figure is 3.20 (article 3.10, which matches Q4 2023). The Q2 2025 value I found on FRED was 3.04, which fits the series being revised. Neither number alters the central claim, since the decline holds either way. Everyman never checked these, so it missed a real discrepancy both others found.
- $79B vs $52B: all three arms say the NY Fed shows +$52B for card balances, and 4.2% fits $52B on $1.233T. Everyman and expert note the article contradicts itself. Askamerica goes further and ties $79B to the auto row of the NY Fed table. That is checkable and a real catch.
- Numbers match by substring after stripping formatting: 1.285T, 575B, 6.51T, 5.67T, 4.39T agree across the arms.
- Not-checkable use: askamerica graded Equifax 2.74% and Fitch 0.80% "unsupported", expert "not checkable here", everyman "not checkable here". All three are calibrated. Expert and everyman lump the author's own 7.7% ratio into "not checkable"; askamerica graded it "mostly true" from consistency with the Q2 figure of 7.75%, which is weak evidence and a mild over-grade. Askamerica graded the author's 2025/2026 payment extrapolations "true" while noting they are estimates; "true" is generous for a projection, and expert's "not checkable, author's own estimate" is the better label.
- Claims only expert caught: the "Other includes BNPL" description is not in the NY Fed definition. Askamerica restated that phrase without testing it. Minor miss.
- Claims only askamerica and expert caught: the 4.2% vs $79B internal inconsistency (everyman also caught it), the 2.95/3.10 mismatches (everyman missed).
- Askamerica `claims.json` vs `agent.md`: 12 claims, verdicts 5 true, 3 mostly true, 1 partially false, 1 mostly false, 2 unsupported. The engine report.html states "Rating: 1 Pinocchio", the same as agent.md. No mismatch. The central claim is marked central:true and graded true.

## Ranking rationale

1. askamerica. It verified the central claim against a series it queried (SQL logged), found both comparison mismatches, traced the $79B error to its source row, covered 12 claims individually, and gave framing context (overall household delinquency 5.0%, the 90+ stock effect). Weak spots: generous "true" on author projections, "mostly true" on the 7.7% ratio, and no test of the BNPL phrase.
2. expert. It reached the same central verdict and mismatch findings, with a clear table, confidence column and a better label for the author's estimates, and it caught the BNPL definition point. It has less framing evidence and no extra source tracing for the $79B. Close to askamerica; the margin is the per-claim SQL/source trail and the $79B trace.
3. everyman. It caught the $79B error but could only corroborate 2.83 through a secondary summary and left the "lowest since" streak and both comparisons unverified, so it did not actually test the central claim. It also missed the 2.95/3.10 discrepancies.

What would change the ranking: if a live query shows the warehouse DRCCLACBS values for Q3 2026 or Q2 2023 differ from 2.83 or 2.75, the central verdict of askamerica and expert would be wrong together and the order would turn on framing and calibration, with expert likely first. If the 2.98 and 3.20 figures are a revision artifact, the "partially false" grade on 3.10 would soften for both.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- The pattern everyman/expert/askamerica needed is covered by the existing recipe `fact-check-a-news-article` (extract every claim, test streak phrases at the article's own grain). Askamerica followed it: it tested "lowest since Q2 2023" by listing the quarters from 2022 onward.
- Worth teaching: expert labeled author-computed projections "not checkable, author's own estimate", and askamerica graded them "true". A small addition to `fact-check-a-news-article` would say that an author's own extrapolation is graded as an estimate (not "true") and that a ratio built from author arithmetic is not corroborated by consistency with the author's earlier piece.
- Expert's check of a term definition against the agency's own definition (BNPL in "Other") is another claim type askamerica skipped; it is covered by the same recipe's "extract every claim" step.
- Askamerica is #1, so no cause classification is required beyond the note above.

Proposed resolution: d — askamerica ranked first; optionally tighten fact-check-a-news-article so author extrapolations and self-derived ratios are not graded "true" or "mostly true".

## Corpus gaps stated

- Equifax all-card 60+ delinquency (2.74%, 3.03%, 3.16%): "is not in the warehouse, and no page carrying the series was found." Graded unsupported.
- Fitch prime card ABS 60+ rate (0.80%): "appears only in the author's own pieces (0.84% in Q2). No Fitch release was found." Graded unsupported.
- BEA disposable income was "not re-queried" for the 7.7% ratio, and the "+$293B change and 'record'" and "+$345B annual change" were "not independently read". These are stated as untested, not as warehouse gaps.

## Orchestrator follow-up (live check, after judging)

The open item was checked live against `econ.fred_indicators` series DRCCLACBS: 2026-07-01 = 2.83, 2026-04-01 = 2.85, 2025-07-01 = 2.98, 2024-07-01 = 3.20, 2023-10-01 = 3.10, 2023-04-01 = 2.75. This confirms the article's 2.83% and "lowest since Q2 2023", and confirms askamerica's and expert's corrections (2.98 a year ago, 3.20 two years ago; 3.10 is Q4 2023). The ranking stands.
