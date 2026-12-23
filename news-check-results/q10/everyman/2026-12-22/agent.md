# Fact check: "Our Beloved Drunken Sailors Strike Again" (Wolf Richter, Wolf Street, Dec. 16, 2026)

Source article: https://wolfstreet.com/2026/12/16/our-beloved-drunken-sailors-strike-again/
Checked: Dec. 22, 2026

## Verdict: 1 Pinocchio (mostly true, with some errors and shading)

The direction of every major trend is right: ecommerce (as he defines it), restaurants and sporting goods are strong, auto dealers are flat, and gas station sales fell with pump prices. Most dollar levels and nearly all three-month averages I recomputed match Census data. But:

1. **New-vehicle price spike is overstated.** The article says new-vehicle prices "spiked by 25% from mid-2020 through mid-2022." The CPI shows about **17%** (June 2020 to June 2022). Even the highest reading to date is only about 23% above June 2020.
2. **The sporting goods level is wrong.** It is **$9.0 billion**, not $10 billion.
3. **Several single-month growth rates differ from the Census figures.** Most are small. Most understate growth, so they do not inflate his thesis.
4. **"Splurge mode" rests on figures not adjusted for inflation**, at a time when CPI inflation was 3.7%.

## How this was checked, and limits

- Data: Census Advance Monthly Retail Sales as republished on FRED, the Census retail landing page, BLS CPI, and Walmart's Q3 FY27 release.
- I could not read the Census PDF tables as text. Category figures come from FRED. Two news write-ups of the Census release give the same growth rates for the disputed categories ([stockanalysis](https://stockanalysis.com/news/us-retail-sales-november-2026/), [Company Chronicle](https://thecompanychronicle.com/story/retail-sales-november-2026-flat-gas-stations-down-5-3-percent)).
- My fetch tool would not return the article in full. I pulled claims section by section in short quotes, so a sentence could have been missed.
- I could not view the chart images. Reader comments and the sidebar are excluded.
- The piece contains no direct quotes from a named person in the text I retrieved. It has attributions to the Census Bureau and to Walmart.
- Percentages described as "computed" are my own arithmetic from the published series.

## Claim by claim

### Headline figures

| Claim | Primary data | Grade |
|---|---|---|
| Total retail sales "leveled out" at $749B in November | $748.7B, "virtually unchanged" ([Census](https://www.census.gov/retail/sales.html)) | True |
| Ex-gas-station sales +0.53% month over month | +0.53% (computed) | True |
| Ex-gas +5.0% year over year, to $684B | $684.1B; year over year is **+5.1%** (computed) | Level true; rate slightly off |

The article's lead is the ex-gas number. Total sales including gas were flat on the month and up 6.2% on the year. It does also report the flat total.

### Category figures (month over month / year over year)

| Category | Article | Census/FRED (computed) | Grade |
|---|---|---|---|
| Ecommerce (nonstore), $129B | +0.9% / +11.3% | +0.9% / **+11.7%**, $128.9B | YoY wrong |
| Auto dealers, $126B | -0.1% / +0.5% | **0.0% / +0.3%**, $125.5B | Slightly off |
| Restaurants and bars, $94B | +0.8% / +7.6% | +0.8% / **+7.8%**, $94.1B | YoY slightly off |
| Food and beverage stores, $86B | +0.6% / +2.1% | +0.6% / +2.2%, $85.9B | Essentially true |
| General merchandise, $82B | +0.3% / +3.7% | **0.0%** / +3.5%, $81.9B | Monthly change wrong |
| Gas stations, $65B | -5.3% / +19% | -5.3% / +19.5%, $64.7B | True |
| Building materials, $44B | -0.1% / +4.7% | -0.1% / +4.7%, $44.3B | True |
| Sporting goods, hobby, book, music, "$10B" | +1.9% / +9.9% | +1.9% / **+10.6%**, **$9.0B** | Level and YoY wrong |

Series: [sporting, general merchandise, restaurants, food, nonstore](https://fred.stlouisfed.org/graph/fredgraph.csv?id=RSSGHBMS,RSGMS,RSFSDP,RSDBS,RSNSR&cosd=2025-09-01), [auto and other motor vehicle dealers](https://fred.stlouisfed.org/graph/fredgraph.csv?id=RSAOMV&cosd=2025-09-01), [gas stations](https://fred.stlouisfed.org/data/RSGASS.txt), [building materials](https://fred.stlouisfed.org/graph/fredgraph.csv?id=RSBMGESD&cosd=2019-01-01), [total](https://fred.stlouisfed.org/data/RSAFS.txt).

### Three-month averages (month over month / year over year)

| Category | Article | Computed | Grade |
|---|---|---|---|
| Ecommerce | +1.0 / +11.0 | +1.0 / +11.1 | True |
| Auto dealers | -0.5 / +1.0 | -0.5 / +1.1 | True |
| Restaurants | +0.8 / +7.3 | +0.8 / +7.4 | Essentially true |
| Food and beverage | +0.4 / +1.5 | +0.4 / +1.6 | True (rounding) |
| General merchandise | 0.0 / +3.9 | 0.0 / +3.8 | True (rounding) |
| Building materials | 0.0 / +5.1 | 0.0 / +5.1 | True |
| Sporting goods | +0.9 / +10.0 | +0.9 / **+10.4** | YoY off |

### Shares and rankings

| Claim | Finding | Grade |
|---|---|---|
| Ecommerce is 17.1% of total | 17.2% on $748.7B | Slightly off |
| Ecommerce has surpassed motor vehicle dealers | True against dealers ($125.5B). **Not** true against the broader "motor vehicle and parts dealers" category ($137.7B) | True as defined |
| Auto dealers are 16.9% | 16.8% | Slightly off |
| Restaurants are the #3 category, 12.5% | #3 under his grouping; share is 12.6% | True; share slightly off |
| Food and beverage stores are 11.4% | 11.5% | Slightly off |
| General merchandise is 10.9% | 10.9% | True |

### Prices

| Claim | Finding | Grade |
|---|---|---|
| Gasoline prices fell nearly 9% in November, still up 22% on the year | CPI gasoline -8.6% on the month, +22.2% on the year ([BLS](https://www.bls.gov/news.release/cpi.nr0.htm)) | True |
| Used-vehicle prices spiked 55% mid-2020 to mid-2022 | +55.6%, June 2020 to June 2022 ([CPI](https://fred.stlouisfed.org/data/CUSR0000SETA02.txt)) | True |
| Used prices have been "wobbling lower ever since" | Well below the 2022 peak; -4.9% on the year | True |
| New-vehicle prices spiked 25% mid-2020 to mid-2022 | **+17.4%** seasonally adjusted, +17.3% unadjusted ([CPI](https://fred.stlouisfed.org/graph/fredgraph.csv?id=CUUR0000SETA01&cosd=2020-05-01)) | **False** |
| New prices hit a ceiling and passed it "for the first time" over the past two months | They passed the 2023 high in September, October and November (November dipped slightly from October but stayed above it) | Essentially true; three months, not two |

### Causes, characterizations and attributions

| Claim | Finding | Grade |
|---|---|---|
| Dealers suffer because they raised prices too much and buyers balked | Weak volume is real: 16.2M annualized light-vehicle sales in November against roughly 17 to 18M in 2019 ([TOTALSA](https://fred.stlouisfed.org/graph/fredgraph.csv?id=TOTALSA&cosd=2019-01-01)). The single cause is his interpretation; rates, incomes and other factors are not tested | Opinion, plausible but unproven |
| Walmart "has been saying for a while" that brick-and-mortar growth comes from food sales | Q3 coverage shows grocery leading (mid-single digits), but general merchandise also grew (low single digits), and ecommerce rose 23% ([Walmart release](https://corporate.walmart.com/news/2026/11/walmart-releases-q3-fy27-earnings), [Grocery Dive](https://www.grocerydive.com/news/walmart-q3-earnings-fiscal-2027-grocery-restaurants/875169/)). I checked only the latest quarter, not "for a while" | Partly supported; overstated if read as food only |
| Walmart is the largest U.S. grocer | Confirmed by industry share estimates of about 20% (secondary sources) | True |
| Food stores have lost sales for years to general merchandise stores | Since 1992, general merchandise sales grew about 4.1 times and food and beverage about 2.9 times. Food store sales still rose in dollars, so this is lost share, and the data alone do not prove where it went | Largely supported |
| Food purchases have shifted to restaurants | In 1992 restaurants sold far less than food stores; now they sell more ($94B against $86B) | True |
| Ecommerce includes brick-and-mortar retailers' online operations | The category he uses is Census "nonstore retailers," a proxy and not the official ecommerce measure (see below) | Needs a caveat |
| Gas station sales move with gasoline prices | Consistent with the data | True |
| Building materials show a pandemic hangover | Sales jumped from about $31B a month in 2019 to about $44B in 2022 and have been roughly flat since | Supported |
| Restaurant and sporting goods spending is discretionary and shows consumers in "splurge mode" | Restaurants beat their inflation rate by about 4 points. "Splurge" is his characterization | Opinion, partly supported |

## Materially misleading or missing context

1. **No inflation adjustment in the figures behind the thesis.** Census says these data are not price adjusted. Against BLS 12-month inflation:
   - Total sales +6.2% against CPI +3.7%. This is roughly 2.4% real, and only a rough guide because retail sales and the CPI cover different baskets.
   - Restaurants +7.8% against food away from home +3.9%. Real growth is still solid, about 4%.
   - Food stores +2.2% against food at home +3.1%. **Real sales appear to have fallen.** The article presents the dollar increase without saying so.
2. **"Ecommerce" is not the official ecommerce statistic.** The $129B monthly figure matches nonstore retailers. Census's actual quarterly ecommerce measure was 17.9% of retail sales in Q3 2026, up 10.4% year over year ([Census](https://www.census.gov/retail/ecommerce.html)). It uses a different base (retail excluding food services), so it cannot be compared directly with his 17.1%.
3. **Advance estimates are noisy.** The headline monthly change carries a margin of about 0.4 points, and these figures will be revised. Small category moves such as +0.3% or -0.1% may not differ from zero.
4. **The price-gouging argument leans partly on the wrong number.** The 25% new-vehicle figure makes the price spike look about 8 points larger than the CPI shows.

## Not checkable here

- The visual content of the article's charts (lines, scales, historical shape). The underlying recent series were checked where noted.
