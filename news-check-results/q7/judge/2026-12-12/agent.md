# Judge — news q7 yournews-trac-immigration-judges-95-percent, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** yourNEWS, 2026-12-12, relaying TRAC Report 784: immigration judges ordered a record 95% of migrants whose cases were resolved in October 2026 to leave; voluntary departures up tenfold. https://yournews.com/2026/12/12/7302650/immigration-judges-order-record-95-of-migrants-to-leave-u-s/

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

All three: 1 Pinocchio. All three match the figures to TRAC Report 784 (95%; 9,899 vs 918 voluntary departures; 80,274 removal orders; criminal allegations 26% to 1% on charging documents) and flag that "ordered to leave" bundles removal with voluntary departure and that the share is of dispositions, not people.

## Ranking and reasons

**1. askamerica.** The only arm to check the article's ABC News attribution, and it does not hold: the piece says ABC reported the surge "reflects a growing number of migrants choosing to leave", but the ABC13 story only defines voluntary departure, quotes an attorney on pressure on unrepresented people, and carries DHS's rebuttal, while ABC/GMA's May story quotes the Vera author saying the rise does not mean people want to leave. askamerica grades it mostly false and explains that this is why the piece earns 1 Pinocchio rather than 0. It also checks "nearly 90,000" (90,173, slightly over) and the voluntary-departure limits against EOIR's page, and reads TRAC's report directly.

**2. expert.** Every figure to TRAC with exact counts (26.2%, 1.1%), the quote verbatim, and the 120/60-day limits to statute and regulation (8 U.S.C. 1229c, 8 CFR 1240.26). Accurate, but it treats the article as a clean rewrite and does not test the ABC attribution.

**3. everyman.** Same TRAC matching from a summary of the article, without the statute check, and did not confirm what the 5% includes.

## What would change the ranking

expert would tie askamerica only by catching the ABC misattribution, which is the one substantive error in the piece.

## Claim shape

askamerica grouped the TRAC quote as `fidelity` with speaker TRAC rather than `subject_claims`; the engine accepted it and the rating is unaffected. Not resumed.

## Corpus-gap audit

askamerica: "no immigration-court disposition table" (nearest `crime.dhs_repatriations_by_year`, through FY2023). Already tracked as simpleishard-llc/govdata-ops#1547 (EOIR statistics, open); added a comment asking that case completions by decision type be in scope. Not refiled.

## Recipe check

Nothing new; askamerica's "check the outlet's attribution to another outlet" step was its own.
