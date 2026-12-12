# Judge — news q3 commondreams-holiday-gift-prices-groundwork, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** Common Dreams, December 2026, on a Groundwork Collaborative / Century Foundation report that holiday gift prices rose more than 15%, about four times November's 3.7% CPI inflation. https://www.commondreams.org/news/christmas-shopping

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 2, askamerica 2, expert 1 Pinocchio. All three confirm the 3.7% CPI figure, that the 15% is relayed faithfully from the advocacy report, and that a basket of about 50 Amazon-recommended items is not a price index, so "four times inflation" compares unlike things.

## Ranking and reasons

**1. askamerica.** The only arm that read the full article (both others worked from a summarizing fetch). It recomputes CPI from the warehouse (336.04 vs 324.122, +3.68%), separates fidelity to the report from truth of the underlying prices (most item grades are fidelity-only, and it says so), finds the Mattel "primarily driven by the tariff refunds" quote verbatim and grades the article's "pocketing the relief" gloss as unsupported, puts the Levi's quote in context (promotion strategy, not an admission), matches the Reuters toy figure (13.2% over 10 months, "roughly three times" rather than "more than triple"), and names omitted context (gasoline down more than 50 cents in a month; Reuters economists weighting energy costs over tariffs). Quoted people are `subject_claims` with speakers.

**2. expert.** Adds two things askamerica lacks: Mattel's Q3 margin figures (54.8% vs 50.0%, $88.4M of refunds, guidance excluding refunds, so the gain is one-off) and that the report's 15% appears to be a median over November 1-10 prices. Its framing analysis is as good. It left more claims unchecked (import shares, the workers claim, two quotes, the midterm line) and could not grade wording.

**3. everyman.** Summary-only fetch, could not find the Groundwork report, no Mattel source, and left the toy and import claims unchecked. Its framing points are right.

## What would change the ranking

expert would move ahead with full-text access and the claims it skipped; its Mattel margin detail is the best single item in any of the three. askamerica's lead is breadth plus the fidelity/truth separation.

## Corpus-gap audit

askamerica: "the warehouse has no toy CPI series." Verified by replaying `search_catalog("CPI toys games hobbies index")` (no item series returned) and the econ YAML (no SERE/SEEE ids). Filed simpleishard-llc/govdata-ops#2117 (`type:sourcing`, `kind:gap`, `schema:econ`, `status:open`) for CPI-U toys, video/audio and IT commodities, same pattern as #1469 and #2011. Fast Company's 403 on the import-share source is a fetch block, not a dataset gap.

## Recipe check

Expert's check of the company's own filing behind a corporate quote (margin, refund size, guidance) is a good habit, but askamerica already verified the Mattel quote against the transcript. No recipe proposed.
