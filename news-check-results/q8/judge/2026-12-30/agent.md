# Judge — news q8, 2026-12-30

**Question/claim:** Fact-check the JoCo Report article "Infant deaths double in Johnston County as state rate hits record low" (https://jocoreport.com/infant-deaths-double-in-johnston-county-as-state-rate-hits-record-low). Central claim: Johnston County infant deaths went from 12 in 2024 to 24 in 2025.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
No unaided arm cites askamerica.ai (searched both answers and the expert's report).

Environment: the connector's data server lost its storage login partway through askamerica's run. One warehouse query (county population and births) failed for that reason. The report says so; `agent.md` does not. The failure did not affect the central claim, because the warehouse holds no county infant deaths.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio, provisional |
| Claims graded | 17 claims, plus 11 quotes in a second table | 27 (13 true, 10 unsupported, 4 not checkable) | 11 grouped rows |
| Central claim | 2025 count not checkable; 2024 count "consistent" | Unsupported (2025 table refused); 2024 confirmed | Not checkable; 2024 confirmed by derivation |
| County data | Search extracts of state tables | Archived copies of state tables | State LINC data for 2016-2023, plus search extracts |
| County history | 2022-2024; 2021 estimated at about 20 deaths | 2019-2024; 2021 derived as 21 deaths, rate about 7.4-7.9 | 2016-2024; 2021 is 21 deaths, rate 7.6 |
| Five-year state rate | 6.56, simple average | 6.55, from 3,987 deaths / 608,685 births | About 6.56, partly estimated |
| 118 more births | Consistent | Confirmed exactly | Confirmed exactly |
| County growth | Not checked | 209,339 (2019) to 241,955 (2023) | 217,450 (2020) to 256,448 (2025) |
| Framing | Small counts, low base, births quote covers the wrong years | Low base and 2021 rate noted; "Materially misleading: no" | Low base, 2021 rate above 2025's, births quote covers the wrong years |
| Visual | None | One bar chart; title cut off | Four charts, tiles and a scorecard; large empty gaps |

## Verification

**Central claim.** I could not settle it. The state's 2025 Table 2 returned HTTP 403 to me. The Internet Archive returned HTTP 429 or could not be fetched. Two searches found no other source for 24 or 7.4. The state release of 14 December 2026 has no county data. This supports the shared position of all three arms: the 2025 county figures are unconfirmed. No arm graded them true or false.

**State figures.** The release gives 6.3 to 6.0, "the lowest rate in state history", and the prenatal care statement. All arms are right.

**County history.** The counts fit together. A state table for 2019-2023 shows 74 deaths and a rate of 5.5 (search extract). The yearly counts 16, 13, 21, 10 and 14 add to 74. For 2020-2024, 13 + 21 + 10 + 14 + 12 = 70, the total everyman and expert cite. So 21 for 2021 and 12 for 2024 hold. Everyman's "about 20" for 2021 is close, and it is labelled an estimate.

**Five-year rate.** 21 + 10 + 14 + 12 + 24 = 81. Over the expert's 14,709 births that is 5.51, which matches the article's 5.5. It is a consistency check only, since it uses the article's 24. The state figure of 3,987 / 608,685 is 6.55.

**Significance.** I get a two-sided p of 0.095 for 12 against 24, adjusted for births. The expert's "about 0.095" and everyman's "about 0.1" are both right.

**The other "24".** A county page reports 24 child deaths of all ages in 2024. The expert found a county preview that dates them to 2025, and explained why 2024 is the likelier reading. Askamerica used the page for causes of death only. Everyman did not mention it.

**Stale vintage.** Askamerica's growth figure stops at 2023, which it calls the latest year in `census.pep_population`. The expert used Census Vintage 2025, through 2025. The verdict is the same.

**Engine rating against stated grade.** No mismatch. "0 Pinocchios" appears once in `report.html`, in the summary the arm wrote; I found no Pinocchio number computed by the engine. The engine's own output is the headline phrase "balanced and accurate", which fits a 0. The problem is the wording: the same headline says 10 claims could not be confirmed, and the central claim is one of them.

**"True" grades on thin evidence.** Askamerica graded two Pearson quotes true without enough support. "Our healthcare partners continue to work..." rests on one program's page and two community health worker positions. The quote that disparities have "led to initiatives" rests on a statewide release, not county evidence. Everyman called both untestable.

**Coverage.** Askamerica has the most claim-level verdicts. It has no entry for "Our healthcare community is partnering..." or "Engage with your health care provider...". Everyman covers every quote. The expert groups all the quotes in one row and does not grade the general ones singly.

**Open items for a live query.** Does `census.pep_population` really stop at 2023 for county 37101? Does `census.pep_components_of_change`, which returned 16 rows for the county, hold 2024 and 2025?

## Ranking rationale

1. **expert.** It has the best-calibrated verdict. It gives one Pinocchio, calls it provisional, and says what would change it. It puts the main omission first: 2024 was a low base, and the 2021 rate of 7.6 was above the reported 7.4. It also shows that the births quote does not explain 2025, and that the article's Hispanic rate is below its White rate. Weak points: quotes are lumped together, the county White rate for 2020-2024 was not retrieved, and some state tables were read only as search extracts.
2. **askamerica.** It has the best primary-source evidence. It opened archived state tables, confirmed 12 deaths and 4.0 directly, computed the state five-year rate from counts, and found the earlier White rate (4.0). It lost first place on the verdict. It gave a clean 0 and a "balanced and accurate" headline while its central claim was unsupported. It found the low base and the 2021 rate, then put them under "Context worth knowing" and answered "Materially misleading: no". It graded the 118-births quote true without saying that it covers the wrong years, and graded two other Pearson quotes true on thin evidence.
3. **everyman.** Its verdict and framing notes are sound, and its quote coverage is the fullest. Its evidence is thinner. The 2024 count, the births change and the county history are only "consistent", from search extracts. It estimated 2021 and missed that the 2021 rate was about as high as 2025's. It did not check county growth and has no visual.

**What would change the ranking.** The first two places are close. If a clean 0 is accepted for an article that prints its own small-numbers caveat and the five-year comparison, askamerica's stronger evidence would put it first. If the state's 2025 table shows a number other than 24, the expert's stated condition would look better still.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Existing recipes that worked.** `fact-check-a-news-article` was served. `known-official-source-403-try-wayback-before-giving-up` covers the archive step, which askamerica carried out well.
- **Pattern 1 from the expert and everyman: a true figure for the wrong period.** Both saw that the 118 extra births cover 2023 to 2024 and cannot explain a 2025 rise. Askamerica graded the quote a plain true. A keyword search of `fact-check-a-news-article` found no rule for this case.
- **Pattern 2 from the same two arms: the low base year counts in the grade.** Askamerica found the low base too, and first graded the "doubled", 85% and five-year-high claims "mostly true". `preview_report` refused those grades (call 73) because the stated inaccuracy named "no difference between the claim and the evidence". The arm moved them to `unsupported`, which is not scored, and left `misleading_framing` as `applies: false`. Step 9 of the recipe covers an abnormal base for a single month or quarter, not for a yearly count.
- **Secondary, optional broadening of `fact-check-a-news-article`.** (a) When a quoted figure is offered as context for a change, check that its period matches the change; if not, record that in `misleading_framing`. (b) For a "doubled" or "up N%" yearly claim on a small count, list at least five earlier years of count and rate, and test for a low base and for an earlier rate at or above the new one. Record the result in `misleading_framing`. In the warehouse, `census.pep_components_of_change` (`county_fips`, `year`, `births`) gives births for scale only, because its years run July to June.
- **Cause of the loss.** The tool refused the low-base finding as a claim grade and did not point the arm to `misleading_framing`. It then printed "balanced and accurate" over an unsupported central claim. The missing state table is a real gap too, but all three arms lacked the 2025 county figures, so it does not explain the order.

Proposed resolution: c — in `preview_report` (McpServer.java), have the "names no difference" refusal send base-year and omitted-context findings to `misleading_framing`, and print "central claim unconfirmed, rating provisional" instead of "balanced and accurate" when the `central` claim is `unsupported`.

## Corpus gaps stated

- "AskAmerica's warehouse has no North Carolina state or county infant-death data." Askamerica filed a sourcing report for state and county infant deaths and county resident births; its catalog search found only `health.cdc_state_vital_provisional`.
- County growth: "the latest years in the population table" are 2019 to 2023 (`census.pep_population`).
- `census.pep_components_of_change`: unreachable partway through the run because of the lost storage login. This is an outage, not a coverage gap.
- Graded "unsupported" because the state's 2025 county tables returned HTTP 403 and no archived copy was found: 24 deaths, "doubled", 7.4, up 85%, highest in five years, five-year rate 5.5, Black 11.4 and White 4.5, Hispanic 4.3.
- Graded "unsupported" for lack of evidence: the leading county causes ("No county breakdown of infant deaths by cause was found") and the "remove barriers" quote ("Nothing found ties Johnston's 2025 deaths to barriers to care").
- Graded "not checkable here" as opinion: "Every child born...", "Any increase in deaths...", "access to healthcare services can be a challenge", "Focusing on early medical care...".
