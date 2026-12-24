# The Yahoo Finance article's claims about property-tax increases, state rankings and home values are somewhat biased and accurate, with misleading framing.

**Rating: 1 Pinocchio.** The bias and accuracy labels are the engine's scores for this article only.

Article: https://finance.yahoo.com/personal-finance/taxes/article/property-taxes-increased-by-30-in-recent-years-which-states-are-feeling-it-the-most-130006583.html (Dec. 22, 2026). The connector fetched it directly. It contains no quotations from people.

## Verdict
The Census figures are right. The weaknesses are missing context. The most important is that the 30% is not adjusted for inflation: the median bill rose about 3% in real terms.

## Data used
AskAmerica's warehouse holds only the ACS 5-year property tax table, through 2024. The article uses 1-year 2025 data, so those figures were checked against Census files (2025 summary file; 2019 from data.census.gov). Inflation came from the warehouse's CPI-U series. The warehouse also confirmed that all 50 states have a median property tax. Home values were checked against Zillow's files.

## Claims the article relays
| Claim | Verdict | Evidence |
|---|---|---|
| Median bill up about $766, nearly 30%, 2019 to 2025 | True | $2,578 to $3,344, +29.7% |
| NJ, NH, CT among highest; national median $3,344 | True | $9,648 / $6,983 / $6,725 |
| Highest-tax table, figures and percentages | True | All 10 rows match |
| Highest-tax list is the top ten | True | Same order across the 50 states |
| Lowest-tax table, figures and percentages | True | All 10 rows match |
| WV, AL, AR well below the national median | True | $904 / $946 / $1,142 |
| Growth table, figures and percentages | True | All 10 rows match |
| These are the ten largest increases | True | By percent. Montana 39.8, South Carolina 39.5 and Oklahoma 39.4 are effectively tied |
| Zillow single-family value $362,784 | True | Exact match, November 2026 |
| "Nearly 17%" rise in five years | Mostly true | Same series gives 18.5% (Dec. 2021 start: 17.2%; unsmoothed: about 16%) |

## Claims in the author's voice
| Claim | Verdict | Note |
|---|---|---|
| "Property taxes increased by 30%" (central) | True | Median bill in dollars; about 3% after inflation |
| Taxes largely determined by assessed value and rate | True | |
| Assessed value is set by your county assessor | Mostly true | In some states, such as Massachusetts, city and town assessors set it |
| Assessed value is not market value but incorporates it | True | |
| Higher market value "would directly increase" taxes | Mostly true | Rates and legal limits often offset it (Lincoln Institute) |
| Higher rates may also be behind increases | True | As a possibility only |
| Several lower-tax states are seeing rising bills | True | |
| Every state has a property tax; major local revenue | True | 70% of local tax collections, FY2023 |
| WV, AL, AR have some of the lowest property taxes | True | For dollar bills |
| FL, AL, CO, GA saw some of the largest increases | True | By percent; in dollars the order differs |
| Home values and local rates can explain increases | True | No state-level split was computed |
| You can appeal assessment errors | True | |
| Exemptions lower your "assessed value" | Mostly true | They generally lower taxable value or the tax |

## Materially misleading or missing
- **No inflation adjustment.** Consumer prices rose 25.9% from 2019 to 2025. In 17 states the median bill fell in real terms on point estimates; Oregon, Illinois and Vermont are within sampling error of the inflation figure. The 2025 CPI average covers 11 months.
- **Mismatched periods.** The tax data cover 2019 to 2025, but the home-value figure covers 2021 to 2026. Over 2019 to 2025 the median home value rose 54.3%, against 29.7% for the median bill.
- **Rates.** Median tax as a share of median home value fell from 1.07% to 0.90%. This is a ratio of two medians, not a statutory rate. ATTOM shows the effective rate rising again in 2025 (0.86% to 0.90%).
- **Percent-only ranking.** Alabama's +55% is $337. Massachusetts ($1,446), California ($1,395) and Washington ($1,310) rose most in dollars and are not in the growth table.
- **Bills are not rates.** The highest and lowest lists rank dollar bills. By effective rate, ATTOM has Illinois highest and Hawaii lowest.

## Sources
- [Census ACS 2025 1-year B25103](https://www2.census.gov/programs-surveys/acs/summary_file/2025/table-based-SF/data/1YRData/acsdt1y2025-b25103.dat)
- [data.census.gov ACS 2019 B25103, states](https://data.census.gov/api/access/data/table?id=ACSDT1Y2019.B25103&g=010XX00US$0400000)
- [Census ACS 2025 B25077](https://www2.census.gov/programs-surveys/acs/summary_file/2025/table-based-SF/data/1YRData/acsdt1y2025-b25077.dat)
- [Zillow Research data](https://www.zillow.com/research/data/)
- [Lincoln Institute on property tax limits](https://www.lincolninst.edu/publications/land-lines-magazine/articles/understanding-state-property-tax-limits/)
- [ATTOM 2025 property tax analysis](https://www.attomdata.com/news/market-trends/home-sales-prices/2025-annual-tax-report)
- [Tax Foundation, property taxes by state and county](https://taxfoundation.org/data/all/state/property-taxes-by-state-county/)
- [Mass.gov property tax guide](https://www.mass.gov/guides/massachusetts-property-taxes)
- [Minnesota Revenue homestead exclusion](https://www.revenue.state.mn.us/mndor-pp/17741?type=html)

Local report page (works only while the engine process runs): http://127.0.0.1:61538/a/130e8de921020b4970141e2dbf5f371d.html
Report id: 20261224-074837-the-yahoo-finance-article-s-claims-about
