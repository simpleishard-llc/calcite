**The Grist article's claims about Summit County, Utah snowpack, ski resorts and farming are somewhat biased and accurate, with misleading framing; 1 claim could not be confirmed.**

**Rating: 1 Pinocchio.**

Article: Grist / Salt Lake Tribune, "This Utah county is known for skiing. It's losing snow fast," Leia Larsen, Dec. 11, 2026. The connector fetched it without trouble.

## What was checked

- **Warehouse (ag.nass_farm_operations, census.pep_population):**
  - The 760 farms and about 400,000 acres match the 2022 Census of Agriculture exactly: 760 farms, 398,230 acres, 33.3% of county land.
  - Population of 43,000 matches Census PEP (42,759 in 2023; 43,045 in 2022).
- **Warehouse gap:** weather.snotel_daily starts in 2010. The 1979-based snowpack, temperature and frost-free trends therefore could not be recomputed. I graded them from the study's own release and coverage of it.
- **Failed fetch:** the USU report PDF returned HTTP 403. I verified its figures from the USU news release, KPCW and TownLift instead.

## Verdicts

- **Central claim, mostly true:** peak snowpack is down "about 30 percent" since the early 1980s. USU says "nearly 30%" in peak snowpack water content. The "even accounting for 2023" clause was not found in any coverage I read.
- **Mostly true: frost-free days "from 51 in 1979 to 95."** The figures match the study. TownLift says they are long-term trend values, but the piece presents them as observed.
- **Mostly true: "about half the snowpack" at Park City, and Deer Valley closing "weeks earlier."** The Tribune source gives season snowfall of 171 inches against a 350-inch average. That is snowfall, not snowpack. Deer Valley closed about a month before its April 19 planned date, the second-earliest closing in 44 years.
- **Mostly true: the COP31 claim.** Grist's own COP31 piece supports the substance. The "key driver" wording was the Irish minister's, and the final text only "recalled" COP28. I read no independent outlet.
- **Mostly true: "not peer-reviewed."** It is a USU Extension publication, and no source states its review status either way.
- **True:**
  - The growing season nearly doubled.
  - Annual temperatures are up about 2°F since 1979.
  - Highs are flat while lows are rising.
  - Utah's ski resorts mostly opened on schedule, while precipitation is not always falling as snow (Park Record, Dec. 9).
  - Summer 2026 was the hottest on record for the contiguous U.S., and last winter was the warmest on record in the West and Southwest (NOAA NCEI).
  - The WMO/FIS report says snowmaking is essential but its effectiveness falls as the climate warms. The WMO release is dated Nov. 3, 2026.
- **Unsupported (3):**
  - "The USU study doesn't address the causes of climate change." No source I read says either way.
  - Andrea Morgan's farm quotes. They are private interview remarks with no published text.
  - Scott Hotaling's quote that "a couple degrees can be the difference between a storm bringing snow or bringing rain." The wording is not in the USU release, KPCW or TownLift. The physical point is consistent with TownLift's finding that rain's share of winter precipitation has grown since 1985-2000.
- **Not tested:** the "highest-elevation county in Utah" superlative.

## Misleading framing (minor)

- "Half the snowpack" is really snowfall.
- The frost-free-day endpoints are trend values presented as observations.
- "Higher-than-average precipitation" understates the picture. The Park Record says precipitation is nearly double average and snowfall is at 118% of normal. That makes this season look less dire than the piece's framing suggests.

The piece's thesis holds up. The deviations are small and mostly lean toward the thesis.

Interactive report with the claim table and SQL: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q9/askamerica/2026-12-16/report.html