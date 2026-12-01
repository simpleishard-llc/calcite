# Judge — news q2, Fort Worth Star-Telegram (via Yahoo) "Babies are dying in Tarrant County because of this preventable illness" (2026-11-30), 2026-12-01

**Question/claim:** Fact-check the Star-Telegram piece: at least 12 Tarrant County stillbirths from congenital syphilis 2020-2024; Texas congenital syphilis rate near 260 per 100,000 births in 2024, more than 14 times 2015; Texas about a quarter of U.S. cases; national congenital syphilis up 755% 2012-2021 and rising a 12th straight year in 2024; 209,000 syphilis cases in 2023; 68 Tarrant cases in 2024, 40% without prenatal care; Bicillin shortage, Medicaid backlog, DSHS funding figures. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 0 (on checked claims) |
| National 755% / 209,000 / 12th year | 755% and 209k not verified; ~4,000 in 2024 supported | all three verified (MMWR, CDC annual table: 209,249; 3,941 in 2024) | 755% verified (335 to 2,865); 209k not found |
| Texas share of U.S. cases | not addressed | 595 of 2,559 provisional 2024 cases (23%) from warehouse `health.cdc_nndss_weekly` | not addressed |
| Texas 2024 rate ~260, Tarrant 68 | not found; 2022/2023 rates fit | not found (DSHS 403); 230/239 in 2022/23 fit | not found; same trend |
| Medicaid backlog / $13.3M | not checkable | both verified | backlog verified (237,505) |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's warehouse contribution is the Texas-share claim: the NNDSS weekly table gives Texas 595 of 2,559 provisional 2024 congenital syphilis cases, which is the only quantitative test of "roughly a quarter" in any arm. It also correctly reported that `health.cdc_wonder_std_morbidity` ends at 2014 and that the warehouse has no per-birth rates or county grain, which is the reason the central Texas and Tarrant figures went unchecked in every arm. All three arms hit the same wall on the DSHS dashboard (403) and none contradicts a claim in the piece.

Claim shape: all 18 claims are `author_claims`; the piece's figures are relayed from CDC, DSHS and advocacy groups, which under the current rule stay `author_claims`. No quoted factual assertion by a named person was extracted; the quotes in the piece are characterisations rather than figures, so no resume was needed.

## Ranking rationale

1. askamerica. Verified the most claims from primary sources (209,249, 12th consecutive rise with 3,941 cases, $13.3M request, Medicaid backlog) and added the only data-based check of Texas's national share. Grade 0 is consistent with its findings, and it states plainly how much it could not verify.
2. expert. Solid primary-source work on the 755% figure, the Texas testing law and the backlog, plus sensible framing points (small 2012 base, 2026 backlog cannot explain 2020-24 deaths). Missed the 209,000 figure that askamerica found.
3. everyman. Correct where it checked, but left most national figures unverified.

What would change it: if the 2024 Texas rate or the Tarrant count turned out wrong, all three would be equally exposed; ranking would not move.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

Nothing an unaided arm did that askamerica missed. Gap filed: #1793 (CDC AtlasPlus STI surveillance, congenital syphilis rates by state and county; existing WONDER STD table stops at 2014). Stillbirth counts in the piece are a county health department tally with no federal equivalent at that attribution, so not filed.
