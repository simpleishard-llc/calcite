# Judge — news q6, 2026-12-25

**Question/claim:** Fact-check Governing, "The Massachusetts City Running Out of Water" (Haverhill, Mass., Dec. 21, 2026).

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided arm mentions "askamerica" (searched both `agent.md` files and expert's report).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 Pinocchios (mild end) | 1 Pinocchio | 2 Pinocchios (mild end) |
| Claims graded | 51 claim rows plus 8 quote rows | 56 | 51 (claims and quotes) |
| Central claim (city running out of water, about four months) | True | True | Verified, conditional on no rain and no action |
| Data used | City petition, MassDEP order, city pages incl. Dec. 23 update, local press | Same core documents, Globe, warehouse drought and place tables | Same, plus the 2017 design filing, Census, NOAA county rain |
| Latest status used | Dec. 23 | Dec. 9 to Dec. 22 | Dec. 20 to 22 |
| Visual | None in the directory | Three-panel dashboard and report | Multi-panel dashboard and report |

askamerica engine rating: the report states "Overall rating: 1 Pinocchio", which matches `agent.md`. The report also shows a group score of "Author's Claims ... Honesty 85/100". No mismatch.

## Verification

**Central claim.** The Nov. 5 petition says "approximately 4 months of available volume remaining" and "Without significant environmental improvement, human intervention is urgently needed". All three verdicts are supported. The central claim does not separate the arms.

**Petition quotes.** The petition is a scan. I read its page images. Page 2 says Kenoza Lake is "at a level never seen in our recorded history" and Crystal Lake "is nearly depleted". Page 4 says "existing and impending water shortage that will endanger public health, safety, and welfare". everyman and expert verified these. askamerica graded the first "unsupported" and the other two "mostly true", saying the scan had no readable text. That was honest about what it could read, but all three quotes were accurate.

**Pipe depth.** The article says about 200 feet below the riverbed. The city's 2017 filing says "The completed laterals will be set 40-50 feet below the river bottom." expert found this and graded False. everyman graded it wrong by inference from the 75-80 ft caisson. askamerica graded "mostly false" by the same inference. It also reported the Dec. 9 line, "extend roughly 40-50 feet towards the riverbed", as how far the pipes reach.

**July 2028 as "earliest".** The city status page says "operational by July of 2028, with the potential for earlier completion". everyman (False) and askamerica (mostly false) read this correctly. expert's "mostly true" with a wording note is softer. The petition also says a fully permitted well would not be complete until "mid to late 2028", and states a mid-2027 goal for use before final approvals.

**Merrimack condition.** The order says it "does not authorize Haverhill to withdraw water directly from the Merrimack River at this time" and that MassDEP "may consider" temporary use subject to conditions. everyman made this a headline finding. expert included it under the priority claim. askamerica does not state the condition in `agent.md`, and I found it in neither `claims.json` nor the report. This is the largest omission in its answer.

**Priority and faster approval.** The city asked for expedited review. I found no priority or fast-track promise in the order's text. expert ("misleading") and everyman ("unsupported") are right. askamerica's "mostly true" is too generous; its own claim note says "the order read states no priority".

**River readiness.** The Dec. 23 city update says the emergency intake work was completed the week of Dec. 21, with design plans, a schedule, monitoring and a permit still open. Only everyman used it. askamerica graded "all the pieces ready" partly false on the January 2027 completion date. expert said the pump was not yet delivered. Both relied on an older state of the project.

**Pond pumping.** The city says Round Pond pumping began Thursday, Dec. 17, before publication. everyman flagged the article's line as out of date. expert also noted it. askamerica graded it true and placed the start "by Dec. 20".

**Demand and capacity.** The order gives 5.6 MGD average and 7.8 MGD peak. The status page gives 5 to 9 MGD with a target of 7. All three report these correctly.

**Fiorentini and drought.** The Globe quotes him: "At the time, there was no drought or water emergency". askamerica is the only arm that tested it, finding extreme drought in Essex County in late 2016. That is a real addition. It weakens its own finding by saying he did not say which period he meant, yet still grades "partially false", and it grades the same point in two claim rows.

**March 2026 land vote.** everyman and expert report that a majority backed the taking and missed two-thirds. My search did not confirm the tally, and everyman says it rests on search summaries. Treat as unverified. askamerica graded "Council didn't support" as true without saying how the vote fell.

**Stale or weak picks.** No wrong warehouse table found. Weak point: askamerica's drought panel is titled "weeks in D1+ drought", while its logged measure counts weeks with D1 or worse over at least half the county.

**Open items for a live query (askamerica).** (1) Essex County weeks by year (33 in 2025, 31 in 2026) and whether summing the d1 to d4 columns is right for that table. (2) Extreme drought, all of the county, Aug. 30 to Oct. 25, 2016. (3) The 178-week upstream overlap (Merrimack 78%, Belknap 63%, Grafton 45%, Grafton all weeks 18%). (4) Haverhill population 67,698 and its year in `geo.gazetteer_places`.

## Ranking rationale

1. **expert.** Only arm with the design filing figure for pipe depth. Sources are tied to each claim. It caught the river condition, the missing priority promise, the moratorium vote, the third source and the river share of well water. Weak points: readiness was out of date, and "earliest" was graded softly. Its lead over everyman is narrow.
2. **everyman.** Used the newest city update, stated the river condition clearly, flagged the stale pond line and read "earliest" correctly. Weak points: the pipe depth rests on inference, several items rest on search summaries, and sources are listed at the end rather than by claim.
3. **askamerica.** Right central verdict and careful labelling of what it could not open, plus two warehouse tests the others lack (2016 drought, upstream overlap). It ranks last because it left out the state's condition on river use, accepted the priority claim, did not read the Dec. 23 update, noted pond pumping under way by Dec. 20 without flagging the article's line as out of date, and could not read the petition.

The grade gap (1 against 2) is a judgment call and did not drive the order. The factual errors in the piece are in side details; the omissions about the river approval carry more weight.

**What would change the ranking.** askamerica would pass everyman if it had carried the order's conditions into a verdict, used the Dec. 23 update and confirmed the petition quotes. everyman would pass expert if the design filing figure were shown to be superseded.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Concrete cause: askamerica fetched the MassDEP order but did not report that river use is not authorized and depends on conditions; it also stopped at older city pages and missed the Dec. 23 update. A second cause is that its fetch of the scanned petition returned no text, leaving three quotes unconfirmed or weakened.

## Recipe check

`fact-check-a-news-article` covers much of this. It says a paraphrase that drops a condition is "mostly true" or lower, requires attributed statements to be traced to the issuing body, and says not to stop at coarser warehouse figures for a city. The condition rule was available and was not applied to the river approval.

A keyword search of that recipe's text found no step for the following. A broadening is warranted (warehouse-native tool: `web_fetch`; no warehouse table holds these local project facts):

- For an ongoing local event, open the body's status page and newest dated update as of the check date. Re-test every "planning to", "ready" and "expected" line against it, and note which changes came before publication.
- For a claim that an approval, order or declaration grants something, read the operative text. State what it authorizes, what it withholds and each condition. Do not infer priority from the city's request for it.
- For a design dimension, look for the permit or environmental filing before inferring from a press release.
- For "the council did not support" or similar, find the vote count and the threshold required.

Tool gap (secondary): the fetch of an image-only PDF gave askamerica no readable text, and it reported that as the blocker. The engine's `web_fetch` should say the file is a scan and return page images or OCR text, or point to another copy of the same document. I did not see the tool's returned message, because `calls.jsonl` logs calls without results.

Proposed resolution: b — broaden `fact-check-a-news-article` with steps to read the newest official update, carry every condition of an approval or order into the verdict, check design filings and state vote thresholds; the scanned-PDF handling in `web_fetch` is a secondary tool item.

## Corpus gaps stated

- "No warehouse table holds Haverhill reservoir levels, demand, well design, council votes or costs. These rest on MassDEP's order, city pages and releases, the Boston Globe and local outlets, USGS, the National Park Service and UMass."

- On several claims the report notes "Warehouse searched for Haverhill reservoir water supply level" and grades from outside sources.

Claims askamerica marked "unsupported" (not warehouse gaps; stated blockers):

- "Never seen in our recorded history": "Petition is a scanned image with no readable text"
- Diodati's "answer to all of our problems": "Council video returned HTTP 429"
- Ward on a two-month approval: "Same video; no other account found"
- Approval usually takes a year or more: "No agency figure found"
- Councilors feared a lawsuit: "WHAV returned HTTP 403"
- Methuen link kept as backup: "Stated only in this article; reported agreement is for three years"

## Orchestrator note: open items replayed live

`weather.drought_monitor_weekly`, Essex County (25009): weeks with at least half the county in D1 or worse were 33 in 2025 and 31 in 2026. The class columns are exclusive (each week's row sums to 100), so adding them is right. The county was 100% in D3 on 2016-08-30 and 2016-10-25. All match askamerica's figures. The upstream overlap counts were not replayed.
