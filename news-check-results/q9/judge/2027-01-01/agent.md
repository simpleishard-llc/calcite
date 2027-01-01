# Judge — news q9, 2027-01-01

**Question/claim:** Fact-check the FingerLakes1.com story of Dec. 27, 2026, "New York struggles to staff prisons as study projects long-term drop in admissions" ([article](https://www.fingerlakes1.com/2026/12/27/new-york-struggles-to-staff-prisons-as-study-projects-long-term-drop-in-admissions/)). Central claim: New York prisons are losing workers while new research projects far fewer prison admissions.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. Neither everyman nor expert mentions AskAmerica or cites askamerica.ai.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | askamerica | expert | everyman |
|---|---|---|---|
| Pinocchio grade | 1 | 0 (says 1 is arguable) | 1 |
| Claims graded | 52 in `claims.json`: 39 true, 2 mostly true, 11 unsupported | 61: 35 verified, 6 as source says, 9 caveat, 11 not checkable | About 65 table rows, no total given; many marked not checkable |
| Central claim | True | Verified; 50% from the abstract, 58% second-hand | True |
| Main omission found | Guard still in the prisons; evidence runs into December | Guard still there; ratio was rising before the strike | Guard still there; most of the staff loss came around the strike |
| Guard count | About 2,600, Aug. 2026 | 2,600 to 3,000, Aug. to Sept. 2026 | About 2,600, Sept. 3, 2026 |
| Black men's "lifetime" risk | By age 38; 21.1% and 36.4% by age 50 | By age 38; no age-50 figures | By age 38; 21.1% and 36.4% by age 50 |
| Real corrections spending | +1.6%, 2007 to 2023; unsupported | −2.9%, FY2007 to FY2022; caveat | Not checkable |
| Extra data | QCEW state prison jobs, 2019 to 2025; Census finances | DOCCS ratio series, 2003 to 2026; Census; CPI | DOCCS exam and academy figures; BJS spending to 2017 |
| Visual | Dashboard, 3 charts and 2 tiles; title is cut off | Dashboard, 5 charts and 12 tiles | None |

## Verification

**Central claim: supported, and all three arms say so.** I read the DOCCS December 2026 fact sheet. It shows 33,891 people on 12/1/26, a 72,649 peak, 27 closures since 2011 for excess capacity and staffing shortages, and filled uniformed posts of 15,143 (2023) and 11,158 (Dec. 2, 2026). The UAlbany release says admission rates are "predicted to fall an additional 50% within the next two decades". It also carries the 53% figure, the 16 of 19 states, and Bushway's quote word for word.

**National Guard.** The article says only that Guard personnel "were deployed to help operate prisons". All three arms caught the omission.
- askamerica brings the evidence closest to publication. I confirmed in the State Register of Dec. 2, 2026 that Executive Order 47.24 ran "through December 4, 2026". A news report puts the arrest of a Guard member assigned to Eastern Correctional Facility on Dec. 23.
- askamerica says the member was "on duty" there. The report says they were serving on state active duty at the prison. It does not say they were on shift when arrested.
- askamerica states that 2,600 is not a December figure. The other two arms also say they have no December count.
- Expert's higher figure of 3,000 is supported by a September Spectrum/NY1 report. askamerica and everyman do not mention it.

**Staffing ratio.** Expert is right that the turn came before the strike. The DOCCS table reads 1.8 (2021), 1.9 (2022), 2.2 (2023), 2.4 (2024) and 3.0 (2025). The article gives only 2003, 2023 and now, and cites a footnote crediting the strike and firings. askamerica and everyman read the same fact sheet and did not report this.

**Lifetime risk.** The Demography paper gives 18.3% and 33.7% by age 38, and 21.1% as the lifetime estimate for the 2001 cohort. All three arms caught the label. Expert did not give the lifetime figures.

**Corrections spending.** The arms differ because the end years differ.
- askamerica: $68.1B (2007) and $69.2B (2023, in 2007 dollars), or +1.6%. This covers the article's own years. It did not call the article wrong, because the paper's method could not be read. That is good calibration.
- expert: −2.9%, ending in FY2022. It disclosed the shorter window. Its statement that "the direction holds" does not survive adding 2023 on askamerica's figures.
- everyman: found no matching series and stopped.
- The 2023 total of $101.69B comes from `fiscal.state_local_government_finances`, line LF0159. I cannot query it. **Open item for the orchestrator:** confirm that sum and that all states are present.

**QCEW jobs.** 28,819 (2019), 23,357 (2023) and 19,617 (2025) come from `econ.state_wages`. They move with the Comptroller's 22,866 to 20,144. This is a live-query figure, so it is also an open item. The query drew a `broken_field:caution` diagnostic that the answer does not mention.

**Engine rating against stated grade.** `report.html` says one Pinocchio and `agent.md` says 1 Pinocchio. No mismatch.

**Grading faults**
- askamerica marks two union statements "unsupported" while saying the quote is verbatim. The article only attributes them, so the other arms' "true as attributed" reads better. askamerica does explain the split.
- askamerica leaves out some claims the others list: the authors' "major progress" remark with remaining inequality, the scenario definitions, the adult-population denominator, and repeat imprisonment of older cohorts.
- askamerica grades the 58% and 2043 claim "true, weakly" on one second-hand source. Expert's "caveat" is the better label.
- Expert gives 0 Pinocchios while naming an omission that changes how the staffing ratio reads. The scale's 1 covers selective telling, so 1 fits better.

I found no fabricated number in any arm.

## Ranking rationale

1. **askamerica.** It has the right central verdict and the better-fitting grade. Its Guard evidence reaches December, which makes the main finding stronger than in the other arms. It is the only arm to test the spending claim over the article's own years. It adds an independent federal jobs series, the rehiring of over 900 officers, and the age-50 risk figures. It loses ground for thinner coverage of the review and the two union grades.
2. **expert.** It has the clearest claim list and the best single analytical find, the pre-strike turn in the ratio. It also labels second-hand evidence carefully. It falls behind on the 0 grade, a spending test that stops a year short, and older Guard evidence.
3. **everyman.** It is accurate, broad and honest about limits, with the right grade. It explains the timing of the staff loss well. It did not test the spending claim, did not see the earlier turn in the ratio, and has no visual. The gap to expert is small.

**What would change the ranking:** expert would be first if it had graded 1 and used 2023 spending data, or if the warehouse's 2023 spending total proves wrong. Everyman could pass expert if the 0 grade were weighted more heavily. The review's full text could change any arm's grade.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Guard still deployed:** covered by `fact-check-events-under-way-and-causal-claims`, step 6. askamerica was served it and followed it.
- **Quotes and cited studies:** covered by `fact-check-quotes-studies-and-cited-documents`.
- **Pattern expert found and askamerica did not:** read the years between the endpoints a story prints. `fact-check-a-news-article`, step 4, covers trend and streak phrases, but not a comparison of two or three chosen years with a stated cause for the turn. Broaden that step. Process: when a piece compares endpoint years and credits an event with a reversal, list every year of the series between them, find the low or high year, and say whether the turn came before the event. For state prison staffing, take the ratio from the agency's year-end table and use `econ.state_wages` (`industry_code` '922140', `own_code` '2', by `state_fips` and `year`) as a second check on staff levels. State that QCEW counts all jobs at the institutions, not only officers.
- **Attributed statements:** grade whether the speaker said it apart from whether the cause is proven, and show both in the verdict table.

askamerica is first, so there is no loss to classify.

Proposed resolution: d — askamerica ranked first, so no fix is required; the endpoint-years step above is an optional broadening of `fact-check-a-news-article`.

## Corpus gaps stated

- "No matching AskAmerica table was found for prison population or admissions." Those claims, and the vacancy, overtime, recruitment and strike claims, "were checked against outside primary and secondary sources."
- No claim was graded "not checkable here". Eleven were graded "unsupported". Nine rest on the review's full text, which the publisher refused (HTTP 403), with only the abstract archived. Two are union causal statements, "because no exit or mandated-overtime data was found."
