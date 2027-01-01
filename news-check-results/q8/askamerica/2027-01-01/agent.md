**The Spokesman-Review article's claims about Washington's income migration, state rankings and King County are mostly accurate, with misleading framing.**

**Correction, January 1, 2027:** This page told readers to treat the state figures summed from county data as unverified. That warning was wrong. The IRS's own county files give the same sums: Washington at -$183 million and 30th. The IRS county files do not add up exactly to its state files, which the article uses. No verdict changes, and the rating is unchanged.

**Rating: 1 Pinocchio.** The main finding holds. Washington lost a net $184.7 million of adjusted gross income to other states in 2023-24, ranking 31st. The article was fetched directly and read in full. It is Gene Balk's Seattle Times column as reprinted by The Spokesman-Review.

## Errors

1. **Florida's gain (false).** The article says "$15.8 million". It is $15.8 billion, so the figure is off by a factor of 1,000. The Seattle Times has corrected its copy. The Spokesman and Chronicle copies had not when fetched on 2027-01-01.
2. **King County's net loss (partially false).** The article says "around $400 million". IRS county files show $5,100.1M out and $4,793.8M in, a net loss of $306.2M. The article's own rounded figures give about $300M. The Seattle Times copy also prints $400M. The point that King County's loss exceeds the statewide loss still holds.

## Materially misleading framing

The piece opens by asking whether the wealthiest will leave, then offers only all-income totals as the baseline.

- In the IRS gross migration file, returns with $200,000 or more show a net loss of about **$848 million** (12,529 returns out, 10,933 in).
- All income classes together show $417 million in the same file. That file includes moves abroad and omits returns with negative income, so it is not comparable with the $185 million.
- $200,000 is not the $1 million tax threshold. These moves predate the tax, so they are not evidence of tax flight.

Smaller omissions:
- The 2022-23 domestic net loss was larger, about $265 million.
- A constitutional challenge to the tax is pending. Voters rejected the repeal initiative in November 2026.

## Claim by claim

| Claim | Article | IRS / primary source | Verdict |
|---|---|---|---|
| More income left than arrived, not hugely (central) | net loss | -$184.7M | True |
| Tax takes effect | January 2028 | Jan. 1, 2028 | True |
| Opponents predict flight, supporters call fears overblown | | both on record | True |
| 2023-24 is the latest data | | IRS page | True |
| IRS matches addresses across two years and reports AGI | | IRS user guide | True |
| Households in / out | 115,800 / 107,500 | 115,829 / 107,547 | True |
| Income in / out | $10.7B / $10.9B | $10.671B / $10.855B | True |
| Washington net and rank | -$185M, 31st | -$184.7M, 31st | True |
| Gainers / losers | 27 / 23 plus DC | 27 / 23 plus DC | True |
| Only smaller losses | ND, IA, HI | -$92.5M, -$181.3M, -$104.6M | True |
| CA, NY, IL, MA, NJ ($B) | -14.3, -7.3, -5.7, -3.5, -2.2 | -14.29, -7.29, -5.73, -3.47, -2.23 | True |
| Florida gain | $15.8 million | $15.82 billion | **False** |
| NC, SC, TX, TN ($B) | 4.3, 4.1, 3.3, 2.9 | 4.29, 4.09, 3.30, 2.92 | True |
| Average AGI per return, out / in | $100,900 / $92,100 | $100,937 / $92,125 | True |
| Leavers' households larger | | 1.71 vs 1.58 individuals per return | True |
| Larger households more likely to have 2+ earners | | BLS average earners rise with size (indirect support) | True |
| Per person, out / in | $59,200 / $58,100 | $59,157 / $58,138 | True |
| King County lost income to other states | | -$306M | True |
| King County out / in | $5.1B / $4.8B | $5.100B / $4.794B | True |
| King County net loss | ~$400M | $306M | **Partially false** |
| King's loss exceeds and drags down the state's | | $306M vs $185M | True |

The piece has no direct quotations. Three sentences were not graded: "it's all speculation", "this data will help us understand the effects" (a prediction) and "it's better having more income coming in" (an opinion).

## Warehouse limits

- AskAmerica's `fiscal.county_migration_totals` reproduces the King County figures exactly and Florida's +$15.8 billion.
- Summed to state level, it puts Washington at -$183M and 30th, and flips Mississippi from a small gain to a small loss. State counts and ranks are therefore graded on the IRS state files.
- I sent a data-quality report. Fixes typically take 24-48 hours, so treat the county-summed state figures as unverified until checked.

## Report

[Full report with charts](http://127.0.0.1:49578/a/275ad01a535cc8d237c4963deb975207.html). It is a local page, not a shareable link, and it can be published if wanted. Report id: `20270101-093403-the-spokesman-review-article-s-claims-ab`.

## Sources

- [The article](https://www.spokesman.com/stories/2026/dec/31/irs-migration-data-captures-the-flow-of-income-in-/)
- [Seattle Times corrected version](https://www.seattletimes.com/seattle-news/data/irs-migration-data-captures-the-flow-of-income-in-and-out-of-wa/)
- [IRS 2023-24 migration data](https://www.irs.gov/statistics/soi-tax-stats-migration-data-2023-2024)
- [IRS state inflow](https://www.irs.gov/pub/irs-soi/stateinflow2324.csv) and [outflow](https://www.irs.gov/pub/irs-soi/stateoutflow2324.csv)
- [IRS county inflow](https://www.irs.gov/pub/irs-soi/countyinflow2324.csv) and [outflow](https://www.irs.gov/pub/irs-soi/countyoutflow2324.csv)
- [IRS gross migration file](https://www.irs.gov/pub/irs-soi/2324inmigall.csv)
- [IRS user guide](https://www.irs.gov/pub/irs-soi/2324inpublicmigdoc.pdf)
- [Washington Legislature SB 6346](https://app.leg.wa.gov/billsummary?BillNumber=6346&Year=2025)
- [KOMO on the repeal initiative](https://katu.com/news/local/millionaires-tax-now-goes-to-the-courts-after-i-645-failure-taxes-taxpayer-economy-business-income-washington-ferguson-election-ballot-vote)
- [BLS expenditure table by household size](https://www.bls.gov/cex/tables/calendar-year/mean-item-share-average-standard-error/cu-size-2024.xlsx)
