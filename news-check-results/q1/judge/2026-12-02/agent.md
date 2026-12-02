# Judge — news q1, CNBC "Trump immigration crackdown to cut GDP growth" (2026-12-01), 2026-12-02

**Question/claim:** Fact-check CNBC's report of the Brookings/AEI December 2026 immigration update: GDP growth cut about 0.2 pt in 2026 and 0.15 pt in 2025; arrivals 4.7M (2024), 2.6M (2025), 1.8-2.2M (2026); net migration likely negative in 2025 and 2026; the population could shrink in 2026, a first on the World Bank record back to 1961; breakeven job growth about 190,000/month in 2024 and as low as -25,000 later; Deportation Data Project arrest figures. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. The askamerica answer judged here is a rerun on the engine-dev jar carrying today's broadened `fact-check-a-news-article` item 7 (an earlier askamerica pass is kept outside the results tree). Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | ~0.5 | 1 | 2 |
| Report figures (GDP drag, arrivals, breakeven) | matched against the Brookings page | matched against the Brookings page | matched against secondary coverage; report not retrieved |
| "Net migration negative in 2025" | true (as the report says) | mostly true; `census.pep_components_of_change` gives +1,262,202 for the year to July 2025, different period and method, omission flagged | conflicts with Census Vintage 2025: NIM +1.3M |
| Population decline "first since 1961" | not verified | true as a projection; series rises every year to 341,784,857 in 2025 | data-window artifact; a projection |
| -25,000 jobs | not found in report (-10k/-20k) | true, low end of scenario range | not checkable |
| Arrest figures | not checked | UCLA summary of the Deportation Data Project report (arrests 4x+, street arrests 11x) | not checked |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png (one illustrative bar not from any source, disclosed) |

## Verification

The central factual tension in the piece is the 2025 migration figure. I queried `census.pep_components_of_change` directly: national sums for 2025 are net international migration 1,262,202, natural change 518,858, population 341,784,857 (Vintage 2025, July 1 reference). Census's 2026-01-27 release gives NIM about 1.3M, down from 2.7M. The Brookings range (-260k to -70k) is a calendar-2025 model estimate. Askamerica's and expert's figures for the official count match the table and the release.

Askamerica states the period and method difference and does not call the article's figure wrong; it grades the omission in the framing. Expert says the claim "conflicts" with Census, which is directionally right but does not note that the periods differ. Askamerica's reading is the more precise of the two.

Askamerica read the Brookings page and linked CNBC pieces directly; the arrest figures came from a UCLA summary of the Deportation Data Project report rather than the report PDF. Expert read no primary document (search summaries and Axios coverage). Everyman read the Brookings page and relayed it accurately; its "-25,000 not found" disagrees with askamerica's reading of the scenario range and neither settles it with a quoted table.

Claim shape: every graded claim is a figure the piece relays as fact, grouped as `author_claims`; the piece has no direct quote of a named person making a checkable assertion of their own. Compliant.

## Ranking rationale

1. **askamerica** — checks every report figure against the report itself, sets the official Census count beside the relayed estimate with the period difference stated, and grades the omission in the framing. It also tests the population claim against the series and documents the arrest and city-targeting claims from linked sources.
2. **expert** — found the same Census contradiction and stated it plainly, but from secondary coverage, without the period caveat, without reading the report, and with an illustrative chart value. Its 2 Pinocchios rest on that one point.
3. **everyman** — accurate relay of the report with a fair caveat list, no independent government check.

What would change it: if expert had read the report and stated the period difference, the two would be close to tied; askamerica's lead rests on primary sourcing and precision, not on a finding the expert lacked.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing new beyond today's item 7 change, which this answer exercised: the official measured count was queried and set beside the non-agency estimate. The unresolved "-25,000" reading is a document-reading discrepancy, not a pattern worth a recipe.
