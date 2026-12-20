# Judge — news q9 wsmv-tennessee-uninsured-rate-up-boyd-center, 2026-12-19

**Question/claim:** Fact-check WSMV (Dec 17, 2026), "More than half a million Tennesseans uninsured as affordability drives rise in lack of health insurance, report finds". The piece reports the UT Boyd Center TennCare survey: uninsured 615,556-796,773 ("roughly 11%"), up from 7.0-9.1% in 2025, with researchers saying "the main driver of the increase was affordability" (77% cite cost).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (123456789/987654321 markers present); askamerica used the fixed news-check dispatch prompt. A grep of the everyman and expert answers (and expert's agent-report.html) for "askamerica" finds nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | UT/Haslam releases (2026, 2025); could not read the 2026 PDF | 2026 and 2025 report PDFs, UT release; census.sahie_insurance (warehouse) | 2026 and 2025 report PDFs, UT and TennCare releases; ACS 2023 via Sycamore |
| Vintage/window | 2026 survey vs 2025 | 2026 vs 2025; SAHIE through 2023 | 2026 vs 2025; ACS 2023 |
| Headline figures | 614,556-796,773; 8.4-10.9%; 77% cost, "91% in 2025" | 614,556-796,773; 77% vs 79%; under-$60k 67.9% | 614,556-796,773; 77% vs 79%; under-$60k 67.9%; method change in fn.4 |
| Claims graded | 17 | 9 (8 author, 1 Harris) | 14 |
| Central claim verdict | Causal headline unsupported | Mostly false (causal claim not in report) | Unsupported causal claim |
| Overall grade | 1 Pinocchio | 2 Pinocchios (engine: honesty 50/100, capped by central claim; 78 before cap) | 1 Pinocchio |
| Visual | none | dashboard + report.html | dashboard + agent-report.html |

## Verification

I downloaded and read the 2026 and 2025 Boyd Center PDFs (haslam.utk.edu).

- **Central claim.** Report p.5: "Lack of medical insurance due to unaffordability has dropped to a ten-year low ... Seventy-seven percent of uninsured respondents cited 'cannot afford' as a major reason." Table 3 "Cannot Afford / Major": 2025 = 79, 2026 = 77. The report never says affordability drove the increase. All three arms reach that verdict, so the central call is correct in every arm.
- **everyman's 2025 figure is wrong.** everyman says "the 2025 figure was 91%" (claim 8 and misleading point 1). Table 3 gives 79 for 2025. The 2025 report text says "Nearly eighty percent". No year in Table 3 since 2008 (93) reaches 91 except 2010 (91). So everyman supports its central verdict with an incorrect number. The verdict holds anyway, because 79 to 77 is still a decline.
- **615,556 vs 614,556.** Table 2 prints 614,556. All three caught the article's error.
- **Under $60,000.** Table 1 bands under $60k: 8.9+9.8+7.8+9.8+9.7+9.7+12.2 = 67.9%. askamerica and expert match this. everyman graded it "not checkable here" because it could not read the PDF. The claim was checkable, so that counts as a miss rather than calibrated restraint.
- **Ranges and method.** Footnote 4: the ranges are "not a confidence interval", and "These calculations reflect a change in methodology from previous years" (raked person-level weights replace household weights). Expert reports both. askamerica reports the CI caveat and the overlap (504,534-655,281 vs 614,556-796,773) but misses the method change. everyman reports the overlap only.
- **Satisfaction.** Table 7: 2025 = 97, 2026 = 97. "Highest since 1993" is the report's own wording, and it is a tie. All three note the tie. everyman and expert also note that the quality ratings slipped (77 to 75, 88 to 86). askamerica grades 75%/86% true and does not mention the drop.
- **everyman's sum check.** 85,892 + 720,882 = 806,774 ≠ 796,773. The arithmetic is right, but separate per-group upper bounds need not add up to the total bound. It is a minor point either way.
- **askamerica's engine rating vs agent.md.** report.html shows "Rating: 2 Pinocchios", Author honesty 50/100 (capped by central claim #1), bias +57. agent.md also says 2 Pinocchios. No mismatch.
- **Open item (warehouse vintage).** askamerica says census.sahie_insurance ends in 2023 (Tennessee 11.0%, 634,894). Census released 2024 SAHIE on Aug 6, 2026 (census.gov press release "sahie-uninsured-rates"). If a live query confirms that 2023 is the latest year in the table, the table is one vintage stale. The orchestrator should check this. It did not affect the verdicts here, because SAHIE is under-65 and not comparable to the survey.

## Ranking rationale

1. **expert.** Correct central verdict, backed by Table 3 (77 vs 79). Widest correct coverage: Table 2 figures, the 2025 adult range (8.1-10.2), the children's change called "ambiguous", the footnote-4 method change and non-CI ranges, the quality-rating slippage, both Harris quotes, the misprints, and an ACS cross-check. No factual errors found. Its 1-Pinocchio grade fits a piece whose numbers are right and whose fault is a causal headline.
2. **askamerica.** Correct central verdict with the right 77/79 numbers and the 67.9% income check. It also notes the non-CI overlap. It falls short of expert in two ways: it missed the method change and the quality-rating declines, and it graded harsher (2 Pinocchios, "biased and partly false") for a piece whose figures nearly all hold. The 2-Pinocchio grade is defensible, since the article puts a causal claim in the researchers' mouths, but it is less well calibrated than 1. The SAHIE query added context without changing any verdict.
3. **everyman.** Correct central direction and good claim coverage (17 rows). But it uses a wrong number (91% for 2025) in the main argument and marks the checkable $60k claim "not checkable" because it could not read the PDF.

What would change the ranking: if the "main driver" sentence were judged a direct misquote of named researchers, a 2-Pinocchio grade would be the better call. That would narrow the gap between askamerica and expert, but expert's wider footnote coverage would still keep it first. If everyman had read Table 3 correctly, it would be close to askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- The pattern askamerica missed, and expert found: before grading a year-over-year change in a survey estimate, read the methodology footnotes for a method change and for whether the ranges are confidence intervals. askamerica read footnote 4 but quoted only the CI half. This is a reading-discipline point on a non-federal PDF. It is not a warehouse method. `fact-check-a-news-article` is the existing recipe that would carry it. A broader warehouse recipe is not warranted.
- Warehouse-native part: when checking a state uninsured rate, compare against the latest official vintage, census.sahie_insurance (under-65, county/state). askamerica did this, but the table appears to stop at 2023 although 2024 SAHIE is public (open item above).
- everyman's 91% error is the kind of mistake askamerica avoided by reading the table itself. There is nothing to teach from it.
- Cause of askamerica not being #1: both arms read the same report. Expert's edge is one footnote detail, the omitted quality-rating drop, and a milder grade. There is no data, tool or recipe gap behind that difference.

Proposed resolution: d — askamerica and expert read the same primary report and reached the same central verdict; expert's edge is footnote coverage and grade calibration, not a warehouse, recipe or tool gap (separately, check whether census.sahie_insurance lacks the 2024 vintage released Aug 2026).

## Corpus gaps stated

- "Census SAHIE in the warehouse (Tennessee 11.0% in 2023, under-65) ends in 2023 and is not comparable to the survey." (agent.md)
- claims.json claim 5: "Census SAHIE (warehouse) shows 11.0% in 2023 and no 2025-26 data."
- No claim graded "not checkable here".
