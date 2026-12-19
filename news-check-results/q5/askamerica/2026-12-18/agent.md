**The Wolf Street article's claims about money-market fund balances, CDs and short-term rates are biased and mostly accurate; 1 claim could not be confirmed.**

**Rating: 1 Pinocchio.** Article: https://wolfstreet.com/2026/12/11/americans-piles-of-interest-earning-low-risk-investments-money-market-fund-and-cd-balances/ (fetched directly; no 403). Report page: http://127.0.0.1:65043/a/6a9bcc772829f2218b3a847e3638f003.html (saved at /Users/kennethstott/.askamerica/reports/20261218-183547-the-wolf-street-article-s-claims-about-m.html).

**Verdicts**
- Fed hiked 25bp in September and again Wednesday (Dec 9) to 4.00-4.25%: TRUE. FRED DFF in the warehouse goes 3.63 to 3.88 to 4.14.
- SOFR 4.15% on Thursday: TRUE. The NY Fed API shows 4.15% on 2026-12-10.
- 6-month T-bill at 4.55% this week: MOSTLY TRUE. The Treasury API has no December auction rows. The Nov 30 26-week auction was 4.531%, and the 3-month CMT is 4.37%.
- Q3 total MMF down $56B to $8.39T (Z.1): MOSTLY TRUE. Z.1 F521.s shows 8,441.4 to 8,385.2, a drop of $56.2B. The "first since Q2 2022" history could not be tested.
- Household MMF down $41B: TRUE. Z.1 shows -$41.6B (5,419.6 to 5,378.0). The warehouse DFA series shows household MMF rising every quarter I could see from 2022Q1 to 2026Q2.
- Household MMF "more than doubled since Q1 2022": TRUE. The warehouse (econ.household_wealth_distribution) goes from 2.53T to 5.11T, 2.02x.
- Large CDs +$87B to a record $2.62T through October (H.8): MOSTLY TRUE. The not-seasonally-adjusted series gives +$85.6B to $2,615B. The H.8 was benchmarked on Dec 18, after publication, and the seasonally adjusted series now reads +$103B.
- Small CDs +$27B in October to $1.53T (H.6): MOSTLY TRUE. The H.6 shows +$26.5B to $1,532.5B. The piece says "as interest rates rose in October", but the hikes were in September and December.
- Large CDs "nearly doubled since March 2022": UNSUPPORTED. I did not retrieve H.8 history before 2025, and no warehouse table carries it.
- 6-month yield "well below 4%" in Q3 and "didn't start rising until September": PARTIALLY FALSE. 26-week auctions ran 3.91-4.08% from July to Sept 8, and were above 4% on Jul 27, Aug 31 and Sep 8. The sharp rise began mid-September (4.20 on Sep 14, 4.44 on Sep 28). The yield was near 4%, not well below it.
- CPI "not going back into the bottle", with real yields "meager to negative": MOSTLY TRUE. CPI-U was +3.73% y/y, -0.08% m/m and +30.4% since Dec 2019, all matching the linked CPI piece. Real yields on T-bills and the best CDs are about 0 to +1 point, so "negative" only fits lower-yield products.
- FDIC insures CDs up to $250,000: TRUE.
- Central claim, that the $12T in MMFs and CDs is yield-seeking money rather than "cash on the sidelines": MOSTLY TRUE, with overreach. The Fed data sum to about $12.5T. They include corporate and institutional MMFs, and prime MMFs hold bank CDs, so there is some double counting. Balances tracking rates fits a yield motive but cannot show intent. The "sidelines" phrase is unattributed.

**Misleading framing:** none found. The piece is commentary built on correct Fed data. The weak points are the Q3 T-bill characterization and the leap from balance data to intent.

**Not tested:** core-services CPI at 3.6% (the warehouse has only all-items CPI) and the "first decline since Q2 2022" history for total MMFs.

**Sources:** warehouse tables econ.fred_indicators, fiscal.treasury_auction_results and econ.household_wealth_distribution. I read the Fed Z.1 (F521.s and F521.t), H.8 and H.6 pages, the NY Fed SOFR API and the linked Wolf Street pages directly. The December auction result and the pre-2025 H.8 history were not reached.