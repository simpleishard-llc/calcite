# Judge — news q7 coloradosun-romer-institute-urban-conservation-3pct-of-water, 2026-12-17

**Question/claim:** Fact-check the Colorado Sun article (2026-12-17) on the Romer Institute report. Central claim: Colorado uses about 5.34M acre-feet a year, 90% agriculture, 7% cities, and only about 3% outdoor urban watering, so urban conservation has limited effect.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no hit, and neither cites askamerica.ai. Nothing to discount.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only. Could not find the Romer report. | Romer PDF, Sun 2023 explainer, CSU report, USGS water_use_county, drought_monitor_weekly | Romer report page, CWCB slides, Sun 2023 explainer |
| Vintage | None stated | USGS 2015 withdrawals; drought table Dec 2009-Dec 2026 | 2023 plan, 2050 dry-year range |
| Headline figures | 5.34M unverified; 740k is the M&I gap; 20% "not confirmed" | 87.2% irrigation / 8.2% public supply (withdrawals); 786 of 885 drought weeks; 740k range starts at 230k | 4.84M + 0.38M + 0.116M = 5.34M consumed; farmers divert about 13M |
| Pinocchio grade | 2 (provisional, low confidence) | 1 | 1 |
| Claims graded | 9 rows, 1 partly supported, rest unverified or not checkable | 10 in claims.json (11 bullets in agent.md) | 9 rows; 7 verified, 2 not checkable |
| Central claim verdict | Not verified; "plausible" | True (primary PDF p.9, Sun 2023, USGS consistent) | Verified |
| Visual | None | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, primary source: I fetched evidence-based.org/water-and-agriculture-in-colorado. It gives agriculture about 4.84 million acre-feet (about 90%), cities about 380,000 acre-feet (7%), and outdoor urban about 3%. It gives no stated total; 4.84M + 0.38M + industry gives about 5.34M. It also says farmers divert about 13M acre-feet. This supports askamerica and expert (true), and shows everyman's "not verified" was a search failure, not a real gap. The page names no individual author, which matches expert's "report page names no author". askamerica says the PDF lists Wynne and Nevel as authors; I did not open the PDF, so that stays unchecked.

Number checks:
- askamerica USGS: 8,999.6 / 10,325.5 = 87.2%. Consistent with its stated 87.2%. It correctly says withdrawals vs consumption is an approximate match. Live query of the table is an open item for the orchestrator.
- askamerica drought: 786 / 885 = 88.8%, stated 89%. It states the table covers only about 17 of 26 years. Honest. SQL logged in claims.json; live check is an open item.
- 740,000: askamerica (range 230k-740k, 2050 dry year, cities and industry) and expert (230k-740k M&I) agree. everyman gives 240k-740k and notes variants 245k-754k from secondary sources; it did not open the plan tables. Minor difference, all in the same range.
- 20% unmet agricultural diversion: askamerica and expert both trace it to the CWCB technical update; askamerica adds it is a modeled 2019 estimate with no vintage in the article. everyman found only a range of 18-43% and graded it "not confirmed".
- Consumption vs diversion: expert and askamerica both flag it (expert: about 13M diverted; askamerica: consumption vs USGS withdrawals).
- askamerica agent.md says "5.34 million acre-feet: true" and sources it to the Sun 2023 explainer, which is consistent with the report page arithmetic.

askamerica rating check: report.html states "Rating: 1 Pinocchio". agent.md states 1 Pinocchio. No mismatch. claims.json has 10 claims (8 true, 2 mostly true; the two central claims, sector split and Wynne quote, are both true). The agent.md bullet on the Nevel quote is not in claims.json; minor, no effect on the grade.

Penalties: everyman graded nothing true or false without evidence, but missed the report entirely and gave a 2 Pinocchio rating it calls low-confidence. It also did not catch the headline vs report mismatch (the report says continue urban conservation). Expert missed the founding year, Denver and audience-list check on the Romer Institute description, and the 60% leaves-the-state claim, which askamerica caught. askamerica missed nothing the others caught.

## Ranking rationale

1. askamerica. Correct central verdict, backed by the primary PDF, a second source, and a warehouse cross-check (USGS withdrawals). It covers the most claims (60% leaves the state, snowpack, legal protections, Romer description, drought), states the vintage of each warehouse table, flags the headline vs report framing, and uses "not checkable" only for agency statements and the unfound news release. Rating matches the engine's.
2. expert. Same correct central verdict and same grade, with a clean consumption-vs-diversion catch and the M&I vs agriculture warning on 740,000. Fewer claims, no warehouse cross-check, and it says the plan tables were not opened directly.
3. everyman. Could not find the report, so the central claim went unverified and the grade (2, provisional) rests on a guess. Useful framing note on 740k being an urban figure, but the overall result is weaker.

What would change the ranking: a live query showing the askamerica USGS or drought figures are wrong would narrow the gap to expert. If the PDF does not list Wynne and Nevel as authors, askamerica loses a point on the Romer description, but it would not fall below expert on coverage.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method; askamerica followed it. `surface-known-dissent-on-contested-claims` is not needed here. Patterns worth keeping: askamerica found the primary report PDF that everyman could not; expert's consumption-vs-diversion distinction was also reached by askamerica. No persona did something askamerica missed. One small note: askamerica used the 2015 USGS table (the latest in the warehouse as far as the output shows) and said so.

Proposed resolution: d — askamerica ranks first; no actionable cause.

## Corpus gaps stated

- "The outdoor-urban 3% cannot be separated in the table." (USGS public supply is one column; no indoor/outdoor split in water_use_county.)
- "the table covers only about 17 of those years" (drought_monitor_weekly starts Dec 2009; 2000-2009 not loaded).
- "outdoor share not separable" (claims.json, public supply 8.2% of withdrawals).
- Statements from the Colorado Water Conservation Board and the Colorado River District: "not independently checkable" (attributed to a statement and an email to the Sun).
- Nevel quote: "not found in the PDF; the news release was not located." Wynne quote wording: "unconfirmed".
- cwcb.colorado.gov and the Colorado Water Plan page returned 403; Drought Monitor page returned no content (web limits, not warehouse gaps).
