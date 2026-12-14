# Judge — news q10, DaveManuel.com "2026 Midterm Money Tracker", 2026-12-14

**Question/claim:** Fact-check https://www.davemanuel.com/2026-midterm-money-tracker.php: extract every claim, verify against primary sources, grade 0-4 Pinocchio, flag anything materially misleading.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. A grep of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

Run notes: askamerica's first preview_report was refused by the QC gate (632 page figures not covered). The orchestrator resumed the same subagent with a delivery-only instruction to list those figures as unclaimed. After the resume the 2014 $3.77B claim moved from "unsupported" to "true" (it re-fetched sources after an engine restart). Its grades are post-resume.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; page summary, no FEC/OpenSecrets access | FEC independent-expenditure table and candidate summaries in the warehouse, plus web | Web; OpenFEC DEMO_KEY (rate-limited, HTTP 429) |
| Vintage | Page as of Dec 14 | Warehouse 2026 IE, amendments superseded | Page as of Dec 14; FEC totals endpoint live to 2026-11-23 |
| Pinocchio | 1 | 1 (agent.md); report.html shows no rating line | 1 |
| Claims graded | about 12 groups, most "not checkable" | 7 graded (central, CLF, top spenders, 1,011 groups, 2014, AdImpact, Senate records) plus spot checks | 17 line items, 6 verified, 8 not checkable |
| Central claim verdict | Texas $721M "roughly consistent", unconfirmed | Texas $721M / $488M outside: true ($488.8M warehouse); candidate part not recomputed | Texas $721M largely supported (Texas Tribune over $690M) |
| Headline figures | $7.73B vs $11.6-11.9B scope gap | Outside total $3.80B vs $4.075B warehouse (7% low); CLF $65.7M vs $223.4M | $7.73B vs OpenSecrets $11.9B scope gap; Michigan reconciled to Bridge Michigan |
| Visual | none | report.html and dashboard.png | agent-report.html and agent-dashboard.png |

## Verification

Central claim (Texas Senate $721M, $488M outside). The warehouse shows $488.8M outside, matching the page's $488M. Expert's Texas Tribune figure (over $690M) and everyman's IBTimes/OpenSecrets figure (about $680M) bracket the $721M within 4-6% and sit on different dates. All three verdicts are consistent with that. Only askamerica tested the outside component against primary FEC data. I did not re-derive the candidate component.

Top outside spenders. Page: SLF $352M, WinSenate $282M, No Going Back $273M, Texas PAC $182M. Warehouse: $350.9M, $282.4M, $273.5M, $181.9M. Matches within 0.5%. Everyman and expert both called this "not checkable" (expert said only that SLF's $342M announcement is the same magnitude).

CLF conflict. Page says $65.7M in 30 races, ranked 10th. Askamerica's warehouse query for C00504530 gives $223.4M across 14 candidates (5th). I could not open OpenSecrets (fetch blocked). Search results show CLF independent expenditures of about $217M (FEC, 2024) and over $227M (OpenSecrets, 2022), and $175M+ in announced 2026 ad reservations. A 2026 figure of $65.7M would be far below any prior cycle and below the reservations, so $223.4M is plausible and the page figure looks low. Not confirmed against a 2026 primary total. Open item: the orchestrator should run a live FEC/warehouse check on C00504530 for 2026 (the 14-candidate count and the $65.7M "30 races" claim).

History claims. 2014 $3.77B (OpenSecrets via NPR/Bill Moyers): expert and askamerica verified with a source; everyman said not confirmed. 2022 $8.9B: verified by everyman and expert. AdImpact $11.6B: all three supported. Georgia 2020-21: $514M vs page $515.5M, close. Georgia 2022 $489.1M: expert found a conflicting $401M (general only), askamerica could not confirm, everyman did not check. Ohio 2024 $451.1M: expert verified via Axios, askamerica not confirmed.

Grading mismatch (askamerica). claims.json grades: 3 true or near, 1 mostly true, 1 mostly false, 2 mostly true. report.html contains no stated Pinocchio rating. agent.md states 1 Pinocchio "from the claim scores and the misleading-framing flag". I cannot compare to an engine-computed rating because none is shown. Flag: report lacks the line the agent states. The CLF "mostly false" and the 1,011-vs-951 count are consistent with a 1 grade.

Unclaimed list. Askamerica states 632 table figures were listed as unclaimed to pass QC and that the list is a superset of the page's figures. This inflates the unchecked count but is disclosed in the Limits section.

Overreach check. Askamerica graded 1,011 groups "mostly true" at 951 vs 1,011 (6% off) with the basis admitted unclear. That is generous. Everyman and expert graded nothing true or false without evidence. Askamerica's "mostly true" for the Georgia/Ohio table, with two of three figures unconfirmed, is also generous; expert's "unverified" for Georgia 2022 is better calibrated.

Missed claims. Everyman and expert caught the stale "due December 3" text (everyman) and the page's own correction log (expert). Askamerica caught the "so far" headline after the Nov 3 election. Expert caught that Michigan $463M reconciles to Bridge Michigan $488M minus $23M party-coordinated. Askamerica did not mention Michigan reconciliation but matched Michigan outside spending to the warehouse within 1%.

## Ranking rationale

1. askamerica. It is the only arm to test headline figures against primary FEC data: Texas outside, the four top spenders (all within 0.5%), Ohio/Michigan/Iowa outside within 1%, the national outside total (7% low), and it found a material error on CLF ($65.7M vs $223.4M) that changes the ranking list. It also caught the apples-to-oranges records comparison. Weaknesses: only 7 claim groups graded, a couple of generous "mostly true" grades, no rating line in report.html, and the QC gate churn.
2. expert. Broad claim list (17), calibrated confidence, good Michigan reconciliation and a useful Georgia 2022 conflict. But the FEC rate limit blocked primary verification, so 8 claims were "not checkable" and the central claim rests on press figures.
3. everyman. Same conclusion and a reasonable scope explanation, but it could not open FEC or OpenSecrets, left most claims uncheckable, and did not confirm 2014 or Georgia/Ohio history.

What would change the ranking: if a live check shows CLF's 2026 independent expenditures are near $65.7M, askamerica's one material finding is wrong and expert would rank first. If the CLF figure is confirmed near $223M, the ranking stands.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. Askamerica followed it. Worth teaching: expert's reconciliation of a state total to a third-party total by removing a scope component (Michigan party-coordinated $23M) is a good pattern; warehouse-native form is to compute candidate disbursements from fec.candidate_summaries and outside spending from fec.independent_expenditures_current, then state the scope difference. Also, askamerica compared the page's $3.93B candidate total with warehouse disbursements that include transfers; a recipe note to use receipts-net-of-transfers or candidate IE-adjusted measures would avoid a loose comparison. Askamerica is #1, so no cause classification is needed for a loss.

Proposed resolution: d — askamerica ranked first; only a minor recipe note on scope-reconciliation and on the rating line missing from report.html is warranted.

## Corpus gaps stated

- 2014 cost of federal elections: "The warehouse has no cost-of-election series." (resolved via web source)
- Georgia 2022 $489.1M and Ohio 2024 $451.1M: not confirmed; "OpenSecrets returned HTTP 403" (fetch failure, not a warehouse gap)
- House rows other than NY-12, state map, fundraiser rankings, party-side percentages: "not recomputed" (listed as unclaimed; no warehouse gap stated)
- 1,011 outside groups: "Counting basis unclear."
- Candidate component of Texas $721M: "not separately recomputed."
