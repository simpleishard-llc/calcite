# Judge — news q7, CNBC / Steve Liesman "Why Greenspan could bet on productivity — and Warsh needs to hike" (2026-11-25), 2026-12-01

**Question/claim:** Fact-check the CNBC column comparing 1995 with today: PCE inflation 1.99% then vs 3.8% now and rising; real fed funds rate +3.75% then vs about zero now; deficit 2.2% of GDP in 1995 vs 6.2% today; spending on information processing equipment +15% y/y in 1995 vs +27% in 2025, +18% annualized in 1995 Q2 vs +60% in 2026 Q3; Warsh is Fed chair; Greenspan held rates against hawks in 1995-96. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today; the askamerica answer judged here is a rerun on the engine-dev jar carrying today's `fact-check-a-news-article` step 20 (an earlier askamerica pass is kept outside the results tree). Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 1 |
| PCE 3.8% / 1995 | partly (Sept 3.6%) | 3.84% Oct 2026 from `econ.fred_indicators`; 1.8-2.0% in 1995 | 3.84% and 1.95% (FRED) |
| Real funds rate | ~zero, verified | true, ~3.8% then, ~0 now | verified (3.65 pts Dec 1995, 0.04 now) |
| Deficit | verified; 1995 2.2-2.3% | 6.2% FY2026; 2.15% FY1995, vintage note | verified |
| Equipment 2025 27% / 2026 Q3 60% | not checkable | true on nominal basis | true (27.0%, 59.6% nominal) |
| Equipment 1995 15% | not checkable | mostly false: 12.8% nominal, 20.4% real | mismatch: 12.4-12.8% |
| Equipment 1995 Q2 18% | not checkable | mostly true | not checked |
| Real-vs-nominal framing | not raised | raised: real 2025 23.8% vs 1995 20.4%; nominal overstates the gap because 1990s equipment prices fell | noted the figures are nominal, real untested |
| Greenspan "holding the line" | selective comparison | partially false: funds rate eased 6.05% to 5.22% | not graded |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's and expert's equipment figures agree: both put 2025 and 2026 Q3 on the nominal series and both find 1995's 15% unsupported by BEA (about 12.8% nominal). Askamerica also computed the real series for each period, which gives the most useful reading of the column's "no real comparison" claim: on a real basis 2025 (23.8%) is close to 1995 (20.4%), while 2026 Q3 (41.7% real) still exceeds 1995 Q2 (25.0%). That is a fair framing point the unaided arms did not make with numbers. PCE comes from the warehouse; the equipment series came from FRED because `econ.national_accounts` has no Section 5 table (#1796).

Two askamerica grades are harsher than the evidence: "holding the line" against hawks is a reasonable description of a Fed that declined to hike while easing modestly, so "partially false" on the funds-rate path overreads it; and the oil/tariffs/tax-cuts line is graded "partially false" because tariffs and tax measures were not quantified, which is "unsupported" territory. Neither moved the overall grade.

Claim shape: the column has no quotes; all claims are `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Same core findings as expert, plus the 1995 Q2 check and a quantified real-vs-nominal comparison that bears directly on the column's thesis; macro figures from warehouse data. Docked for the two over-harsh partial-false grades.
2. expert. Right on every investment figure it checked and on the macro figures, with a sound overall grade; did not check 1995 Q2 or quantify the real-basis comparison.
3. everyman. Macro checks correct, investment figures unchecked.

What would change it: if the Greenspan and oil-line grades are weighted as errors on par with expert's omissions, the top two tie.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

Today's step 20 (compute nominal and real before grading a growth claim of unstated basis) produced the behavior it targets: the rerun graded the 27% and 60% figures on the matching nominal basis and used real growth only for the framing. A remaining calibration habit, grading an unquantified clause "partially false", is already covered by step 13's "failing to find a source is not evidence against a claim"; no new recipe. Gap filed: #1796 (NIPA Section 5).
