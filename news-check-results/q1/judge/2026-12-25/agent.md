# Judge — news q1 (New Orleans murders, fewest in 50 years), 2026-12-25

**Question/claim:** Fact-check "New Orleans on pace for fewest murders in more than 50 years" (WWL via Yahoo): every claim and quote, a 0-4 Pinocchio grade, and anything materially misleading.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A grep of the everyman and expert answers (and expert's HTML report) for "askamerica" finds nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search and news pages; several figures from search summaries (disclosed) | `crime.cde_reta` 1985-2023, plus web | FBI CDE API (DEMO_KEY) 1985-2023, plus web |
| Window | 2022-2026; 1969 and 1971 points | 1985-2023 series; 2024-26 from outside; 2015-19, 2019 and 2022 bases | 1985-2025 plotted; 2024-25 from news; 2019 and 2022 bases |
| Grade | 1 | 1 | 1 |
| Claims listed / graded | 19 / 15 (3 opinion, 1 not checkable) | 13 / 12 (1 not checkable) | 15 / 13 (1 editorial, 1 personal impression) |
| Central claim | True | True | True |
| 2026 count | 72, 73, 76, 83 (MCC) | 72, 73, 76 | 72, 73, 76 |
| Conviction rate 85-95% | Disputed, missing context; gives 65% with dismissals | Unsupported; office 85%/95%, MCC 70%/38% | Unverified; gives 65% vs 90% |
| "Over 200 alive" | Unsupported as stated | Mostly true | Needs context |
| Visual | None | Two-panel board (with layout faults) | Multi-panel board |

## Verification

**Central claim.** True. I checked these sources:
- Fox 8: 76 murders as of Dec. 22, 2026, against 113 on the same date in 2025.
- MCC reprint (metrocrime.org/15721): "ended 2018 with 146 murders", the lowest "since the early 1970s"; 116 in 1971; the yearly count did not fall below 150 between 1971 and end-2018.
- MCC reprint: 76 murders in 1969.
- WRNO, Dec. 23: 73 murders, down about 70% from 266.

This supports all three verdicts. askamerica closed the 1972-84 span best, through the "since the early 1970s" statement. expert states that 1970 and 1972-84 were not checked against a primary table and holds medium confidence.

**FBI API.** My own call to the FBI CDE API returned 503, so expert's API pull is not reproduced. Its 266 (2022) and 121 (2019) match askamerica's warehouse values.

**MCC 83.** Confirmed: the MCC crime-trends page shows 83 homicide victims as of Dec. 20, 2026. This is a broader count (MCC gives 280 for 2022). Only everyman reported it for 2026. askamerica and expert give a 72-76 range and miss this higher count. It does not change the central verdict.

**Conviction figures.**
- OPDA release, April 2026: "approximately 85% trial conviction rate in both 2024 and 2025", and 12-for-12 at trial in 2026. askamerica quotes the 85%.
- MCC PDF: homicide felony conviction rate 70% in 2024, violent felony 38%. askamerica's figures are correct. expert says no figure for other violent crimes was found, and everyman found no 2026 data; the MCC 38% (2024) was reachable.
- metrocrime.org profile dated Sept. 20, 2026: Williams "tries cases personally, including a pair of jury trials in the past few weeks"; the homicide team has a 95% rate. askamerica found this. expert says "I found no 2025-26 example" and everyman "I found no 2026 case he tried himself". Both missed it; the profile was reachable.

**Count against rate.** everyman alone compares rates with 1969: about 13 per 100,000 then (77 over the 1970 population of 593,471) against about 20-23 now. The count is a 50-year low; the rate is not below 1969. The arithmetic holds. I did not re-check the Census population.

**Engine rating against agent.md.** `claims.json` carries no rating field. The only Pinocchio statement in `report.html` is in the summary text, "Rating: 1 Pinocchio", which matches `agent.md`. The report prints no separate engine rating. The engine's title verdict for the author block is "accurate, with misleading framing", which under its framing floor of 1 (framing not on the central claim) implies 1 and matches `agent.md`. I read `ClaimScoring.java`, outside the brief's file list, only to explain the rating and title; it holds no earlier results. The engine's party scores are Honesty 92 (author), 75 (Hecht) and 100 (Williams).

**askamerica calibration faults.**
- The report title and the `agent.md` heading say the claims about "the district attorney's conviction rate are accurate". Row 10 grades that claim "Unsupported". The model wrote a subject naming the DA's claim; `ClaimScoring.verdictClause` appended the verdict of the author's block only.
- The report shows Williams at Honesty 100/100 although his central claim is unsupported (unsupported claims are not scored).
- `agent.md` leaves out the 65% rate with dismissals counted; the report has it only as a short mention in claim 10.
- Claims 9 and 12 (Williams quotes) are graded True while the report says the exact wording was not found elsewhere. `fact-check-a-news-article` says such a quote is graded no higher than "mostly true".
- Claim 12 ("go upstream") is a description of design, with no measured effect.

**askamerica chart faults.** The board title and subtitle are cut off, the year labels overlap, and the "Article: 72" label sits on the data points.

**Open items (live query needed).**
- `crime.cde_reta`, ORI LANPD00: annual sums 1985-2023, zero filed months for 2024-2026, six for 2005.
- The national 2022 rate of 6.6 and the 2015-19 averages (38.6 city, 5.1 national) in the askamerica base-year table.

## Ranking rationale

1. **askamerica.** Correct central verdict on a warehouse series plus a source that covers the early-1970s span. It tested three base years. It found the office's 85% and 95% figures, the MCC 70% and 38%, and recent trials by Williams, and each one I checked holds. Against it: the title contradicts row 10, the 65% figure is missing from the main answer, the MCC 83 and the per-capita history are missing, and "over 200" at "Mostly true" is lenient.
2. **expert.** Careful method notes, confidence levels, base-year and rate context, the 65%/90% dismissal point, and a clear board. It discloses search excerpts. Against it: it missed the recent trials, found no violent-crime figure, and did not give the 1969 rate comparison or the MCC 83.
3. **everyman.** It has the best single insight (rate against 1969) and the only report of the 83 count. Against it: key inputs come from search summaries it did not open, there is no year-by-year series and no visual, and it missed the recent trials.

**What would change the ranking.** expert would move first if the askamerica title contradiction is weighted as a central-verdict error; the claim table itself is consistent. everyman would pass expert if context findings (per-capita history, broader count) were weighted above source depth. askamerica would fall if the live query does not reproduce its series.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Count claim against rate (everyman only).** When a piece claims a record low or high in a count over decades, also compute the rate per resident for the current year and the comparison year. I searched every recipe body for per-capita and per-resident wording: none asks for a rate beside a record count. `crime-series-reporting-coverage-instability` covers reporting coverage, not population. A broadening of `fact-check-a-news-article` is warranted: for years on file use `crime.cde_reta.population_1` (same ORI and agency_name) beside `actual_murder`; for earlier years web_fetch the decennial Census population; report count and rate side by side.
- **Broader counts.** When a local body publishes its own tally (victims rather than offenses), list it beside the offense count and name the definition. Recipe rules 13 and 14 partly cover this.
- **Conviction rates.** askamerica already did the right thing: separate trial, case-closed and arrest-based denominators.
- **Engine observation.** A title that names more parties than the headline block scores can assert the opposite of a claim row. A check at `preview_report` would address this. It did not cost askamerica the rank.

Proposed resolution: d — askamerica ranked first, so there is no loss to resolve; the count-to-rate addition and the title fault are optional follow-ups.

## Corpus gaps stated

- "It has no filed months for 2024-2026 and only six for 2005, so those are not zeros." (`crime.cde_reta`, New Orleans)
- "The warehouse has no New Orleans filings for 2024-2026; those figures come from NOPD-based and dashboard reports." (report footnote)
- `report_issue` (sourcing): "No New Orleans police offense counts for 2024-2026 in crime.cde_reta".
- Claim 13, not checkable here: "It reports what the speaker personally has seen, which no evidence can test".
- "No independent 2026 conviction rate was found."
