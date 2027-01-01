# Judge — news q1, 2027-01-01

**Question/claim:** Fact-check "Maine solar development plummets to 7-year low" (Maine Public via NHPR, Dec. 26, 2026), https://www.nhpr.org/2026-12-26/maine-solar-development-plummets-to-7-year-low. Grade every claim and quote, and give a 0-4 Pinocchio rating.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A search for "askamerica" in the everyman and expert answers returns nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 21, plus 6 quote rows | 35 | 21, plus 10 quote rows |
| Central claim: steep fall | True for community and utility-scale | Mostly true | Mostly true |
| "7-year low" | Supported for large arrays; headline too broad | Unsupported; "EIA does not confirm the ranking" | Supported, resting on its own 2025 estimate |
| Main data | EIA annual capacity series and Table 6.2.B | EIA Table 6.2.B in yearly editions; warehouse EIA-860 | EIA generator roster, Table 6.2.B, Power Advisory |
| Window | 2019 to Oct. 2026 | 2019 to 12 months ending Oct. 2026 | 2019 to Oct. 2026 |
| 2025 large-array additions | 127 MW | 41.9 MW | 37 MW (EIA, 1 MW and up); about 67 MW (estimate) |
| 2026 large-array additions | about 17 MW since January | 43.0 MW over 12 months | 1 MW by online date; 43 MW over 12 months |
| Says the fall began in 2025 | No | Yes | Yes |
| Finds the Dec. 31, 2024 deadline | No | Yes | Yes |
| Visual | None; one table | One bar chart with three tiles | Four-panel board |

## Verification

**Central claim.** I read EIA's own files.

- Table 6.2.B, October 2026: utility-scale 972.8 MW against 929.8 a year earlier (+43.0). Small-scale 1,031.1 against 933.7 (+97.4). All three arms quote these correctly.
- EIA's annual state capacity workbook, Maine solar, summer MW: 5.6 (2019), 64.9, 201.3, 297.8, 481.0, 829.2 (2024), 955.8 (2025). Everyman's table matches it exactly.
- On that series 2025 added 126.6 MW and January to October 2026 added 17.0 MW. That makes 2026 the lowest year since 2019 so far. It supports the headline for large arrays, with two months and final revisions to come.

**askamerica's "2025 (42 MW) was about the same" does not hold on final data.**

- The February 2026 edition gives 871.1 MW for December 2025 and 829.2 for December 2024. The difference is 41.9, so the number is quoted correctly.
- EIA later revised December 2025 to 955.8. The preliminary 2025 value was 85 MW short.
- askamerica set this preliminary flow beside a 12-month figure measured on revised data.
- Its "12 months to October 2026" also contains November and December 2025. From 929.8 to 955.8 is 26 of the 43 MW. So 60% of its "latest" figure falls in 2025, the year it is compared with.
- It notes that latest-year values are preliminary. It does not say that this could change the ranking.

**Limit on the other side.** The 126.6 MW also includes plants reported late. By online date, expert's roster gives 37.0 MW for 2025 and askamerica's warehouse query gives 35.0 MW. Expert's roster gives 1.0 MW for January to October 2026. Both methods put 2026 below 2025, but 2026 will be revised up. The state's own series is still the only direct test. No arm could open it (HTTP 403).

**expert's 2025 estimate.** Power Advisory's page says installations "fell from a record 444 MW-ac in 2024 to just 47 MW-ac in 2025". The quote is accurate. Adding the 20 MW Mousam River plant gives about 67 MW. This matches the article's scope better, because state counts can include arrays under 1 MW. It mixes sources, and expert says so. Expert also prints the EIA figure (37 MW) that goes against its own conclusion.

**The 2024 deadline.** 35-A MRSA 3209-A sets Dec. 31, 2024 for projects over 2 and up to 5 MW (subsection 7) and for 1 to 2 MW (subsection 9). askamerica's "1-5 MW" is the more complete statement. Expert's "2-5 MW" is correct but partial. Everyman missed it.

**Small-scale market.** askamerica alone shows small-scale additions falling from 318 MW in 2024 to 97 MW, which weakens the article's line that the rooftop market is still strong. Everyman says "Total solar is still growing" and does not say that yearly growth is far below 2024. Expert does compare 140 MW with 653 MW for all solar, but gives no small-scale trend.

**Claims missed or graded loosely.**

- everyman: no check of whether the Jay project may be the largest in the state. No 2025 timing point, although its own table shows the drop.
- askamerica: the cabinet title was listed as not graded. "Even then, Revision has had to lay off staff" is graded true although the only layoffs found came before the lease program. Its own note says the timing is unconfirmed, so "true" is generous. The answer does not say that the successor-program design was due Sept. 30, 2026; that date is only in `claims.json`.
- expert: grades 40 MW "not checkable here" while printing the 43 MW EIA figure that roughly matches it. Several policy sources were search excerpts, and it labels them.

**Engine rating against stated grade.** `report.html` says "One Pinocchio (of four)", with author honesty 75/100 after the central-claim cap. `agent.md` says "1 Pinocchio". No mismatch. Verdicts in `claims.json`: 14 true, 10 mostly true, 5 unsupported, 6 not checkable.

**Fabrication check.** I found no invented figures among the headline numbers checked.

**Open items for a live query.** The warehouse figures (360.9 MW in 2024, 35.0 in 2025, 162 of 172 generators at 5 MW or less, a 250 MW project planned for 2029) cannot be re-run here. They are close to expert's roster counts.

## Ranking rationale

1. **expert.** It has the right verdict on the headline, at the article's own scope, and it says what that verdict rests on. It found the one independent 2025 figure for community solar. It names the 2024 deadline, the 2025 collapse, the passed federal construction cutoff and the successor plan's passed Sept. 30 due date. It states what would break the headline.
2. **askamerica.** It has the widest coverage and the best direct reading of statutes and IRS text. It found the 2024 deadline, the 2025 timing and the small-scale decline. It falls short on the headline. It told readers that EIA "does not bear that out", using a preliminary 2025 value and an overlapping window. EIA's final series points the other way.
3. **everyman.** Its EIA series is the cleanest test of the headline, and its verdict there is right. It then misses the two facts that matter most for context: the fall came in 2025, and 2024 was a deadline year. Several rulings rest on search summaries. It has no chart.

The gap between second and third is small. Everyman is better on the headline; askamerica is better on timing, policy text and coverage.

**What would change the ranking.** A state series with any year from 2020 to 2025 at or below 40 MW would make askamerica's caution right and put it first. If askamerica had used final 2025 data and a January to October window, it would have competed for first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Everyman did something askamerica did not: it built the yearly series from EIA's final annual capacity file and kept 2026 as its own period. This pattern matters most here.
- Expert matched the article's scope with an industry count of community solar. That is a web source and is secondary for the warehouse.
- The existing recipe is `fact-check-record-rank-and-trend-claims`. askamerica was served it. Steps 1 and 3 cover same-period comparison and step 12 covers preliminary values. No step covers yearly flows taken as differences of a stock, or a trailing window that overlaps the year it is ranked against.
- Broaden that recipe with a process step:
  - When a rank is tested on additions computed from a capacity or stock series, take every year-end level from the latest final release. Do not mix in a level from an edition marked preliminary.
  - Do not rank a trailing 12-month figure against a calendar year it overlaps. Compare the year to date with the same months, or show the overlap.
  - For power plants, also count by online date: `energy.eia_power_plants`, one `report_year` (the latest), filtered on `state_abbr` and `energy_source_1`, summing `nameplate_capacity_mw` by `operating_year`. Say that it covers generators of 1 MW and up, and that recent years are reported late.
  - Use `energy.eia_capacity_changes` at one `snapshot_year` for planned units.
  - If the two methods disagree on the rank, report both and name the cause before writing that the agency's data does not bear the rank out.
- Cause class: (b). The final series was public and the recipe was already in use, but it lacks this step.

Proposed resolution: b — broaden `fact-check-record-rank-and-trend-claims` so that ranks on yearly additions use final-release levels, avoid trailing windows that overlap the compared year, and are cross-checked by `operating_year` in `energy.eia_power_plants`.

## Corpus gaps stated

- 2026 generators: "EIA-860 carries data through 2025 only"; "the EIA annual generator file ends in 2025."
- Table 6.2.B capacity series: "web, not warehouse".
- Almost 140 solar farms in 2024: unsupported. "DOER returned 403; warehouse counts 68 generators of 1 MW and up, a different unit".
- About 30 arrays in 2026: unsupported. "No project count found".
- Nearly 2,800 rooftop installations: unsupported. "DOER 403; only syndicated copies repeat it".
- "7-year low": unsupported. "DOER series unreadable; EIA does not confirm the ranking".
- ReVision smaller than in 2024: unsupported. "No current headcount found".
- Community solar label: "EIA has no 'community' label".
- Graded "not checkable" as opinion or forecast, not as data gaps: claims 10, 16, 23, 32, 33 and 34.
