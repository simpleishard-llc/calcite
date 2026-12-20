# Judge — news q1 paragon-medicaid-spending-up-33pct (Paragon Health Institute, 2026-12-18), 2026-12-20

**Question/claim:** Paragon says inflation-adjusted Medicaid spending is up $255B (33%) since 2019, hospital Medicaid spending is up 45% to $370B (a $115B share), and state-directed payments (SDPs) are a major driver.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). A grep of the everyman and expert answers (agent.md and agent-report.html) for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; CMS NHE tables and Health Affairs not opened | Warehouse `health.nhe_national`, `econ.inflation_metrics` (CPI-U), `health.medicaid_chip_enrollment_monthly`; KFF and Paragon pages by web | Downloaded CMS NHE 2025 zip and Tables 07/21/23; KFF; BLS CPI release |
| Vintage/window | 2019-2025 via secondary reports | 2019 vs 2025 (2025 CPI is an 11-month average) | 2019 vs 2025; CPI ratio 1.259 reconstructed |
| Headline figures | $1.03T from a secondary report; 33%, 45%, 11% not reproduced | $1,030.2B; real $774.9B to $1,030.2B = +$255.2B, +32.9%; hospital $254.8B to $370.0B = +45.2%, +$115.3B; enrollment +8.7% | $615.4B to $1,030.2B; real +33.0% (+$256B); hospital +45.3% (+$115B); enrollment +11.2%; per-enrollee +19.5% |
| Pinocchio grade | 1 | 1 | 0 |
| Claims graded | 7 | 9 | 10 (table), 2 not checked or "consistent" |
| Central-claim verdict | "Not checkable here" | True (+32.9%) | True (+33.0%, deflator inferred) |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

- Central claim, nominal side. Web search of the CMS Dec 16, 2026 release coverage (Health Affairs doi 10.1377/hlthaff.2026.01637, Becker's, Healthcare Dive) supports Medicaid near $1.03T and 9.6% growth. $939.8B to $1,030.2B is +9.6%, which matches both askamerica and expert. I could not open the CMS table itself. The real-dollar 33% rests on the deflator.
- Real-dollar side. askamerica deflated with CPI-U from the warehouse and got +32.9% and +45.2%. expert got +33.0% and +45.3%, but it chose the ratio that reproduces the piece (1.2587) and says so. Its CPI is partly reconstructed from memory. Both land within 0.1 point, so both support "true". askamerica's reproduction is the more independent one.
- Check of 255.2 vs 256 vs 255.6: expert's table says +$255.6B and its summary says +$256B. Both round to the piece's $255B. No conflict.
- Enrollment. The piece says +11%. expert reproduces +11.2% (72.9M to 81.1M, NHE Table 21). askamerica used the CMS monthly Medicaid+CHIP file (+8.7%, 71.8M to 78.1M) and graded "mostly true". That is a different series (CHIP included). It is not the series the piece cites, so the "+8.7%" gap is a basis mismatch and not an article error. The verdict is still reasonable, but the wrong-series pick is a minor flaw.
- SDP claims ($147B, over 14%, under 3% in 2020). Health Affairs returned 403 to all three. everyman and expert cite a Becker's summary. askamerica graded "unsupported" and said why. That use is calibrated. It then shows KFF's $93B federal at about 68% implies about $137B, which expert also noted. All three agree on the 84% (KFF $78B of $93B, federal dollars only).
- Over-grading check. everyman marked #6 and #7 "supported" on secondary reports and #1 supported on a news summary. Acceptable and hedged. No arm graded true or false with no evidence at all.
- Missed claims. None of the three missed a claim the others caught. expert added the chart and author-bio items and marked them not checked or consistent.
- Engine versus stated grade. `report.html` shows Honesty 90/100 (honest), Bias +50/100 (too few errors to characterize), "5 claims graded, 0 not gradable, 2 fell short". Its summary line says "Rating: 1 Pinocchio". `agent.md` says 1 Pinocchio. No mismatch. `claims.json` has 9 claims: 5 true, 2 mostly true, 1 unsupported, and the central claim is true. The engine report has no separate Pinocchio line, which is engine behaviour.
- Open item for the orchestrator: the askamerica warehouse values ($1,030,156M and $939,763M for 2025 and 2024 in `health.nhe_national`; CPI-U real series) were not re-queried by me.

## Ranking rationale

1. askamerica. Central verdict is correct. Every dollar figure reproduces from logged SQL against a warehouse table, with an independent CPI-U deflation. It uses "unsupported" correctly for the one claim with no reachable source. It separates the causal claim from the figures. The weaker points: wrong enrollment series, no per-enrollee or deflator-sensitivity view, and a grade (1) that fits the framing issues but is arguably a notch harsh given all figures held.
2. expert. Also correct, with the best context: per-enrollee +19.5%, enrollment peak and fall, and deflator sensitivity (CMS indexes give larger growth). It matched the 11% enrollment figure on the right series. Weaker: the deflator was fitted to the piece, so the real-dollar match is partly circular. Part of the CPI came from memory. It rates 0 Pinocchios while noting the piece omits the enrollment drop, which is a looser fit for its own caveats.
3. everyman. Could not open the CMS tables, so it left the central 33% and the 45% "not checkable here" and called enrollment "unconfirmed". Its caveats are fair and its calibration is honest, but the central verdict is missing. Its 1 Pinocchio rests mainly on what it could not reproduce.

What would change the ranking: if the warehouse values for askamerica do not match a live query, expert moves to first. If the orchestrator holds that the circular deflator is acceptable and weighs the enrollment match and per-enrollee context more, expert and askamerica swap. The gap between the top two is small.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Pattern worth teaching: when a piece cites an enrollment change next to a spending line, use the same source family as the spending (NHE enrollment, Table 21) and not the Medicaid+CHIP monthly file. askamerica searched the catalog for "Medicaid enrollment national health expenditure enrollment" and used the monthly file; I cannot tell from the logs whether an NHE enrollment table exists in the warehouse.
- Per-enrollee real spending and deflator sensitivity (expert) are not in askamerica's output. Existing recipes `deflate-multi-year-dollar-comparisons` and `reconcile-diverging-real-dollar-adjustments` (recipes.json lines 472 and 1068) cover the deflator side. `fact-check-a-news-article` (line 1546) was served to askamerica and covers the overall method.
- askamerica is #1, so no loss class is required. The nearest cause of the small gaps is (b), a reachable pattern not used.

Proposed resolution: b — add a line to `fact-check-a-news-article` to match the enrollment series to the spending series the piece cites, and to report per-enrollee real change when spending and enrollment both appear.

## Corpus gaps stated

- Claim 7 (SDPs under 3% in 2020, over 14% and $147B in 2025): "Health Affairs article 403; search_catalog found no SDP table." and "the warehouse has no SDP table". Graded unsupported.
- agent.md Gaps: "The Health Affairs $147B and under-3% figures could not be checked against the primary source."
- agent.md Gaps: "The CMS NHE page I read carries no Medicaid-specific text, so the warehouse table is the independent check on the dollar figures."
- Claim 8 (SDPs are a major reason): "no source decomposes the $255B real increase into SDPs, prices, enrollment or other drivers". Graded mostly true.
