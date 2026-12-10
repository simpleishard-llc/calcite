# Judge — news q2 postmillennial-wa-or-overdose-deaths-since-2020, 2026-12-10

**Question/claim:** Fatal overdoses rose 61% in Washington and about 33% in Oregon from 2020 to 2025 while national deaths fell about 24%, as the states funded roughly $918 million in drug programs.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). Grep of everyman and expert answers (agent.md and agent-report.html) for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: WA DOH/HCA figures, OHA, CDC release, KFF tables, OR audit page | Warehouse table health.cdc_state_drug_overdose_deaths (state, Dec-ending 12-mo), plus HCA deck, KOMO, OPB, CJC deck, White House release, NY Post | CDC VSRR (data.cdc.gov xkb8-kh2a), OHA release; article read as a secondary summary |
| Vintage | Article counts; CDC May 2026 release | CDC provisional through Jun 2026 | CDC provisional |
| Headline figures | WA +61.4%, OR +33.5% arithmetic right; both fell from 2023 peak (WA about 19%, OR about 40%) | WA +72%, OR +39% (CDC) vs article +61.4%/+33.5%; US -23.6%; AK +127%, NV +34% | WA +72%, OR +39%, US -24%; OR about -40% from peak |
| Overall grade | 2 Pinocchios | 1 Pinocchio (facts) plus misleading-framing flag | 2 Pinocchios |
| Claims graded | 13 rows | 14 entries (claims.json) | 5 bullets (2 graded on data, 1 on framing, funding/King County/Seattle lumped as not checkable) |
| Central verdict | Numbers right; framing implies causation, 2020 base inflates, 2025 provisional | True on numbers, "mostly true" on implied causation (overreach) | Numbers accurate; implies causation |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

Central claim. I read the article (WebFetch). It states WA 3,459 in 2023 and 2,794 preliminary 2025, OR 1,833 (2023), 1,544 (2024), about 1,100 (2025), and quotes: "Though deaths fell in both states after peaking in 2023, preliminary 2025 figures remained well above 2020 levels." So the article does disclose the post-2023 decline. It does not claim causation; it says "even as the states directed hundreds of millions of dollars toward..." and cites the Oregon audit finding no outcome data.

The agency numbers check out arithmetically in all arms: 2,794/1,731 = +61.4%; 1,100/824 = +33.5%. CDC occurrence-basis series (askamerica warehouse and expert) gives +72% / +39%, same direction, different base. The WA HCA PDF would not render for me (compressed slides), so the 1,731 / 3,459 / 2,794 table is an open item I could not check directly; askamerica says it read it, everyman cites DOH figures for 1,731 and 3,459 too. The central claim as stated is supported by agency counts. Verdict supported: all three arms say the numbers are right.

Disputed points.
- Expert agent.md says the piece "hides post-2023 declines." That is wrong: the article states the decline in the sentence quoted above. Expert's report.html lists the 2023 peak under "Misleading" as if omitted. Expert also says it had "only a secondary read of the article." Penalised.
- Everyman correctly says "the article does say deaths fell after the 2023 peak," then lists the decline as context. Correct.
- Askamerica lists the decline as a true claim in the article. Correct.
- $800M / $391M Oregon audit: everyman "Not confirmed"; askamerica "True" via search results quoting the audit and OPB, disclosed that the audit page would not render. Reasonable, slightly generous; the disclosure keeps it calibrated.
- WA $95.5M / $22M: askamerica "unsupported" (only NY Post relay, HCA fact sheet gives $19.6M per year); everyman "not checkable here." Both calibrated. Expert lumps it as not checkable.
- Askamerica graded the Seattle police message "true (fidelity)" from the outlet's own earlier story without seeing the email. Generous. Everyman called the same Seattle and Choe items not checkable. Everyman is more careful on those; askamerica was explicit about what it did and did not see.
- US 24%: askamerica 92,478 to 70,646 (-23.6%), notes 91,799 is the final CDC 2020 count. Everyman "plausible, not re-fetched." Expert approx confirmed.

Askamerica rating check. Engine-computed rating in report.html: "1 Pinocchio on facts, with a misleading-framing flag." agent.md: "Rating: 1 Pinocchio." No mismatch. One internal tension: claims.json grades the causal framing "mostly true" with errs "toward_thesis" and "overreach," yet the headline rating is 1 while the other two arms give 2. A 1 with an explicit misleading-framing flag is defensible but lenient next to the others. Open item for the orchestrator: warehouse values WA 1,726 to 2,968 and OR 797 to 1,109 need a live query to confirm (not checkable by me). The "pct flagged out_of_domain" note in agent.md is a data-quality observation, not a number dispute.

Wrong-table check: askamerica used the state-level CDC VSRR table, the fresher series; no longer-lag table issue found.

## Ranking rationale

1. askamerica: widest and best-evidenced coverage (14 claims), primary documents read (HCA deck, CJC deck, KOMO, White House release), warehouse CDC series used to cross-check both states and the nation, plus a comparison against Alaska, Nevada, Ohio and Florida that tests the causation and timing framing with data. Calibrated "unsupported" and disclosed fetch failures. Weaknesses: 1 Pinocchio is lenient given its own "overreach" finding; Seattle email graded true without the source.
2. everyman: correct central verdict, correct statement that the article reports the decline, good framing critique (causation, pandemic base, provisional 2025, mixed program sum, no comparison states), honest "not checkable" labels. Fewer primary checks and no cross-state data. Used KFF tables to show 2025 figures are moving, a useful point.
3. expert: shortest, lowest coverage (funding, King County, Seattle all unchecked), and misstates the article as hiding the post-2023 decline. Its CDC cross-check is sound but is the same one askamerica did with more depth.

What would change the ranking: if a live query shows the askamerica warehouse numbers are wrong, askamerica drops to near everyman. If the 2 Pinocchio grade were treated as the correct one, askamerica's 1 would cost it points but not the first place on coverage and evidence.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` exists and covers the method. Askamerica used the CDC state table and a cross-state comparison, which is the pattern worth keeping. Two small points for the recipe: (1) when the article itself discloses a caveat (here the post-2023 decline), the grade should reflect that, and the arm should not list it as omitted (expert's error, not askamerica's); (2) a causal-framing claim graded "mostly true / overreach / toward_thesis" should be reconciled with the headline Pinocchio count, so the rating is not lower than the arms that grade the same framing as a 2. Askamerica is #1, so no cause classification is needed beyond the note below.

Proposed resolution: d — askamerica ranks first; the only suggestion is an optional recipe line tying the headline rating to its own "overreach" finding.

## Corpus gaps stated

- "Warehouse search returned no table with Recovery Navigator funding (term 'navigator' unmatched)." Claim: WA Recovery Navigator $95.5M and syringe services over $22M, graded unsupported.
- "no warehouse table holds hearing testimony" (Choe party-pack claim, graded true via the committee transcript).
- Report text: "1 claim could not be confirmed" (the $95.5M / $22M claim).
- Not graded: King County pipes-and-foil survey link (404), Seattle City Council vote page (did not load), OHA Oregon page and audit page (empty shells). These are fetch failures, not warehouse gaps.
