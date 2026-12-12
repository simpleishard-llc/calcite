# Judge — news q4 bytewire-impd-terry-crime-drop-alpr, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** ByteWire News, 2026-12-10: IMPD Chief Tanya Terry cites total crime down 22.2% since 2021 and homicide down 20.7% in the past year as the City-County Council weighs Proposal 395 on license-plate readers. https://bytewire.news/impd-chief-tanya-terry-cites-22-2-crime-drop-since-2021-as-council-weighs-alpr-rules/

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 2 (provisional), askamerica 2, expert 1 Pinocchio. All three find the piece a rewrite of one TV report of IMPD's December 9 briefing, and all three flag the "since 2021" baseline (a homicide peak, and before Terry became chief).

## Ranking and reasons

**1. askamerica.** The only arm to test the department's figures against independent data: FBI Return A for Indianapolis, January-November 2021 vs 2025, shows murder -56.8%, violent -40.1%, property -33.5%, Part I total -35.0%, which supports the direction and rough size of IMPD's since-2021 declines. It also caught an internal inconsistency none of the others noticed: IMPD's total crime (-22.2%) cannot fall outside the range of its own violent (-36.2%) and property (-25.7%) components if total is their sum, and the same holds for 2026; it grades the total "unsupported" for that reason. It read the Proposal 395 ordinance text and corrected the article ("annual audits" is an annual report including audit results; introduced and referred, not debated; the omitted 90-day use-policy deadline). It states that 2026 Return A has only two months loaded, so the 2026 figures could not be tested. I did not rerun its Return A query; the figures are its own.

**2. expert.** Matches all nine percentages to WISH-TV's report of the briefing, confirms the proposal, the officer charges and the VIN shift, and gives the right framing context. But it checks the figures only against another relay of IMPD's own statement, so its "every figure matches" is fidelity, not verification, and it does not notice the total-vs-components inconsistency.

**3. everyman.** Summary-only fetch, never found the briefing, graded every crime percentage not checkable, and could not confirm the proposal's contents.

## What would change the ranking

Not close at the top: askamerica's independent FBI comparison and the component-arithmetic catch are the two most informative findings across the arms. expert over everyman because it located and matched the source figures.

## Corpus-gap audit

askamerica: "no nonfatal-shooting measure" and "only two months of 2026 loaded". Nonfatal shootings are a department-level metric with no federal public series; nothing to file. 2026 Return A coverage reflects FBI's monthly release lag, not a missing dataset. Nothing filed.

## Recipe check

askamerica's check that a total must lie between its components is a general arithmetic guard worth keeping, but it reached it unaided. No recipe proposed.
