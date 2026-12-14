**The BNO News article's claims about weekend pedestrian crash totals, state rankings and year-to-year changes are biased and accurate, with misleading framing.**

Rating: **1 Pinocchio** (Washington Post Fact Checker scale, 0-4).

Report: http://127.0.0.1:49187/a/0101b75b9a7b6c51ffdd0822926e43b6.html (saved copy: /Users/kennethstott/.askamerica/reports/20261214-132713-the-bno-news-article-s-claims-about-week.html)

**Source and method.** The article is a DeHoyos Personal Injury Attorneys marketing study syndicated on BNO News (Reviews section). I read the article and the firm's own Google Sheet. The sheet matches the article's numbers. The NHTSA CDAN query tool returned HTTP 403, so I could not rebuild the exact pedestrian-only counts from NHTSA's own tool. I used the warehouse's FARS table (transport.fatal_crashes, 2022-2024, weekend = Fri 6pm to Mon 6am) instead. It has no person-type column, so I counted crashes with any non-motorist involved, which includes cyclists. That runs about 9% above the article. Population came from BEA SAINC1.

**Claims checked**
1. 9,950 crashes, about 64 per weekend (central claim): true. 9,950/156 weeks = 63.8. Warehouse non-motorist total is 10,854 (3,731 / 3,679 / 3,444), consistent with a pedestrian-only subset.
2. National decline of 10.2% (3,461 to 3,107): true. The arithmetic is exact. The warehouse shows a smaller drop on the broader basis (-7.7%) but the same direction.
3. New Mexico at 1.93 per 100k, nearly double the national 0.99: true. The ratio is 1.95. New Mexico ranks first in my recompute (2.01).
4. California, Texas and Florida totals, 1,261 a year, 38.0% of crashes and 27.6% of population: true. Computed from the article's own figures and the sheet's populations. California is first in the warehouse. On the broader basis Florida passes Texas (1,266 vs 1,193).
5. Largest percentage increases (Nevada +92.0%, Maryland +40.4%, Mississippi +28.2%, and the others in the table): mostly true. Every percentage is arithmetically right. The ranking compares only 2022 with 2024 and ignores 2023. On the broader basis Nevada is +73%.
6. Vermont is the safest state at 0.21 per 100k: mostly true. The sheet supports the figure, but it rests on 4 crashes. On the broader count Vermont has 8 crashes (0.41 per 100k) and is not lowest. Iowa (0.29), Maine (0.31) and North Dakota (0.34) are lower.
7. New York is sixth by total and 33rd by rate: true. Warehouse gives 6th by total and 31st by rate. The gap is a basis difference.
8. New Mexico is the "most dangerous" state: mostly true. The top-10 set holds in my recompute, but the order shifts (Louisiana and Florida pass Arizona). A per-resident crash rate is not an exposure-adjusted danger measure.

The piece has no quotes or attributed statements. The 50-state rate ranking excluded DC (20 crashes, which the article also excludes), and including it would not change the top five.

**Misleading framing (applies, not central).** It is promotional content from a law firm with no independent expert. It uses "most dangerous" and "safest" on per-resident crash rates with no adjustment for how much people walk or drive. The lowest-rate ranking rests on single-digit counts. The weekend window is not in the headline.

**Gaps.** The CDAN 403 means I could not independently rebuild the exact pedestrian-only counts. That is a gap, not a refutation. The report's coverage list records it.