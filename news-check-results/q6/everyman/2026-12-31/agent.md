# Fact check: "America's National Debt Grew $8 Billion a Day in Q4. It Could Hit $45 Trillion Before Trump Leaves Office."

Rich Duprey, 24/7 Wall St., syndicated on Yahoo Finance, Dec. 28, 2026. Checked Dec. 31, 2026.

## Verdict: 2 Pinocchios (significant omissions and exaggerations)

Most of the Treasury, Fed, BLS and BEA figures are right. But one of the three "Quick Read" takeaways, the room left under the debt ceiling, is wrong by a wide margin. A second one, that Fed hikes pushed the 10-year yield above 5%, is not supported by the timing.

## The main problems

**1. The debt-ceiling math is wrong.**
The article says about $270 billion of room is left, which lasts roughly 34 days.

- It subtracted **total** debt ($40.83T on Dec. 23) from the $41.1T limit. The limit applies to **debt subject to limit**, which excludes about $200B, mostly unamortized discount.
- [Treasury's Daily Treasury Statement](https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/debt_subject_to_limit?sort=-record_date&page[size]=30) figures give this room:

| Date | Debt subject to limit | Room left |
|---|---|---|
| Dec. 22 | $40.66T | $441B |
| Dec. 23 | $40.63T | $471B |
| Dec. 24 | $40.66T | $443B |
| Dec. 29 | $40.69T | $409B |

(My calculation: public plus intragovernmental debt, minus the excluded items.)

- At the Sept. 30 to Dec. 24 average growth of about $8.0B a day, $443B is about 55 days, not 34. That is a rough straight line, not a forecast.
- The [Bipartisan Policy Center](https://bipartisanpolicy.org/issue-brief/the-debt-limit-returns-in-2027-what-to-expect/) expects the limit to be reached in February or March 2027. It puts the default deadline (the "X date") roughly six to nine months after that.
- The article does say Treasury would then use accounting maneuvers and cash. It gives no estimate of how long that would last.

**2. "Fed hikes pushed the 10-year Treasury yield above 5%" is not supported.**
[Treasury's daily yields](https://home.treasury.gov/resource-center/data-chart-center/interest-rates/TextView?type=daily_treasury_yield_curve&field_tdr_date_value=2026):

- The 10-year rose from 4.47% (June 1) to 5.00% on Sept. 15, the day **before** the first hike.
- After the Dec. 9 hike it **fell**, from 5.01% (Dec. 8) to 4.92% (Dec. 9), and stayed under 5% until Dec. 21.

Expected hikes may have contributed to the earlier rise, but the article shows no evidence that they caused it.

**3. The Fed move is garbled.**
The article says: "On Dec. 10 the central bank lifted the top of its target range to 4.25%, up from 3.75% in September."

- The decision was announced [Dec. 9](https://www.federalreserve.gov/newsevents/pressreleases/monetary20261209a.htm) and [took effect Dec. 10](https://www.federalreserve.gov/newsevents/pressreleases/monetary20261209a1.htm).
- The December move was a quarter point, from **4.00%** to 4.25%.
- 3.75% was the top of the range before the [Sept. 16 hike](https://www.federalreserve.gov/newsevents/pressreleases/monetary20260916a.htm). There were two quarter-point hikes, and the sentence can read as a single half-point one.

**4. The $45 trillion projection lacks context.**
The arithmetic works: at $2.3T to $2.4T a year, $45T arrives around September or October 2028. But this is the author's straight-line extrapolation. CBO's February 2026 baseline, as I saw it quoted in search excerpts of the baseline table, has gross debt near $43.3T at the end of fiscal 2028 and $45.2T at the end of fiscal 2029 (September 2029). That would put $45T after Trump leaves office. I could not open the CBO table to confirm it, and actual borrowing may have run ahead of that February baseline.

## Claim by claim

| # | Claim | Finding |
|---|---|---|
| 1 | Debt grew $8B a day in Q4 (headline) | **True.** Sept. 30 to Dec. 29 averages $8.1B a day. The quarter was not over at publication. |
| 2 | Gross debt $40.87T on Dec. 22 | **True.** $40.865T ([Debt to the Penny](https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/debt_to_penny?sort=-record_date&page[size]=70)). |
| 3 | Up $693B since Sept. 30; $8.35B a day; nearly $348M an hour | **True.** The Sept. 30 figure was $40.172T. The period includes an $89B one-day jump on Oct. 1. |
| 4 | Next day $40.83T, about $7.9B a day for the quarter | **True.** |
| 5 | Congress capped borrowing at $41.1T | **True.** $41.104T. |
| 6 | About $270B of room, about 34 days | **False.** See problem 1. |
| 7 | $872.5B in Treasury's operating cash | **True as of Dec. 23**, though undated. It was $877B on Dec. 24 and $948B on Dec. 28 ([DTS](https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/operating_cash_balance?sort=-record_date&page[size]=20)). |
| 8 | Debt up $2.32T so far in 2026 | **True as of Dec. 23.** It was $2.35T on Dec. 22 and Dec. 24, so the article mixes dates. |
| 9 | That tops the $2.30T added in all of 2025 | **True.** |
| 10 | $36.22T at end of 2024 | **True.** |
| 11 | $45T in Q4 2028 at this pace | **Arithmetic roughly right, context missing.** See problem 4. |
| 12 | Trump's term ends January 2029 | **True.** |
| 13 | Schiff: "I think we could hit a $50 trillion national debt before the end of Trump's term." | **Substance supported; exact words not checkable here.** A March 18, 2026 post, [as reported by Coin Edition](https://coinedition.com/peter-schiff-warns-u-s-debt-could-hit-50t-during-trumps-presidency/), reads "The national debt could hit $50 trillion before Trump leaves office." I found the article's wording nowhere else, and the article gives no date or venue. It is a prediction. |
| 14 | Net interest $1.05T in fiscal 2026 (Quick Read: $1T) | **True.** $1.052T ([Monthly Treasury Statement](https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/mts/mts_table_9?filter=record_date:eq:2026-09-30&page[size]=100)). |
| 15 | Defense $965B, less than interest | **True.** $965.2B. Interest also exceeded defense in fiscal 2025 ($970B vs. $917B). |
| 16 | Fed raised the top of its range to 4.25% on Dec. 10, up from 3.75% in September | **Partly false or confusing.** See problem 3. |
| 17 | Consumer prices up 3.7% year over year | **True** for November ([BLS](https://www.bls.gov/news.release/cpi.nr0.htm)). |
| 18 | Dec. 24 yields: 10-year 5.04%, 30-year 5.43% | **True.** |
| 19 | 30-year pays 3.27% after inflation | **True.** This is the 30-year inflation-protected (TIPS) yield on Dec. 24 ([Treasury](https://home.treasury.gov/resource-center/data-chart-center/interest-rates/TextView?type=daily_treasury_real_yield_curve&field_tdr_date_value=2026)). |
| 20 | Real GDP grew 4.3% in Q3 | **True.** Annualized, third estimate, Dec. 23 ([BEA](https://www.bea.gov/data/gdp/gross-domestic-product)). |
| 21 | CBO: the One Big Beautiful Bill Act adds $4.1T to deficits through 2034, including $718B interest | **True, but an older estimate.** It is from CBO's [Aug. 4, 2025 letter](https://www.cbo.gov/publication/61466). The page refused my direct fetch, so I relied on search excerpts of it. CRFB reports a later CBO figure of $4.7T through 2035, on a different window and method. |
| 22 | Musk: "superintelligence robots are the only way out of national debt." | **Gist right, quotation not verbatim as far as I can find.** On Tim Pool's show in early December he said "the only solution to the national debt that doesn't involve total societal collapse and bankruptcy is super intelligence robots" ([Yahoo News](https://www.yahoo.com/news/politics/articles/elon-musk-warns-only-thing-144809677.html); ellipses and filler removed). I did not access the recording. |
| 23 | Fed hikes pushed the 10-year above 5%, raising mortgage, car loan and corporate borrowing costs | **Causal claim unsupported.** See problem 2. I did not separately test the pass-through to loan rates. |
| 24 | Higher yields raise interest costs, deficits and borrowing in a loop | **Reasonable economics**, not a discrete fact. It works gradually, as old debt is refinanced. |
| 25 | At $41.1T, Treasury relies on accounting maneuvers and cash | **Essentially true** if read as debt subject to limit. Total debt will pass $41.1T before the limit binds. |

The remaining lines, on what to watch and what a 10-year yield above 5% would signal, are opinion. I did not rate them.

## Internal inconsistencies
- The ceiling appears as both "$41 trillion" and "$41.1 trillion". This is rounding.
- Figures from Dec. 22, 23 and 24 are used side by side without saying so.

## Limits of this check
- I read the article through a page-to-text tool, which shortened some long sentences. A syndicated AOL copy confirmed the key passages.
- Not checkable here: the exact wording of the Schiff quote. The substance of his forecast is supported.
- A request for the March X post through X's embed service returned an error (402), so that wording comes from Coin Edition's report.

## What a correction should say
"Debt subject to limit was about $40.66 trillion on Dec. 24, leaving about $440 billion under the $41.1 trillion ceiling, not $270 billion. Forecasters expect the limit to be reached around February or March 2027." The line about Fed hikes should be dropped or reworded, and the December move described as 4.00% to 4.25%.
