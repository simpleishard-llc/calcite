# Judge — news q10 brennan-top-40-midterm-donors-2-4b-8x-2014-dark-money-13x, 2026-12-17

**Question/claim:** Fact-check the Florida Phoenix piece "Midterm donors: more money, more crypto, more secrecy" (a Brennan Center republication). Central claim: the top 40 donors gave more than $2.4B through mid-October 2026, about 8x the 2014 top 40; dark money $699M, 13x 2014.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep for "askamerica" in the everyman and expert answers found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article read | No (HTTP 403) | No (403, also AMP copy) | No (403, three hosts) |
| Data used | Brennan page only | Brennan page plus FEC itemized rows (fec.individual_contributions, 2026) for 4 donors | Brennan page, CNBC, NYT/WaPo Musk tallies via search |
| Vintage | Brennan, mid-Oct 2026 | Warehouse loaded 2026-12-17; Brennan through Oct 14 | Brennan Oct 27, CNBC Oct 8 |
| Headline figures | $2.4B, 8x, $699M, 13x, 13% crypto, $483M Musk | Same plus warehouse Musk $365M, Uihlein $137.6M, Adelson $67.6M, Bloomberg $52.1M | $2.4B, 8x, $699M, 29%, 13%/$304M, Musk $483M vs $474M/$446M |
| Overall Pinocchio | None ("not assignable") | 1 Pinocchio | Provisional 1 Pinocchio |
| Claims graded | 0 (all declared not checkable) | 9 | 7 |
| Central claim verdict | Figures match Brennan; no verdict on the article | "mostly true"; not replicable from warehouse | "True" per Brennan |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

- Central claim, checked against Brennan's report (WebFetch): top 40 about $2.4B through mid-October; 8x the 2014 top 40, inflation-adjusted; dark money $699M, about 13x 2014, 29%; crypto 13%, $304M; GOP-loyal more than 3x Democratic-loyal, $1.5B Republican-only; Musk $483M including United States of America Inc.; labor gone from the top 40. All three arms' figures match this source. The central claim holds against its primary analysis, which supports askamerica's and expert's "true or mostly true" and everyman's list of matching figures.
- Neither the FEC nor Brennan publishes a donor-matched top-40 table that I could open here; the 8x and top-40 totals cannot be re-derived from raw FEC data. That is stated honestly by all three.
- askamerica named-donor check: Adelson $67M vs $67.6M (match). Uihlein $147M vs $137.6M and Bloomberg $61M vs $52.1M (about 6 to 15 percent low; plausible name-variant and group-routing causes, stated). Musk $483M vs $365M is a $118M gap, left unreconciled. The likely cause is that USA Inc. and PAC or dark-money channels are not in individual rows. askamerica graded this "mostly true" with a $118M gap. That is generous for a 24 percent shortfall, though it flagged the gap openly. I cannot check these sums without a live query. Open item for the orchestrator: confirm the $359.0M Musk and $52.1M Bloomberg sums.
- askamerica labor claim: it graded "Labor has fallen off the list altogether" as "unsupported" because no sector table exists. Brennan states it directly, so "not checkable here, per Brennan" would have been the calibrated grade. Minor miscalibration.
- askamerica coverage gap: its claims.json has no row for the "8x the 2014 top 40" claim, which is half of the central claim. expert covered it. Neither covered the "hundredfold bipartisan" claim except expert, which marked it not checkable (correct, no base figures).
- askamerica engine rating versus stated grade: report.html says "Provisional rating: 1 Pinocchio" and agent.md says 1 Pinocchio. No mismatch.
- expert extras: Musk tallies of $474M (NYT) and $446M (WaPo) and the cutoff change ($25M vs about $2.3M) are search-derived; I did not re-fetch them. CNBC's $90.6M figure was correctly set aside as an earlier snapshot.
- everyman gave Brennan's figures and good caveats, but declared every claim not checkable and gave no grade. That is over-cautious: the republication is the Brennan report, and expert and askamerica handled it by grading the report.

## Ranking rationale

1. askamerica: the only arm with primary FEC data. It tested four named-donor totals against the warehouse, found real gaps, and stated what the warehouse cannot test. It graded 9 claims, gave a grade, and flagged version drift (27 vs 29, 13 vs 14). Weaknesses: the missing 8x row, "unsupported" on labor, and the soft "mostly true" on the $118M Musk gap.
2. expert: a graded answer with 7 claims, good triangulation on Musk and on the moving top-40 cutoff, and a correct "not checkable" on hundredfold. No primary FEC check. It missed the labor claim and the 27/29 version drift.
3. everyman: accurate figures and caveats, but no grade and no claim-by-claim verdict. It stated the primary-source limit itself.

What would change the ranking: if the Musk $365M figure is shown to be a wrong-table or filter error, askamerica's lead narrows and expert moves first. If the orchestrator finds the warehouse sums wrong, askamerica drops to second.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article` covers the method. `campaign-money-name-the-channel-before-ranking-industries` is relevant to the Musk gap (individual rows vs committee and dark-money channels).
- askamerica did the right thing by querying fec.individual_contributions for named donors. expert's cross-source Musk tally and cutoff-drift caveats are worth adding to askamerica's own checks. The Musk gap should have prompted a committee-side query (FEC committee receipts or disbursements for America PAC and USA Inc.) before grading "mostly true".
- askamerica is #1, so no cause classification is needed.

Proposed resolution: b — extend `fact-check-a-news-article` so a named-donor total that misses by more than 10 percent is reconciled against committee and PAC tables before it is graded, and so every sub-claim of a compound headline (here the 8x) gets its own row.

## Corpus gaps stated

- "No donor-matched top-40 table in warehouse (search_catalog returned only FEC summary tables)." (top-40 $2.4B claim)
- "Not replicable from warehouse" and "dark-money coding is Brennan's, not replicable in warehouse" (dark money $699M, 13x, 29%; crypto 13% and $304M; GOP 3x Democratic).
- "search_catalog found no donor-level sector coding; only the Brennan report states it" (labor claim, graded unsupported).
- "Soros's $102M via a company and a nonprofit was not checked, because only individual-entity rows were queried."
- "Brennan's methodology ... was not independently replicated."
