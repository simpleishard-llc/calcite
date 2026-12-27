# Judge — news q3, 2026-12-27

**Question/claim:** Fact-check of "California may follow Utah's lead" (Salt Lake Tribune reprint of the New York Times, 2026-12-20). Central claim: in 2024 more than a third of US road deaths involved a drunk driver, 34% in California, and Utah's fatal crash rate fell nearly 20% after it adopted a .05 limit.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.

A search of the everyman and expert answers for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 35 entries (2 lede figures plus 33 table rows), several "not checkable" | 38 entries, 25 graded, 13 not checkable | 41 entries, 31 graded, 10 not checkable |
| National "more than a third" | False (30%) | Mostly false (30%) | False / misleading (30%) |
| California 34% | True, 4 points above US | True, "ties about 9th" | True, "11th of 51" |
| Utah nearly 20% | True, missing context | True, with caveats in the framing section | True, missing context |
| Data | NTSB/NHTSA summaries, SafeTREC, studies, search excerpts | NHTSA publications, warehouse FARS and ACS, studies, WHO, RIPA | NHTSA, FARS person files 2014-2024, FHWA VM-2 miles, studies, WHO, RIPA |
| Window for Utah | 2016-19, then deaths 2018-2021 | 2016-19, chart of all-cause deaths 2014-2024 | 2016-19, 2016-24, multi-year averages, against rest of US |
| Visual | none | two-panel board | six-panel board |

## Verification

**National figure.** A web search result for NHTSA DOT HS 813 815 gives 11,904 alcohol-impaired deaths, 30% of 39,254 in 2024. The NHTSA PDF returned 403, but the DOT library record (rosap.ntl.bts.gov/view/dot/92320) states the same 11,904, 30% and 39,254. All three arms are right to reject "more than a third". The any-alcohol share (about 35%) does exceed a third, and all three say so.

**California.** The same search gives 1,311 of 3,876, 34%. All three match.

**Utah 19.8% and 5.6%.** The NTSB release NR20220211 gives 19.8% for Utah and 5.6% for the rest of the US. All three arms match. So the central claim's national share is false, California's 34% is right, and the Utah figure is accurate but needs its comparison. This supports every arm's verdict on the lede.

**Six-state study.** I opened the Li et al. paper (PMC13271174). The 2016 against 2019 differences are significant. The longer-window check (2013-16 against 2019, 2021-23) says "these reductions were not statistically significant". This supports expert and everyman. askamerica grades the claim "True". I searched its `agent.md`, `report.html` and `claims.json` and found no mention of the longer window, although its log shows it fetched this paper (first 9,000 characters; I cannot tell if the passage was inside them).

**California rank.** askamerica says "ties for about ninth highest". expert says 11th of 51. A search summary shows other states also at 34%, so a tie on rounded shares and a single rank on unrounded shares are probably consistent. I could not open the state table. Open item: rank of California's 2024 alcohol-impaired share among 50 states and DC.

**"California was no outlier".** This sits next to the central claim and the arms split. askamerica grades it "mostly true". expert grades it false or misleading, because it is measured against a wrong national figure. everyman says it hides that California is 4 points worse. expert's reading is the stronger one: the sentence rests on the "more than a third" error.

**Warehouse numbers.** askamerica cites 39,254 FARS deaths, which matches NHTSA. Its ACS 2023 Hispanic share of 39.8% differs from the 35.92% RIPA baseline that it also prints. It shows both. I cannot query the warehouse.

**Photo caption (.08 in "few places").** askamerica: partially false (about 43 countries at .06-.08). expert: mostly true (38 of 194 at .08). everyman did not grade it. The two counts use different bands. The verdict is a judgement on the word "few". askamerica's "partially false" is defensible but harsh for a share of about one in five to three in ten.

**askamerica rating match.** `report.html` shows 1 Pinocchio and `agent.md` states 1 Pinocchio. No mismatch. The report also prints "Honesty 89/100" and "Bias +75/100 — very biased", and the `agent.md` headline reads "very biased and mostly accurate". It rests on five author shortfalls: the lede figure, the headline wording, "no outlier", the photo caption and the sentence on lawmakers' reluctance. Only the first is a clear error. The body of the answer gives no evidence of bias of that size. It contradicts a 1 Pinocchio grade and is the worst defect in that answer.

**"Not checkable".** All three keep private interview and email quotes ungraded. Most interview and email quotes are left ungraded. Exceptions: askamerica (#22) and expert (#27) grade AAA's emailed position "true" on the strength of a separate AAA statement, which is fair for the position but not the email. askamerica (#33) grades Hernandez's view that some people can still drive at .05 "unsupported"; expert treats it as opinion. That is an opinion from an interview, and grading it is a weaker call. everyman marks Menjivar's motivation "Supported" from separate coverage; askamerica leaves it not checkable.

**Fabrication.** I found no invented figure in any arm.

## Ranking rationale

**1. expert.** The central verdict is right and reproduced from FARS person files. It gives the fullest test of the Utah claim: the rest-of-US fall, later years per vehicle mile, the choice of endpoint years, the study's non-significant longer window and the Scotland counter-case. It also states what cuts the other way (Utah's all-cause rate fell 14% while the rest of the US was flat). Coverage is the widest, at 41 entries. Its weaknesses: several identity checks rest on search summaries, and 2 Pinocchios is a judgement it admits is arguable.

**2. askamerica.** Correct central verdict. It covers more of the piece than everyman, including the photo caption and nearly every quote, and reads more primary documents. It names the Portillo (2024) study, which neither other arm names (expert cites a preprint that found no effect). Against it: it misses the non-significant longer window, its text and claim reasons do not discuss Utah deaths after 2019 (the chart shows them, without a comparison group), it grades "no outlier" mostly true, and it prints the "very biased" label.

**3. everyman.** Correct central verdict and plain writing. It catches both the longer-window result and the rise in Utah deaths to 77 in 2021, which askamerica misses on the Utah leg. It is third because it leans on search excerpts and partner summaries for key figures where askamerica opened more of the primary documents, it skips the caption, and it covers less of the piece. The gap to askamerica is small.

**What would change the ranking.** If the Utah leg is weighted above coverage and primary reading, or if the "very biased" headline is treated as a verdict error, everyman moves above askamerica. askamerica would close on expert by adding the longer-window caveat and a Utah against rest-of-US comparison through 2024, and by dropping the bias label.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Later years against a comparison group.** expert extended Utah to 2024 against all other states. askamerica's own query returned US and Utah deaths for 2014-2024, but it charted Utah alone and drew no comparison. Existing recipes cover this: `fact-check-a-news-article` (item 46, roll thresholds forward) and `make-the-before-and-after-windows-the-same-length` (try several windows; report if the answer changes). Warehouse method: `transport.fatal_crashes`, SUM(fatalities) by `year` and `state_fips`, state against all other states, each endpoint pair and multi-year averages. State that all-cause counts are not alcohol deaths or rates.
- **A cited study's own sensitivity check.** everyman and expert reported it; askamerica did not. Broaden `fact-check-a-news-article`: when a claim relays "a study found a significant effect", search the paper for "sensitivity", "not statistically significant" and "longer window", paging past the first fetch, before grading it "true".
- **Related recipes.** `surface-known-dissent-on-contested-claims` was served to askamerica, which did follow it by naming Portillo. It asks for dissenting studies, not a cited study's own sensitivity check. `year-to-date-traffic-deaths-need-the-agency-sheet` item 3 covers drinking-driver counts by person but not this case.
- **Bias label on small errors.** A headline "very biased" on a 1 Pinocchio piece comes from the report scoring, not a recipe. The instruction or scoring in McpServer should not print a lean label in the headline when the shortfalls are minor or do not touch the central claim.
- **Data.** askamerica filed that imputed BAC shares are not in the warehouse, and that `transport.fatal_crash_persons` returns no column metadata. expert's alcohol-death rate series needed the imputed BAC files. This gap did not change askamerica's central verdict.

askamerica is not first. The main cause is a reachable pattern not used.

Proposed resolution: b — broaden `fact-check-a-news-article` so a relayed study effect is checked against the paper's sensitivity analysis, and apply its item 46 to carry a state policy before/after to the latest year against all other states in `transport.fatal_crashes`.

## Corpus gaps stated

From askamerica's `report_issue` calls and tool errors (its `agent.md` states no gap):

- Sourcing issue: "No imputed alcohol-impaired (BAC) traffic fatality shares, BAC law limits by country, or California RIPA police stop data".
- Defect: "describe_table transport.fatal_crash_persons returns no column metadata".

No claim was graded "not checkable here" for a stated warehouse gap; the ungraded ones are private quotes.
