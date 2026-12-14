# The DaveManuel.com 2026 Midterm Money Tracker's claims about Senate race totals, top outside spenders and record comparisons are mostly accurate, with misleading framing.

**Rating: 1 Pinocchio** (from the claim scores and the misleading-framing flag).

Report page (QC passed): /Users/kennethstott/.askamerica/reports/20261214-135343-the-davemanuel-com-2026-midterm-money-tr.html (report_id `20261214-135343-the-davemanuel-com-2026-midterm-money-tr`). Saved copy also at /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q10/askamerica/2026-12-14/report.html.

## Findings
Checked against fec.independent_expenditures_current (2026, amendments superseded, implausible amounts excluded) and fec.candidate_summaries. I read the article and its three linked pages.

| Claim | Page | Source figure | Verdict |
|---|---|---|---|
| Texas Senate: $721M total, $488M outside (central claim) | $488M outside | $488.8M outside (warehouse) | True; candidate component not recomputed |
| SLF PAC / WinSenate / No Going Back PAC / Texas PAC | $352M / $282M / $273M / $182M | $350.9M / $282.4M / $273.5M / $181.9M | True |
| CLF | $65.7M, 30 races, ranked 10th | $223.4M across 14 candidates (warehouse), which would rank 5th | Mostly false as stated |
| 1,011 outside groups | 1,011 | 951 distinct spender IDs for House/Senate candidates | Mostly true; counting basis unclear |
| 2014 midterms cost $3.77B | $3.77B | OpenSecrets final tally of $3.77B, via a Bill Moyers repost | True |
| AdImpact projection | $11.6B | AdImpact post of Jun 11, 2026: $11.6B | True; it is a projection |
| Senate records: Georgia 2020-21 $515.5M, Georgia 2022 $489.1M, Ohio 2024 $451.1M | as listed | About $514M reported for Georgia 2020-21; the other two not confirmed (OpenSecrets returned HTTP 403) | Mostly true |

Spot checks beyond the graded claims (not separate graded claims):
- Ohio, Michigan and Iowa Senate outside spending match the warehouse within 1%.
- Maine, Alaska, South Carolina and Kansas outside figures are 4 to 9% below the warehouse.
- The national outside total is $3.80B on the page against $4.075B in the warehouse, about 7% low.
- The candidate total is $3.93B on the page against $3.77B in warehouse disbursements, which include transfers.

## Misleading framing
- The records table sets FEC-based 2026 totals beside OpenSecrets historical totals on a different basis. The page concedes OpenSecrets totals "run higher", so the comparison is not like-for-like.
- The CLF figure understates a top-five outside spender and changes the ranking.
- The headline says "so far" on Dec 14, after the Nov 3 election.
- Party-side shares (54% Democratic / 46% Republican) are the author's own allocation, not recomputed here.

## Limits
- I did not recompute the House rows other than NY-12, the state map, the fundraiser rankings or the party-side percentages. The QC gate required every one of these table figures to be listed individually. I did that as "table cell not recomputed", so the report page shows them as unclaimed, not checked.
- Because that gate wants each table cell as its own entry, my unclaimed list is a superset of the figures that appear on the page. Not all of them are on the page.
- OpenSecrets and NPR returned HTTP 403 to the fetch tool.
- The engine restarted mid-session and lost its call record. I re-fetched the article and its links, re-ran the key queries and redid the catalog searches before the final preview.
