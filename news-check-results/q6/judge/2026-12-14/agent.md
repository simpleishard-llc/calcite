# Judge — news q6 — ScienceDaily (University of Exeter release), Global Carbon Budget 2026, 2026-12-14

**Question/claim:** "Global fossil fuel emissions are finally falling" (https://sciencedaily.com/releases/2026/12/261208005303.htm). Fact-check the piece and grade it on the Washington Post Pinocchio scale.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design.
Grep of the everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web: Exeter/EurekAlert release, Carbon Brief, OWID, Euronews, Ecologist. ESSD preprint not opened | Web: EurekAlert, Carbon Brief, ESSD preprint page, ScienceDaily Nov. 10 copy. Warehouse searched; only World Bank/EDGAR per-capita CO2 (to 2024) returned, context only | Web: ESSD preprint, EurekAlert, Carbon Brief, the article |
| Vintage | 2026 projection | 2026 projection | 2026 projection |
| Headline figures | -0.4% to 38.2 Gt, range -1.5/+0.6; 43.3 vs 42.8 Gt; 150 Gt budget | Same, plus 427.7 ppm, 59 countries, 3.8 Gt, 0.28/4.1/4.6 Gt avoided, fleet 10%/6% | Same, plus 427.7 ppm and avoided emissions |
| Overall grade | 1 Pinocchio | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 10 rows (some grouped) | 16 claims in claims.json (13 author, 3 quote) | about 8 items, grouped; 3 listed as not independently confirmed |
| Central verdict | Facts confirmed; range includes a rise; hedged by "there's a catch" | Facts true; headline framing misleading because the range is omitted | Facts match; "finally falling" overstates a -0.4% estimate whose range includes a rise |
| Visual | none | report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim checked against Carbon Brief (fetched): 2026 fossil CO2 projected to fall about 0.4%, uncertainty range -1.5% to +0.6%, a small rise cannot be ruled out. Researchers say the fall is "not a sign that emissions have peaked". Clean energy offsets about 69% of 2026 demand growth; for 2028, 63% (current deployment) and 79% (accelerated). This supports all three arms on the numbers, and supports askamerica and everyman on the 63% vs 64% point.

Number cross-check: -0.4%, 38.2 Gt, 43.3/42.8 Gt, oil -1.9, gas -0.3, coal +0.6 agree across all three arms. No fabrication found.

Arm differences:
- Peer-review wording: askamerica graded "published ... subsequently as a peer-reviewed paper" partially false (release says "later"; ESSD record is still a preprint). Everyman caught the same point as a caveat. Expert missed it.
- 63% vs 64% offset: askamerica and everyman caught it. Expert did not.
- Peters one-word edit ("are" vs "is"): only askamerica.
- Expert left the Friedlingstein quote as only a paraphrase from a search summary. Askamerica confirmed the wording in the EurekAlert release; everyman confirmed it via Euronews and Ecologist.
- askamerica claims.json: the 2025 "+1.2%" fossil rise is cited in the "finally falling" row, and Carbon Brief as fetched here did not state it. It is not a graded claim, so low weight. Open item for the orchestrator only if it matters.

askamerica engine rating vs agent.md: report.html says "Rating: 2 Pinocchios", agent.md says 2 Pinocchios. No mismatch. But report.html also says "my own reading would be near 1" and that the engine's scoring counts the headline framing. So the 2 is a mechanical output the arm itself doubts.

Calibration of 2 Pinocchios (Post scale: 1 = some shading of facts; 2 = significant omissions and/or exaggerations; 3 = significant factual errors; 4 = whopper):
- The facts match the source. This is a repost of a university release, so the omission originates upstream.
- The headline drops the range. But the body reports a "projected" decline and carries the Friedlingstein quote ("not a sustainable climate solution") and the Peters quote ("not a peak"). The headline itself says "but there's a catch". A reader is told the fall is fragile.
- The one clear factual slip (peer-reviewed vs preprint) is minor.
- Omitting a range that straddles zero is real shading, but not a significant exaggeration given the in-body caveats. 1 Pinocchio fits better. 2 is defensible only if the range omission is treated as significant on its own; it is harsh here. Everyman and expert at 1 are better calibrated on the grade.

## Ranking rationale

1. askamerica: widest claim coverage (16 claims, all three quotes tested), best primary-source evidence (release, preprint, Carbon Brief, prior copy), caught the peer-review error, the 63% figure and the quote edit. Honest, calibrated corpus-gap statement. Cost: grade of 2 is a notch high and the arm says so.
2. everyman: correct verdict and a calibrated 1 Pinocchio. Caught the preprint and 63% points. Did not open the preprint, less coverage (no 59-country, 3.8 Gt, 30-minute claims graded), no visual.
3. expert: correct 1 Pinocchio and visual, but thinnest; missed the peer-review and 63% points; left the central Friedlingstein quote unconfirmed.

What would change the ranking: if the orchestrator treats grade calibration as the deciding axis, everyman moves to first, since its grade is the better fit and its coverage gap is small. If the "+1.2% in 2025" figure cannot be traced to a source, askamerica loses some evidence credit but stays ahead of expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` covers claim extraction. Nothing new from everyman or expert that askamerica missed; askamerica reached more than both.
- Pattern worth teaching: when the arm's own reading differs from the engine-computed grade, the final answer should reconcile them. Here agent.md reports 2 while the report text admits "near 1". Add a short step to the grading guidance in `fact-check-a-news-article`: when the only penalty is an omitted range that the article's own quotes partly caveat, and the piece republishes an issuing release, grade at most 1 unless a factual figure is wrong.
- Warehouse: no global carbon-budget series exists (askamerica stated this). Not a gap to fix for this claim; a 2026 global projection is outside government-data scope.

Proposed resolution: d — askamerica ranked first; only a small grading-calibration note for the existing fact-check recipe is warranted.

## Corpus gaps stated

- "search_catalog found no global carbon-budget table. It returned only EPA eGRID, GHGRP, criteria-pollutant and World Bank per-capita tables." Reason: warehouse has no global carbon-budget series; the per-capita query (to 2024) cannot test 2026 projections.
- 59-country claim: "No warehouse table carries it."
- Deforestation 3.8 Gt, removals and under-30-minutes claims: "no warehouse table carries it."
- No claim was graded "not checkable here"; all were graded from web primary sources.
