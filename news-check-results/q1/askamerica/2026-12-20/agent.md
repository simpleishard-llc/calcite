**The Paragon Health Institute Paragon Pic's claims about inflation-adjusted Medicaid and hospital spending since 2019 are accurate, with misleading framing.**

Rating: **1 Pinocchio.**

Report: http://127.0.0.1:65287/a/2b21a222651bcc54e93329927b46a2b5.html (saved copy: /Users/kennethstott/.askamerica/reports/20261220-085023-the-paragon-health-institute-paragon-pic.html)

Article: https://paragoninstitute.org/paragon-pic/inflation-adjusted-medicaid-spending-is-up-33-percent-since-2019-with-medicaid-spending-on-hospitals-up-45-percent/ (fetched fine, no 403).

## Claims and verdicts (warehouse first)
| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | Medicaid spending crossed $1T in 2025 per CMS | True | health.nhe_national: $1,030.2B (2025) vs $939.8B (2024); CMS NHE page confirms the 2025 release |
| 2 (central) | After inflation, $255B / 33% more than 2019 | True | CPI-U deflated: $774.9B to $1,030.2B = +$255.2B, +32.9% (2025 CPI is an 11-month average) |
| 3 | Enrollment grew only 11% | Mostly true | health.medicaid_chip_enrollment_monthly, Medicaid+CHIP average 71.8M (2019) to 78.1M (2025) = +8.7% |
| 4 | Hospital spending up 45% to $370B | True | Real $254.8B to $370.0B = +45.2% |
| 5 | Hospitals were $115B of the $255B increase | True | $370.0B minus $254.8B = $115.3B |
| 6 | About 84% of SDP money goes to hospitals | True (with scope caveat) | KFF: $78.0B of $93B in federal SDP spending. This is an estimate of federal dollars in CMS-approved preprints, with an assumed 90% hospital allocation for mixed preprints |
| 7 | SDPs rose from under 3% of Medicaid in 2020 to over 14% in 2025, $147B | Unsupported | The Health Affairs link returned HTTP 403 and the warehouse has no SDP table. $147B / $1,030B = 14.3%, so it is internally consistent. KFF's $93B federal figure at about a 68% federal share implies about $137B all-funds. The under-3% figure for 2020 was not found |
| 8 | SDPs are a major reason | Mostly true (causal) | The size is consistent, but nobody decomposes the $255B rise into SDPs, prices, enrollment and other drivers |
| 9 | OBBB limits SDPs and starts phasing down existing arrangements in 2028 | True | Paragon's companion piece states the 2028 start; KFF confirms the new limits |

## Framing flag
The figures reproduce, but the piece leans on state-directed payments and hospitals to explain the growth without quantifying that share. It also does not separate prices, enrollment and other drivers. The 84% figure is a KFF projection of federal SDP dollars, not a measured share of all SDP spending. The enrollment figure is somewhat high against the CMS monthly file (+8.7%), which, if anything, makes the per-enrollee rise slightly larger.

## Scores (from the report engine, this article only)
- Author claims: honesty 90, honest.
- Bias: 50, too few errors to characterize.
- Source audit: not scored.

## Gaps
- The Health Affairs $147B and under-3% figures could not be checked against the primary source.
- The CPI-U deflator choice shifts the percentages slightly.
- The CMS NHE page I read carries no Medicaid-specific text, so the warehouse table is the independent check on the dollar figures.
