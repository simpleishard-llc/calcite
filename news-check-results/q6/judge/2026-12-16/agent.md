# Judge — news q6 kffhealthnews-indiana-hospital-prices-top-10-price-cap, 2026-12-16

**Question/claim:** Fact-check the KFF Health News / NPR article on how Indiana businesses got both parties to tackle hospital prices (https://kffhealthnews.org/health-care-costs/indiana-hospital-price-cap-tax-exempt-nonprofit-law-republicans-democrats/). Central claim: a 2025 law threatens big hospital systems' tax-exempt status if they miss state-set price limits, with the cap pegged to the statewide average from 2029.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. Grep of everyman and expert answers (and expert's agent-report.html) for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; WebFetch gave only a summary of the article | Full article, RAND 2.0 PDF, Milliman report, IBJ, KFF June 2026; no warehouse data (none applies) | Web and shell; HEA 1004 digest, RAND rounds, UIndy, Legiscan, Georgetown CHIR |
| Vintage/window | 2025 law, 2029 date | Same; RAND 2.0 311% (2017 data), Round 5 8th | Same; adds final votes and RAND ranks 1st/6th/7th/8th |
| Pinocchio grade | 1 (provisional) | 1 | 1 |
| Claims graded | 9 rows | 13 in claims.json (11 counted in author group) | 31 |
| Central verdict | Supported | True (central) | Verified with nuance ($2B threshold, moving average) |
| Headline findings | Washington/NM lumping is misleading; "cap" label disputed | Washington/NM partially false; 3 unsupported; omitted physician-services exclusion | Washington/NM partly misleading; vote counts; 5 not checkable quotes; 1 unverified |
| Visual | none | report.html with claim table | agent-report.html and dashboard png |

## Verification

- Central claim. Web search of HB 1004 sources: systems with $2B or more net patient service revenue must be at or below the statewide average by June 30, 2029 or lose state nonprofit status; OMB study of 2023-24 prices due before June 30, 2026. All three arms support the article here. Expert is the most exact (names the $2B threshold and test date). Everyman also names the $2B threshold. Askamerica leans on KFF's June 2026 story and a search summary of the bill; it did not read the statute.
- Washington, New Mexico, Vermont. All three arms agree: Vermont caps commercial prices, Washington (from Jan 1, 2027) and New Mexico cover state-employee plans. All three correctly flag this as the main flaw. Same finding, no difference.
- Bipartisan passage. Expert reports final votes House 67-23, Senate 37-13 and says the Senate split inside both parties. I could not confirm those two tallies by search; a search result gave Senate 29-19 on April 15 for the earlier Senate version, so the final concurrence numbers are an open item. Askamerica graded the claim "unsupported" because the sources returned 403 or empty; that is calibrated but weaker than finding the roll call. Everyman marked authorship only, no vote check.
- Terry "retired after 30 years". Expert verified (UIndy: 30 years as CEO, retired 2020, sale Dec 2020). Askamerica graded it unsupported ("retirement and tenure were not found"). Everyman did not reach it.
- RAND rank. Askamerica and expert both give RAND 2.0 at 311% of Medicare and Round 5 at 8th. Everyman gave "about 304% of Medicare" and 7th or 8th, vaguely sourced.
- Missed claims. Everyman did not read the full article (said so) and omitted Monarch Beverage figures, Shackleford, Cummins, Lilly, Bell as claims. Askamerica omitted Shackleford, Bell, McCormack, Cummins. Expert listed all of these.
- askamerica claims.json vs report. Engine rating in report.html: "1 Pinocchio". agent.md: "Rating: 1 Pinocchio." No mismatch. Counts: report says "11 claims graded, 4 fell short" (7 true, 3 unsupported, 1 partially false); agent.md matches. The title says "3 claims could not be confirmed", consistent with 3 unsupported. claims.json has 13 entries, 2 are speaker-group claims (Sachdev, Tittle) not in the 11. Minor: claims.json lists a claim 8 as "true" that includes prior authorization, which expert could not pin down; askamerica cites SEA 480, so this is a possible over-grade. Open item for the orchestrator only if wanted.
- Warehouse numbers. Askamerica used no warehouse data; it stated that. No live query is needed.

## Ranking rationale

1. expert. Widest coverage (31 claims), the only arm with the final vote tallies and the Terry retirement check, primary-document detail (digest, $2B, earlier drafts at 270% and 2027), and calibrated use of "not checkable" for 6 interview quotes. Weakness: two "verified (general knowledge, not re-fetched)" grades and unconfirmed vote numbers. Also marked prior authorization unverified rather than guessing.
2. askamerica. Read the article in full, searched the RAND PDF across all pages, read Milliman, and added a real framing point (physician-services exclusion and the Milliman 285% finding). Honest use of "unsupported" where pages gave 403. Weaker: fewer claims, left vote count and Terry unresolved where expert found them, and the warehouse had no relevant table so the connector added nothing.
3. everyman. Admitted it saw only a summary of the article, so the claim list is partial. Correct on the central claim and on the Washington/NM issue, but dropped quotes wholesale as not checkable and did not check the vote or Monarch facts. "304% of Medicare" and "7th or 8th" are loosely sourced.

What would change the ranking: if expert's 67-23 and 37-13 prove wrong, expert drops to a close tie with askamerica. If askamerica's prior-authorization "true" proves unsupported, that widens expert's lead.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method; `surface-known-dissent-on-contested-claims` covers the "price cap" label dispute that everyman raised and askamerica reached through the physician-exclusion point. Expert resolved the vote tally and the CEO retirement by using legislative-tracker and local-institution pages after the primary state site failed. Askamerica stopped at 403/empty pages. Wording to add to the recipe: when the state legislature page fails, grade vote and biography claims from LegiScan or a second news outlet before marking "unsupported". The warehouse has no state roll-call or commercial hospital price table (cause: a gap, but not one this item hinges on).

Cause class: (b) reachable pattern not used (alternate sources for failed primary pages).
Proposed resolution: b — extend `fact-check-a-news-article` to require a second-source attempt (LegiScan, local news, institution bio) before grading a vote or biography claim "unsupported" after a 403.

## Corpus gaps stated

- "The warehouse has no table for commercial hospital prices relative to Medicare, RAND state rankings, or state legislative votes. Its roll-call tables cover Congress only. No claim was graded from warehouse data."
- Claim 4 (bipartisan passage), unsupported: "Indiana Capital Chronicle returned 403 and iga.in.gov bill page rendered empty, so no vote tally was read. The warehouse's roll-call tables cover only Congress."
- Claim 9 (more than a dozen bills, AG merger authority, PBM disclosure), unsupported: Indiana General Assembly page returned empty.
- Claim 11 (Terry retired after 30 years), unsupported: retirement and tenure not found in IBJ.
- Limits: "Interview quotes have no separate published source, so their wording was not verified."
