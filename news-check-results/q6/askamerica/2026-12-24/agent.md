# The Wolf Street article's claims about core services inflation, core PCE and the Fed's rate cuts are biased and mostly accurate, with misleading framing; 2 claims could not be confirmed.

**Rating: 1 Pinocchio (of 4).** The November figures hold up. The errors are two "worst since" dates, an unproven causal claim about the Fed, and an omission.

Article: Wolf Richter, WOLF STREET, Dec 23, 2026. The connector fetched it without trouble. It quotes no people; its only attribution is to BEA for the index data. Reader comments were not graded.

## Where the figures were checked
The AskAmerica warehouse holds only PCE, PCEPI and PCEPILFE, so headline and core PCE were checked there, plus gasoline and electricity average prices. Core services, core goods, food, energy and all component indexes are **not in the warehouse**; they were computed from BEA's survey and underlying-detail workbooks.

## Claim by claim

| Claim | Finding | Verdict | Source |
|---|---|---|---|
| Core services 3.74% year over year, over 60% of spending, worst since Nov 2024 | 3.74% and the share (67.2%) are right. The last higher reading was **Dec 2024** (3.98%; Nov 2024 was 3.94%) | Mostly true | BEA |
| Core services +0.33% on the month (4.1% annualized) | 0.337% | Mostly true | BEA |
| What core services include | Services excluding energy | True | BEA |
| Accelerating since the fall 2025 cuts | 3.40% Aug 2025, 3.18% Nov 2025, 3.40% Aug 2026, 3.74% Nov 2026. It fell during the cuts and rose mainly late in 2026 | Mostly true | BEA |
| Core services are 75% of core PCE, a Fed yardstick | 75.5%; the formal 2% target is headline PCE | Mostly true | BEA, FOMC |
| 13 component rates (air +17.5%, transportation +8.9%, insurance +4.0%, housing +3.4% and so on) | All 13 match | True | BEA |
| Core goods 2.4% year over year, slight acceleration | 2.40% (October 2.38%) | True | BEA |
| Core goods -0.04% on the month | -0.035% | Mostly true | BEA |
| Core goods slightly negative in early 2024, began to accelerate in the second half, now a second wave | Off the May 2024 low (-0.77%) to -0.35% by July, then roughly flat to December; clear rise from January 2025 | Mostly true | BEA |
| Energy down on the month, gasoline down, electricity up, +14.8% year over year | -4.65% on the month, +14.82% year over year | True | BEA, warehouse |
| Food +2.3%, worst since February | 2.34%, but April 2026 was 2.43%, so it is the worst since **April** | Partially false | BEA |
| Core PCE 3.4%, worst since Nov 2023 | 3.41% (Nov 2023: 3.44%) | True | Warehouse, BEA |
| Core PCE +0.24% on the month (3.0% annualized) | 0.246% | Mostly true | Warehouse |
| Core PCE above 2% since March 2021, accelerating since the March 2025 low of 2.6% | Confirmed (low 2.56%), with some dips | True | Warehouse |
| Headline PCE 3.8%, slightly slower | 3.75% after 3.90% | True | Warehouse |
| Headline above target since March 2021, nearly double it | 1.9 times the 2% target | True | Warehouse |
| Headline +0.06% on the month (0.7% annualized) | 0.056% | True | Warehouse |
| Core inflation "was already accelerating again" during the fall 2025 cuts | Up from 2.56% (Mar 2025) to 2.85% (Aug), then slipped to 2.72% (Nov) during the cuts | Mostly true | Warehouse |
| The rate cuts "nurtured inflation" | Timing is not proof; no estimate isolating the 2025 cuts was offered or found. The March 2026 energy shock (+11.5% on the month) is a competing influence | Unsupported | SF Fed research on lags |
| Many core services lack competition or are too opaque to shop around, such as health insurance | Offered without evidence. Research links these to higher health care price levels, but nothing found measures their share of current inflation | Unsupported | Web search |
| The cuts were "clearly policy errors" | The author's judgment, stated as settled | Opinion, not checkable | |
| Core services inflation is very hard to get down and won't fall while demand is strong | Forecast | Opinion, not checkable | |

## Materially misleading
Under the subheading "The Fed needs to get busy quickly. This is a Rate-Hike Economy.", the piece calls the fall 2025 cuts a policy error. Its body never mentions that the Fed **raised rates on September 16 and December 9, 2026**, to 4% to 4.25% (the December vote was 12-0). A reader of the article alone could think the Fed has not responded.

In the author's favor: Richter does acknowledge the hikes in a reply in the comments under the article, though he dates them to October and December.

Also worth knowing: the 11.9% video streaming figure is almost entirely a one-month jump in December 2025; that index has fallen since January 2026.

## Limits
- Figures are the Dec 23, 2026 BEA vintage and subject to revision.
- The San Francisco Fed lag estimate (about 18 months for the most responsive prices) comes from rate increases and does not test the 2025 cuts.
- A data-quality warning on a self-join of the warehouse series was checked; the figures agree with BEA's release.

## Sources
- [The article](https://wolfstreet.com/2026/12/23/second-wave-of-inflation-core-services-pce-price-index-keeps-surging-as-inflation-infests-the-broad-economy/)
- [BEA survey workbook](https://apps.bea.gov/national/Release/XLS/Survey/Section2All_xls.xlsx)
- [BEA underlying detail workbook](https://apps.bea.gov/national/Release/XLS/Underlying/Section2All_xls.xlsx)
- [BEA Personal Income and Outlays, November 2026](https://www.bea.gov/news/2026/personal-income-and-outlays-november-2026)
- [Federal Reserve statement, Dec 9, 2026](https://www.federalreserve.gov/newsevents/pressreleases/monetary20261209a.htm)
- [FOMC Longer-Run Goals](https://www.federalreserve.gov/monetarypolicy/files/FOMC_LongerRunGoals.pdf)
- [SF Fed Economic Letter](https://www.frbsf.org/research-and-insights/publications/economic-letter/2024/04/how-quickly-do-prices-respond-to-monetary-policy)
- [CNBC coverage](https://www.cnbc.com/2026/12/23/pce-inflation-november.html)
- AskAmerica warehouse: econ.fred_indicators, econ.average_prices
