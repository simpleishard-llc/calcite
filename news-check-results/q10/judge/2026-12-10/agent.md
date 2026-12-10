# Judge — news q10 nsj-forbes-tariff-incidence-94-percent, 2026-12-10

**Question/claim:** Research cited by Steve Forbes finds Americans paid 94% of the cost of the 2025 tariffs while foreign exporters absorbed only 4-5%, with Tax Foundation household-cost estimates (National Security Journal, relaying a Forbes column of Dec 9).

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). I grepped the everyman and expert answers (and expert's report) for "askamerica": no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (summary fetch of the article, searches) | Web (26 fetches) plus one warehouse query, `econ.usitc_tariffs` duties (2023 $72.2B, 2024 $76.6B, 2025 $259.4B) | Web plus primary pages (NBER digest, Kiel, ECB, USTR, Tax Foundation, Cato) |
| Vintage | 2025 to Dec 2026 | 2025 to Dec 2026 | 2025 to Dec 2026 |
| Pinocchio grade | 2 | 0 (engine claim-level score; honesty 94, bias +13) | 2 |
| Claims graded | 8 groups; 3 groups marked not checked | 11 graded, 0 not gradable, 4 fell short | 15 rows; 2 "not checked here" |
| Central claim verdict | Mostly true; 94% is partial-year, falls to 86% by Nov; blends two studies; omits Freund ~47% | Mostly true; 94% is import-price pass-through, not what consumers paid; flags misleading framing | Verified as import-price pass-through; headline overreaches; cites 64% (Ganapati-Hottman) and ~26% (Amiti et al.) |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Article text (checked myself): the piece says Tax Foundation projects a 0.4% GDP loss and "about 418,000" FTE jobs; "nearly $1,100 in 2027" from "excess-capacity tariffs"; Cato/UBS "$8,200" per new home; Forbes warns of "a proposed 50 percent tariff on Canadian automobiles". It has no opposing studies and no caveats; its figures are mostly "reportedly" or "according to Forbes". So the omission of dissent and the opinion-column sourcing are real article faults.

Central claim. Primary sources support the readings of askamerica and expert: the 94% is pass-through into tariff-inclusive import prices (BFI/NBER paper quoted in askamerica's claims.json: "tariff-inclusive import prices rose nearly in step with the tariffs"). Kiel 4% is real. The article's headline turns that into "Americans paid 94%". A grade of about 2 Pinocchios (accurate sourced numbers, misleading headline framing, no counter-evidence) fits better than 0. This supports everyman and expert on the grade.

Disputed sub-claims, settled against primary sources:
- Jobs figure. Tax Foundation's own blog page (trump-301-tariffs-cost-us-households-130-2027) says "418,000 FTE jobs" including all current tariffs (proposed tariffs alone 74,000). The article is right. askamerica's "true" is correct. expert said the tracker shows 338,000 and 418,000 "not found", which is wrong for the cited source (the tracker and the blog use different scopes). everyman did not check it.
- $1,100 for 2027. The same blog page says "an average of nearly $1,100 per household" for 2027 with the new tariffs. The article is right. askamerica correct. expert "not found in tracker" and everyman "not checkable" both missed it (the source is a blog post, not the tracker).
- $8,200 per home. A search of Cato's Dec 2026 post confirms: UBS analysts calculated in September that tariffs in place add $8,200 per unit (down from $8,900 a year earlier; about 3% of build cost). The article is right. everyman and expert "verified"; askamerica graded it "unsupported" because its fetched Cato pages did not show it. That is a wrong-direction miss, though flagged as not confirmed, not as false.
- Canadian auto tariff. Trump announced the 50% on Canadian autos in an Aug 24, 2026 Truth Social post, effective Jan 1, 2027; it has not taken effect and talks on a compromise were reported. "Proposed" is fair. expert checked it and noted "announced" understates; everyman said not checked; askamerica did not list it as a claim.
- Also "about 90% of manufacturers import inputs": nobody found a source (the Forbes column returned 403 for all). Unchecked in all arms, acceptable.

askamerica rating check. report.html says "Rating: 0 Pinocchios (the engine's claim-level score)", and its agent.md says the same, then adds "Materially misleading framing (flagged despite the rating)". The grade in agent.md matches the engine. But the lead sentence, "balanced and accurate", conflicts with its own misleading-framing flag, and 0 Pinocchios is too low for a headline that equates import-price pass-through with what Americans paid. The engine score counts only per-claim accuracy, not the headline's framing. Mismatch is internal, not between files.

Warehouse number: duties $259.4B for 2025 (and 7.6% effective rate) from `econ.usitc_tariffs` cannot be checked here; open item for the orchestrator. It does not bear on incidence, as askamerica itself says.

Penalties: expert marked two true claims "not found"/"contradicted" without reading the cited blog. askamerica marked a true claim "unsupported" and graded the central framing at 0. everyman left the jobs, $1,100 and Canada claims unchecked ("ran out of effort"), which is honest but weak coverage.

## Ranking rationale

1. expert. Best coverage (15 rows), primary sources for the central chain (NBER w34620, Kiel brief, ECB bulletin, USTR), the only arm to bring in the NBER dissent with numbers (64%, 26%) and the ECB warning that the foreign share may rise, and the only one to check the Canada auto claim. Grade 2 is well calibrated. Faults: jobs (338,000 vs 418,000) and $1,100 misjudged by reading the tracker rather than the cited post.
2. everyman. Correct grade (2) and the right framing critique, plus useful extras (94% falls to 92% then 86%; Freund ~47%; the Feb 2026 Supreme Court IEEPA ruling). Weak on coverage: jobs, 90%, Canada, $1,100 unchecked. Calibrated "not checkable" use is honest.
3. askamerica. Good primary reading of the central claim (the BFI PDF) and the framing flaw, and it correctly confirmed $1,100 and 418,000. But the headline grade of 0 Pinocchios and "balanced and accurate" contradict its own framing flag; it wrongly graded the $8,200 claim unsupported; it omitted the Canada auto claim; the one warehouse query adds nothing to incidence.

What would change the ranking: if the orchestrator weights per-claim accuracy over the overall grade, askamerica (two correct confirmations that others missed) could move above everyman. If expert's two wrong "not found" results were counted as errors of equal weight to askamerica's one, expert's lead would shrink but not vanish.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Cause: the engine's claim-level score counts per-claim accuracy only, so a headline that overstates its evidence still earns 0 Pinocchios; plus the Cato page was fetched but the figure was not found (search-summary figure not followed to a primary read), producing a false "unsupported".

## Recipe check

Recipe `fact-check-a-news-article` exists and `surface-known-dissent-on-contested-claims` covers the dissent pattern. askamerica did surface the 26% consumer figure, but only from a search summary (NBER site down), while expert cited the NBER working papers by number and added a second dissent (64%). everyman and expert both graded the headline at 2; the recipe should say that when the central claim is accurately sourced but the headline changes the measure ("import-price pass-through" to "Americans paid"), the overall grade must not be 0, and the summary sentence must not say "balanced and accurate". Also a unit-of-claim rule: a numeric claim attributed to a named page (here a Tax Foundation blog post) is checked against that page before searching a tracker. Warehouse-native method for the central claim: `econ.usitc_tariffs` (customs duties) plus a Treasury customs-duty receipts series gives the duty level, but incidence is not in the warehouse, so the recipe should direct the arm to the paper itself for incidence.

Cause classification: (c) a guardrail is missing at the point of use, in the report/rating step (rating a piece 0 Pinocchios while flagging the headline misleading).

Proposed resolution: c — add a rule to the news-report rating step that a flagged "materially misleading" headline caps the overall rating at 1 Pinocchio or higher and bars the "balanced and accurate" lead sentence.

## Corpus gaps stated

- "$8,200 added cost per new home (Cato/UBS): unsupported; a search summary cited it, but fetched Cato pages did not show it." (web source gap, not a warehouse gap)
- "About 90% of manufacturers import inputs: unsupported; no source found."
- "the Forbes column returned 403 (also /amp/)".
- "The Section 301 comparison of Norway/Japan with Russia/Venezuela was not verified."
- "NBER consumer-price pass-through estimates near 26% (search summary only; NBER site was down)" and "ECB 5% only in a search summary, page failed on a certificate error".
- No claim was graded "no table" or "not in the warehouse"; the warehouse was used only for tariff duties, stated as not confirming incidence.
