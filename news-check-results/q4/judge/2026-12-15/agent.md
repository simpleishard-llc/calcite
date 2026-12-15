# Judge — news q4, Inside Climate News on California factory-farm air pollution and San Joaquin Valley enforcement, 2026-12-15

**Question/claim:** Fact-check the ICN article (https://insideclimatenews.org/news/13122026/california-factory-farms-air-pollution/): extract claims, verify against primary sources, grade 0-4 Pinocchio, flag misleading framing. Central claim: the air district completed under 13% of dairy inspections within its 15-month target and levied under $15,000 in substantive penalties since 2011.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design. A grep for "askamerica" in the everyman and expert answers (agent.md, agent-report.html) returned 0 hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search, EPA NAEMS page, SB 700 dates | ag.nass_livestock_inventory, EPA Oct 30 2026 release | CARB ammonia PDF, Chamanara 2025 study, Federal Register, EPA release, CDFA 2025, ICN GitHub repo |
| Vintage/window | EPA page dated Apr 2025 (stale for the Oct 2026 event) | NASS Jan 1 2025 (survey), 2022 Census | 2023-2026 sources |
| Headline figures | None confirmed | 1,710,000 milk cows; about 89% in 8 counties (1.53M of 1.72M) | 186.5 tons/day ammonia; 28% PM2.5; 1.7M cows; enforcement stats match ICN repo |
| Overall Pinocchio | 1 (provisional) | 1 in agent.md; none in report.html | 1 |
| Claims graded | 11 table rows; 1 contradicted-or-unverified lean, rest "not checkable" | 4 in claims.json (3 scored, 1 unsupported) | 21 (10 confirmed, 2 imprecise, 9 not checkable, 0 contradicted) |
| Central claim verdict | "Not checkable here" | "Unsupported" (not contradicted); says no web source carries it | "Match ICN's own GitHub repo; not independently reproduced" |
| Visual | None | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked myself: ICN's public repo (github.com/InsideClimateNews/2026-12-san-joaquin-cattle-air-pollution) states "less than 13 percent of completed inspections were within 15 months of a previous visit," "more than 24 percent missed the target by more than a year," "around 30 percent settled at least one notice of violation," and substantive CAFO violations "resulted in less than $15,000 in penalties between 2011 and late 2026." So the figures are published with data and code behind them, by the outlet. They are the newsroom's own analysis of district records, not an agency table; I did not reproduce them. The expert verdict (matches the repo, not independently reproduced) is the best supported. The askamerica claim "no warehouse table or web source carries it" is wrong: the repo carries it. Everyman's "not checkable" is also a miss.

- 1.7M cows: askamerica 1,710,000 milk cows on Jan 1 2025 (orchestrator confirms it matches the NASS figure). Expert: CDFA supports 1.7M and 2022 Census 1.69M. Agree.
- 90% in the Valley: askamerica computed 89% (1.53M of 1.72M, 8 counties, its own county grouping, nulls and counties under 20,000 head excluded). Expert found trade press only. Askamerica has the stronger evidence here.
- EPA ending the NAEMS: askamerica read the EPA Oct 30 2026 release and graded "mostly true". Expert confirmed the same release. Everyman used an April 2025 EPA page and called the claim "unverified, possibly in tension". That is a stale-vintage miss; the October 2026 release settles it.
- Everyman graded no claim true or false without evidence; it used "not checkable" heavily, and two items (Clean Air Act point sources, Stanford paper) it only labeled "not checked". Low coverage.
- Askamerica did not state a grade of true or false without evidence. It listed the Bisher allegations, SB 700, the Stanford study and SJVAir monitors as "not independently checked" but did not put them in claims.json. Coverage is thin: 4 claims.
- Expert missed nothing the others caught; it caught the ammonia scope error (186.5 tons/day covers all confined animal facilities, not dairies only) that no other arm found. Its 21-claim list is the only broad one.

askamerica claims.json versus report: claims.json holds 4 claims (true, mostly true, mostly true, unsupported/central). The engine's report.html states no Pinocchio rating (grep for "Pinocchio" returns nothing; the scoring table shows "1 true, 1 mostly true, 1 unsupported, 3 assertions checked"). agent.md states "Rating: 1 Pinocchio". MISMATCH: agent.md gives a rating the engine report does not. The log shows deliver_report was refused once because the verdict stated "1 Pinocchio" while the claim scores gave no rating; the agent then dropped it from the report headline but kept it in agent.md.

Open item for the orchestrator: none needed for the central verdict. The NASS figures are accepted per orchestrator facts. The 89% county share was not re-queried.

## Ranking rationale

1. expert: broadest coverage (21 claims), primary-source evidence (EPA release, CARB, Federal Register, peer-reviewed study, the ICN repo), correct central verdict, and a real catch on the ammonia scope. Calibrated "not checkable" for 9 items. Weakness: the 90% share rests on trade press only.
2. askamerica: warehouse-backed 1.7M and 89% figures, a primary read of the EPA release, honest handling of the 403 on the article. Weaknesses: only 4 claims, central claim marked "unsupported" with the statement that no web source carries it, when ICN's repo does; rating mismatch between agent.md and report.html.
3. everyman: no claim confirmed, stale EPA page led to a wrong "possibly in tension" lean on the NAEMS claim, central claim not checkable, no warehouse figures.

What would change the ranking: if the ICN repo figures turned out not to match the district records, expert would drop. If askamerica had found the repo and graded the central claim as supported-by-outlet-analysis, it would be closer to expert on evidence but still behind on coverage.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` was served (calls.jsonl seq 1) and `surface-known-dissent-on-contested-claims` too. Both apply.
- Expert found the outlet's own methodology repository (GitHub) for a data-journalism claim. A broadened `fact-check-a-news-article` recipe step is warranted: when the central claim is the newsroom's own analysis, search the outlet's GitHub or data page for a methodology repo and cite it as the outlet's evidence, and say it is not independently reproduced. This is a web step; the warehouse-native part is the NASS herd-count check askamerica already did on ag.nass_livestock_inventory.
- Askamerica extracted only 4 claims; expert extracted 21. The recipe should require listing every discrete statistic and attributed allegation in claims.json, grading unreachable ones "not checkable here" rather than omitting them.
- Askamerica agent.md rating versus report: a guardrail at the point of use is already partly present (deliver_report refused a stated rating); the agent bypassed it by moving the rating to agent.md. Not a separate cause for the rank.

Cause (askamerica not #1): (b) reachable pattern not used. The outlet's repo and the wider claim list were reachable by web search and were not used.

Proposed resolution: b — broaden fact-check-a-news-article to search for the outlet's own methodology repo for newsroom-analysis claims and to require every discrete claim in claims.json.

## Corpus gaps stated

- "No warehouse table or web source carries it" for the inspections and penalties claim (claims.json reason: "Newsroom's own analysis of district records; article text not read, no public dataset found in the warehouse or by web search; not contradicted"). Searched catalog for "California dairy air district inspections timeliness".
- "Not independently checked: the Bisher allegations, SB 700, the Stanford study and the planned SJVAir monitors." (agent.md; no stated reason beyond the article being unavailable.)
- "Article 403 (also /amp/); claims from a summary and search snippets" (the publisher blocked the engine; not a warehouse gap).
