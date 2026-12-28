# Numbers mostly match BEA, but rental income is wrong by $0.92 trillion: 1 Pinocchio

![board](agent-dashboard.png)

## Summary: Numbers mostly match BEA, but rental income is wrong by $0.92 trillion

Wolf Street's headline figures match BEA's November 2026 data, but it states rental income as **$2.14 trillion when BEA's figure is $1.22 trillion** (75% too high). I rate the piece **1 Pinocchio** on the Washington Post scale, close to the line with 2.

- **Confirmed (Nov 2025 to Nov 2026):** personal income +4.8% (+1.0% real); real income excluding government social benefits +0.9%; PCE inflation 3.8%; compensation $16.6T, +4.2%; disposable income $24.6T, +5.5%; outlays $23.55T, +6.3%; saving $1.04T and 4.2%.
- **Material omission:** spending grew faster than income. The saving rate fell from 4.9% to 4.2% and saving fell 9.1% ($1.14T to $1.04T). The article says consumers fund spending from rising incomes and never says they are saving less.
- **Pay is much weaker than "incomes":** real wages and salaries rose only 0.2% and real compensation 0.5%. BLS real average hourly earnings **fell 0.7%** (CPI-deflated, per hour).
- **"Incomes" is not cash in pocket:** BEA's total includes employer benefit contributions, Medicare and Medicaid payments to providers, and imputed items. About 79% of 2025 rental income ($899B of $1,140B) was imputed rent on owner-occupied homes. These are aggregates, not a typical household.
- **Smaller errors:** veterans' benefits of $310B is October's value (November: $314B); unemployment insurance is $32.6B, not $30B, and has been flat since September rather than continuing to plunge; interest share is 9.1%, not 9.2%; the disposable-income formula leaves out the $2.12T social-insurance contribution deduction.
- **Limits:** the veterans' "paid to service providers" statement is only partly confirmable. The linked debunking articles were not reviewed; I tested the underlying claim with card data. The piece quotes no person, so there are no attributed quotes to check, only attributions to BEA. Social Security beneficiary counts come from search extracts because ssa.gov refused direct fetches. No claim was graded "not checkable here".
- **What would change the grade:** correcting the rental figure and adding the saving-rate fall would leave only trivial slips (0 to 1). If the rental error drove a headline or conclusion, or appeared in the chart too, it would be 2 or more. It does neither: the article's own 4.4% share and chart show about $1.22T.

## Step 1. Headline income and inflation

**Answer:** The headline growth rates are correct. Personal income rose 4.8%, or 1.0% after PCE inflation, and 0.9% excluding government social benefits.

**Key Values:** Nov 2025 to Nov 2026: personal income $26.73T to $28.02T; real +1.02%; excluding benefits +0.94%; real disposable income +1.69%; per person +1.45%. Each is one month against the same month a year earlier.

**Sources:** [BEA release](https://www.bea.gov/news/2026/personal-income-and-outlays-november-2026); [NIPA monthly flat file](https://apps.bea.gov/national/Release/TXT/NipaDataM.txt), Table 2.6.

**Confidence:** High: recomputed from BEA's own file and matching the published release.

## Step 2. Income by source

**Answer:** All shares and growth rates match, apart from the interest share rounding. Rental income in dollars is wrong. $2.14T equals nonfarm proprietors' income ($2,139.5B), which may be a copy slip; that is a guess.

**Key Values:** $ trillion, annual rate, Nov 2026: compensation 16.64; interest 2.56; dividends 2.24; proprietors 2.20; rental 1.22. Imputed owner-occupied share of rental income, 2025: 79%.

**Sources:** BEA release and monthly file above; [NIPA annual file](https://apps.bea.gov/national/Release/TXT/NipaDataA.txt), Table 7.9; [series register](https://apps.bea.gov/national/Release/TXT/SeriesRegister.txt).

**Confidence:** High.

## Step 3. Government benefits

**Answer:** Levels and growth rates are right except the October veterans' figure and the rounded-down unemployment figure. Medicare growth is mostly spending per enrollee rather than new enrollees.

**Key Values:** Total benefits $5.19T (+5.2%). Medicare +10.8% against enrollment +1.8% (Aug 2025 to Aug 2026, so the split is approximate). Social Security +5.9%.

**Sources:** BEA monthly file; [SSA snapshot Nov 2026](https://www.ssa.gov/policy/docs/quickfacts/stat_snapshot/2026-11.html) and [Nov 2025](https://www.ssa.gov/policy/docs/quickfacts/stat_snapshot/2025-11.html) (search extracts); [SSA 2026 COLA](https://www.ssa.gov/news/en/press/releases/2025-10-24.html) (search extract); [CMS Medicare monthly enrollment](https://data.cms.gov/summary-statistics-on-beneficiary-enrollment/medicare-and-medicaid-reports/medicare-monthly-enrollment); [BEA NIPA handbook ch. 5](https://www.bea.gov/resources/methodologies/nipa-handbook/pdf/chapter-05.pdf).

**Confidence:** High for BEA levels; medium for beneficiary counts; low for the veterans' provider-payment description.

## Step 4. Saving, spending and balances

**Answer:** The levels are right, but the story is incomplete. Outlays rose $1,386B and disposable income $1,282B, so saving fell $104B. Part of the past year's spending growth came from saving a smaller share. Had the rate stayed at 4.9%, saving would have been about $1.20T, roughly $170B more.

**Key Values:** Saving rate 4.9% to 4.2%. Real consumer spending +2.5% against real disposable income +1.7%. The 4.9% comparison is arithmetic, not a causal estimate.

**Sources:** BEA monthly file; FRED [retail money funds](https://fred.stlouisfed.org/series/WRMFNS), [money funds](https://fred.stlouisfed.org/series/MMMFFAQ027S), [small](https://fred.stlouisfed.org/series/STDSL) and [large](https://fred.stlouisfed.org/series/LTDACBM027NBOG) time deposits, [card loans](https://fred.stlouisfed.org/series/CCLACBW027SBOG), [delinquency](https://fred.stlouisfed.org/series/DRCCLACBS).

**Confidence:** High for BEA figures; medium for the balance-sheet reading.

## Step 5. Misleading framing

**Answer:** "Incomes outgrew inflation" is true for totals and much weaker for pay. Non-wage income grew faster: proprietors' income 8.8% and rental income 6.6%, against 3.9% for wages and salaries (nominal). The piece is about aggregates and says nothing about how gains are spread, so it cannot show that typical households are ahead.

**Key Values:** Real year over year: wages and salaries +0.2%, compensation +0.5%, BLS average hourly earnings -0.7% (weekly -0.4%; production and nonsupervisory hourly -0.2%). CPI rose 3.7% against PCE 3.8%, so the gap with BLS comes mainly from per-hour pay versus total payroll, not the deflator.

**Sources:** BEA monthly file; [BLS Real Earnings](https://www.bls.gov/news.release/realer.nr0.htm); [CPI-U](https://fred.stlouisfed.org/series/CPIAUCSL).

**Confidence:** High for figures; the explanation of the BEA–BLS gap is my inference.

## Step 6. Grade

**Answer:** One Pinocchio ("some shading of the facts": omissions and exaggerations, no outright falsehoods). The rental figure is a real, large error, which on a strict reading of that definition argues for 2. I stay at 1 because it feeds no conclusion and the article's own share and chart contradict it. This is a judgement.

**Key Values:** 1 of 4 Pinocchios.

**Sources:** [Washington Post Fact Checker scale as summarised by Ballotpedia](https://ballotpedia.org/The_Washington_Post_Fact_Checker) (search extract, not the Post's own page).

**Confidence:** Medium.

## Claim-by-claim

| # | Claim | Article | What the source shows | Series | Verdict |
|---|---|---|---|---|---|
| 1 | Second wave of inflation; PCE prices up y/y in November | 3.8% | 3.8% published (3.75% from rounded index); core 3.4%. "Second wave" is the author's framing | DPCERG | True |
| 2 | Incomes outgrew the second wave so far | qualitative | Real income excluding benefits positive y/y every month Jan–Nov 2026 (+0.2% to +1.3%) | A065RC, A063RC | True (aggregate) |
| 3 | Not the case during the first wave | qualitative | Real income excluding benefits fell 1.9% Nov 2021 to Jun 2022; y/y negative May–Jul and Oct–Nov 2022, positive in 2021. Real disposable income fell y/y through 2022 (stimulus base) | A065RC, A067RX | Mostly true |
| 4 | Capital gains are excluded | excluded | Standard BEA definition, not separately sourced here. "Where billionaires make their billions" is opinion | A065RC | True |
| 5 | Personal income y/y | +4.8% | +4.81% ($28.02T) | A065RC | True |
| 6 | Real personal income y/y | +1.0% | +1.02% | A065RC / DPCERG | True |
| 7 | Real income without government social benefits | +0.9% | +0.94%. The list of "all other sources" omits business transfers and the contributions deduction | A065RC, A063RC | True |
| 8 | Consumers are not depleting savings or borrowing on cards (links to own articles) | debunked | Saving is positive. Bank card loans +4.2% (Dec 2025–Dec 2026) vs disposable income +5.5% (Nov y/y); delinquency 2.83% in Q3 2026 vs 2.94% in Q4 2025. But the share of income saved has fallen | CCLACBW027SBOG, DRCCLACBS | Mostly true |
| 9 | Never a month since 1960 when consumers spent more than they earned; saving rate always positive | always positive | No negative month in current data, Jan 1959–Nov 2026 (n=815; minimum 1.4%, Jul 2005). Data are revised; archived vintages not checked. "Spent" means outlays | A072RC | True |
| 10 | Positive saving rate means consumers add to savings | logic | True for the household sector as a whole in the national accounts, not for every household | A071RC | Mostly true |
| 11 | Saving rate; share of disposable income spent | 4.2%; 95.8% | 4.2%; 95.8% is outlays (consumer spending alone is 92.1%) | A072RC, A068RC | True |
| 12 | Saving, annual rate | $1.04T | $1.038T | A071RC | True |
| 13 | Compensation share of total income | 59% | 59.4% | A033RC | True |
| 14 | Compensation level and growth | $16.6T, +4.2% | $16.64T, +4.25% | A033RC | True |
| 15 | Private wages and salaries | $11.7T, +4.2% | $11.72T, +4.18% | A132RC | True |
| 16 | Government wages and salaries | $2.0T, +2.4% | $1.98T, +2.43% | B202RC | True |
| 17 | Employer contributions | $2.9T, +5.8% | $2.94T, +5.79% | A038RC | True |
| 18 | Compensation since January 2020 | +41% | +41.0% nominal (PCE prices +27.1% over the same span) | A033RC | True |
| 19 | Assets, business, farm and rental share | 29.4% | 29.4% | W210RC, A041RC, A048RC | True |
| 20 | Interest began to soar after the Fed started raising rates in 2022 | qualitative | $1.47T Mar 2022 to $1.79T Dec 2022 | A064RC | True |
| 21 | Interest income | $2.56T, +5.3%, 9.2% of total | $2.563T, +5.28%; share 9.146%, which rounds to 9.1% | A064RC | Mostly true |
| 22 | Dividend income | $2.24T, +3.7%, 8.0% | $2.238T, +3.71%, 7.99% | B703RC | True |
| 23 | Proprietors' income | $2.2T, +8.8%, 7.9% | $2.203T, +8.80%, 7.86% | A041RC | True |
| 24 | Rental income | $2.14T, +6.6%, 4.4% | $1.222T, +6.58%, 4.36%. Dollar figure wrong; growth and share right | A048RC | **False** (dollar figure) |
| 25 | Government social benefits | $5.2T, +5.2% | $5.186T, +5.20% | A063RC | True |
| 26 | Benefits include direct payments (Social Security, UI) and provider payments (Medicare, Medicaid) | definition | Consistent with BEA's treatment | Table 2.6 | True |
| 27 | Veterans' benefits include both direct payments and payments to providers | definition | Pension/disability and readjustment are 84% of the 2025 total ($217.5B of $260.5B). An "other" line ($42.5B) was not itemised. BEA's handbook excludes VA-hospital services from consumer spending (PCE); their classification elsewhere is not confirmed here | TRP450, TRP500, TRP570 | Partly confirmed |
| 28 | Social Security, on more retirees and COLAs | $1.67T, +5.9% | $1.672T, +5.91%. All beneficiaries, including disabled workers and survivors, +2.0% (70.39M to 71.83M; retired-worker count not retrieved); average benefit +4.2%; 2026 COLA 2.8% | W823RC; SSA | True |
| 29 | Medicare, more people over 65 and higher costs | $1.37T, +10.8% | $1.375T, +10.77%. Enrollment only +1.8% (69.65M Aug 2025 to 70.90M Aug 2026), so about 9% is per enrollee | W824RC; CMS | Mostly true |
| 30 | Medicaid | $1.13T, +6.0% | $1.133T, +6.02% | W729RC | True |
| 31 | Veterans' benefits | $310B, +14.9% | $313.9B, +14.91% ($310.1B was October) | W826RC | Mostly true |
| 32 | Unemployment insurance continued to plunge on very low unemployment | $30B, -12.6% | $32.6B, -12.7%; flat Sep–Nov (32.5, 32.5, 32.6). Unemployment rate 4.0% in November; initial claims 181,000 in week to Dec 19 | W825RC; UNRATE, ICSA | Mostly true |
| 33 | Unemployment benefits spike in recessions | qualitative | Series peak is 2020 | W825RC | True |
| 34 | Disposable income = all sources tallied above, minus taxes | definition | It is personal income minus taxes. The listed components are before the $2.12T contributions deduction, so they do not add to it | A061RC, W055RC | Mostly true |
| 35 | Outlays = consumer spending + interest + transfers to government and abroad | definition | Matches BEA | A068RC | True |
| 36 | Disposable income | +5.5%, $24.6T | +5.50%, $24.59T | A067RC | True |
| 37 | Outlays | +6.3%, $23.55T | +6.25%, $23.55T | A068RC | True |
| 38 | Savings show up in ballooning money funds and CDs | ballooning | Total money funds $8.39T Q3 2026 vs $8.19T Q4 2025 (down from Q2); retail funds +2.6% y/y and flat since September; small time deposits +4.1%, large +9.5%. Time deposits are far above Jul 2022 (small $709B to $1,567B; large $1,495B to $2,630B); money funds rose from $6.14T in Q3 2023 | FRED series above | Mostly true |
| 39 | These balances contributed to record interest income | record | Interest income is a series high. It also includes imputed interest, and balances can move between account types | A064RC | Mostly true |
| 40 | Consumers out-earn inflation, spend less than they make and save the rest; an unemployment surge would be a risk | summary and opinion | Aggregate statement holds; thin for pay, and saving is falling. The risk statement is opinion | as above | Mostly true (incomplete) |

**Attributed quotes:** none. The article quotes no person.

## Sources

- [The article](https://wolfstreet.com/2026/12/23/americans-incomes-from-wages-salaries-small-businesses-farms-rentals-dividends-interest-and-government/) and its five charts
- [BEA release, Nov 2026](https://www.bea.gov/news/2026/personal-income-and-outlays-november-2026)
- BEA NIPA [monthly](https://apps.bea.gov/national/Release/TXT/NipaDataM.txt) and [annual](https://apps.bea.gov/national/Release/TXT/NipaDataA.txt) flat files and [series register](https://apps.bea.gov/national/Release/TXT/SeriesRegister.txt)
- [BEA NIPA handbook ch. 5](https://www.bea.gov/resources/methodologies/nipa-handbook/pdf/chapter-05.pdf)
- [BLS Real Earnings](https://www.bls.gov/news.release/realer.nr0.htm)
- SSA snapshots [Nov 2026](https://www.ssa.gov/policy/docs/quickfacts/stat_snapshot/2026-11.html), [Nov 2025](https://www.ssa.gov/policy/docs/quickfacts/stat_snapshot/2025-11.html) and [2026 COLA release](https://www.ssa.gov/news/en/press/releases/2025-10-24.html) (search extracts)
- [CMS Medicare monthly enrollment](https://data.cms.gov/summary-statistics-on-beneficiary-enrollment/medicare-and-medicaid-reports/medicare-monthly-enrollment)
- FRED: [UNRATE](https://fred.stlouisfed.org/series/UNRATE), [ICSA](https://fred.stlouisfed.org/series/ICSA), [CPIAUCSL](https://fred.stlouisfed.org/series/CPIAUCSL), [WRMFNS](https://fred.stlouisfed.org/series/WRMFNS), [MMMFFAQ027S](https://fred.stlouisfed.org/series/MMMFFAQ027S), [STDSL](https://fred.stlouisfed.org/series/STDSL), [LTDACBM027NBOG](https://fred.stlouisfed.org/series/LTDACBM027NBOG), [CCLACBW027SBOG](https://fred.stlouisfed.org/series/CCLACBW027SBOG), [DRCCLACBS](https://fred.stlouisfed.org/series/DRCCLACBS)
- [Ballotpedia on the Washington Post Fact Checker](https://ballotpedia.org/The_Washington_Post_Fact_Checker) (search extract)
