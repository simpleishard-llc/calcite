**The Wolf Street article's claims about the Dec 7-11 Treasury auctions, yields and T-bill supply are balanced and mostly accurate; 5 claims could not be confirmed.**

Rating: 1 Pinocchio. Article: https://wolfstreet.com/2026/12/13/the-treasury-market-last-week-t-bills-notes-and-bonds/ (headline as displayed: "US Government sold $703 billion of Treasuries. 6-month yield highest since Sep 2024. But 10-year & 30-year Treasury yields fell. Amount of T-bills outstanding ballooned to $7.61 trillion.") Local report: http://127.0.0.1:59128/a/ba4580e6f3e3b5e0d3e9b2aae74e4fb6.html. The saved copy is at /Users/kennethstott/.askamerica/reports/20261220-135424-the-wolf-street-article-s-claims-about-t.html.

Scores describe this article only. Author honesty 89 (mostly honest), bias 0 (no consistent lean).

**Verified against the warehouse (econ.fred_indicators) and Treasury's daily yield-curve CSV**
- 30-year yield ended Friday at 5.26%. True. The data show 5.26% on Dec 11.
- 10-year ended Friday at 4.91%. Mostly true. Treasury's Dec 11 constant-maturity figure is 4.88%, so the article's number is probably an intraday quote.
- 6-month yield at 4.58%, 44bp above the post-hike EFFR, highest since mid-September 2024 (central claim). Mostly true.
  - The Dec 11 constant-maturity 6-month was 4.55%. The 4.58% print is from Dec 14-15.
  - EFFR rose from 3.89 to 4.14 on Dec 10, a 25bp hike, so the spread is 41-44bp.
  - The 6-month was 4.55-4.60% on Sep 13-17, 2024 and 4.50% on Sep 18, so "highest since mid-September 2024" holds.
- The 10-year ranged 4.84%-5.15% over four weeks. True. The low was 4.84 on Nov 5 and the high was 5.15 on Nov 13.
- The Fed hiked on Wednesday. True; EFFR rose 25bp on Dec 10.
- 3-month to 10-year spread of about 54bp. True; the series was 0.47-0.57 over Dec 10-15.
- $703B sold ($585B bills plus $119B notes and bonds). Mostly true. The article's own bill table sums to about $584B, not $585B, and 584 plus 119 equals 703. The gap is rounding-level.
- "T-bill yields significantly all above CPI of 3.7%". Mostly true. The 3.7% matches Wolf's own Dec 10 CPI piece; I did not fetch the BLS release. The 4-week and 6-week bill rates are only about 0.5 points above 3.7%, so "significantly" is generous.

**Unsupported (not contradicted)**
- Auction yields for the 3-year (4.819%), 10-year (4.977%), 30-year (5.30%), the six-bill rate table and the month-ago and October comparisons.
  - fiscal.treasury_auction_results ends in Oct 2026.
  - The Treasury Fiscal Data API timed out twice.
  - The TreasuryDirect results page had no match for these figures.
  - The secondary market is consistent: 3-month constant-maturity 4.37% against a 13-week investment rate of 4.361%, and 6-month 4.55% against a 26-week rate of 4.552%. The 30-year was 5.30% on Dec 10.
  - The warehouse dates the 3-year auction Dec 7, a Monday. The article says Tuesday.
- T-bills outstanding of $7.61T and a 23.4% share, the highest since Covid. No warehouse table or fetched page carries the November 2026 figures.
- The attribution that lower yields reflect "lots of demand" from a haven trade. This is interpretation. Yields did fall, from 5.01% on Dec 8 to 4.88% on Dec 11 for the 10-year, but no series isolates haven flows.

**Framing**
- Nothing materially misleading. The headline matches the body.
- It is a commentary piece on auctions, and the haven-trade explanation is the author's opinion.
- The "highest since" claim is correct, and the article cites no partial-period or base-year comparison that needs context.
- I found no named dissent or study claim that needed a separate check.
- The 1 Pinocchio reflects small figure mismatches (10-year 4.91 vs 4.88, 6-month 4.58 vs 4.55, bills $585B vs $584B) and the unverifiable auction detail, not any false claim.
