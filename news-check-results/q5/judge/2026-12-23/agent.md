# Judge — news q5 South Dakota Searchlight (via Governing), South Dakota's shrinking labor force, 2026-12-23

**Question/claim:** Fact-check https://www.governing.com/workforce/south-dakota-rethinks-economic-development-as-its-workforce-shrinks

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A case-insensitive search for "askamerica" finds nothing in the everyman answer, the expert answer or the expert report. No unaided arm leans on askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 22 table rows, plus 11 quotes set aside | 27 | 28 rows, plus 12 quotes set aside |
| Central claim (labor force down about 11,000, population up) | True | True | True (provisional) |
| Labor force | -11,350 | -11,350 | -11,350; about -9,500 on the first print |
| Openings per unemployed | about 2; "figure doubtful" | 1.9 (JOLTS) and 3.5 (state ads); "mostly true" | 2.0, 1.9, 2.4, 3.5; depends on measure |
| Payroll contrast | -800 | -800 | -800 |
| Latest immigration (2026) | "no South Dakota figure" | 637 | 637 |
| Post-COVID births as a cause | cannot explain the drop | False | False |
| Visual | none | dashboard, 2 cards and 2 charts | dashboard, 6 cards, 5 charts, scorecard |

## Verification

- **Central claim, checked by the judge.** FRED SDLF (https://fred.stlouisfed.org/data/SDLF.txt) shows 494,081 for 2025-11 and 482,731 for 2026-11, a fall of 11,350. October 2025 is blank. This supports all three arms.
- **Prior year.** 494,081 less 488,016 is 6,065, as askamerica states.
- **Sanderson.** The SDRA staff page gives "Executive Director". Everyman and expert grade "president" False. Askamerica grades it "Partially false", which is soft for a title that is simply wrong.
- **JOLTS.** The BLS API series for South Dakota job openings ends at December 2025 (20 thousand; November 22 thousand). Using December 2025 is not a stale pick.
- **SDSU projections (askamerica only).** Reproduced. Summing the age bands 20-64 on page 31 of the PDF gives 489,326 (2025), 500,852 (2030) and 522,197 (2035). It is a January 2024 projection of population, not of workers. Askamerica says it predates the 2026 drop.
- **Births.** Everyman (11,448 for 2019) and askamerica (11,911) differ. This looks like calendar-year counts against July-to-June Census estimates. It is a difference of basis, not a fabrication. None of the answers flags the difference in bases.
- **Population vintage.** Everyman uses 935,094 to 941,493 from a search result it could not open. The other two use 935,845 from the Vintage 2026 file. Everyman's 2025 base looks older.
- **EPI ratio.** Everyman uses 90.2% against 33.0% (1979-2025, 2.7x), taken from search. Askamerica uses 95.9% against 33.1% (to 2026 Q3, 2.9x) from an archived page. Expert gives 2.9x. Everyman's window is older.
- **Coverage.** Everyman has no row for the claim that new residents arrived during and after COVID. It names the retiring-owners and store-closure points only as untested. Askamerica and expert grade the influx claim from net domestic migration.
- **Calibration.**
  - Askamerica grades the immigration-policy clause "True" and says in the same row that the policy attribution was not tested. Expert splits the two. Everyman says "supported nationally" and calls the state effect unquantified.
  - Askamerica grades Bockorny's "gains do not automatically translate" statement "True", although half of it is a judgment.
  - Askamerica grades Even's tour "Unsupported". This is original reporting that no search could settle. The row does say this is not evidence it did not happen. The other arms say "Not checkable here".
  - Askamerica calls the $9 million figure a match and does not say it is a contract ceiling. Both other arms do.
- **Report against answer (askamerica).** The report prose says "about one Pinocchio", which matches agent.md. The engine computes no Pinocchio number. It computes honesty and bias scores by group: author 86/100 and bias +36; the speaker groups 100/100 or "no checkable claims", several with "+100" bias on too few claims. There is no grade mismatch.
  - The engine headline says "1 claim could not be confirmed" while the list has 5 "unsupported". Agent.md discloses this, but a reader of the published headline would be misled.
  - The headline also says "somewhat biased ... misleading framing", which is stronger in tone than a 1 Pinocchio grade.
- **Provenance label (askamerica).** Claim 7 is marked "External", yet the run queried `econ.jolts_state` for South Dakota (call 25, 12 rows).
- **Visual (askamerica).** The labor force chart starts its axis at zero, so the 2.3% fall looks flat under a title that says the labor force fell.

## Ranking rationale

**1. expert.** It covers the most claims and calibrates them best. It alone checks how far revisions can move the figure (November 2025 first printed as 492,230). It alone gives the participation rate (68.2% to 65.9%) and compares the drop with other states (36 of 50 fell; South Dakota sixth largest in percent). It separates the immigration slowdown from its policy cause, and computes the openings ratio on four measure-months. Its weak spots are some title and history rows that rest on search summaries, which it says.

**2. askamerica.** The central verdict and payroll contrast equal expert's. It adds two sourced findings no other arm has: state projections that cut against "fewer workers in the coming decade", and the Mishel and Bivens decomposition that ranks union decline second (not re-checked by the judge). It is behind expert on context (no cross-state comparison; it notes that LAUS is revised each March but does not show how much that could move the 11,000) and on calibration (the items listed above). It is ahead of everyman on the 2026 immigration figure, the state online-ads measure that explains "about three", the influx claim, and having a visual.

**3. everyman.** A careful and honest answer with the right central verdict. It misses the 2026 South Dakota immigration figure and says it found none. It does not grade the influx claim, uses older population and EPI figures, and has no visual.

**What would change the ranking.** Askamerica would pass expert if it had added the all-state comparison and put a number on revision risk, and split the immigration attribution from the trend. Everyman would pass askamerica only if the SDSU projection finding had failed to reproduce and the calibration faults had reached the central claim; neither is the case.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Cross-state benchmark for a state change (expert only).** Askamerica ranked states on unemployment from `econ.regional_employment` but not on the labor force change. The recipe `fact-check-a-news-article` requires ranking every state when the piece states a rank. It should also ask for this when the piece presents a single state's change as that state's own trend. Method: from `econ.regional_employment`, `measure='labor_force'`, take the same month in two years for every `state_fips`, compute percent change, rank, and report how many states fell.
- **Revision exposure (expert only).** `first-print-revision-rate-from-vintage-tables` covers weekly claims vintages in `econ.claims_revision_vintages` only. It names no state LAUS vintage table. Askamerica did note that LAUS is revised. For a preliminary state LAUS figure, the fact-check recipe can require the caveat to sit next to the headline figure with a size, using a web fetch of ALFRED vintages.
- **Causal attribution.** The recipe already requires each attributed cause to be its own claim. Askamerica did this for births but graded the immigration-policy clause "True" on trend evidence. A sentence saying that a "due to X" clause is not "true" when only the trend was tested would cover it.
- **Askamerica's own good practice.** Testing an official's forecast against published projections is worth keeping.
- **Note, not the resolution.** The verdict list reserves "not checkable here" for opinions and personal attacks, so first-hand reporting lands in "unsupported". Askamerica followed that rule. Whether to add a bucket is a product decision.

Askamerica is not first. The main cause is a reachable pattern that was not used.

Proposed resolution: b — broaden `fact-check-a-news-article` so a state-level change is benchmarked against every state from `econ.regional_employment` (with a sized revision caveat next to a preliminary LAUS figure), and a causal clause is not graded true on trend evidence alone.

## Corpus gaps stated

Askamerica stated no "no table", "coverage gap" or "not in the warehouse" gap.

- "Not checkable", claim 27 (Even, "Productivity has really got to be the focus"): "A policy preference that no evidence can test."
- Related limit, not a warehouse gap statement: "October 2025 has no estimate."

The report also prints "Warehouse searched for ..." lines under several claims graded on outside sources (union decline, succession, self-checkout, projections, the tour). These record searches. They are not worded as gap statements.

Open items for the orchestrator (the judge's inferences, not askamerica statements):

- `census.pep_components_of_change` returned 9 rows for 2017 onward, so it appears to stop at 2025. The run took 2026 values from the external Vintage 2026 file. Confirm by live query whether Vintage 2026 is loaded.
- `econ.jolts_state` latest month for South Dakota was not checked live.
