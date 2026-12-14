# Judge — news q7, BNO News relaying DeHoyos Personal Injury Attorneys' FARS analysis, 2026-12-14

**Question/claim:** "The weekend toll: about 64 fatal pedestrian crashes every weekend across American states" (https://bnonews.com/index.php/2026/12/the-weekend-toll-about-64-fatal-pedestrian-crashes-every-weekend-across-american-states/). Central claim: 9,950 fatal weekend pedestrian crashes in 2022-2024, about 64 per weekend.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. A grep of the everyman and expert answers for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article via summary only; NHTSA totals from web (7,593 / 7,367 / 7,080); arithmetic checks | Article text, the firm's Google Sheet, warehouse transport.fatal_crashes (FARS) with pedestrians>0, BEA SAINC1 population | NHTSA FARS national CSVs 2022-24 rebuilt from scratch; Census NST-EST2024 population |
| Vintage/window | 2022-2024 | 2022-2024, Fri 6pm to Mon 6am | 2022-2024, same window |
| Headline figures | 9,950/156.4 = 63.6; -10.2% arithmetic; 0.99 rate consistent; state ranks "not checkable here" | 63.8 per weekend; warehouse 10,854 (any non-motorist, +9%); NM 2.01; Vermont 8 crashes not lowest | 9,908 vs 9,950; 2022 3,447 vs 3,461; 2024 3,086 vs 3,107; NV and MD exact; TX, FL exact; CA 1,571 vs 1,585; 16 states rose (reproduced) |
| Verdict | 1 Pinocchio, provisional | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 8 rows, 3 marked not checkable | 8 claims in claims.json | about 10 figures across 4 steps |
| Central claim verdict | Plausible, not confirmed | True (matches the firm's sheet; arithmetic exact) | Numerically reproduced within about 0.5%; "crashes" is a mislabel for pedestrian persons |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Primary check of the central claim. NHTSA's FARS pedestrian-death totals are 7,593 (2022), 7,367 (2023) and 7,080 (2024), which sum to 22,040 (NHTSA fact sheets 813727 and 813818, via search). 9,950 weekend cases is 45% of that. That is plausible for a 60-hour window with night-skewed pedestrian deaths. Expert's own rebuild from the FARS CSVs reproduces 9,908 (within 0.4%) and exact matches for NV 25 to 48, MD 52 to 73, TX 1,140 and FL 1,059. I could not re-run the FARS CSVs myself. Expert's counts are internally consistent with the NHTSA totals, so the evidence supports expert's verdict: the numbers hold, the label "crashes" is wrong, and a weekday baseline is missing.

Cross-arm checks:
- 63.6 (everyman), 63.8 (askamerica) and 63.5 (expert) per weekend all agree with the claimed 64.
- -10.2% decline: (3461-3107)/3461 = 10.23%. All three accept the arithmetic. Expert's rebuild gives -10.5%. askamerica's warehouse basis gives -7.7%, a broader group (cyclists included).
- Expert says 9,908 pedestrian persons and 9,210 to 10,791 crashes depending on the definition. askamerica's 10,854 is a crash count with any non-motorist. These are different bases and neither equals the article. Only expert found the person-versus-crash mismatch with the article's wording. askamerica and everyman both took "crash" at face value (everyman did note that crashes are not deaths).
- askamerica graded several claims "true" on the strength of the firm's own Google Sheet (claims 1, 2, 3, 4, 7). A sheet from the article's author is not an independent source. The claims it graded "true" while its own warehouse figures disagreed (Vermont not lowest, Florida ahead of Texas, NY 31st not 33rd) were labelled "basis difference". That is reasonable, but it means the warehouse recompute did not confirm the exact figures.
- everyman marked state rankings and the 16-states claim "not checkable here". It had web access and did not fetch the FARS files, so this was a skipped check, not a real limit. Expert showed the data was reachable.
- Coverage: expert and askamerica caught the small-state noise, the missing baseline, the law-firm source and the per-resident rate versus exposure issue. everyman caught the same set and the crashes-versus-deaths point. askamerica did not state the crashes-versus-persons point.

askamerica rating check: claims.json carries no overall field. report.html says "Rating: 1 Pinocchio" in the summary and "Rating 1 Pinocchio: figures hold; framing overreaches" in the notes. agent.md says 1 Pinocchio. No mismatch. The agent.md headline "biased and accurate, with misleading framing" is awkward but not a conflict.

Open item for the orchestrator: askamerica's warehouse counts (10,854; Vermont 8 crashes; NM 2.01) can only be confirmed by a live query. They are not needed for the ranking.

## Ranking rationale

1. expert. It rebuilt the figures from the primary FARS files, matched the article within 0.5% and exactly for several states, and found the one real defect in the piece (the "crashes" label covers pedestrian persons). It was honest that it only saw the article by summary and could not check quotes. 2 Pinocchios is a little strict for accurate numbers, but the reasoning is stated.
2. askamerica. It read the full article text and the firm's sheet, ran warehouse queries, and showed the right limits (CDAN 403, no person-type column). Its warehouse basis (any non-motorist, includes cyclists) does not match the article, so the recompute only confirmed direction and rough size. Several "true" grades rest on the firm's own sheet. It missed the persons-versus-crashes mislabel. Still, it did real checking where everyman did none.
3. everyman. It saw only a summary of the article, did no data pull, and marked state rankings "not checkable here" when the FARS files were public. Its arithmetic and NHTSA national cross-check were sound and its caveats were good. Its grade is provisional and marked as such, which is calibrated.

What would change the ranking: if askamerica had counted persons or pedestrian-only crashes and reproduced the article's figures, it would tie or beat expert. If expert's FARS counts were found to be wrong on a re-run, askamerica would move up.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Expert found a method askamerica did not reach: use the FARS person-level file (PER_TYP = 5) to count pedestrian persons, then compare to crash-level counts. The warehouse table transport.fatal_crashes is crash-level, with a `pedestrians` count and no person-type column, so askamerica used pedestrians>0 and included cyclists.
- Existing recipes: grep of recipes.json for pedestrian, FARS and weekend found no recipe for this. The recipe that fits the "central claim is one study's estimate" pattern (REQUIRED when a news piece's central claim is one study's estimate) and the denominator-listing recipe apply in general but do not cover crash-versus-person bases.
- A note for the news workflow: do not grade a claim "true" from the article author's own data sheet; the recompute should come from the agency table.
- Cause classification: (a). The warehouse has no person-level FARS table, or no pedestrian-only crash flag on transport.fatal_crashes, so the pedestrian-only count in the article cannot be reproduced.

Proposed resolution: a — add a person-level FARS table (or a pedestrian-only crash flag with a person-type column) to transport so pedestrian counts can be rebuilt without including cyclists.

## Corpus gaps stated

- "It has no person-type column, so I counted crashes with any non-motorist involved, which includes cyclists." (transport.fatal_crashes; the basis runs about 9% above the article)
- "The NHTSA CDAN query tool returned HTTP 403, so I could not rebuild the exact pedestrian-only counts from NHTSA's own tool." and "The CDAN 403 means I could not independently rebuild the exact pedestrian-only counts. That is a gap, not a refutation."
- report.html coverage note: "transport.fatal_crashes (FARS 2008-2024) has day of week and hour but no person type, so I used pedestrians>0, which includes cyclists."
