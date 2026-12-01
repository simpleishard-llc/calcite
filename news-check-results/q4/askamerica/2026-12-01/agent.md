**The Fortune article's claims about state investment income per tax return, million-dollar filers and Wyoming's Teton County are balanced and accurate.**

**Rating: 0 Pinocchios.** Article: Fortune, "Wyoming's average is 8 times West Virginia's" (2026-11-29, Bilin Lin), citing TradeVision's analysis of IRS tax year 2023 data.

## How I checked
- The connector fetched the article. I also fetched the four pages it links (Buckrail plus three Fortune background pieces).
- The warehouse table `fiscal.soi_income_by_county` reproduces the national picture. Its state-total rows differ slightly from IRS's state file (Wyoming 282,320 vs 282,340 returns; $22,437 vs $24,418 per return).
- I therefore graded state figures against IRS SOI Historic Table 2 (`23in55cmcsv.csv`) and recomputed everything by script. The measure is ordinary dividends (A00600) plus net capital gain (A01000).
- Teton County income was checked in `econ.regional_income` (BEA CAINC1/SAINC1).
- Washington tax facts and the Schechter claim were checked with web searches.

## Verified exactly
- **National average:** US average is $9,011 (159,949,000 returns; $1,441.3B).
- **States above average:** 13 states are above it.
- **Median:** the median of the 50 states is $7,127, which the article rounds to "about $7,130".
- **Table:** all 50 rows match: returns, totals, per-return values, percent difference from average and ranks. Wyoming is $24,418 (+171.0%) and West Virginia $3,046. The ratio is 8.02x.
- **Four big states:** CA+FL+NY+TX total $609.5B, which is 42.3% of the national total.
- **Million-dollar filers:** filers with AGI of $1M or more are 0.50% of returns and 58.2% of investment income. In Wyoming they are 0.61% of returns and 77.4% of income.
- **Averages without those filers:** Wyoming $5,547 (-77%, still first), Nevada $3,602 (-72%), Florida $4,974 (-68%), Connecticut $4,741 (-67%). Arkansas is $2,705, which would rank 45th (it is 8th with all filers). The Prehn quote with these figures is accurate.
- **Rank claims:** Alaska is 44th. Texas, Tennessee and South Dakota are 15th, 17th and 21st, all below average. The bottom six are all under $4,800.
- **Teton County:** per capita personal income was $532,903 in 2024 (BEA), the highest of any county (Summit UT is $280,510). The current BEA national figure is $73,634, so the ratio is 7.2x against the article's "roughly $73,200" (7.3x). That is still "more than seven times". The 77.2% investment-income share matches the Wyoming A&I release relayed by Buckrail.
- **Washington:** a 7% capital gains excise tax has applied since tax year 2022. Gov. Ferguson signed a 9.9% tax on income over $1M on 2026-03-30. Washington's last income tax dates to 1932 and was struck down in 1933. The new tax takes effect in 2028.

## Not independently confirmed
- **Schechter:** Teton County is "roughly half" of Wyoming's investment income. This is Jonathan Schechter's own analysis, reported by WyoFile. The 4% population share checks out against BEA. No federal series confirms the half share, so I graded fidelity only.
- **First Prehn quote:** "particularly interesting" is opinion, so it is not checkable.

## Context caveats (none changes the facts)
1. "Investment income" here means only dividends plus net capital gains, not interest, rents or royalties. The footnote discloses this, but the headline and lede do not.
2. The figures are per tax return, not per person, for a single volatile year. Arkansas's eighth place rests on about 0.26% of its returns reporting about 76% of its investment income (my computation).
3. DC is left out of the table. On the warehouse county-file basis it would sit near $13,800 per return, roughly fourth. The headline says "all 50 states", so this is not an error.

**Report:** `/Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q4/askamerica/2026-12-01/report.html`

Sources:
- [IRS SOI Historic Table 2, TY2023 state CSV](https://www.irs.gov/pub/irs-soi/23in55cmcsv.csv)
- [Buckrail on Wyoming per capita personal income](https://buckrail.com/wyomings-per-capita-personal-income-reaches-fourth-in-the-nation)
- [WyoFile on Teton County income](https://wyofile.com/teton-county-still-nations-wealthiest-with-471751-average-annual-income/)
- [OPB on Washington millionaires tax signing](https://www.opb.org/article/2026/03/30/income-millionaires-tax-washington-governor-ferguson-sign/)
- [WA DOR capital gains release](https://dor.wa.gov/about/news-releases/2025/capital-gains-excise-tax-collections-exceed-4166-million-tax-year-2023)
