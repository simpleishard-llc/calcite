# Fact check: Wolf Street Treasury piece 2026-12-13

**Verdict: 0-1 Pinocchio.** Verdict: 0 to 1 Pinocchio. Every checkable number in the piece matches Treasury primary data; the only deviations are 3bp on two Friday yield prints (10y 4.91 vs CMT 4.88; 6-mo 4.58 vs CMT 4.55, which was the Dec 14 value).

| Claim | Primary value | Verdict | Source |
|---|---|---|---|
| $703B sold in nine auctions | $703.10B, 9 auctions Dec 7-10 (incl. SOMA add-ons) | Verified | TreasuryDirect auctions API |
| ~$585B bills, $119B notes/bonds | $584.1B bills; $119.0B notes/bonds | Verified | same |
| 3y 4.819%, 10y 4.977%, 30y 5.30% | 4.819 / 4.977 / 5.300 | Verified exact | same |
| 26-wk bill 4.55%, ~26bp above a month earlier | 4.552 vs 4.293 on Nov 12 (+25.9bp) | Verified | same |
| 10y and 30y lower than prior month's auctions | 5.020 and 5.441 on Nov 16 | Verified | same |
| 6-mo yield 4.58% Friday, ~44bp over EFFR | CMT 6-mo 4.55 Dec 11 (4.58 on Dec 14); EFFR 4.14 | Roughly right: 3bp off for the stated day; 4.58-4.14=44 holds | Treasury par yield curve; NY Fed |
| 6-mo highest since mid-Sept 2024 | CMT 4.55 equals Sept 16-17 2024 level; 4.68 on Sept 12 | Verified | Treasury par yield curve |
| Bills outstanding $7.61T end-Nov | $7,608.6B | Verified | MSPD Table 1 |
| 23.4% of marketable, highest since COVID-era | 23.41%; last higher month-end Jan 2021 (23.54%) | Verified | MSPD Table 1 |
| 10y ended Friday 4.91%, 30y 5.26% | CMT 4.88 and 5.26 (Dec 11) | 30y exact; 10y 3bp off (likely different close source) | Treasury par yield curve |
| 10y 4-week range 4.84-5.15% | CMT closes Nov 13-Dec 11: 4.85-5.15 | Verified within 1bp | Treasury par yield curve |
| Author bought 20y at ~5.5%+ and 10y at 5.30%, then went to sidelines; uptrend/trend-line view | Personal trades and opinion | Not checkable here (no public record); opinion not graded | - |
| Comment-section remarks (TIPS, Fed bill purchases) | Reader comments, not the article's claims | Not graded | - |

**Confidence:** high for auction/MSPD, medium for Friday yield prints. Limits: article read via summarizing fetch; FRED blocked; opinions not graded.

Sources: TreasuryDirect auctions API, Treasury par yield curve, Fiscal Data MSPD Table 1, NY Fed EFFR.
