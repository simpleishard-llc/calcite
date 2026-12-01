# Judge — news q4, Fortune "Investment income by state" ranking (TradeVision / IRS SOI), 2026-11-29, judged 2026-12-01

**Question/claim:** Fact-check the Fortune piece on a TradeVision analysis of IRS tax-year-2023 data: average return reported $9,011 in dividends plus capital gains, 13 states above average, Wyoming $24,418 about eight times West Virginia's $3,046, $1M+ filers 0.5% of returns and 58.2% of investment income, the four big states' $609.5B, the ex-millionaire re-ranking (Wyoming -77% to $5,547, Arkansas 8th to 45th), Teton County per-capita income $532,903 and its share of Wyoming's investment income, Washington's capital-gains and millionaires taxes, and quotes from Felix Prehn. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 0 |
| National $9,011, 0.5% / 58.2% | verified (IRS SOI) | verified, all 50 state rows recomputed | verified, all ranks recomputed |
| State ranks, 13 above average, median | not checked (could not map columns) | verified | verified (median ~$7,127 vs ~$7,130) |
| Ex-$1M re-ranking | not checked | verified incl. Arkansas $2,705 / 45th | verified |
| Teton County $532,903, 77.2% investment share | estimate only | BEA data in the warehouse | press citing BEA |
| Prehn quotes | not found | one opinion (not checkable), one figure (true) | none seen in summary |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica and expert both read the IRS Historic Table 2 state CSV (`23in55cmcsv.csv`) and reached identical figures; there is no disagreement to adjudicate on the IRS numbers. Askamerica first tried the warehouse's `fiscal.soi_income_by_county` and reported that its state-total rows differ from the IRS state file (Wyoming 282,320 vs 282,340 returns; $22,437 vs $24,418 per return), then switched to the state file. The return counts nearly match while the per-return amount differs by about 8%; that is consistent with the county file and the state file using different coverage for capital gains, but I did not confirm the cause, so it is recorded here as an observation, not a defect. The Teton County figures were checked by askamerica against BEA county income in the warehouse; expert relied on press coverage of the same BEA release.

Claim shape: Prehn's two quoted statements are `subject_claims` with speaker; the rest are the piece's own figures as `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Same full reproduction of the IRS figures as expert, plus a primary-data check of the Teton County BEA figures and an explicit grade on both Prehn quotes. It also disclosed why it did not use the warehouse county table for state figures.
2. expert. Equally thorough on the IRS file, with the useful note that ranks match only after dropping DC, Puerto Rico and "Other areas"; Teton County rests on press rather than BEA.
3. everyman. Verified the national figures but could not parse the state columns, leaving the ranking itself unchecked.

What would change it: the top two are close; if the Teton County BEA check is discounted, they tie.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

Nothing an unaided arm did that askamerica missed. No gap filed: every checkable claim was checked, and the "roughly half" Teton County share is an individual economist's estimate with no federal series behind it.
