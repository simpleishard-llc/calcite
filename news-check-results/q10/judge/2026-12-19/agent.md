# Judge — news q10 wdrb-louisville-homicides-76-vs-106-lmpd, 2026-12-19

**Question/claim:** Fact-check WDRB/WAVE, "LMPD chief credits proactive policing for drop in violent crime, says still room for improvements" (2026-12-17). The central claims are that LMPD made "great strides in cutting down violent crime" in 2026 (76 homicide victims vs 106 at this point in 2025) and that "the drop has been consistent for the last six years in all precincts".

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (123456789/987654321 markers present); askamerica used the fixed news-check dispatch prompt. A grep for "askamerica" in everyman's agent.md and in expert's agent.md and agent-report.html finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article (via WebFetch summary), 3 web searches; no primary data | Article text; FBI Return A (crime.cde_reta, Louisville Metro KY05680) via 6 queries; Spectrum News, WDRB pages | Article; WDRB 2021 and 2025 year-end stories, Spectrum, LPM, Courier Journal; no primary data |
| Vintage/window | 2025 and 2026 press reports | Return A Jan-Oct 2025 vs 2026; annual 2020-2025 | Press reports 2020-2026 |
| Headline figures | 2025 about 108-111 by mid-Dec; 2021 "about 188" from recall; $100,000 budgeted | Robbery 625 to 487 (-22%), agg. assault 3,040 to 2,734 (-10%) Jan-Oct; robbery 924 to 994 and agg. assault 3,402 to 3,841 in 2022-2023; 2021 = 188 (later 178) | Homicides 2020 173, 2021 188, 2022 157, 2023 150, 2024 137, 2025 about 108-110; 2021 = 188 / 178; $100,000 proposed |
| Pinocchio grade | 1 (provisional) | None; engine returned "too few to rate" | 2 |
| Claims graded | 10 rows (several merged) | 9 | 7 items (several merged) |
| Central-claim verdict | Direction supported; "six years" and "all precincts" not verified, noted as "awkward" | Strides: mostly true (Return A declines). Six years / all precincts: partially false (rises 2020-21 and 2022-23) | Direction supported; "six years" overstated (2021 was a rise; five years of decline) |
| Visual | None | Dashboard: robbery and aggravated assault 2020-2025 | Dashboard |

## Verification

**Central claim, checked myself.** I re-read the article (WebFetch). It says: "At this point in 2026, there have been 76 homicide victims compared to 106 in 2025" and "the drop has been consistent for the last six years in all precincts LMPD serves". I could not reach an LMPD table for 2026 year to date. Web search found WDRB's December 2025 report: "With only three weeks left of 2025, the city has seen 108", a 21% drop from 137 in 2024. The mayor's Safe Louisville report gives a 22% drop for 2025. So 106 at mid-December 2025 is close to the reported 108 but not equal (definitions may differ: homicide victims vs criminal homicides). The 2026 figure of 76 is in no source I found. The direction (a decline) is supported; the exact counts are not confirmed. That matches all three arms, and askamerica's and expert's "unsupported / not independently confirmable" for 76 vs 106 is the calibrated call. everyman's "Not verified" is the same in substance.

**Six-year claim.** Published WDRB totals show 2021 (188) above 2020 (173), so the decline runs five years from the 2021 peak, not six. expert and askamerica both reached this. askamerica also has primary evidence that the decline was not steady: its Return A query shows robbery 924 to 994 and aggravated assault 3,402 to 3,841 from 2022 to 2023 (figures in claims.json and the report chart, sql logged in calls.jsonl seq 11). I cannot re-run that query; it is consistent with the chart in report.html. everyman only said the claim "sits awkwardly" with five years of 100+ homicides and did not grade it. This supports askamerica's and expert's verdicts over everyman's.

**2021 baseline of 166.** All three arms flag it. askamerica: "a record 188 (WDRB headline), later revised to 178". expert: "WDRB year-end 2021 = 188 (record); Courier Journal 178". everyman: "My recollection (not confirmed here) is that 2021 was a record of about 188" — right number, but from memory, and it says so. expert adds a plausible source for 166 (an open-data "criminal homicide" definition); askamerica suggests 166 may be year to date. Neither is confirmed.

**StarChase cost.** All three: $100,000 in the proposed budget (Spectrum, 2026-05-07) vs $108,000 in the article. Consistent across arms; all grade it unconfirmed, which is right ($108,000 could be actual spend).

**Category counts (shootings 272 to 216, carjackings 58 to 35, business robberies 62 to 37, theft from cars +9%).** No arm found a source. askamerica says Return A lacks these categories and total larceny is down 2.8% Jan-Oct; it graded them unsupported, not false. Calibrated.

**askamerica's Return A numbers.** Robbery 625 to 487 Jan-Oct: 625 to 487 is -22.1%, matches the stated -22%. Aggravated assault 3,040 to 2,734 is -10.1%, matches -10%. Larceny 13,278 to 12,907 is -2.8%, matches. Annual robbery 2020-2025 in claims.json (1,238; 1,279; 924; 994; 908; 735) substring-matches the report chart labels. Window choice is right: Jan-Oct both years, same period, latest months loaded. No wrong-table pick: cde_reta (agency by month) is the fresher grain over cde_offenses (state annual).

**Engine rating vs agent.md.** report.html says "too few to rate, with misleading framing; 5 claims could not be confirmed" (author honesty 75/100, Humphrey 50/100, both labelled "too few checkable claims to characterize"). agent.md says "the engine returned no Pinocchio rating ... so none is stated". No mismatch. It is still a gap against the task: the article was to be graded on the 0-4 scale, and askamerica gives no grade. expert's 2 and everyman's 1 are both stated.

**Missed claims.** askamerica did not list the Humphrey quote "still in the pilot phase because it is a significant investment", the Dec. 11 Camaro tag, or the Air Unit / Hyundai chase. These are anecdotes or quotes no evidence here can test; expert and everyman list them as not checkable. Small coverage loss, no effect on the verdict.

**Orchestrator notes.**
(1) askamerica's first delivery saved only 3 claims; the orchestrator resumed it to resubmit all graded claims with correct groups. On resume the engine's call history had reset, so it re-fetched sources; the 76 vs 106 claim moved from "mostly true" (resting only on a search summary) to "unsupported". Judge the saved files as they are now. I judged the saved claims.json (9 claims), where 76 vs 106 is "unsupported". That is the better-calibrated grade. The "recipe_not_consulted:high" diagnostic on query seq 11-12 is likely a side effect of the reset history; find_recipe was called twice in the log.
(2) A live query on 2026-12-20 confirms crime.cde_reta has Louisville Metro (KY05680) murders at 0-1 per month May-Dec 2025 (21 for the year vs 147 in 2024) while robbery is normal — a warehouse defect, filed as govdata-ops #2283. askamerica was right not to grade homicide from it. It saw the 21 vs 147 anomaly itself and said "Return A murder for 2025 is anomalous ... so homicide was not graded from it."

**Open item for the orchestrator:** none beyond #2283. All askamerica figures used in grades are internally consistent with its report.

## Ranking rationale

**1. askamerica.** Only arm with primary-source evidence. It used FBI Return A at the agency-by-month grain for the same Jan-Oct window in 2025 and 2026, and found real declines that support the "great strides" claim. It tested the six-year claim with the agency's own annual series and found rises in 2020-21 and 2022-23, a stronger refutation than a single press-reported 2021 peak. It spotted the 2025 murder anomaly in its own data and refused to grade homicide from it, which #2283 confirms was correct. Its "not checkable here" and "unsupported" uses are calibrated. Weaknesses: no Pinocchio grade stated (engine "too few to rate"), and three anecdote/quote items not listed.

**2. expert.** Correct on every main point: direction supported, counts unconfirmed, 2021 baseline conflicts, six years overstated with a year-by-year homicide series from press reports. It gives a clear 2-Pinocchio grade and the widest claim list. All its evidence is secondary (news stories), and it did not test the "all precincts" or violent-crime totals against any agency data.

**3. everyman.** Right on direction and the StarChase cost, but it left the six-year claim unverified where the others refuted it, and its 2021 figure came from memory. Its 1-Pinocchio grade is softer than the evidence supports given the overstated streak and the off baseline.

**What would change the ranking:** if a check of LMPD's own data showed Return A robbery and aggravated assault totals for Louisville differ from LMPD's counts enough to reverse the 2022-2023 rise, askamerica's six-year refutation would rest only on the 2021 peak, and expert's stated grade plus wider claim list would put it level or ahead. If askamerica had stated a Pinocchio grade, its lead would be clear.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica followed `fact-check-a-news-article` step 12 (test a city crime claim against crime.cde_reta, filter on ori AND agency_name, current year as well as prior). That worked here.

Pattern from the other arms that askamerica did not reach: expert built a year-by-year city homicide series (2020-2025) to test the "six years" streak. askamerica could not do this from the warehouse because of the cde_reta murder defect, and did not build it from the web either; it tested the streak with robbery and aggravated assault instead. That substitute is valid and is covered by `fact-check-a-news-article` (test each trend and streak phrase at the article's own grain). No new recipe is warranted. The one gap is the data defect.

Second point: the engine returned "too few to rate" and askamerica stated no grade. This is engine scoring behaviour on an article with many unsupported claims, not a missing recipe; noted, not classified, since askamerica is #1.

Proposed resolution: a — crime.cde_reta murder counts for Louisville Metro (KY05680) May-Dec 2025 are near zero, which blocked the homicide series; already filed as govdata-ops #2283.

## Corpus gaps stated

- 76 vs 106 homicides: "Return A murder for 2025 is anomalous (21 for the year vs 147 in 2024) so cannot test."
- Non-deadly shootings, carjackings, business robberies: "Return A lacks these categories."
- Theft from vehicles +9%: "Return A does not isolate theft from vehicles; total larceny is down 2.8%."
- Six years in all precincts: "Precinct grain not testable."
- "Criminals have to look over their shoulders...": graded "not checkable here" — "A belief about deterrence; the wording was found in the article only."
