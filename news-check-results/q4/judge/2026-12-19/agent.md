# Judge — news q4 — bridgemi-whitmer-2000-bridges-26000-lane-miles, 2026-12-19

**Question/claim:** Fact-check Bridge Michigan's Whitmer exit interview (https://bridgemi.com/michigan-politics/exit-interview-gretchen-whitmer-on-trump-roads-line-5-michigans-future/). Central item: Whitmer's "26,000 lane miles ... 2,000 bridges" and "2,000 that were in terrible shape ... now strong and brand new."

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (fingerprint markers present); askamerica used the fixed news-check dispatch prompt. A grep of the everyman and expert answers (agent.md, agent-report.html) for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: michigan.gov releases, AG release, Michigan Public, Michigan Advance | Web plus warehouse `transport.bridges` (FHWA NBI, MI, record_type 1) | Web only: michigan.gov, Michigan Public, Earthjustice, Ford 2024 |
| Vintage | 2026 releases | 2026 releases; NBI 2019 vs 2025 | 2026 releases; Ford Sept 2024 |
| Headline figures | 26,500 lane mi / almost 2,000 bridges vs 26,000 quoted | Same, plus Poor bridges 1,217 (2019) vs 1,250 (2025); Good 4,304 to 3,778 | Same 26,500 / almost 2,000 |
| Overall grade | 1 Pinocchio | None (engine: "too few to rate"; honesty 88/100, bias 0/100) | 1 Pinocchio |
| Claims graded | 9 rows; 4 graded, 5 "not checked here" | 13 verdict rows (3 author, 10 subject) | About 5 bullets; 2 sets graded, rest "not checkable" |
| Central verdict | Roads claim "mostly supported" (admin tally, not audited) | Lane-miles/bridges count "true" (self-reported); "terrible shape to brand new" "partially false" | Roads claim matches Michigan.gov; administration tally |
| Visual | None | Dashboard PNG plus report.html | Dashboard PNG plus short report |

## Verification

- Central claim, source check. Search shows the governor's releases (Apr 8, Jun 11, Aug 7, Sept 10, 2026) say "26,500 lane miles of road and almost 2,000 bridges" fixed since taking office. A Sept 14, 2026 release gives 24,500 lane miles and 1,900 bridges, and WWJ reported "more than 26,000" and "nearly 2,000". The michigan.gov Aug 7 page returned 403 to my fetch, so I used the search snippets. All three arms cite the 26,500 / almost 2,000 figure correctly. The Sept 14 conflicting figure was not noted by any arm.
- The sharper test is the second sentence ("2,000 in terrible shape ... now strong and brand new"). Only askamerica tested it. It found 1,217 Poor-rated Michigan bridges statewide in 2019 and 1,250 in 2025, so the state "fixed" count cannot equal bridges in terrible shape made new. I cannot query the warehouse. The Poor counts (1,217 / 1,250) are an open item for a live check, but the logic of the finding holds even if the counts move a little. It also hedges correctly that "fixed" can include preservation of Fair bridges. This supports askamerica's verdict over the other two, which treat "2,000 bridges" as only a count match.
- Line 5: askamerica and expert both found the Army Corps tunnel permit (Aug 12, 2026). Everyman did not; it said the state "fought in court" and listed SCOTUS (Apr 2026) and Michigan Supreme Court rulings, which askamerica did not find. Expert added a Dec 2026 tribal suit.
- askamerica "mostly false" on "No Chinese products involved": TechCrunch says Ford's subsidiary makes cells using CATL's LFP knowledge and services. The verdict is defensible on technology licensing but strict, since Whitmer said "products". I would grade it partially false.
- askamerica "partially false" on the Ford announcement: it rests on Bridge's Sept 27, 2021 date and admits she may mean a different announcement. Weakly supported as stated; a hedge in the evidence column, but the verdict label is firmer than the evidence.
- askamerica "Mostly true" on Line 5 while saying the 2020 revocation and Canada's treaty invocation were "not confirmed on a page I read". The label is generous for a claim with unconfirmed parts. Everyman verified the 2020 revocation.
- Rating check (claims.json and report.html vs agent.md): the engine computed no Pinocchio number. report.html shows "Honesty 88/100 — too few checkable claims to characterize" for author claims. agent.md says "The engine did not assign a Pinocchio rating." These match. No mismatch. Per the orchestrator note, the missing number is not penalised.
- Everyman and expert both read only a summary of the article (stated). askamerica quotes verbatim claims, so it read the text.
- Penalties: everyman graded 5 of 9 rows "not checked here" without trying (Khaldun, COVID, SOAR/Blue Oval, Treaty talks), several checkable on the web; askamerica itself checked the SOAR, Blue Oval, and Khaldun items. Expert left Benson's Jan. 1 swearing-in "not verified", though a one-line search confirms it; everyman and askamerica both did. Neither of the other two arms graded the 2,000-bridges "brand new" claim. Askamerica missed the SCOTUS and Michigan Supreme Court Line 5 developments that everyman caught.

## Ranking rationale

1. askamerica. It covers the most claims (13), including the reporter's own question claims. It is the only arm to test the "terrible shape to brand new" claim against primary data (FHWA NBI through the warehouse), which is the claim that matters most in the roads item. It names three contestable statements the Q&A left unchallenged. Weaknesses: some labels run firmer than the evidence (CATL, Ford timing, Line 5 "mostly true"), and it missed the 2026 court rulings.
2. everyman. Nine claims, clean table, correct roads match with a note that the figure is the administration's own, and the best Line 5 litigation record. But five rows are "not checked here" with no search, and no primary data test of the bridges claim. It missed the Army Corps permit.
3. expert. Shortest. Correct roads match, caught the Corps permit and the tribal suit, and added Ford's 2024 scope cut. But it graded only a few items, left Benson unverified, and has no claim-level table. A shell and a methodology briefing did not produce more coverage here.

What would change the ranking: if the live NBI counts (1,217 / 1,250) turn out wrong, or if the "No Chinese products" and Ford-timing verdicts are judged unsupported, askamerica's lead narrows but everyman's gaps remain; everyman would take first only if the bridge-condition test is judged irrelevant to the claim.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` covers claim extraction. askamerica followed it and used the bridge-condition table.
- Worth teaching: everyman found Line 5 court rulings (SCOTUS Apr 2026, Michigan Supreme Court Aug 2026) that askamerica missed. That is a web search pattern, not a warehouse one, so it is not a recipe item. A broader point for the recipe: when a grade rests on parts "not confirmed on a page I read", the verdict label should drop to "unsupported" for those parts, not stay "mostly true".
- Warehouse-native pattern for road/bridge self-reported counts: `transport.bridges` condition by year (done). A matching check for lane-miles would need FHWA HPMS pavement-condition data; askamerica said catalog searches found no matching table. Whether such a table exists is an open item for the orchestrator.
- askamerica is #1, so no cause class applies to a loss.

Proposed resolution: d — askamerica ranks first; the only follow-up is an optional recipe line to downgrade verdict labels when sub-claims are unconfirmed.

## Corpus gaps stated

- "Only the bridge claim had a warehouse measure. Catalog searches for the other measures found no matching table." (lane-miles, Line 5, Marshall plant, COVID, road funding, SOAR.)
- Claim 2 (age and new home): "no loadable page states either" (web gap, not a warehouse table gap).
- "Ford's corporate page and the donation page returned 403." (web access, not a corpus gap.)
- Line 5 claim: "The 2020 revocation and Canada's treaty invocation were not confirmed on a page I read."
- Khaldun claim: "Whitmer's 'sobering' reply was not found."
- "other states followed our lead ... a lot of lives saved": graded unsupported; "No source I read quantifies it."
