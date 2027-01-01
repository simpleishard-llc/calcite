# Fact check: "Oil falls 3% but retains strong annual gains"

![Dashboard](agent-dashboard.png)


## One Pinocchio: the numbers hold, but the inventory explanation misleads



**Every price, percentage, inventory and rig figure I could test matched.** Brent settled at $87.03 (−2.62%) and WTI at $76.36 (−3.26%) on 30 December 2026, up 43% and 33% since 31 December 2025. Grade: **1 Pinocchio** (shading and omission, no falsehood found).


- **Most misleading line:** stocks rose "as refiners reduced processing rates and exports eased". Both fell, but together they add only +310,000 barrels/day to the week-on-week change in the build. Imports fell 420,000 b/d, more than cancelling that. The swing of +590,000 b/d rests on EIA's balancing "adjustment" (+727,000 b/d), which is an unexplained residual, not a measured flow. I found no EIA statement giving the causes the story attributes to it, but EIA's narrative files returned 403, so I cannot rule one out.

- **Omitted:** the Strategic Petroleum Reserve fell 3.7 million barrels while commercial stocks rose 5.0 million. Total US crude stocks rose only 1.3 million.

- **"Unexpected" needs context:** the build beat a Reuters poll (−2.1M), but the industry group API had already reported +8.5M the evening before. The official figure was smaller than that.

- **Price convention:** $87.03 was the February Brent contract on its last day. The March contract settled at $84.32, which would put the year's gain near 39% instead of 43%. Using the front month is standard practice.

- **Houthi strikes:** the first paragraphs state them as fact; further down they are correctly given as unconfirmed claims. A tanker hit at the Jazan refinery was reported by UK maritime monitors, without attribution.

- **Not independently checkable:** whether Tim Waterer said the quoted words (only copies of the same Reuters story carry them). The MUFG quote matches MUFG's own published note word for word.

- **What could change this:** settlement prices come from Yahoo's mirror of exchange data and the rig and poll figures from secondary reports, because Baker Hughes and most EIA pages blocked access. The annual gains are a 30 December snapshot with 31 December still to trade.


## Claim-by-claim

| # | Claim | Verdict | Evidence |
| --- | --- | --- | --- |
| 1 | Prices fell about 3% on Wednesday | True (rounded) | Brent −2.62%, WTI −3.26% |
| 2 | On track for biggest annual gains since 2021 | True | 2021: Brent +50.2%, WTI +55.0%; no year 2022–25 above +10.5% |
| 3 | Brent up 43%, US crude up 33% in 2026 | True, as of 30 Dec | 87.03/60.85 = +43.0%; 76.36/57.42 = +33.0% |
| 4 | Spiked during the US-Israeli war on Iran | True | War began 28 Feb; highest 2026 front-month Brent close $118.35 (31 Mar) |
| 5 | Declines largely due to unexpected crude build; offset Houthi strikes and Cuba attack | Plausible interpretation; causation not testable | Brent had also fallen on 28 and 29 Dec; API figure was public before Wednesday |
| 6 | Brent $87.03, −$2.34, −2.62% | True | 89.37 − 87.03 = 2.34 |
| 7 | WTI $76.36, −$2.57, −3.26% | True | 78.93 − 76.36 = 2.57 |
| 8 | EIA: inventories rose as refiners cut runs and exports eased | Figures true; causal link misleading | Runs −225k b/d, exports −85k b/d, imports −420k b/d |
| 9 | +5M barrels to 428.3M, week to 25 Dec | True | 423.3 → 428.3 |
| 10 | Reuters poll expected a 2.1M draw | Matches wire copies | Poll itself not public |
| 11 | MUFG quote | Confirmed verbatim | MUFG note of 30 Dec |
| 12 | Baker Hughes released Wednesday; rig count unchanged | True (secondary) | 614 = 614 |
| 13 | Rigs up about 12.5% on a year earlier | True | 614/546 = +12.45% |
| 14 | Rig count is an early indicator of output | Fair industry convention | Not tested statistically |
| 15 | US strike on Cuba boosted prices only briefly | True | 28 Dec intraday high $91.95 vs $90.80 prior close; settled $90.15 |
| 16 | Houthis said late Tuesday they attacked Najran, Jazan, pumping station east of Yanbu | True that they claimed it | The strikes themselves are unverified |
| 17 | Yanbu is the key Red Sea export hub | True | Terminus of the East-West pipeline route |
| 18 | No immediate Saudi confirmation | True | Al Jazeera, same day |
| 19 | Waterer quote on Middle East export flows | Wire attribution only | Not checkable here as to the original remark; MUFG also says shipments keep reaching markets |


## Step 1. Settlement prices and daily moves


**Answer:** Confirmed to the cent.

**Key values:** Brent $89.37 → $87.03; WTI $78.93 → $76.36 (29 → 30 Dec 2026, US$/bbl). March Brent $87.18 → $84.32 (−3.28%). On 31 Dec, Brent was trading near $89 intraday when fetched (not a settlement).

**Sources:** [Yahoo Finance chart API, BZ=F (same path for CL=F, BZH27.NYM)](https://query1.finance.yahoo.com/v8/finance/chart/BZ=F); [CNBC, same Reuters story](https://www.cnbc.com/2026/12/30/oil-price-today-wti-brent-hormuz.html); [Edge Consultancy, 30 Dec settlements (March Brent)](https://edgeconsultancykw.com/oil-update-30-december-2026/)

**Confidence:** High for agreement; medium on provenance, since no ICE or CME file was read.

## Step 2. Annual gains


**Answer:** Both "43% / 33%" and "since 2021" hold.

**Key values:** Front-month year-end changes, n=6 (2021–2026): Brent +50.2, +10.5, −10.3, −3.1, −18.5, +43.0%; WTI +55.0, +6.7, −10.7, +0.1, −19.9, +33.0%. The end-2025 base ($60.85 / $57.42) also appears in contemporaneous reporting. Gains are well below the wartime high ($118.35 Brent close).

**Sources:** [Yahoo Finance chart API, BZ=F (same path for CL=F, BZH27.NYM)](https://query1.finance.yahoo.com/v8/finance/chart/BZ=F); [Reuters-based report on 2025 close (search result)](https://www.thestar.com.my/business/2026/01/01/oil-prices-log-steepest-annual-drop-since-2020); [BNN Bloomberg: Iran war coverage, March 2026 (search result)](https://www.bnnbloomberg.ca/investing/commodities/2026/03/09/crude-oil-prices-spike-near-us120-a-barrel-as-the-iran-war-impedes-production-and-shipping/); [MUFG Research, Middle East Daily, 30 Dec 2026](https://www.mufgresearch.com/macro/middle-east-daily-30-december-2026)

**Confidence:** High; small risk that 31 December trading changes the final percentages, not the ranking unless prices fell very far.

## Step 3. US inventories


**Answer:** Level and change correct; the explanation is shaded and the reserve drawdown is left out.

**Key values:** Week to 25 Dec 2026: commercial crude 428.3M bbl (+5.0M); SPR 255.7M (−3.7M); total 684.0M (+1.3M). Week-on-week change in the commercial stock change, thousand b/d: runs +225, exports +85, imports −420, adjustment +727, other −26; total +591 (published +590, rounding). Refinery utilisation was still 97.3% and crude runs 17.26M b/d, above 16.85M a year earlier. API: +8.5M, published 29 Dec. This decomposition compares with the prior week; it does not decompose the 5.0M level itself.

**Sources:** [EIA Weekly Petroleum Status Report, overview tables, week ending 25 Dec 2026](https://ir.eia.gov/wpsr/overview.pdf); [TokenPost: API estimate, 29 Dec](https://www.tokenpost.com/news/investing/83780); [MUFG Research, Middle East Daily, 30 Dec 2026](https://www.mufgresearch.com/macro/middle-east-daily-30-december-2026); [CNBC, same Reuters story](https://www.cnbc.com/2026/12/30/oil-price-today-wti-brent-hormuz.html)

**Confidence:** High on the EIA numbers; medium on the judgement that the wording misleads.

## Step 4. Rig count


**Answer:** Correct.

**Key values:** 614 total rigs on 30 Dec 2026, unchanged; 546 a year earlier; +68, +12.45%.

**Sources:** [Newsquawk: Baker Hughes total rigs, 30 Dec 2026](https://www.newsquawk.com/headlines/us-baker-hughes-total-rig-count-dec30-614-prev-614); [Baker Hughes release, U.S. 546, Dec 2025 (title seen in search; page itself returned 403)](https://rigcount.bakerhughes.com/news-releases/news-release-details/baker-hughes-rig-count-us-1-546-canada-17-101/)

**Confidence:** Medium: Baker Hughes pages returned 403.

## Step 5. Geopolitics: Cuba and the Houthis


**Answer:** Cuba strike and its brief price effect are confirmed. Houthi attacks are claims only.

**Key values:** Strike early Monday 28 Dec; Brent settled down 0.7% that day. Houthi statement 29 Dec; Saudi authorities had not confirmed; UKMTO reported a tanker struck at Jazan.

**Sources:** [Al Jazeera: US strike on Cuba, 28 Dec](https://www.aljazeera.com/news/2026/12/28/trump-says-us-launched-strike-against-cuba); [The Star (Reuters): oil shakes off Cuba strike, 29 Dec](https://www.thestar.com.my/business/2026/12/29/oil-prices-settle-lower-shaking-off-us-strike-on-cuba); [Yahoo Finance chart API, BZ=F (same path for CL=F, BZH27.NYM)](https://query1.finance.yahoo.com/v8/finance/chart/BZ=F); [Al Jazeera: Houthi claims, 30 Dec](https://www.aljazeera.com/news/2026/12/30/yemens-houthis-claim-attacks-on-saudi-energy-sites-warn-red-sea-ports)

**Confidence:** High on what was said and on prices; low on what physically happened in Saudi Arabia.

## Step 6. Quotes


**Answer:** MUFG confirmed at source. Waterer unverified beyond the wire.

**Key values:** MUFG wrote its note before the EIA release: the "rising US inventories" it cites is the API figure. Context not in the story: MUFG's 16 Dec forecast has Brent averaging $88 in 2027, slightly above the 30 Dec price, even with a surplus.

**Sources:** [MUFG Research, Middle East Daily, 30 Dec 2026](https://www.mufgresearch.com/macro/middle-east-daily-30-december-2026); [MUFG Research, commodities update, 16 Dec 2026](https://www.mufgresearch.com/commodities/commodities-update-december-16-2026); [CNBC, same Reuters story](https://www.cnbc.com/2026/12/30/oil-price-today-wti-brent-hormuz.html)

**Confidence:** High (MUFG); low (Waterer, single origin).

## Could not access

- EIA narrative summary, detailed tables and price pages: HTTP 403. The EIA API with the public DEMO_KEY timed out. Only the overview PDF loaded.
- Baker Hughes rig pages: HTTP 403.
- ICE/CME settlement files and the Reuters poll: not retrieved.

## Sources

- [EIA Weekly Petroleum Status Report, overview tables, week ending 25 Dec 2026](https://ir.eia.gov/wpsr/overview.pdf)
- [The article: The Star (Reuters)](https://www.thestar.com.my/business/2026/12/31/oil-falls-3-but-retains-strong-annual-gains)
- [CNBC, same Reuters story](https://www.cnbc.com/2026/12/30/oil-price-today-wti-brent-hormuz.html)
- [Yahoo Finance chart API, BZ=F (same path for CL=F, BZH27.NYM)](https://query1.finance.yahoo.com/v8/finance/chart/BZ=F)
- [Edge Consultancy, 30 Dec settlements (March Brent)](https://edgeconsultancykw.com/oil-update-30-december-2026/)
- [Reuters-based report on 2025 close (search result)](https://www.thestar.com.my/business/2026/01/01/oil-prices-log-steepest-annual-drop-since-2020)
- [TokenPost: API estimate, 29 Dec](https://www.tokenpost.com/news/investing/83780)
- [MUFG Research, Middle East Daily, 30 Dec 2026](https://www.mufgresearch.com/macro/middle-east-daily-30-december-2026)
- [MUFG Research, commodities update, 16 Dec 2026](https://www.mufgresearch.com/commodities/commodities-update-december-16-2026)
- [Newsquawk: Baker Hughes total rigs, 30 Dec 2026](https://www.newsquawk.com/headlines/us-baker-hughes-total-rig-count-dec30-614-prev-614)
- [Baker Hughes release, U.S. 546, Dec 2025 (title seen in search; page itself returned 403)](https://rigcount.bakerhughes.com/news-releases/news-release-details/baker-hughes-rig-count-us-1-546-canada-17-101/)
- [Al Jazeera: Houthi claims, 30 Dec](https://www.aljazeera.com/news/2026/12/30/yemens-houthis-claim-attacks-on-saudi-energy-sites-warn-red-sea-ports)
- [Al Jazeera: US strike on Cuba, 28 Dec](https://www.aljazeera.com/news/2026/12/28/trump-says-us-launched-strike-against-cuba)
- [The Star (Reuters): oil shakes off Cuba strike, 29 Dec](https://www.thestar.com.my/business/2026/12/29/oil-prices-settle-lower-shaking-off-us-strike-on-cuba)
- [BNN Bloomberg: Iran war coverage, March 2026 (search result)](https://www.bnnbloomberg.ca/investing/commodities/2026/03/09/crude-oil-prices-spike-near-us120-a-barrel-as-the-iran-war-impedes-production-and-shipping/)
