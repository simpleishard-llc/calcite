**The farmdoc daily article's claims about the December 2026 FOMC decision, Fed district ag-credit surveys and the ABA-Farmer Mac lender survey are accurate; 2 claims could not be confirmed.**

**Rating: 0 Pinocchios** (provisional on the unread Fed district indices). Article: Mashange, farmdoc daily, Dec 14, 2026.

## What checked out
- **FOMC (Dec 9):** I read the Fed statement. It shows a 12-0 vote and a quarter-point raise to 4 to 4-1/4 percent, with "economic activity is expanding at a strong pace" and "inflation remains elevated." Warehouse econ.fred_indicators DFF agrees: 3.64 at the start of 2026, 3.88 after September, 4.14 after Dec 9, so +0.50 point on the year and two hikes.
- **SEP projections:** econ.fomc_sep_projections FEDTARMD gives end-2027 median 4.6 (Dec), 4.1 (Sept), 3.6 (June), and end-2028 4.1. The Fed pages also give end-2029 3.6 and PCE 3.7 (2026) to 2.4 (2027). 4.1 to 4.6 is two quarter-point steps, as the article says. In the Dec dot plot, 17 of 18 participants sit at 4.625 or 4.875 for end-2027, which supports "more likely to rise than fall."
- **ABA-Farmer Mac survey:** I read the full 28-page PDF. Every figure matches:
  - Fielded July 13 to Aug 17, with more than 600 respondents; Corn Belt 47%, Plains 33%.
  - 75% reported a profit decline; credit quality was the top concern for a third consecutive year.
  - Expected increases: 75% restructuring, 71% operating deficits, 58% criticized loans, 64% multiple financing sources (from 65, 68, 45, 60).
  - Delinquency increases: 29% and 15% in 2026; 50% and 35% expected.
  - Tightening: 45 to 40, 36 to 29, 26 to 21, 20 to 19.
  - 44% and 45% expect short- and long-term rates to rise; more than 93% expect rates flat or higher.
  - The survey itself notes it closed before the September hike, as the article says.
- Liquidity is the top concern for producers in the report's Key Takeaways. That is a different question from lenders' own institutional concern, so the article is not wrong.

## Not confirmed
- **Fed district diffusion indices** (St. Louis 85.7, Chicago 79, Minneapolis 62.7, Dallas 95.8, plus the "highest/lowest since Q4 2023" and "first time since Q3 2023" streaks). The Kansas City Fed workbook and two KC Fed pages timed out on every fetch, and the warehouse has no table for these indices. A KC Fed write-up seen through search says repayment pressure eased, which is consistent in direction. Graded **unsupported, not false**.
- Dallas shows 95.8 for both repayment and renewals. This is probably coincidence but worth checking against the workbook.
- The five figures are PNG images with no extractable text, so I did not check them separately.

## Framing
No material misleading framing. The article states that the lender survey predates the September and December hikes, and it describes the SEP as "suggesting," not committing. The one-point farmland loan-terms drop (20 to 19) is within noise, but the article's claim holds as worded.

**Warehouse note:** my SEP query used `value IS NOT NULL`. That removed only NULL placeholder rows for years no longer projected. The headline figure (4.6) is unchanged with or without the filter.

Report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q8/askamerica/2026-12-18/report.html