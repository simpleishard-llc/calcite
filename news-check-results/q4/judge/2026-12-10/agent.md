# Judge — news q4 wisevoter-sanders-airline-concentration, 2026-12-10

**Question/claim:** Sen. Bernie Sanders says American, Delta, Southwest and United account for 75 percent of US domestic traffic, and urges the incoming Democratic Congress to question airline CEOs.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers (agent.md and expert agent-report.html) for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; BTS market share (search snippets), OAG seats | Warehouse `transport.t100_segments` (2025, service_class F) plus Reuters wire text via WHBL | BTS Transtats market share via search summary; Reuters via investing.com |
| Window | Feb 2025-Jan 2026 (BTS); Dec 2026 OAG | Calendar 2025 | Feb 2025-Jan 2026 |
| 75% check | About 69% (BTS); "not supported as stated" | 64.6% passengers, 68.8% passenger-miles, 76.2% with regional partners | 68.9% (RPM); "overstated" |
| Overall grade | 2 Pinocchios (provisional) | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 6 listed (2 supported, 1 not supported, 3 not checkable or unverified) | 5 in claims.json (1 true, 4 mostly true) | 6 rows (3 verified, 1 overstated, 1 minor, 1 not checkable) |
| Central-claim verdict | Event "not checkable": found no Sanders statement; 75% not supported | Quote verbatim from Reuters; 75% mostly true, basis unstated, holds only with regional partners | Quotes match Reuters; 75% overstated by about 6 points, uncaveated |
| Visual | None | dashboard.png, 4-bar chart by measure | agent-dashboard.png |

## Verification

Central claim, primary check. I fetched the Reuters text (WHBL copy). It quotes Sanders: "American, Delta, Southwest, and United account for 75% of US domestic traffic." It also says he is the first lawmaker to call for tough oversight when Democrats take control in January. So the event and quote are real, and the article is a rewrite of that Reuters story. Reuters adds context the Wisevoter piece lacks: the Blumenthal and Markey bill, more than 18,000 cancellations after the FAA outage, and "nearly one in four" passengers delayed or cancelled in 2024. Reuters also labels him "D-Vt."; he is an independent who caucuses with Democrats.

The 75% figure. BTS Transtats domestic market share, Feb 2025-Jan 2026: Delta 17.8, American 17.4, Southwest 17.0, United 16.7, sum 68.9. A secondary source says these are revenue passenger-mile shares; I did not confirm the metric on the BTS site. Both everyman (about 69%) and expert (68.9%) match this sum. askamerica's warehouse passenger-miles figure, 68.8%, matches it within 0.1 point. askamerica's 64.6% on passengers is a different measure and cannot be checked without a live query (open item for the orchestrator: rerun the passenger share on `transport.t100_segments`, year 2025, service_class F). The 76.2% with regional partners rests on askamerica's own partner list (OO, YX, 9E, MQ, G7, YV, OH, QX, CP), which it labels approximate.

Which verdict the evidence supports. Sanders did make the statement, so everyman's "NOT CHECKABLE HERE" on the central event is wrong: its search missed the Reuters story that expert and askamerica both found. The 75% figure is high on direct-carrier passengers and RPM (65-69%), and reachable only with partners counted. That supports "overstated, basis unstated". expert says "overstated" and 1 Pinocchio. askamerica says "mostly true" with the flaw named (basis unstated, about 65% direct). Its "mostly true" label is a little generous given a 6 to 10 point gap on the standard measures, but its text discloses the gap and the partner basis.

Grade consistency for askamerica. report.html (engine rating) says 1 Pinocchio; agent.md says 1 Pinocchio. No mismatch. The engine also shows Honesty 75/100 for the author and flags citejacking on claim 4 (the repeated 75% figure resting on narrower evidence).

Coverage. askamerica and expert both caught the Reuters uncredited rewrite and the "Vermont Democrat" imprecision. askamerica also caught the omitted Reuters context (bill, 18,000 cancellations); I checked the Reuters text and those items are real, and the Wisevoter text as reported in the summaries does not include them (neither arm saw verbatim Wisevoter text beyond what was fetched; askamerica says its fetch worked). expert flagged hearing status as not checkable, a calibrated use. everyman graded sidebar headlines as "not verified" claims, which are not claims of the article, and missed Reuters.

Vintage and table choice. T-100 segments for 2025 is the right table; the 12-month BTS window ending Jan 2026 is slightly fresher, but the warehouse has no fresher domestic-share table that I can see. The `describe_table` call returned a history_floor caution and the query returned a coverage_declaration_stale info note; askamerica did not mention either, which is a small gap, not a number error.

## Ranking rationale

1. askamerica. Found the primary (Reuters), confirmed the event and quote, and tested the 75% figure against warehouse data on three measures with the SQL logged. Its three numbers bracket the claim and explain when it holds. Weakness: "mostly true" label is soft, and the partner list is its own.
2. expert. Correct central verdict (event real, 75% overstated, 1 Pinocchio) with a BTS figure that matches the primary table. Weakness: BTS numbers came from search summaries, not a download (it says so, confidence medium); only one measure; no omitted-context finding.
3. everyman. Missed the Reuters source, so it declared the central event not checkable and gave 2 Pinocchios on a premise that is false. Its 69% figure is right. It did flag the missing metric. Net: wrong on the central event.

What would change the ranking: a live query showing the 64.6% passenger share is wrong would pull askamerica down to level with or below expert. If the BTS metric turns out to be passengers rather than RPM, expert's and everyman's figures would need a recheck.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` was served (calls.jsonl seq 2) and covers the method. askamerica went further than the unaided arms by pulling the primary wire text and testing the metric choice. Nothing in everyman or expert is worth teaching that askamerica did not already do. One small point: when a claim's metric is unstated, the recipe could ask for a rating that reflects the gap across measures (here 65% to 69%) rather than "mostly true" when only a partner-inclusive measure reaches the figure. That is a grading-calibration tweak to the existing recipe, not a new one.

askamerica is #1, so no cause classification is needed beyond the line below.

Proposed resolution: d — askamerica ranked first; no actionable cause, only an optional calibration note on the existing fact-check-a-news-article recipe.

## Corpus gaps stated

none. (askamerica graded no claim "not checkable here" and stated no table or coverage gap. It used transport.t100_segments directly. Its `describe_table` returned a history_floor caution and its query a coverage_declaration_stale info note; it said nothing about either.)
