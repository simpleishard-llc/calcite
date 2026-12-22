# Judge — news q10 (coloradosun-colorado-job-losses-first-since-pandemic), 2026-12-21

**Question/claim:** Fact-check https://coloradosun.com/2026/12/19/colorado-top-jobs-wages-growth-ai/ (Colorado Sun, 177 top jobs, AI, November labor data and short items). Grade it on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim.

A grep for "askamerica" in the everyman and expert answers found no hits. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | expert | askamerica | everyman |
|---|---|---|---|
| Grade | 2 Pinocchios | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 53 claim groups | 57 entries in claims.json (report says 51 author claims) | 42 table rows plus 7 quote rows |
| Central claim (177 jobs) | True | True | Supported (secondary source) |
| Data used | Report PDF, state dashboard CSV exports, embedded charts, FRED | Report main body, warehouse (BLS state series, airports), O*NET, FRED by web | FRED, state career site, news copies; could not open the report |
| Vintage | Nov 2026 labor, 2025-35 projections | Nov 2026 labor, 2025 wages | Nov 2026 labor |
| Lead findings | Participation, AI attribution, 108 is openings, Denver map, poll chart, 57 vs 47 | Participation, AI attribution, 29 of 47 previously excluded, "topped 2025 list" | Participation, altered quote, Stanford omission, $36 fare condition, list arithmetic |
| Visual | Dashboard and HTML report | Dashboard and HTML report | None |

## Verification

**Central claim.** The state report (PDF I downloaded, p.37) says "the number of 2026 Top Jobs in Colorado is 177": 73 Tier 1 and 104 Tier 2. All three verdicts hold. expert and askamerica read this in the report. everyman relied on ColoradoBiz.

**Participation.** FRED LBSSA08 shows 65.2 (Sep 2026), 65.3 (Oct), 65.3 (Nov), with 65.2 the series low. The article's "up one-tenth of a point from October" is wrong. All three arms caught it.

**AI attribution.** The article's first sentence credits the state report with finding these jobs "are unlikely to be displaced by artificial intelligence soon". My text search of the report PDF found no such finding. expert graded it False and askamerica "unsupported". The PDF does not include the appendices, so "unsupported" is the better-calibrated label. everyman left it "Not verified / Report only" and called part of it a forecast. That misses one of the two most serious problems in the piece.

**Additions and removals.** The report says 43 fell off, 47 were added, and "Twenty-nine of the added occupations were exempted from inclusion in 2025." askamerica's framing point is confirmed. expert's saved CSV export flags 57 added rows (29 ordinary, 17 management, 11 residual), and 163 - 43 + 57 = 177. everyman saw that 163 + 47 - 43 = 167 and left it open. askamerica did not notice the arithmetic. I did not re-download the CSV.

**Wind technicians.** expert's CSV shows 71.51%, $74,750 and 108 projected annual openings. The article calls 108 "new jobs a year". Openings include replacement of workers who leave, so expert's False is sound. askamerica's claims.json says 108 "is likely annual openings, which include replacing workers who leave", but it could not confirm this, graded it "unsupported" and left it out of agent.md. everyman could not verify 71.5% or 108.

**"Also topped the 2025 list".** The Sun's 2025 story says "No single occupation took the No. 1 spot"; wind technicians led tier two growth (61.1%), nurse practitioners led tier one (62%). askamerica's "partially false" is right. everyman's "Supported" and expert's "Mostly true" are looser.

**Denver map (expert only).** I fetched the embedded Flourish map. It shows Denver as "Stockers and order fillers*", 5,499 openings, $98,736, Tier 1, "No formal educational credential", with the footnote "*Pending final verification". expert's regional CSV shows $98,736 belongs to personal financial advisors, and registered nurses have 2,099 openings. The map entry is wrong. askamerica and everyman did not look at it.

**Reader poll (expert only).** The embedded poll chart shows 13 no change, 7 richer and 12 poorer (41/22/38%). The article text says 31.3% and 15.6%. The mismatch is real. askamerica wrote that results are published only in the article and graded "unsupported". everyman called the poll unpublished. Both missed the chart on the same page.

**Errors and weak spots by arm.**

- askamerica graded pilots "highest paid" True while its own reason says the ranking "rests on appendix data we could not open".
- askamerica graded three linked teasers True from the Sun's own stories.
- askamerica's agent.md says the report page was not rebuilt after final review and that its Leeds citation may point to the wrong article. A report was delivered with a known doubtful link.
- askamerica graded almost none of the attributed quotes. Lieberman, both Barela direct quotes, Morris Saunders' email, Gedney's email and the two reader quotes are absent from claims.json. The task asked for every attributed quote. expert and everyman listed them and marked them not checkable.
- everyman covered quotes well, and alone noted the members-only $36 fare condition and that the linked BLS pages show national figures (not re-checked by me).

**Engine rating versus agent.md.** report.html states "Our rating is 1 Pinocchio" in its summary and agent.md says 1. No mismatch. The computed score shown on the page is "Honesty 94/100"; I saw no separate computed Pinocchio line. claims.json has 12 "unsupported" entries and agent.md and the report say 11. The extra one (the Barela paraphrase) is outside the author-claim group.

**Stale vintage / wrong table.** None found.

## Ranking rationale

1. **expert.** It is the only arm that settled the per-occupation and regional figures, the openings/new-jobs error and the 47/57 gap, and that checked the embedded map and poll chart. Two checkable errors it alone found are real. It covered the quotes. Weak spot: grading the headline verb "climbs" as Misleading is a stretch.
2. **askamerica.** It read the state report and found the unsupported AI attribution, the 29 previously excluded jobs and the 2025 "topped the list" error. Its "unsupported" labels on unread appendix items are honest. It lost on quote coverage, both embedded charts and most appendix figures.
3. **everyman.** Careful and well labelled, with good quote coverage and a few details others missed. It could not open the report, so many rows are "Not verified", and it did not flag the AI attribution.

**What would change the ranking.** everyman would move above askamerica if quote coverage were weighted above the three report-based findings. askamerica would close on expert if it had the appendix figures and had read the two embedded charts.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth teaching:

1. **Read embedded charts and maps.** This article embeds two Flourish visuals, and both disagree with the text or the data. The engine's web_fetch removes `iframe` elements (McpServer.java, `parseHtmlBytes`, the `doc.select(... iframe ...).remove()` line). The page's embed is a `div` with `data-src="visualisation/<id>"`, which carries no text, so I expect the model sees no pointer to it (not tested through the tool). Fix at the tool: return embed URLs in the web_fetch result, and have `fact-check-a-news-article` require fetching each one. A grep of recipes.json for flourish, datawrapper, iframe and chart found nothing on this in that recipe.
2. **Openings are not new jobs.** When a piece says "new jobs a year" about an occupation, check whether the figure is projected annual openings, which include replacement. expert confirmed this; askamerica suspected it in claims.json but did not surface it. No existing recipe matched "openings". This belongs as a short rule in `fact-check-a-news-article`.
3. **Check list arithmetic.** Prior count plus added minus removed must equal the new count. everyman raised the 163 + 47 - 43 = 167 mismatch and expert explained it. Same recipe.

Cause of not being #1: the warehouse has no state or substate occupational projections table (growth and annual openings by SOC). A grep of the govdata schema YAML for occupation/projection table names found only unrelated projection tables. `econ.state_occupation_employment` covers science and engineering occupations only. This accounts for a large share of askamerica's unsupported rows (71.5%, 108, removed occupations, regional rankings, 32.3%). The iframe gap explains the map and poll misses and is secondary.

Proposed resolution: a — source state and substate occupational projections (growth and annual openings by SOC) and widen state occupation coverage beyond science and engineering.

## Corpus gaps stated

- "Its state occupation table covers only some occupation groups, so most occupation claims were checked against the state reports and O*NET." (agent.md)

Related, not stated by askamerica as a gap:

- "Several per-occupation and regional figures (71.5%, 108, 32.3%) sit in report appendices we could not open." This is a source-access failure; the warehouse projections gap above is why it mattered.
- State labor force participation rate: askamerica used a web FRED read. The `econ.regional_employment` table comment confirms it holds labor force size, not the participation rate. This is a second, smaller gap.

No "not checkable here" or "stale vintage" grades appear in askamerica's claims.json.
