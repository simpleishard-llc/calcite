**The Yahoo Finance / 24/7 Wall St. article's claims about the national debt, the debt ceiling and interest costs are partly false, with misleading framing.**

**Correction, December 31, 2026:** An earlier version said Peter Schiff made his $50 trillion forecast only in March 2026. He repeated it in a post on November 5, 2026, tied to a recession. We still did not find the article's exact wording. Debt figures here run to December 24; Treasury has since published December 29, when about $409 billion of room was left under the debt limit. The rating is unchanged.

**Rating: 2 Pinocchios.** The headline and most debt, interest, inflation, GDP and yield figures hold. The article is badly wrong on what it calls "the number to watch", the room left under the debt ceiling.

Article: https://finance.yahoo.com/economy/policy/articles/america-national-debt-grew-8-170949423.html (Rich Duprey, Dec. 28, 2026). The page loaded directly.

Report page (local, works only while the engine runs): http://127.0.0.1:59769/a/fb033a56ac83de4210851c2cccec1106.html
Report id: `20261231-075542-the-yahoo-finance-24-7-wall-st-article-s`. Not published.

## The main error

| Dec. 23 | Article | Treasury data |
|---|---|---|
| Debt counted against the cap | $40.83T (total public debt) | $40.633T (debt subject to limit) |
| Room under $41.104T | about $270B | about $471B ($441B Dec. 22, $443B Dec. 24) |
| Days at current pace | about 34 | about 55 to 60 |

The article appears to have subtracted total public debt from a cap that applies to a smaller measure. The National Taxpayers Union projects the limit is reached in February 2027, and the Bipartisan Policy Center says February or March (read through a news summary of its brief). The warehouse has no table for this, so these figures come from Treasury's Daily Treasury Statement API.

## Claim by claim

"Warehouse" means checked against AskAmerica tables. "Outside" means a primary or secondary source.

| Claim | Verdict | Evidence |
|---|---|---|
| Debt grew $8B a day in Q4 (headline) | True | Warehouse: $7.9B to $8.35B, quarter not complete |
| Could hit $45T before Trump leaves office | True (hedged projection) | Warehouse arithmetic; CBO's Feb. 2026 baseline gets there later |
| $40.87T on Dec. 22 | True | Warehouse: $40.865T |
| +$693B since Sept. 30; $8.35B a day; $348M an hour | True | Warehouse, recomputed |
| Next day $40.83T, about $7.9B a day | True | Warehouse |
| Cap is $41.1T | True | Outside: Daily Treasury Statement |
| About $270B of room | **False** | Outside: about $471B |
| Room lasts about 34 days | **False** | Outside: about 55 to 60 days |
| $872.5B operating cash | True | Outside: Dec. 23 close |
| +$2.32T so far in 2026 | True | Warehouse |
| Tops $2.30T added in 2025 | True | Warehouse: $2.295T |
| $36.22T at end of 2024 | True | Warehouse |
| "Borrowing Speeds Up" | Mostly true | Warehouse: faster year to date, slower in Q4 |
| $45T in Q4 2028 at $2.3T to $2.4T a year | Mostly true | At $2.4T it lands in late September 2028 |
| Trump's term ends January 2029 | True | Outside: 20th Amendment |
| Net interest $1.05T, above $965B defense | True | Warehouse: $1,051.8B and $965.2B |
| "What's different now": interest exceeds military spending | Mostly true | Warehouse: true since fiscal 2024 |
| "Rates are rising" | Mostly true | Warehouse: up over the year, long yields down since Sept. 30 |
| Dec. 10 hike to 4.25%, "up from 3.75% in September" | Mostly true | Outside: announced Dec. 9; the move was 4.00% to 4.25% |
| Consumer prices up 3.7% | True | Warehouse: November CPI 3.68% |
| 10-year 5.04%, 30-year 5.43% on Dec. 24 | True | Warehouse |
| 30-year pays 3.27% after inflation | True | Outside: Treasury real yield curve |
| That real cost hits every maturing bill and note | **Mostly false** | 3.27% is the 30-year inflation-protected yield; the 3-month bill was 4.46% nominal |
| Real GDP grew 4.3% in Q3 | True | Warehouse and BEA third estimate |
| Fed hikes pushed the 10-year above 5% | **Partially false** | Warehouse: it reached 5.00% on Sept. 15, before the first hike; expected hikes may have contributed |
| At $41.1T, Treasury relies on accounting moves and cash | Mostly true | The trigger is debt subject to limit, not total debt |
| Treasury yields set the floor for loan rates | True | Outside: Fortune |

## Quotes and the cited estimate

- **CBO, $4.1T including $718B interest: true.** CBO's page returned 403. I read the figure in an archived article quoting the director's letter, and the Committee for a Responsible Federal Budget's table agrees. CBO's February 2026 dynamic estimate is higher, $4.2T through 2034.
- **Peter Schiff, $50T before Trump's term ends: mostly true.** He made that forecast on March 18, 2026, so it was not a reply to this $45T projection. The article's exact wording was not found elsewhere. Reaching $50T would take about $12B a day.
- **Elon Musk, "superintelligence robots are the only way out of national debt": mostly true.** The quoted words are condensed. He said "the only solution to the national debt that doesn't involve total societal collapse and bankruptcy is superintelligence robots."

## Misleading even where the numbers hold

- **Pace:** Sept. 30 to Dec. 23 borrowing was $7.88B a day, against $8.78B in 2025 and $8.64B in 2024.
- **Interest above defense:** fiscal 2026 is the third straight year, not a new development.
- **Yields:** the 10-year fell from 5.29% on Sept. 30 to 5.04% on Dec. 24, while remaining well above its level at the start of 2026.

## Not graded

These are opinion, prediction or general advice: deficits this large leave little room for a recession; each extra dollar of interest is unavailable elsewhere; bond buyers want a plan sooner; a standoff would push up bill yields; a 10-year yield staying above 5% would signal a premium.

A request for the missing Daily Treasury Statement tables was sent to AskAmerica. New series typically take 24 to 48 hours.

## Sources

- AskAmerica tables: `econ.federal_debt`, `econ.mts_outlays_by_function`, `econ.fred_indicators`, `fiscal.cbo_budget_projections`
- [Daily Treasury Statement, debt subject to limit](https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/debt_subject_to_limit?filter=record_date:in:(2026-12-22,2026-12-23,2026-12-24)&page[size]=100)
- [Daily Treasury Statement, operating cash](https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/operating_cash_balance?filter=record_date:in:(2026-09-30,2026-12-22,2026-12-23,2026-12-24)&page[size]=100)
- [Treasury real yield curve](https://home.treasury.gov/resource-center/data-chart-center/interest-rates/daily-treasury-rates.csv/2026/all?type=daily_treasury_real_yield_curve&field_tdr_date_value=2026&page&_format=csv)
- [FOMC statement, Dec. 9](https://www.federalreserve.gov/newsevents/pressreleases/monetary20261209a.htm) and [Sept. 16](https://www.federalreserve.gov/newsevents/pressreleases/monetary20260916a.htm)
- [BEA GDP](https://www.bea.gov/data/gdp/gross-domestic-product)
- [National Taxpayers Union](https://www.ntu.org/publications/detail/debt-limit-likely-to-be-hit-in-february-with-the-x-date-reached-by-december-2027), [StockAnalysis on the BPC brief](https://stockanalysis.com/news/us-debt-limit-february-march-2027/), [CEO Economy](https://ceoeconomy.com/article/u-s-debt-nears-41-1-trillion-ceiling-with-just-448-5-billion-of-room-l)
- [Archived Mediaite quoting CBO](https://web.archive.org/web/2026/https://www.mediaite.com/politics/trump-mega-bill-total-cost-skyrockets-to-add-staggering-4-1-trillion-to-debt-cbo-analysis), [CRFB](https://www.crfb.org/blogs/obbba-dynamic-score-comes-47-trillion)
- [Coin Edition on Schiff](https://coinedition.com/peter-schiff-warns-u-s-debt-could-hit-50t-during-trumps-presidency/), [Bitcoin.com News](https://news.bitcoin.com/us-debt-surges-past-39t-as-schiff-warns-of-50t-explosion-within-3-years/), [TheWrap on Musk](https://www.thewrap.com/media-platforms/politics/elon-musk-government-spending-ai-superintelligence-robots/)
- [Fortune on 5% yields](https://fortune.com/2026/09/25/10-year-treasury-yield-bonds-warsh-fed/)
