# Judge — news q8, 2026-12-26

**Question/claim:** Fact-check KLAS/Yahoo, "Las Vegas police investigate nearly 100 murders in 2026, an increase over 2025" (https://www.yahoo.com/news/articles/las-vegas-police-investigate-nearly-195449713.html).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search for "askamerica" in the everyman answer, the expert answer and the expert report found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Main data | KSNV, search text of RJ/AP and legislative minutes | LVMPD Murder Stat Sheet, Statistical Activity Report, logs, annual report; FBI Return A; article chart data; CCJ | LVMPD open data, FBI CDE API, RJ and KLAS archive copies, KSNV, CCJ, CDC, article chart data |
| Window | Dec. 20 as stated; no independent year-to-date series | Dec. 20 year to date; warehouse through Sept. 2026 | Dec. 20 year to date; FBI through Sept. 2026 |
| Grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios (says 3 is arguable) |
| Claims graded | 18 | 20 (19 author claims, 1 fidelity) | 20 |
| Central claim (homicides up) | True; 97 not confirmed against LVMPD | True; 97 vs 87 confirmed on Metro's sheet | True in direction; 97 unconfirmed |
| 2019 to 2020 | False (87 to 102) | False (90 to 108; FBI 85 to 100) | False (90 to 108; FBI 85 to 100) |
| Fraud +25.6% | False (11.7%) | False (11.7%), and traced 25.6% to a subcategory row | False (11.7%; open data 9.8%) |
| Visual | none | chart and report | dashboard and report |

askamerica rating: the report says 2 Pinocchios and agent.md says 2. They match. The report headline is stronger than the body. It calls the claims "biased and partly false" and shows "Bias +50/100 — biased". The body finds that the headline holds and lists several errors as neutral. agent.md does not explain the word "biased". The report also notes "Citejacking: #9", which agent.md does not mention.

## Verification

**Central claim.** KSNV, Dec. 3 (fetched by me): "91 homicides" this year against "79" at the same point last year, and 90 for all of 2019. Search results give 90 as the 2025 full-year total. So 2026 had passed all of 2025 by early December. This supports the "True" verdict in all three arms. lvmpd.com returned 403 to my fetches, so I did not read 97 or 87 on Metro's sheet. askamerica's connector fetch did read it, according to its own log and quotes.

**Open-data count (run by me).** LVMPD's public crime layer (`Weekly_Public_Crimes`), offense records by report date, Jan. 1 to Dec. 20:

| | 2025 | 2026 | change |
|---|---|---|---|
| Murder and nonnegligent manslaughter | 85 | 89 | +4.7% |
| Justifiable homicide (separate) | 22 | 6 | |
| Person | 32,904 | 32,686 | -0.7% |
| Property | 59,784 | 52,425 | -12.3% |
| Motor vehicle theft | 8,635 | 5,689 | -34.1% |
| Fraud offenses | 4,802 | 5,272 | +9.8% |

This reproduces expert's figures. It supports the direction of the central claim and the "True" verdict. It does not confirm 97 or 87, and its homicide rise (+4.7%) is well below the story's +11.5%. It is a different basis from the Murder Stat Sheet. Only expert reported this gap.

**2019 to 2020.** KSNV's year list (fetched) gives 87 in 2019 and 102 in 2020. Every series found shows a rise, so "False" is right in all three arms. A Review-Journal search result gives 109 cases for Metro in 2019, on the paper's own count, which includes police shootings and justifiable killings. This supports everyman's account: the article paired 109 from one counting method with 102 from another. askamerica wrote "We did not establish where 109 and 102 came from". expert said it found no source for them.

**National 30%.** askamerica graded the CCJ 30% claim plain "True" as a fidelity claim. everyman and expert both noted that CCJ's 2020 figure came from 34 cities, not the nation. askamerica missed that caveat.

**Fraud.** 5,065 / 4,535 = 1.117. askamerica's 25.6% row is consistent: 1,769 / 1,409 = 1.2555.

**Other askamerica sums.** 36,105 / 36,470 = -1.0%. 52,101 / 59,495 = -12.4%. 6,122 / 6,756 = -9.4%. All are correct.

**Arrests.** Only askamerica found that +1.9% is arrests for crimes against a person and that all arrests fell 0.3%. expert graded this "not checkable here" and everyman did too. Both were honest about the blocked report.

**Chart.** askamerica and expert read the chart data. askamerica graded the 87 bar "False" as a part-year value beside full years. expert raised the same mismatch as "needs context". everyman did not get the chart, so it missed the bar. It did catch that 87 is a year-to-date count against a full year of 90.

**Person crimes as "violent crimes".** askamerica and expert caught it. everyman did not.

**Unverified items (not fabrication findings).**
- askamerica says the current stat sheet totals 96 homicides for 2025. No other arm reports 96, and every other source I saw says 90. askamerica also uses it to say "the margin over the current full-year count is one". 96 would mean 9 murders in the last 11 days of 2025, against 3 if the total is 90. Treat 96 as unconfirmed.
- askamerica's warehouse values (Jan.-Sept. murders 65 and 79; 2019 85 and 2020 100; vehicle theft 6,741 and 4,567) need a live query on crime.cde_reta. expert's FBI figures of 85, 100 and 79 agree with three of them.
- askamerica's Metro log values of 90 and 108 could not be re-read (403). expert has the same pair from the Review-Journal.

**Vintage and table.** No stale or wrong-table pick. FBI Return A was used only as a cross-check, and its lag was stated.

## Ranking rationale

1. **askamerica.** It read Metro's own documents, so it could settle 97, 87, the fraud counts, the person and property totals and the auto-theft window. The other two left some or all of these unconfirmed or unchecked. It also found the source of 25.6% and the arrest scope error. Weak points: the CCJ caveat, the unexplained 96, the "biased" headline, no source for 109/102, and a short answer that puts little of the source detail in agent.md.
2. **expert.** Twenty claims, the chart, the person-crime definition, the national 2026 contrast, and an open-data series that checks the Dec. 20 percentages independently, with its counting basis stated. It reached no primary LVMPD report, so 97, the fraud counts and arrests stay open. It missed the Review-Journal 109 figure.
3. **everyman.** The verdicts are sound and its account of 109 is the best of the three. It caught the 87 baseline problem but not the chart bar. It also missed the "violent crimes" wording, and could not check six items. It gives 2019 as both 87 and "about 87-90".

**What would change the ranking.** If Metro's documents did not show the values askamerica quotes (97, 87, the fraud rows, the arrest rows), expert would move to first. If everyman had read the chart and LVMPD's figures, it could pass expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- `fact-check-a-news-article` covers part-year figures set beside full totals, and askamerica applied that.
- `year-to-date-traffic-deaths-need-the-agency-sheet` states the agency-sheet pattern for traffic deaths. askamerica applied the same pattern to homicides without it.
- Broaden `fact-check-a-news-article`. It has a same-population check for repeated differences, but I found no step for tracing each half of a mismatched pair. everyman reached this; askamerica searched the Review-Journal and Washington Times pages for 109 and 102 and did not resolve it. Method: when a quoted pair matches no single series, search for each value separately. Then check whether the two come from different counting methods (an outlet's case tally against an agency's murder count, including or excluding police shootings and justifiable killings). Warehouse side: compare against `crime.cde_reta` for the agency ORI, reading `actual_murder` and `actual_manslaughter` separately, and state that justifiable killings are a different basis.
- expert's offense-level open-data check is a web method. No recipe is needed for it.

askamerica is first, so this is an improvement and not the cause of a loss.

Proposed resolution: b — add to `fact-check-a-news-article` a step that searches each value of a mismatched pair separately and checks their counting methods.

## Corpus gaps stated

- "AskAmerica warehouse (FBI Return A, monthly filings through September 2026): it cannot test the Dec. 20 counts."

No "no table" or "not in the warehouse" statement, and no claim graded "not checkable here".
