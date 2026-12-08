**The Newsweek article's claims about US homeownership declines since COVID, Midwest losses and state rankings are very biased and partly false; 1 claim could not be confirmed.**

Article: https://www.newsweek.com/map-shows-where-us-homeownership-has-dropped-since-covid-12793462 (Giulia Carbonaro, relaying a Zoocasa analysis of Census data).

**Rating: 2 Pinocchios** (unchanged by the regrouping).

Report page: http://127.0.0.1:57474/a/54bd0a4e0f9b5a1cb6b156a8b93b5963.html (report_id 20261208-073852-the-newsweek-article-s-claims-about-us-h; saved at /Users/kennethstott/IdeaProjects/calcite/news-check-results/q4/askamerica/2026-12-08/report.html).

## Regrouping fix
Both JBREC statements are now graded as `subject_claims` with speaker "JBREC", not `fidelity`:
- "the Midwest currently has the tightest resale housing market in the country, with just 2.1 months of supply".
- The Macke/Porter "Tight supply and relative affordability..." quote (marked central for that speaker).

Both are still graded true. The other source-relay claims (the Zoocasa state lists and the Redfin figures) are unchanged. The Zoocasa lists are the Census-table figures that Zoocasa's post publishes, so I treated them as data relays, not named-person quotes. If you want the Zoocasa statements regrouped as subject claims too, say so.

The engine's server restarted between runs and lost its session record. I re-ran the fetches (the Newsweek article, all five linked sources, the Census Table 3 workbook, the Redfin 2019 release), the catalog searches and the key warehouse queries so the re-preview would be accepted. No verdicts changed.

## Verdict
Newsweek copied Zoocasa's numbers accurately, and I reproduced them from the Census Bureau's state table (HVS Table 3, Oct 28, 2026 release). The Redfin, JBREC and mortgage-rate figures also check out. The piece has real errors and a larger framing problem.

## What is wrong or misleading
1. **Wrong regions.** It lists Wyoming as a Midwest state (it is Mountain West). It lists Virginia among "Northeast" gainers (Census puts it in the South). Of the top five Q1-to-Q3 2026 gainers, two are Northeast, one South and two West.
2. **"Six of the top 10" Midwest losers is five.** I ranked all 51 on Zoocasa's basis, Q3 2021 vs Q3 2025. The top 10 are DC, IA, MO, AL, IL, OR (-5.3%), MN, SC (-4.91%), ID (-4.90%) and NE (-4.0%). The Midwest members are IA, MO, IL, MN and NE. Oregon and South Carolina are in the top 10 but unnamed.
3. **Omitted DC in the 2026 list.** DC fell 40.0 to 37.6 (-6.0%) between Q1 and Q3 2026, more than New Hampshire (-5.9%) or South Carolina (-5.4%). The "beyond the Midwest" list leaves it out. Year over year DC is +0.8%, so the quarter-pair ranking is unstable.
4. **Survey noise presented as trend.** State rates are single-quarter CPS/HVS estimates with margins of error of roughly 2.4 to 4.2 points. Many listed moves are inside the combined margin (NH, SC, NE, DC, RI, CO). Only Iowa is clearly outside it.
   - DC's -18.6% rests on an outlier Q3 2021 base of 45.8, against 40.4, 40.2 and 42.6 in the other 2021 quarters. The annual-mean change is about -4.7%.
   - Rhode Island's +14.9% rests on a Q3 2025 reading of 71.7 against 58.9, 63.3 and 67.4 in the other quarters of 2025. It reverses to -3.2% year over year in 2026.
   - The article never discloses that it compares single quarters.
5. **Baseline.** The "high of 67.9% in 2020" is the Q2 2020 quarterly peak, from a phone-only survey with low response. The annual rate was 66.6% in 2020, 64.6% in 2019 and 65.2% in 2025. The national rate is above its pre-pandemic level and flat; Census says Q3 2026 (65.5%) is not statistically different from Q3 2025 (65.3%). The causal line that buyers "struggle with higher prices and rates" is asserted, not shown (graded unsupported).
6. **Wrong price series.** The FRED series MSPUS is the median price of new houses sold, not all homes. It has fallen from $432,950 (2022 average) to about $405,100 (2026).
7. **Florida and Texas "pushing prices down."** The FHFA state price index shows Florida down 1.4% from 2024 to 2025, but Texas up 0.5%.

## What checks out
- **Zoocasa figures.** The DC, IA, MO, AL, IL, MN, ID and NE declines, the Q1-to-Q3 2026 percentages, and the RI/HI/AZ/MT gains reproduce. Virginia's 2021-25 gain recomputes to +7.5%, not +7.8%.
- **Headline direction.** The Midwest has the lowest simple state-mean change (about -2.8%, versus about +0.5% South excluding DC, +1.6% West, +2.9% Northeast). That is unweighted and mostly inside sampling error (graded mostly true).
- **Redfin.** $388,634, down from $390,000 and up from $313,200 in October 2019. The 2019 figure covers 217 metros.
- **Mortgage rates.** Rates were about 2-3% in 2020-21 and nearly doubled in 2022 (2.96% to 5.34% annual average). They are above 7% now (7.21% in the week of Dec 3, 2026).
- **JBREC.** The 2.1 months of supply claim and the Macke/Porter quote are verbatim.
- **Midwest rate vs other regions.** "Still higher than other regions" holds in Q3 2025 but is a statistical tie in Q3 2026 (graded mostly true).

## Method and limits
- **Warehouse coverage.** The warehouse has no state-level homeownership table. It holds only the national by-age series, FRED, FHFA state HPI and the mortgage rate. State claims were recomputed from the Census workbook itself, and I inferred Zoocasa's method by matching its figures.
- **Sources read.** I fetched every source the article links (Census, Zoocasa, FRED, Redfin, JBREC), plus the Redfin October 2019 release. The Q2 2020 67.9% figure comes from a search summary.
- **Caveats.** Regional means are unweighted. I could not see the Newsweek map graphic.
- **Overall.** Author claims: 3 true, 6 mostly true, 5 partially false, 1 mostly false, 1 unsupported. Source audit: 3 true, 1 mostly true. JBREC subject claims: 2 true. The engine's report headline is "very biased and partly false".
