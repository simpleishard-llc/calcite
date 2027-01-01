# Judge — news q8, 2027-01-01

**Question/claim:** Fact-check "IRS migration data captures the flow of income in and out of WA" (Gene Balk, Seattle Times, reprinted by The Spokesman-Review, Dec. 31, 2026). Central claim: more income left Washington than arrived in 2023-24, but the gap was small (about $185 million, 31st among states). https://www.spokesman.com/stories/2026/dec/31/irs-migration-data-captures-the-flow-of-income-in-/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. No unaided arm cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 25 rows | 21 (19 true, 1 partially false, 1 false) | 23 items |
| Central claim | True: -$184.7M, 31st | True: -$184.7M, 31st | True: -$184.7M, 31st |
| Florida "$15.8 million" | False, $15.8B | False, $15.8B; found the Seattle Times had corrected it | False, $15.8B |
| King County "$400 million" | False, $306M | Partially false, $306M | False, $306M |
| $200,000+ filers | -$848M; lower brackets +$431M | -$848M; lower-bracket gain not given | -$848M; chart of all seven brackets |
| Data used | IRS state, county and gross files | The same files plus `fiscal.county_migration_totals` | The same files plus ACS B08202 |
| Window | 2023-24, plus 2022-23 | 2023-24, plus 2022-23 | 2018-19 to 2023-24 |
| Visual | None | Three-panel dashboard | Six charts and a figure strip |

## Verification

I downloaded the IRS 2023-24 state, county and gross migration files and recomputed the main figures.

- **Central claim.** In: 115,829 returns, $10,670,745K. Out: 107,547 returns, $10,855,433K. Net: -$184,688K, 31st of 51. All three verdicts are right.
- **State counts.** 27 gained; 23 and D.C. lost. Only ND (-$92.5M), HI (-$104.6M) and IA (-$181.3M) lost less. All three are right.
- **Florida.** Net +$15,817,077K, so $15.8 billion. All three caught the error.
- **King County.** Out $5,100,074K, in $4,793,840K, net -$306,234K. All three caught the error. "False" fits better than askamerica's "partially false", because the graded sentence is the $400M figure.
- **$200,000 and over.** Out 12,529 returns and $5,287,993K; in 10,933 and $4,439,604K; net -$848.4M. All classes net -$417.0M. All three are right and all warn that this file is not comparable with the $185M.
- **Averages.** $100,937 and $92,125 per return; $59,157 and $58,138 per person; 1.71 and 1.58 people per return. Expert prints 1.59 for arrivals. The value is 1.5846, so that is a small rounding slip.
- **Expert's trend.** +$1.08B, +$1.22B, +$0.18B, -$1.66B, -$0.27B, -$0.18B. All six reproduce from the state files.
- **Expert's other context.** Snohomish -$220M, Pierce -$163M and Clark +$273M reproduce. Washington's loss is the smallest of any losing state as a share of income (0.045%). Earlier-year income of the movers nets -$1.14B. All correct.
- **Expert's chart labels.** SC is 4.08 and TX 3.31 on the chart, against 4.09 and 3.30 in its text and in the IRS files. Small, but the two do not agree.
- **everyman's in-state King figure.** In $1,843,599K, out $3,251,096K, net -$1.41B. Correct.
- **Seattle Times correction.** My fetch returned 403. The text quoted in askamerica's call log reads "$15.8 billion" and still has "$400 million", followed by the start of a correction note. This supports askamerica's statement. Expert said it could not establish this; everyman could not fetch the page.

**askamerica's data-quality report is largely a false alarm.** It says the county table, summed to states, gives Washington -$183M and 30th, and turns Mississippi negative. It filed a defect and told the reader to treat the sums as unverified. I summed the IRS county files directly and got the same results: Washington -$183,080K and 30th, Mississippi -$3,821K, 26 gainers. The table matches its source. The IRS county files do not add up to the IRS state files. The two other parts of the report, only 2024 loaded and column metadata missing, need a live check.

**Engine rating against the stated grade.** `report.html` shows 1 Pinocchio and `agent.md` says 1 Pinocchio. No mismatch. The report's honesty score is 93/100. `claims.json` holds 21 claims, matching the report.

No stale vintage was used. No arm graded a claim where evidence was impossible. No figure looks invented.

## Ranking rationale

1. **expert.** Same correct verdicts, with the most useful evidence beyond them. Six filing-year pairs show gains through 2020-21 and losses after, which tests the article's "baseline" idea better than one prior year. It also gives all seven income brackets, other counties' losses, and a direct test of the two-earner claim (share of households with two or more workers, by size). It quoted a named official on each side of the tax debate. Weak points: the 1.59 slip, two chart labels, and no word on the Seattle Times correction.
2. **askamerica.** Every verdict on the article's figures holds. It alone found that the original publisher had fixed Florida but not King County, which is useful to a reader. It supported the two-earner claim with BLS averages and labelled that support as indirect. It listed the three sentences it did not grade. It has a clear dashboard. It falls behind expert on depth: one prior year and no lower-bracket gain. It also gave the reader a wrong warning about sound data.
3. **everyman.** Accurate, and its bracket table is clearer than askamerica's because it shows the +$431M for filers under $200,000. It adds the in-state King County loss and gives three concrete corrections. It has no visual, left the two-earner claim untested, and missed the Seattle Times correction.

The gap between second and third is small. The correction finding, the evidence on the two-earner claim and the dashboard outweigh the false data warning, which touches no graded figure.

**What would change the ranking.** askamerica would contend for first with the multi-year series, the bracket split and no false defect report. everyman would pass askamerica if the false warning had altered a verdict.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Pattern askamerica did not reach.** Expert set the one-year figure in a multi-year series and split the net by income bracket. Everyman also gave the lower-bracket gain. When a piece calls one year a baseline, the check should show several years.
- **Existing coverage.** `fact-check-a-news-article` and `fact-check-record-rank-and-trend-claims` cover the general steps. No recipe names the IRS migration tables.
- **New recipe warranted: IRS income migration claims.** Process:
  1. For a county, use `fiscal.county_migration_totals`, `bucket = 'total_different_state'`, and take inflow minus outflow `agi` (in $1,000s).
  2. Run it for every `year` loaded, and state the years.
  3. For a state total, rank or count of gainers, grade on the IRS state inflow and outflow files. Sums of county rows differ slightly from them in the IRS's own files and can move a close rank. Do not report that difference as a table defect.
  4. When the piece is about high earners, read the IRS gross migration file by AGI class. Give the top class and the rest separately, and say that it includes foreign moves.
- **Cause of not being first: (a).** The fiscal schema declares only the county migration tables. It has no state inflow/outflow table and no gross migration table by AGI class. The arm also reported that only 2024 is loaded in `fiscal.county_migration_totals`, although the schema declares years from 2010.
- **Table comment to fix.** The `county_migration_totals` comment says "a state is the sum of its counties". That holds only approximately, and it probably prompted the false defect report.
- **Open item for the orchestrator.** Run `SELECT "year", COUNT(*) FROM fiscal.county_migration_totals GROUP BY "year"` to confirm the loaded years, and check the missing column metadata. Close the value part of the filed report as matching the source.

Proposed resolution: a — add the IRS state inflow/outflow files and the gross migration file by AGI class to `fiscal`, load the earlier years of `fiscal.county_migration_totals` if the live check confirms only 2024 is present, and correct its "a state is the sum of its counties" comment.

## Corpus gaps stated

- "Summed to state level, it puts Washington at -$183M and 30th, and flips Mississippi from a small gain to a small loss. State counts and ranks are therefore graded on the IRS state files."
- "treat the county-summed state figures as unverified until checked" (reason given: a data-quality report was sent). The values match the IRS county files, so this is not a real defect.
- From the filed report, not the answer: "only 2024 loaded; column metadata missing".
- No claim was graded "not checkable here". Three sentences were left ungraded: one on speculation, one prediction and one opinion.
