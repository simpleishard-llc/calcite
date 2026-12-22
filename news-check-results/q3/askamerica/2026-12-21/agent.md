# The Eye On Housing article's claims about softwood lumber imports, Canadian duties and European market share are mostly accurate, with misleading framing; 5 claims could not be confirmed.

**Rating: 1 Pinocchio** (Washington Post 0-4 scale)

Article: [U.S. Imports of Softwood Lumber on Track for Lowest Level Since 2013](https://eyeonhousing.org/2026/12/u-s-imports-of-softwood-lumber-on-track-for-lowest-level-since-2013/), Jesse Wade, December 14, 2026. The connector fetched it directly. It contains no quotes from any person.

## Bottom line
The headline and the main national figures hold up. The main problem is that Germany and Sweden are described as gaining share. That is true since 2016 but not this year, when both fell and their combined share shrank. The port and destination-state figures could not be independently checked, which means unverified, not wrong.

## How it was checked
- The AskAmerica warehouse (econ.trade_imports) holds customs value only, no quantity, through September 2026. It was checked first.
- Board-foot quantities come from the UN Comtrade public API, outside the warehouse, converted at 423.776 board feet per cubic meter.
- Duty, tariff, consumption-share and definition claims were checked against outside sources.

## Claim by claim

| Claim | Verdict | Evidence |
|---|---|---|
| Headline: on track for lowest level since 2013 | True | Jan-Sep 2026 8.64 bbf vs 10.00 in 2025. Full year projects to about 11.1 vs 11.22 in 2013, so it is not yet settled. |
| Lower construction plus higher tariffs have imports on track for a 13-year low | Mostly true | Jan-Oct starts -1.2%, single-family -4.8%, multifamily +8.6% (warehouse, FRED series). Neither cause is quantified. |
| 9.58 bbf imported through October | True | 8.64 through September (Comtrade); a Lesprom October figure implies about 9.59. |
| Down from 10.93 in 2025; lowest since 9.30 in 2013 | True | 10.96 for Jan-Oct 2025. The 2013 figure is estimated at about 9.4 from the annual total. Some intervening years were checked by value only. |
| Section 232 added 10% in October 2025 on most softwood species | True | Proclamation 10976, effective October 14, 2025. |
| These tariffs are on top of AD/CVD on Canada | True | Global Affairs Canada, Fordaq. |
| Effective duty on Canadian lumber near 35% | True | 24.72% (all others) + 10% = 34.7%. Company rates give about 30% to 41%. |
| Canadian lumber is nearly 25% of U.S. consumption | Mostly true | 24.1% in 2024; about 21% in 2025 (mixes two sources). |
| Canada remains the dominant supplier | True | 85.1% of quantity, 74.5% of customs value, Jan-Sep. |
| Canada 8.09 bbf, lowest since 2012 (7.93) | True | 7.35 through September; the October 2026 and 2012 year-to-date figures were not read directly. |
| Canada is 84.5% of imports | True | Arithmetic checks; 85.1% Jan-Sep. |
| Canada just over 95% in 2010-2016 | True | 95.0% to 97.2% in the five years checked; 2011 and 2014 not usable. |
| AD/CVD duties since 2017 | True | The current orders; Global Affairs Canada. |
| Rates change annually and differ by producer | True | Seventh review company rates differ. |
| Germany 487.5 and Sweden 322.0 mmbf, together 8.5% | True | 420.6 and 263.7 through September (7.9%). October by country not verified. |
| Germany and Sweden gained share as a result of the duties | Mostly true; overreaches | Share of value 1.8% (2016), 13.4% (2025), 11.3% (2026). Omits other supply factors and this year's decline. |
| International Falls-Rainer $56.7M a month, lowest in 16 years | Unsupported | No independent port data. |
| Blaine $33.8M | Unsupported | Same. |
| Port Canaveral $18.6M, up from $1.2M in 2016 | Unsupported | Same. |
| Texas $377.5M, Washington $339.7M, Florida, North Carolina, Michigan | Unsupported | No independent state-by-commodity data. |
| Hawaii lowest at $946,914; every state imported some | Unsupported | Same. |
| "State of destination" reflects the importer's location or where first received | Mostly true | Census defines it as where the goods are destined as known at entry filing. The consignee's or entry state is only a fallback. |

## Materially misleading or incomplete
- **Germany and Sweden.** January to September, Germany fell 37% (671 to 421 million board feet) and Sweden 16% (314 to 264). Their combined share fell from 9.9% to 7.9%, while Canada's rose from 82.2% to 85.1%. The article does not say so.
- **Causes.** Imports fell far more than total housing starts, and the article does not measure what construction or tariffs each contributed.
- **The 25% share** is a 2024 figure presented as current.

## Limits
- The port and state figures appear only in NAHB's own material and outlets repeating it, which is not independent confirmation. The Census API now requires a key.
- 2014, 2017-2018 and 2020-2023 were compared by value, not quantity.

## Sources
- [Article](https://eyeonhousing.org/2026/12/u-s-imports-of-softwood-lumber-on-track-for-lowest-level-since-2013/)
- [UN Comtrade, 2025 annual](https://comtradeapi.un.org/public/v1/preview/C/A/HS?reporterCode=842&period=2025&cmdCode=440711,440712,440713,440714,440719&flowCode=M&partnerCode=0,124,276,752)
- [UN Comtrade, October 2025](https://comtradeapi.un.org/public/v1/preview/C/M/HS?reporterCode=842&period=202510&cmdCode=440711,440712,440713,440714,440719&flowCode=M&partnerCode=0,124,276,752)
- [UN Comtrade, 2013](https://comtradeapi.un.org/public/v1/preview/C/A/HS?reporterCode=842&period=2013&cmdCode=440710&flowCode=M&partnerCode=0,124)
- [Global Affairs Canada](https://www.international.gc.ca/controls-controles/softwood-bois_oeuvre/recent.aspx?lang=eng)
- [Proclamation 10976, Federal Register](https://www.federalregister.gov/api/v1/documents/2025-19482.json)
- [Census Guide, state of destination](https://www.census.gov/foreign-trade/guide/sec2.html)
- [HMR/Fastmarkets](https://hmr.com/wp-content/uploads/2025/05/YS_04_2025.pdf)
- [Fordaq](https://www.fordaq.com/news/US_flat_lumber_demand_sawmill_129830.html)
- [Lesprom](https://www.lesprom.com/en/news/In_October_price_for_softwood_lumber_imported_to_U_S_expands_5_3_125693)
- [Census state trade statistics](https://www.census.gov/foreign-trade/statistics/state/)
