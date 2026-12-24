# One Pinocchio: the 20-market headline holds, but the piece has a wrong-city chart and several wrong numbers

## Summary of findings

The headline claim is correct: all 20 listed markets were 10.5% to 25.9% below their recent peaks in November 2026 (Zillow single-family mid-tier index), which rounds to 11-26%. The piece still earns **One Pinocchio** on the 0-4 scale because several supporting figures and one chart are wrong.

- **The "Aurora, CO" chart plots St. Petersburg, Florida.** It shows a peak of about $414k in May 2024 and a latest value of about $374k, which is St. Petersburg. Aurora peaked at $522k in July 2022 and was $463k in November 2026. The table's "May 2024" peak and "2024" peak year are wrong for the same reason. The November 2026 edition had the same chart pattern. Aurora's -11%, MoM and YoY figures are correct.
- **San Francisco did not rise 3.0% in November; it rose 2.3%** ($1.634M to $1.672M). The 19.9% year-over-year rise and the new high 3.0% above 2022 are correct. The 2022 high was May, not April.
- **Detroit is materially misleading twice.** "Since 2000: 2%" does not match the data: up 47% from March 2000 (42% on the unsmoothed series from January 2000). And "-11% from peak" is measured from 2022; Detroit is 14.9% below its 2006 peak, which the article's own chart shows.
- **Five of the 38 "4-10% down" values are wrong.** Salt Lake City is down 0.5%, not 5%, so it does not belong on the list. Katy is -9% (not -7%), Las Vegas -6% (not -5%), Jacksonville -6% (not -5%), Nashville -6% (not -4%).
- **Manhattan (334% since 2000) and Boston (282%) look overstated**: the current file gives about 298% and 261%. An older Zillow vintage could explain this; I could not test it.
- **Context the piece leaves out:** these are modelled typical values, not sale prices, and are not inflation-adjusted. NAR's single-family supply did rise from 4.0 to 5.0 months, but mostly because sales fell 14.8%; inventory rose only 5.6% (1.25M to 1.32M). The claim that Compass private listings would make the spike "much larger" is unsupported.
- **What would change this verdict:** Zillow revises its history every month, so small gaps of a point or so may be vintage effects. The Aurora chart, Salt Lake City and Detroit gaps are too large for that to be a likely explanation, though I had no archived vintage to rule it out. An author correction would not change the headline.
- **Not checkable here:** the exact Zillow wording about its "Database of All Homes" including households and for-sale-by-owner data (Zillow research pages returned HTTP 403).

## 1. The 20-market list and its tables
**Answer:** True on the headline. All 20 fall in the 11-26% band after rounding, measuring each from its highest month since 2021 (Detroit -10.7% on that basis). 19 round exactly to the printed figure; Glendale is -11.6% and should show -12%. Month-over-month matches in all 20 and year-over-year in all 20 (Hayward -1.7% is printed as -2%). "Since 2000" matches within a few points except Detroit and Manhattan. Counts by state (California 3, Texas 4, Florida 3, New York 1) are correct.

**Key values:** n=20; November 2026; % from highest month since 2021. Range -10.5% (Collier) to -25.9% (Austin).

**Sources:** Zillow city and county CSVs (https://files.zillowstatic.com/research/public_csvs/zhvi/); article.

**Confidence:** High: recomputed directly from the publisher's file.

|Market|Peak % article|Peak % computed|MoM art / calc|YoY art / calc|Since 2000 art / calc|
|---|---|---|---|---|---|
|Austin, TX|-26%|-25.9%|0.0 / 0.0|-2.3 / -2.3|154 / 157|
|Oakland, CA|-22%|-21.7%|0.5 / 0.5|3.7 / 3.7|286 / 287|
|New Orleans, LA|-20%|-19.9%|0.2 / 0.2|-0.4 / -0.4|100 / 104|
|Lee County, FL|-18%|-18.2%|0 / 0.0|-2 / -2.0|181 / 181|
|Birmingham, AL|-17%|-16.9%|-0.2 / -0.2|-3 / -3.0|32 / 36|
|Sarasota County, FL|-16%|-16.1%|0.4 / 0.4|0.5 / 0.5|210 / 211|
|McKinney, TX|-14%|-13.8%|-0.2 / -0.2|-4.5 / -4.5|144 / 151|
|New York County, NY|-14%|-13.9%|-0.4 / -0.4|2.4 / 2.4|334 / 298|
|Washington, DC|-13%|-12.7%|-0.3 / -0.3|-0.5 / -0.5|267 / 269|
|Hayward, CA|-13%|-12.7%|0 / -0.0|-2 / -1.7|261 / 261|
|Denver, CO|-12%|-12.3%|-0.3 / -0.3|-2.2 / -2.2|201 / 202|
|Contra Costa County, CA|-12%|-11.9%|0.1 / 0.1|0 / 0.0|190 / 190|
|Phoenix, AZ|-12%|-11.6%|-0.2 / -0.2|-1.2 / -1.2|239 / 241|
|Aurora, CO|-11%|-11.4%|-0.2 / -0.2|-2.6 / -2.6|183 / 184|
|San Antonio, TX|-11%|-10.9%|-0.3 / -0.3|-2.3 / -2.3|142 / 144|
|Collier County, FL|-11%|-10.5%|0.3 / 0.3|0.6 / 0.6|242 / 241|
|Glendale, AZ|-11%|-11.6%|-0.2 / -0.2|-1.4 / -1.4|218 / 220|
|Fort Worth, TX|-11%|-10.6%|-0.1 / -0.1|-1.5 / -1.5|182 / 185|
|Detroit, MI|-11%|-14.9%|-1.1 / -1.1|-6.1 / -6.1|2 / 47|
|Memphis, TN|-11%|-10.6%|-0.8 / -0.8|-3.5 / -3.5|78 / 76|

Peaks in these tables are the all-history maximum of the file (from March 2000), so Detroit shows its 2006 peak (-14.9%) and Manhattan its 2020 peak. Birmingham's "since 2000" uses the unsmoothed January 2000 value.

## 2. Peak dates and "from peak"
**Answer:** Mostly true, with errors. Aurora's May 2024 is false (July 2022). Hayward is labelled August 2022 but peaked in June 2022 (August is 2.9% lower). Six others are one month off with under 0.6% effect (New Orleans, Birmingham, McKinney, San Antonio, Glendale, Collier). Manhattan's true maximum is March 2020, 0.1% above June 2022. Detroit's true maximum is September 2006. The New Orleans table header says "Since 2007" but its 100% is on a 2000 base (from January 2007 it is about 79%). Birmingham is headed "Since 2002" at 32%; January 2002 gives 29%.

**Key values:** Months; 2000-2026.

**Sources:** Zillow CSVs; article tables and charts.

**Confidence:** High for dates; medium on why they differ (revisions are possible).

## 3. The "down 4-10%" list and rank movements
**Answer:** Mostly true with five wrong values (Katy, Salt Lake City, Las Vegas, Jacksonville, Nashville) and three wrong peak years (Las Vegas, Jacksonville, Nashville: highest month is 2022). For four of the five, the printed number matches a later, lower secondary peak; that is my inference. Salt Lake City matches no peak. Detroit and Memphis moving up, Boston #15 (from #18, and #36 in July, absent in April), Seattle #2 from #6, and Dallas and Atlanta moving up all check out against earlier editions and the current file.

**Key values:** n=38; 33 values match after rounding.

**Sources:** Zillow CSVs; Wolf Street editions of https://wolfstreet.com/2026/05/22, 08/18, 10/16, 11/20.

**Confidence:** High for values; rank history confirms only what the author published.

|Market|Article %|Computed %|Article peak year|Computed peak month|
|---|---|---|---|---|
|Chandler, AZ|-10|-10.3|2022|2022-07|
|Seattle, WA|-10|-10.0|2022|2022-06|
|Frisco, TX|-10|-9.7|2022|2022-07|
|Mesa, AZ|-10|-9.6|2022|2022-07|
|Garland, TX|-10|-9.6|2024|2024-05|
|St. Petersburg, FL|-10|-9.5|2024|2024-05|
|Sacramento, CA|-9|-9.2|2022|2022-07|
|Gilbert, AZ|-9|-8.9|2022|2022-07|
|Portland, OR|-9|-8.9|2022|2022-06|
|Colorado Springs, CO|-9|-8.8|2022|2022-06|
|Plano, TX|-8|-8.5|2024|2024-05|
|Stockton, CA|-8|-8.4|2022|2022-07|
|Katy, TX|-7|-8.9|2022|2022-08|
|Arlington, TX|-7|-7.2|2022|2022-08|
|Boston, MA|-7|-7.0|2025|2025-06|
|Dallas, TX|-7|-6.8|2024|2024-05|
|Atlanta, GA|-7|-6.8|2022|2022-07|
|Durham, NC|-6|-6.4|2024|2024-05|
|Fremont, CA|-6|-6.4|2025|2025-02|
|Lakeland, FL|-6|-5.9|2024|2024-05|
|Tucson, AZ|-6|-5.8|2024|2024-08|
|Port St. Lucie, FL|-6|-5.8|2022|2022-09|
|Houston, TX|-6|-5.8|2024|2024-05|
|Tampa, FL|-5|-5.5|2024|2024-05|
|Orlando, FL|-5|-5.4|2024|2024-05|
|Salt Lake City, UT|-5|-0.5|2022|2022-06|
|Las Vegas, NV|-5|-5.7|2025|2022-07|
|Jacksonville, FL|-5|-6.5|2024|2022-11|
|Henderson, NV|-5|-5.0|2022|2022-07|
|Spokane, WA|-5|-5.0|2022|2022-07|
|Raleigh, NC|-5|-4.9|2022|2022-07|
|San Jose, CA|-5|-4.8|2025|2025-01|
|Baltimore, MD|-5|-4.6|2025|2025-02|
|Nashville, TN|-4|-5.7|2023|2022-08|
|Boise, ID|-4|-4.3|2022|2022-06|
|San Diego, CA|-4|-4.1|2024|2024-07|
|Los Angeles, CA|-4|-3.7|2024|2024-12|
|Corpus Christi, TX|-4|-3.5|2022|2022-07|


## 4. Charts
**Answer:** The Aurora chart is false (St. Petersburg data). By eye, the other 21 home-price charts have shapes, peaks and latest values consistent with their labelled markets. The NAR chart's 5.0 months for November 2026 matches FRED.

**Key values:** Aurora actual: $463k (Nov 2026), peak $522k (Jul 2022). Chart: about $374k, peak about $414k (May 2024).

**Sources:** Article images; Zillow city CSV; FRED HSFSUPUSM673N.

**Confidence:** High: chart values equal St. Petersburg's series; visual check only for the others.

## 5. San Francisco, AI money and rents
**Answer:** MoM 3.0%: false (2.3%). YoY 20%: true (19.9%). Above 2022 high 3.0%: true, though the high was May 2022. Up over 300% since 2000: true (304% from March 2000). Left the list in early 2026: true (-11.6% in January, -10.1% in March). "#4 in July 2025 with 15%": mostly true; the edition published June 2025 had it #4 at -15%, the July 2025 edition #4 at -16%, the August 2025 edition #5. Rents spiking: true (Zillow rent index +26.3% year over year). "Mansion shortage" and AI-wealth link: reported by several outlets, including borrowing against private shares; the size of that effect on mid-tier prices is not established. Anthropic and OpenAI are headquartered in San Francisco: true.

**Key values:** ZHVI $1,671,651 (Nov 2026); ZORI $4,824 a month (Nov 2026).

**Sources:** Zillow ZHVI and ZORI CSVs; https://therealdeal.com/san-francisco/2025/10/07/ai-growth-in-san-francisco-creates-mansion-shortage/ ; https://www.bizjournals.com/sanfrancisco/news/2026/03/04/private-tech-shares-secondary-market-home-sales.html ; https://therealdeal.com/san-francisco/2026/02/02/anthropic-snaps-up-420000-square-feet-of-offices/

**Confidence:** High on prices; low on causation (no design here separates AI money from supply or rates).

## 6. Supply, NAR and Compass
**Answer:** "Supply has spiked as sales collapsed": true for months of supply (5.0 vs 4.0 a year earlier) and sales (3.17M annual rate, -14.8% YoY); inventory itself rose 5.6% YoY and fell from 1.35M in October. Compass is the largest US brokerage after acquiring Anywhere (closed January 2026): true, noting it already led RealTrends by sales volume before that. It has made private listings central: true. "The spike would be much larger": unsupported. Compass reported about 89,000 early listings on its own site before public portals. Even counting all as missing single-family inventory (too generous, since it includes coming-soon listings and Compass says 94% of private exclusives later reach the MLS) adds about 7% to 1.32M, or 5.0 to about 5.3 months. A level is also not a change: how much private listings grew year over year is not given.

**Key values:** November 2026; months, units (seasonally adjusted annual rate for sales).

**Sources:** https://www.nar.realtor/newsroom/existing-home-sales-decreased-6-2-percent-in-november ; https://fred.stlouisfed.org/series/HSFSUPUSM673N ; FRED HSFINVUSM495N, EXSFHSUSM495S ; https://www.housingwire.com/articles/compass-private-exclusives-open-real-estate/ ; https://www.inman.com/2026/07/07/robert-reffkin-chicago-zillow-mred-hearing-testimony/ ; https://www.sec.gov/Archives/edgar/data/1563190/000156319026000005/comp-20260107.htm

**Confidence:** High on NAR; medium on Compass (company claims, read through trade press and search excerpts).

## 7. Geography, condos and history claims
**Answer:** Contra Costa is the third-largest of nine Bay Area counties: true. Population "1.15 million": mostly true (Census 2025: 1,170,070). San Ramon former Chevron headquarters: true (move to Houston announced August 2024). "Its many cities are too small to make the list": questionable as a general rule, since Concord (123k) and Richmond (115k) exceed Katy (28k city population), which is on the list; Zillow city areas can differ from city limits. Condo list title (32 markets, 16-34%, plus 31 at 8-15%): matches the 18 December article, and four leaders recompute (Cape Coral -34%, Oakland -33%, St. Petersburg -30%, Austin -29%). Last month 18 markets, newcomers Detroit and Memphis; October newcomers San Antonio and Glendale: true against the 20 November edition.

**Key values:** Population, July 2025; condo % from peak, November 2026.

**Sources:** https://www2.census.gov/programs-surveys/popest/datasets/2020-2025/counties/totals/co-est2025-alldata.csv ; https://www2.census.gov/programs-surveys/popest/datasets/2020-2025/cities/totals/sub-est2025.csv ; https://abc7.com/15136684 ; Zillow condo city CSV ; https://wolfstreet.com/2026/12/18/oh-dear-condo-prices-dropped-by-16-to-34-in-32-bigger-markets-already-and-by-8-to-15-in-another-31-markets/

**Confidence:** High, except condo list totals (not all recomputed).

## 8. Method statement and quotes
**Answer:** Seasonally adjusted, three-month smoothed, mid-tier, not medians: true. Inputs from public records, MLS and brokers, including off-market homes: supported by Zillow's pages. The exact "Database of All Homes" wording with households and for-sale-by-owner data: not checkable here. The piece has no quotes attributed to a person; its only quoted term is "mansion shortage". Materially misleading framing: "prices fell" describes a model estimate of typical value, not transaction prices.

**Key values:** Mid-tier = 35th to 65th percentile.

**Sources:** https://www.zillow.com/research/methodology-neural-zhvi-32128/ (read through search excerpts) ; https://www.zillow.com/zestimate/

**Confidence:** Medium: Zillow research pages could not be opened directly.

## Sources

- https://wolfstreet.com/2026/12/22/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-20-bigger-markets-already-and-the-one-that-got-away/
- https://files.zillowstatic.com/research/public_csvs/zhvi/City_zhvi_uc_sfr_tier_0.33_0.67_sm_sa_month.csv
- https://files.zillowstatic.com/research/public_csvs/zhvi/County_zhvi_uc_sfr_tier_0.33_0.67_sm_sa_month.csv
- https://files.zillowstatic.com/research/public_csvs/zhvi/City_zhvi_uc_sfr_tier_0.33_0.67_month.csv
- https://files.zillowstatic.com/research/public_csvs/zhvi/County_zhvi_uc_sfr_tier_0.33_0.67_month.csv
- https://files.zillowstatic.com/research/public_csvs/zhvi/City_zhvi_uc_condo_tier_0.33_0.67_sm_sa_month.csv
- https://files.zillowstatic.com/research/public_csvs/zori/City_zori_uc_sfrcondomfr_sm_sa_month.csv
- https://files.zillowstatic.com/research/public_csvs/zhvi/
- https://wolfstreet.com/2026/05/22
- https://therealdeal.com/san-francisco/2025/10/07/ai-growth-in-san-francisco-creates-mansion-shortage/
- https://www.bizjournals.com/sanfrancisco/news/2026/03/04/private-tech-shares-secondary-market-home-sales.html
- https://therealdeal.com/san-francisco/2026/02/02/anthropic-snaps-up-420000-square-feet-of-offices/
- https://www.nar.realtor/newsroom/existing-home-sales-decreased-6-2-percent-in-november
- https://fred.stlouisfed.org/series/HSFSUPUSM673N
- https://www.housingwire.com/articles/compass-private-exclusives-open-real-estate/
- https://www.inman.com/2026/07/07/robert-reffkin-chicago-zillow-mred-hearing-testimony/
- https://www.sec.gov/Archives/edgar/data/1563190/000156319026000005/comp-20260107.htm
- https://www2.census.gov/programs-surveys/popest/datasets/2020-2025/counties/totals/co-est2025-alldata.csv
- https://www2.census.gov/programs-surveys/popest/datasets/2020-2025/cities/totals/sub-est2025.csv
- https://abc7.com/15136684
- https://wolfstreet.com/2026/12/18/oh-dear-condo-prices-dropped-by-16-to-34-in-32-bigger-markets-already-and-by-8-to-15-in-another-31-markets/
- https://www.zillow.com/research/methodology-neural-zhvi-32128/
- https://www.zillow.com/zestimate/
- https://wolfstreet.com/2025/06/22/the-10-big-cities-with-the-biggest-price-declines-of-single-family-homes-8-to-22-from-peak-through-may/
- https://wolfstreet.com/2025/07/22/the-10-bigger-cities-with-the-biggest-price-declines-of-single-family-homes-9-to-23-from-peak-through-june/
- https://wolfstreet.com/2025/08/23/the-12-bigger-cities-with-the-biggest-price-declines-of-single-family-homes-10-to-23-through-july/
- https://wolfstreet.com/2026/05/22/prices-of-single-family-homes-already-down-10-to-26-in-these-15-bigger-cities-every-market-is-different/
- https://wolfstreet.com/2026/08/18/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-15-bigger-cities-already/
- https://wolfstreet.com/2026/10/16/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-16-bigger-markets-already/
- https://wolfstreet.com/2026/11/20/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-18-bigger-markets-already-and-the-one-that-escaped/
- https://wolfstreet.com/2026/12/09/sales-of-existing-single-family-homes-and-condos-have-collapsed-supply-spikes-phenomenally-median-price-declines-yoy/

Board: agent-dashboard.png. Report: agent-report.html.