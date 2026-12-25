# Two Pinocchios: homeowners are mostly in good shape, but several of the figures used to show it are wrong, stale or selective

I rate the piece **2 of 4 Pinocchios**. The core picture holds: 0.3% of mortgages were underwater (FHFA, 2026Q3), 95.8% of mortgages are fixed-rate, debt service is below 2019, foreclosures (61.9k) are below the 2019 pace, and inventory is 1.50M (Nov 2026). The argument built around it is weaker.

- **Early stress is left out.** Mortgage balances newly 90+ days late were 1.60% in 2026Q3, above 2019Q4 (1.10%) and 2005Q1 (1.36%). "Not even housing 2005 or 2019" is true of foreclosures, not of this. FHA delinquency is 11.74%, up 96 bp in a year.
- **"Home sales tend to grow during recessions" is false as stated:** sales ended lower in 6 of 8 recessions since 1970, though they often rebounded late or afterwards.
- **LTV figures:** "86% around 2011" has no source I could find (FHFA starts in 2013 at 68.9%; the all-homes ratio in 2011 was about 54%). "44.2% today" does not match the current FHFA figure of 45.5%.
- **"Rising wages" omits inflation:** real hourly pay fell 0.7% in the year to November 2026.
- **Other errors:** mortgage rates were not 3.25%-5% for most of the last decade (actual range 2.65%-7.79%); 250,000-400,000 new listings a week would mean about 15.6M a year; the 23% underwater figure for 2010 is CoreLogic's share of mortgaged properties, not FHFA's share of homes.
- **The causal claim is not demonstrated.** Delinquency and unemployment move together (r=0.79, n=131), and unemployment tends to move first, so healthy credit may partly reflect the absence of recession.
- **Materially misleading even where numbers check out:** the bank-loan delinquency chart sits beside an FHA discussion it poorly measures; foreclosures (a lagging measure) stand in for early stress; a CoreLogic-to-FHFA comparison reads as one series.
- **Not checked:** the author's "labor triggers", the 2009-2011 weekly listing values and the unattributed "2008 or worse" line. No statement that the Fed "tracks" the bank chart was found.
- **What would change the rating:** a documented source for 86% and a true weekly-flow listings series would move it toward 1; if both are confirmed as errors and the recession claim is treated as central, 3 is defensible.

![Dashboard](agent-dashboard.png)

37 claims checked. Full HTML report: agent-report.html

## 1. The thesis and the recession framing

**Answer:** 1 x Unproven; 1 x False as stated; 1 x Misleading; 1 x Opinion (forecast); 1 x Not checkable here; 1 x Opinion, largely supported; 1 x Counterfactual.

**Key values:**

- *Headline: homeowner credit strength helps explain why there has been no recession* -- **Unproven.** No recession: NBER's last trough is April 2020; unemployment 4.0% and payrolls +760k y/y (Nov 2026). The causal link is asserted, never tested. In 131 quarters (1991-2026, excluding 2020-21), y/y changes in bank mortgage delinquency and unemployment move together (r=0.79). Unemployment leading by two quarters fits better (r=0.68) than delinquency leading (r=0.50), so low delinquency is at least partly a result of the job market. [15, 14, 7]
- *Recessions are good for housing; home sales tend to grow during them* -- **False as stated.** Sales were lower in the last recession month than in the month before it began in 6 of 8 recessions since 1970 (1980 -12.0%, 1981-82 -10.4%, 1990-91 -2.2%, 2001 -3.9%, 2008-09 -7.0%, 2020 -20.8%; 1970 +9.4%, 1973-75 +1.3%). The average during the recession was below the prior 12 months in 7 of 8 (not 2001). What is true: rates tend to fall and sales often rebound late in or after a recession, as in 2020. [1, 15]
- *COVID was a great example* -- **Misleading.** Sales surged after April 2020, but fell 20.8% during the NBER recession itself. [1, 15]
- *Mortgage rates of 5.25%-5.5% for two years would lift home sales* -- **Opinion (forecast).** Not checkable as fact. Current rate 7.21% (Dec 24, 2026). [6]
- *My labor triggers have not gone off* -- **Not checkable here.** The triggers are the author's own model; the article does not define them. [1]
- *Credit markets have not broken since 2008; no major credit stress warrants a recession discussion* -- **Opinion, largely supported.** Bank delinquency: mortgages 1.81%, cards 2.83% (2026Q3), far below 2009-10 levels. But see step 2 for what is left out. [7, 8]
- *Without COVID we would still be in the longest expansion in history* -- **Counterfactual.** The record part is true: June 2009 to February 2020 was 128 months. What would have happened cannot be checked. [15]

**Sources:** [1], [6], [7], [8], [14], [15]

**Confidence:** High on the sales figures and dates; low on any causal reading. The delinquency/unemployment comparison is correlational, on two series with serially overlapping y/y changes.

## 2. Credit stress and delinquency

**Answer:** 1 x True today; 2 x Opinion; 1 x True number, incomplete measure; 1 x Unsupported; 1 x Not checkable; 1 x Misleading; 1 x Roughly true.

**Key values:**

- *FHA loans have the highest default rates* -- **True today.** 2026Q3 delinquency: FHA 11.74%, VA 5.00%, conventional 2.73%. "Always" was not tested over all history. [18]
- *FHA loans alone cannot create a recession; they are the riskiest late-cycle loans* -- **Opinion.** Omitted: FHA delinquency is up 96 bp y/y and FHA foreclosure inventory (1.89%) is the highest since 2017. [18]
- *The mortgage delinquency chart shows no recession-type stress* -- **True number, incomplete measure.** 1.81% in 2026Q3 (2019Q4: 2.34%; 2005Q1: 1.42%). It covers loans on commercial-bank books, so it is a poor window on FHA stress, the subject of the preceding paragraph. [7]
- *The Federal Reserve has said this (bank delinquency) is what it tracks* -- **Unsupported.** No statement is cited and my search found none. The NY Fed, part of the Federal Reserve System, publishes the 90+ day chart the author contrasts it with. Card delinquency: 2.83% on bank books (30+ days); NY Fed 90+ day balances 12.9%. [8, 3]
- *People show the NY Fed chart but never this one; doomers need attention* -- **Opinion.** Rhetoric, not a checkable claim. [1]
- *The "housing 2008 or worse" hype of this year* -- **Not checkable.** No speaker is named. It is the only quotation-like text in the piece. [1]
- *It is not housing 2008; not even housing 2005 or 2019* -- **Misleading.** True for foreclosures (61.9k consumers in 2026Q3; 2019 quarterly average 69.4k; 2005 average 161.2k) and bankruptcies (135k; 2019 average 203.6k). False for early stress: mortgage balances newly 90+ days late were 1.60%, above 2019Q4 (1.10%), 2005Q1 (1.36%) and 2005Q4 (1.27%). Newly 30+ days late: 3.97% vs 3.50% in 2019Q4 (2005Q1: 4.75%). 2026Q3 foreclosures were also the highest since 2020Q1. [3]
- *Early-stress data took four years to build before the 2008 recession* -- **Roughly true.** Foreclosures rose from 148.8k (2005Q2) to 566.2k (2009Q2). From 2005 to the December 2007 recession start is nearer three years. [3, 15]

**Sources:** [1], [3], [7], [8], [15], [18]

**Confidence:** High. Primary NY Fed, MBA and Federal Reserve data.

## 3. Laws, debt and rates

**Answer:** 1 x True on the law; prediction on the rest; 1 x True; 1 x False as worded.

**Key values:**

- *The 2005 bankruptcy law and Dodd-Frank, which created the qualified mortgage, mean the boom cannot be replicated* -- **True on the law; prediction on the rest.** Dodd-Frank added the qualified-mortgage definition. "Cannot" is a forecast. [23]
- *Household debt-to-GDP has been falling for years* -- **True.** 99.7% (2008Q3 peak) to 67.6% (2026Q2). Annual averages fell from 77.4% (2020) to 67.1% (2026 to date), with small quarterly upticks. [9]
- *In the last decade rates were 3.25%-5% for almost a decade, with no boom like 2002-2005* -- **False as worded.** Dec 2016-Dec 2026: range 2.65%-7.79%, only 37% of weeks inside the band. The description fits 2010-2019 (3.31%-5.21%, 98% of weeks inside). The absence of a comparable credit boom is consistent with the debt ratio. [6, 9]

**Sources:** [6], [9], [23]

**Confidence:** High.

## 4. Equity and loan-to-value

**Answer:** 1 x Mostly true; 1 x True; 1 x Number right, base and source wrong; 1 x True, but not like-for-like; 1 x Unsupported, almost certainly wrong; 1 x Stale or mismatched.

**Key values:**

- *40% of homes in America have no mortgage* -- **Mostly true.** 41.0% of owner-occupied homes (2025 ACS), not of all homes. Secondary source; the Census API now requires a key, which I did not use. [21]
- *Those with mortgages have massive equity* -- **True.** 73.1% of outstanding mortgages had LTV of 60% or less (2026Q3). [4]
- *Over 23% of homes were underwater in 2010* -- **Number right, base and source wrong.** 23% was CoreLogic's share of residential properties WITH a mortgage, not of homes. It is not FHFA data: FHFA's series begins in 2013. [19, 4]
- *Now less than 2%, based on FHFA data* -- **True, but not like-for-like.** FHFA: 0.3% of loans (0.6% balance-weighted), 2026Q3. The 2010 starting point is CoreLogic, whose 2025Q4 reading was 2.2%. The improvement is real; the before/after splices two vendors. [4, 20]
- *Total LTV was about 86% around 2011* -- **Unsupported, almost certainly wrong.** No source found. FHFA starts at 68.9% (78.4% balance-weighted) in 2013Q1; the article's own chart starts at 70.3% in 2013. The all-homes Z.1 ratio in 2011 was about 54%. CoreLogic/ICE 2011 average LTV was not retrieved, so another definition cannot be ruled out entirely. [4, 11, 1]
- *Total LTV is 44.2% today* -- **Stale or mismatched.** Current FHFA release: 45.5% in 2026Q3 (54.9% balance-weighted). No quarter in it shows 44.2%. The 44.2 is the chart's last point, labelled 2025Q4 (current file: 45.6), and the chart lists 2024Q3 twice. It is an average over mortgaged loans, not a "total" LTV for all homes. [4, 5, 1]

**Sources:** [1], [4], [5], [11], [19], [20], [21]

**Confidence:** High on FHFA values; medium on why the chart differs (an older vintage or a labelling error is my inference).

## 5. Household cash flow and credit quality

**Answer:** 2 x True; 1 x Overgeneralised; 1 x Misleading; 1 x Mostly true long-run; 1 x Mostly true, with a series break.

**Key values:**

- *Most consumer debt is mortgage debt* -- **True.** $13.37tn of $19.10tn household debt (70.0%; 72.5% with home-equity lines), 2026Q3. [3]
- *Most people have a 30-year fixed loan and fixed debt costs* -- **Overgeneralised.** Among mortgages: 83.4% are 30-year fixed and 95.8% fixed including 15-year. But 41% of owners have no mortgage and renters have none, so this is most mortgage holders, not most people. [4, 21]
- *Rising wages give more disposable income* -- **Misleading.** Average hourly earnings +3.0% y/y but CPI +3.7% (Nov 2026): real pay -0.7%. Real pay is still 2.6% above February 2020. [12, 13]
- *The two debt-service charts* -- **True.** Total debt service 11.07% of disposable income (2019Q4: 11.73%); mortgage 5.82% (2019Q4: 5.92%), 2026Q3. [10]
- *People have been living longer and longer in their homes* -- **Mostly true long-run.** Redfin median tenure 12 years in 2025 against 6.5 in 2005, but below the 13.4-year peak of 2020. [22]
- *Borrower quality has been better since 2010, as FICO data show* -- **Mostly true, with a series break.** Originations to scores of 720+: 75.8% in 2026Q3 vs 53.1% in 2006Q4; below 620: 3.0% vs 14.5%. From 2026Q1 the NY Fed switched to VantageScore 4.0, so recent quarters are not strictly comparable. [3, 1]

**Sources:** [1], [3], [4], [10], [12], [13], [21], [22]

**Confidence:** High, except tenure (secondary source).

## 6. Inventory, forced selling and new listings

**Answer:** 1 x True; 1 x Loose; 1 x Unproven / broadly supported; 1 x Overstated; 1 x Implausible as described; 1 x Not checkable here; 1 x Matches the publisher's chart; not independently checkable.

**Key values:**

- *Active inventory is 1.5 million, not the 4 million of 2007* -- **True.** 1.50M (Nov 2026); peak 4.04M (Jul 2007). [16, 1]
- *Normal inventory has been 2-2.5 million for decades* -- **Loose.** 1982-2026 median 2.2M, but only 40% of months fell in 2-2.5M; 2012-2019 median 1.93M. [1]
- *These charts explain why inventory is low; homeowners are doing well* -- **Unproven / broadly supported.** No test against other explanations such as rate lock-in. Omitted: months' supply is 5.2, highest since May 2015, and sales (3.49M) are the lowest since July 2010. [16, 17]
- *No big forced selling in over 14 years* -- **Overstated.** New foreclosures were 210k-291k per quarter in 2012 and 157k-200k in 2013, at or above 2005 levels. Clearly quiet since about 2014. [3]
- *New listings ran at 250,000-400,000 per week for years in the bubble* -- **Implausible as described.** 300,000 a week is 15.6 million a year, against existing-home sales of about 4.2-4.3M a year and inventory of about 2.9-3.2M in 2009-2011. The series behind it may measure something else. [1]
- *2009: 271,923; 2010: 338,854; 2011: 300,875 new listings "last week"* -- **Not checkable here.** HousingWire/Altos data for those years is proprietary and not in the embedded chart. The same author gave different figures (280,400; 353,457; 352,030) for a November week. [1, 2]
- *Last week new listings were 32,770* -- **Matches the publisher's chart; not independently checkable.** The embedded chart shows 32,770 (2025 same week: 38,260). It is a holiday-season week. [1]

**Sources:** [1], [2], [3], [16], [17]

**Confidence:** High on NAR and NY Fed figures; medium on the listings judgment, which rests on arithmetic rather than the underlying file.

## Method and limits

- Data retrieved Dec 25, 2026. No API keys or credentials used.
- Unavailable: Census API requires a key; a CFPB page returned 404 (statute used); no Cotality 2026 quarterly figure or 2011 national average LTV found.
- Recession sales use the NAR series embedded in the article.
- Sources marked "seen via search summary" were not opened directly.

## Sources

1. [HousingWire article (L. Mohtashami, Dec 22, 2026) and its Flourish chart data](https://www.housingwire.com/articles/homeowner-credit-no-recession-2026/)
2. [HousingWire, same author, Nov 11, 2026](https://www.housingwire.com/articles/why-the-2026-fake-foreclosure-crisis-never-happened/)
3. [NY Fed Household Debt and Credit, 2026Q3 workbook](https://www.newyorkfed.org/medialibrary/interactives/householdcredit/data/xls/HHD_C_Report_2026Q3.xlsx)
4. [FHFA National Mortgage Database, outstanding mortgage statistics (2013Q1-2026Q3)](https://www.fhfa.gov/data/nmdb)
5. [FHFA NMDB data dictionary](https://www.fhfa.gov/DataTools/Downloads/Documents/NATIONAL-MORTGAGE-DATABASE-(NMDB)-AGGREGATE-DATA/NMDB-Aggregate-Statistics-Data-Dictionary-Technical-Notes.pdf)
6. [FRED MORTGAGE30US (Freddie Mac)](https://fred.stlouisfed.org/series/MORTGAGE30US)
7. [FRED DRSFRMACBS, bank mortgage delinquency](https://fred.stlouisfed.org/series/DRSFRMACBS)
8. [FRED DRCCLACBS, bank card delinquency](https://fred.stlouisfed.org/series/DRCCLACBS)
9. [FRED HDTGPDUSQ163N, household debt to GDP](https://fred.stlouisfed.org/series/HDTGPDUSQ163N)
10. [FRED TDSP and MDSP, debt service ratios](https://fred.stlouisfed.org/series/TDSP)
11. [FRED HOEREPHRE, owners' equity in real estate (Z.1)](https://fred.stlouisfed.org/series/HOEREPHRE)
12. [FRED CES0500000003, average hourly earnings (BLS)](https://fred.stlouisfed.org/series/CES0500000003)
13. [FRED CPIAUCSL (BLS)](https://fred.stlouisfed.org/series/CPIAUCSL)
14. [FRED UNRATE and PAYEMS (BLS)](https://fred.stlouisfed.org/series/UNRATE)
15. [NBER business cycle dates](https://www.nber.org/research/data/us-business-cycle-expansions-and-contractions)
16. [NAR existing-home sales, November 2026](https://nar.realtor/newsroom/existing-home-sales-decreased-6-2-percent-in-november)
17. [NAHB Eye on Housing, months' supply highest since May 2015 (seen via search summary)](https://eyeonhousing.org/2026/12/existing-home-sales-fell-to-lowest-rate-since-2010/)
18. [MBA National Delinquency Survey, 2026Q3](https://www.mba.org/docs/default-source/research-and-forecasts/members-only-research/nds-report-q326-summary.pdf)
19. [CoreLogic negative equity release, 2010](https://prnewswire.com/news-releases/new-corelogic-data-shows-23-percent-of-borrowers-underwater-with-750-billion-dollars-of-negative-equity-117578353.html)
20. [Cotality (formerly CoreLogic) home equity, 2025Q4 (seen via search summary)](https://www.cotality.com/press-releases/home-equity-decreases-nationally-to-end-2025)
21. [Realtor.com analysis of 2025 ACS, as reported by WRE News (secondary; seen via search summary)](https://wrenews.com/41-percent-us-homeowners-mortgage-free-2025-acs-2026/)
22. [Redfin homeowner tenure, 2025 (seen via search summary)](https://redfin.com/news/homeowner-tenure-12-years/)
23. [15 U.S.C. 1639c, qualified mortgage (added by Dodd-Frank)](https://www.law.cornell.edu/uscode/text/15/1639c)
