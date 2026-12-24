# The Wolf Street article's claims about single-family home price declines, San Francisco and housing supply are biased and mostly accurate, with misleading framing; 1 claim could not be confirmed.

The headline's count appears to cover only the author's own claims. Also **not verified**: the rows for 12 city markets, the 38-city table, Boston, Manhattan's since-2000 figure and New Orleans' since-2007 figure. They are unverified, not disproved.

**Rating: 1 Pinocchio.** The article (Wolf Street, 22 December 2026) loaded directly.

The core figures hold wherever they could be recomputed. The one figure found to be wrong: San Francisco's monthly rise was 2.3% in Zillow's county row, not 3.0%.

AskAmerica's warehouse has no Zillow data, so Zillow's files were read directly. The warehouse was used for existing-home sales, county population and FHFA house prices.

## Recomputed from Zillow's county file (through November 2026)

Figures are article / file, in percent.

| Market | From peak | Month over month | Year over year |
|---|---|---|---|
| New Orleans (Orleans Parish) | -20 / -19.9 | 0.2 / 0.2 | -0.4 / -0.4 |
| Lee County | -18 / -18.2 | 0.0 / 0.0 | -2.0 / -2.0 |
| Sarasota County | -16 / -16.1 | 0.4 / 0.4 | 0.5 / 0.5 |
| Manhattan | -14 / -13.9 | -0.4 / -0.4 | 2.4 / 2.4 |
| Washington, DC | -13 / -12.7 | -0.3 / -0.3 | -0.5 / -0.5 |
| Denver | -12 / -12.1 | -0.3 / -0.3 | -2.2 / -2.0 |
| Contra Costa County | -12 / -11.9 | 0.1 / 0.1 | 0.0 / 0.0 |
| Collier County | -11 / -10.5 | 0.3 / 0.3 | 0.6 / 0.6 |
| San Francisco (off the list) | 3.0 above 2022 high / 3.0 | **3.0 / 2.3** | 20 / 19.9 |

San Francisco's city and county share boundaries, and the county row reproduces the October figure the author printed a month earlier (+2.4% from September). The city file itself was not read.

## Claim-by-claim

**Holds**
- The eight county-equivalent rows above. Denver's year-over-year figure is mostly true: -2.0% in the file against -2.2%.
- San Francisco: up 20% year over year, 3.0% above the April 2022 high, up over 300% since 2000.
- San Francisco was #4 in July 2025 at -15% and left the list in early 2026 (matches the author's earlier editions).
- 18 markets a month earlier, with Detroit and Memphis new, and San Antonio and Glendale new the month before.
- The list is growing (15, 16, 18, then 20 across editions).
- State counts: California 3, Texas 4, Florida 3, New York 1 (counted from the article's table).
- Contra Costa is the third-largest Bay Area county, about 1.15 million (1,165,012 in ACS 2024).
- San Ramon is Chevron's former headquarters. The city's page returned only its title; the date comes from search results.
- Condo declines are deeper and wider (matches his condo list; condo figures not recomputed).
- Anthropic and OpenAI are headquartered in San Francisco.
- Seattle and Boston rank moves (matches earlier editions).
- NAR's data do not include Compass's private listings (for listings that stay outside the MLS).

**Mostly true**
- Headline claim: 20 bigger markets down 11% to 26% from peak. All eight testable markets match. These are Zillow's modelled typical values, not recorded sale prices.
- Zillow methodology description. The methodology page did not load.
- Supply spiked as sales collapsed. Existing-home sales were 3.49M in November against 4.09M a year earlier, and NAR's all-home months' supply was 5.2 against 4.2. The jump is mostly the fall in sales: inventory rose 4.2% year over year and fell 3.2% from October.
- AI money, stock pay and share-backed lending drove the "mansion shortage" and trickled down to mid-tier homes. Reporting supports the wealth link and some borrowing against shares; no source read measures the trickle-down.
- Supply is larger because NAR omits Compass private listings. Some addition follows, but a listing later entered in an MLS would be counted then, and the size is unknown.
- Compass made private listings core after becoming the largest broker. It was already promoting them, and calling itself the largest by sales volume, in May 2025, before the Anywhere deal closed in January 2026.
- Dallas and Atlanta moving up. Dallas went from #17 to #16 although two markets ranked above it left the list. Those departures alone would have put it at #15, so it slipped one place against the rest.

**Partially false**
- "Mid-tier prices exploded by 3.0% from October" in San Francisco. The county row shows 1,634,191 to 1,671,598, or 2.3%.

**Unsupported (not disproved)**
- Rows for Austin, Oakland, Birmingham, McKinney, Hayward, Phoenix, Aurora, San Antonio, Glendale, Fort Worth, Detroit and Memphis; the 38-city table; Boston. Zillow's city file is about 96 MB, above both fetch tools' limits.
- Manhattan up 334% since 2000. The file gives about 298% from March 2000, its first month; the article's January 2000 base is not in it.
- New Orleans up 100% since 2007. The 2007 base was not computed.
- Including Compass's private listings, "the spike in supply would be much larger". No figure was found for the size or growth of those listings.

## Misleading framing
The article lists only markets below peak and gives no national benchmark beside "the price declines are spreading". Zillow's U.S. single-family index was up 0.9% year over year in November and 0.1% below its October 2026 record.

## Other context
- FHFA's purchase-only index for Q3 2026 is above its 2022 quarterly high in the Detroit (Dearborn-Livonia division, +20%), Birmingham (+12%), Fort Worth (+3%) and San Antonio (+1%) areas, about level in Memphis, and below it in Austin (-18%), Cape Coral (-12%), Oakland (-9%) and Phoenix (-1%). These are metro areas and a different method, so they do not contradict the city figures.
- A reader comment quotes an earlier sentence saying New York had no market on the list. The text now says it has one, with no correction note seen.
- The single-family months' supply of 5.0 was seen only in the author's own 9 December article.

## Method note
A report check asked for a lead/lag regression test from an unrelated recipe. It was not run, because this check makes no lead/lag claim.

## Sources
- [The article](https://wolfstreet.com/2026/12/22/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-20-bigger-markets-already-and-the-one-that-got-away/)
- [Zillow county ZHVI, single-family mid-tier](https://files.zillowstatic.com/research/public_csvs/zhvi/County_zhvi_uc_sfr_tier_0.33_0.67_sm_sa_month.csv)
- [Zillow metro and U.S. ZHVI](https://files.zillowstatic.com/research/public_csvs/zhvi/Metro_zhvi_uc_sfr_tier_0.33_0.67_sm_sa_month.csv)
- [Zillow housing data](https://www.zillow.com/research/data/)
- [NAR existing-home sales, November 2026](https://www.nar.realtor/newsroom/existing-home-sales-decreased-6-2-percent-in-november)
- [FHFA house price index](https://www.fhfa.gov/data/hpi)
- [Census ACS](https://www.census.gov/programs-surveys/acs)
- [Wolf Street, November edition](https://wolfstreet.com/2026/11/20/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-18-bigger-markets-already-and-the-one-that-escaped/)
- [Wolf Street, August edition](https://wolfstreet.com/2026/08/18/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-15-bigger-cities-already/)
- [Wolf Street, May edition](https://wolfstreet.com/2026/05/22/prices-of-single-family-homes-already-down-10-to-26-in-these-15-bigger-cities-every-market-is-different/)
- [Wolf Street condo list](https://wolfstreet.com/2026/12/18/oh-dear-condo-prices-dropped-by-16-to-34-in-32-bigger-markets-already-and-by-8-to-15-in-another-31-markets/)
- [Compass, May 2025](https://www.compass.com/newsroom/press-releases/4aPEadsMI1yWCqXnY2NON2/)
- [Compass, January 2026](https://investors.compass.com/news-events/press-releases/detail/90/compass-and-anywhere-real-estate-begin-a-new-chapter-as-one-company-built-for-real-estate-professionals)
- [NPR](https://www.npr.org/2026/09/01/nx-s1-5930432/ai-san-francisco-housing-market-real-estate)
- [Yahoo Finance / Moneywise](https://finance.yahoo.com/real-estate/articles/144-san-francisco-homes-sold-093000670.html)
- [City of San Ramon, Chevron HQ](https://www.sanramon.ca.gov/news/what_s_new/Chevron_HQ) (title only)
