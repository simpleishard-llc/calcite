# Judge — news q8 Washington Sun, Interior Department reorganization and staff losses, 2026-12-22

**Question/claim:** Fact-check https://www.washingtonsun.com/whitehouse/interior-department-reorganization-national-park-service

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers (and expert's report) finds no mention of "askamerica". No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 20 claims plus a quote table | 29 (17 true, 6 mostly true, 1 partially false, 4 unsupported, 1 not checkable) | 45 (25 true, 9 mostly true, 1 half true, 3 false, 6 not checkable, 1 forecast) |
| Central claim | True | True | True |
| Data used | Web accounts; neither order read; partial article text | SO 3458 text, web accounts, OPM table through Oct 2026, spending law | Both orders, OPM files through Sep 2026, agency pages |
| Staff loss | about 11,000 permanent as of May (GovExec) | -10,997 all staff, Jan 2025 to Jan 2026 | -9,221 net permanent, Jan 2025 to Sep 2026; 14,015 gross separations |
| Main flag | Thompson quotes are recycled from September | Appropriations limit on reorganizing is left out | District count and Mow's tenure wrong; 7 NPS regions remain |
| Visual | none | two headcount charts (Interior, OSMRE); no claim scorecard | board with verdict counts, district count, before/after structure, staff change |

askamerica rating check: `report.html` says "1 Pinocchio" (and shows Honesty 89/100). `agent.md` says 1 Pinocchio. No mismatch.

## Verification

**Central claim.** I read the text of Secretary's Orders 3458 and 3459 from doi.gov, both dated Dec. 21, 2026. They support the reorganization, the hub-and-spoke model, FWS regions going from 8 to 6, removal of the BLM District Office layer, and the OSMRE move to the Greater Pittsburgh area. All three arms' central verdict is correct.

**Three departments into one.** SO 3459 merges "Fish and Aquatic Conservation, Migratory Bird Management and Science Applications directorates". The claim is true.
- expert: True. Correct.
- askamerica: "unsupported", "The order's text could not be read". Wrong outcome on an available primary document. Its log shows it fetched the SO 3459 landing page (seq 19), then a PDF address with a different file name (seq 30).
- everyman: "Partly verified", could not confirm which three.

**Great Lakes and Northeast.** SO 3459 puts MN, IA and MO in Great Plains and Prairies. expert's "Mostly true" catches this. askamerica's plain "true" does not. everyman graded it "Supported" from a press account, said the order text was not seen, and did not catch the exception.

**Thompson quotes.** The Coalition's Dec. 21 statement carries "This reorganization could fundamentally change...", "It can't possibly be addressing budgets or efficiency", "countless issues" and "Dropping this news right before the holidays". The Sept. 8 story has closely similar wording. So the Coalition reused its own language, and the article quotes a current statement.
- everyman's lead "materially misleading" finding (old quotes run as reactions to Monday) is wrong.
- askamerica: True. Correct.
- expert: True, and it explains the September overlap. Best handling.

**Mow's tenure.** Search results on his 2021 retirement give a 33-year NPS career, not 40. askamerica ("partially false") and expert ("False") caught it. everyman missed it.

**BLM district count.** The order gives no number. expert grades 38 "False" from 48 on state web pages and 50 in a GIS layer. I could not reproduce either count (the BLM fetches timed out), so I treat the point as open. expert states it more firmly on its board than its own caveat about an unpublished tally supports. askamerica "mostly true" and everyman "not checkable" are more cautious.

**Appropriations limit.** askamerica alone makes this a main finding. everyman mentions more briefly that critics argue the plan conflicts with appropriations law (Center for Western Priorities), next to the USDA court pause. The text of Sec. 421 (Interior division) bars reprogramming without committee approval and does not itself mention reorganizing. The court opinion in AFGE v. USDA (copy hosted by Earthjustice) quotes the explanatory statement that Sec. 421 incorporates as covering "all proposed reorganizations" above a staff threshold. The substance holds. The wording "Section 421 ... bars using its funds to reorganize offices" compresses two documents. Its search phrase "(5) reorganizes or renames offices" matches Sec. 505 in another division of the same law, not Interior. It also does not say whether the fiscal 2026 limit was still in force on Dec. 21 under a continuing resolution.

**Staff figures.** The arms agree where they overlap: askamerica's chart and expert both give 69,367 (Sep 2024) and 59,498 (Sep 2026) for Interior, and 418 for OSMRE in Jan 2025. askamerica graded ">11,000" true. Its own same-month warehouse figure is 10,997, just under, and the support is GovExec's "about 11,000" permanent. expert's "Mostly true", with a permanent-staff count, is better calibrated.

**Calibration.**
- askamerica graded the Bowron lines "mostly true" while saying "this wording is unconfirmed". It cited no independent copy of the wording, so its own evidence did not support a true-side grade.
- expert split those lines: True where HuffPost quotes the email, "Not checkable here" where no copy exists.
- askamerica's "1 claim could not be confirmed" headline sits beside 4 unsupported items. Its note explaining this is hard to follow.

**Open items for the orchestrator.** (1) The BLM district office count. (2) Whether the Sec. 421 limit applied on Dec. 21. (3) askamerica's warehouse figures (-10,997; OSMRE 255 in Oct 2026) if a live check is wanted.

## Ranking rationale

1. **expert.** It read both orders and has the widest coverage (45 items, including the agency-name slip, the SES exception and the technical-services move). Its verdicts on the merger, Great Lakes and quotes hold against the primary text. It keeps "not checkable" for private material. Weak points: it misses the appropriations limit, and it rests a "False" on a count I could not confirm. The name-slip "False" also inflates its false tally.
2. **askamerica.** Central verdict right, Mow caught, quotes right, and it raises a real legal omission that expert missed. It loses because it did not read SO 3459, so a true claim is "unsupported" and several NPS and FWS items rest on press accounts. It also has the calibration fault on the Bowron lines.
3. **everyman.** Central verdict right and limits stated honestly, and it notes the USDA court pause and the appropriations-law objection. But its main finding is wrong, it misses the 40-year error, and it read neither order.

**What would change the ranking.** askamerica would pass expert if it had read SO 3459 and graded the merger, Great Lakes and hub items from it, since it already has the legal point. everyman would not move without withdrawing the recycled-quote finding.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Worth teaching (from expert):** read every signed order the piece rests on, then grade each structural claim from its text, including exceptions ("certain parks", "as appropriate", which states move). expert got SO 3459 where askamerica did not.
- **Covering recipe:** `fact-check-a-news-article`. It already requires grading from the primary source. It should be broadened: when a claim rests on a signed order or rule, obtain each such document; if one PDF address fails, web_search the order number and title or follow links from coverage that cites the order, and check the issuer's page as a second route; do not grade "unsupported" on the content of a document that has not been read after those steps. No warehouse table holds Secretary's Orders, so the method is the connector's `web_fetch` plus web search. My own fetch of the SO 3459 landing page returned no PDF link, so that route is unconfirmed.
- **Worth keeping (from askamerica):** check the current appropriations act and its explanatory statement for limits on agency reorganizations, and cite both.
- **Cause of not being #1:** (b). The document was reachable and the unaided arm read it.

Proposed resolution: b — broaden `fact-check-a-news-article` so that every signed order a piece rests on is retrieved (by a search on order number and title or links from coverage citing it, with the issuer's page as a second route) and read before any claim about its content is graded.

## Corpus gaps stated

askamerica's statements:
- "The catalog has no table for the other claims, so they were checked against independent sources, or against the Sun's earlier story" (all claims except 10 and 24).
- Claim 11: "OPM categories cannot show this" (share of losses through deferred resignation).
- Claim 5, unsupported: "Sun-only anonymous accounts".
- Claim 13, unsupported: "Order 3459 text could not be read".
- Claim 21, unsupported: "Sun-only".
- Claim 28, unsupported: "No memo or report found".
- Claim 29, not checkable: "Opinion".
