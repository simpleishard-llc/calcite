# Judge — news q4, 2026-12-25

**Question/claim:** Fact-check of CalMatters, "California's minimum wage is climbing above $17 an hour. It's even more in these cities".

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A grep of the everyman answer and the expert answer and report finds no "askamerica". Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | State pages, Berkeley inventory, Reich brief and paper | Warehouse CPI-W, CPI-U, state wage history, employment, city populations; web | State pages, Berkeley inventory, Reich brief and paper, EPI through web.archive.org, ACS 2024 PUMS |
| Vintage | 2027 rates; CPI through late 2026 | CPI-W to June 2026; wage history table ends 2024; 2027 rates from web | 2027 rates; CPI-W Nov. 2026; ACS 2024 |
| Grade | 2 Pinocchios | 2 Pinocchios | 3 Pinocchios |
| Claims graded | 29 rows plus 5 quote rows | 27 | 28 rows in six tables |
| Central claim ($17.40 on Jan. 1) | True | True | True |
| 2% cap | False | False | False |
| Health care $25 | False | False | False |
| EPI 15% | Partly supported; reports 17.7% | Mostly true (recomputed 15.4%) | False as attributed (17.7%) |
| Reich "1.5% per 20%" | False | Mostly true | Wrong as stated |
| Visual | None | 4-panel board | Tiles and 5 panels |

## Verification

**Central claim.** I read the Department of Finance letter. It says CPI-W rose 2.99 percent and "the minimum wage shall increase by 2.99 percent to $17.40 per hour ... on January 1, 2027." It also states the rule: "the lesser of 3.5 percent or the rate of change". This supports all three arms on the central claim and on the 2% error.

**Health care floors.** The DIR page gives $25, $23, $22 and $19.28 on Jan. 1, 2027. All three arms are right.

**EPI share.** The EPI post and chart returned 403 to me. A search excerpt of EPI's table gives 2,843,400 workers and 17.7%. The article attributes 15% to EPI, so 15% does not match its named source.
- askamerica divided EPI's count by about 18.5 million employed from `econ.regional_employment`, got 15.4%, and graded the attributed figure "mostly true". Its own reason says the denominator "may differ from EPI's" and that a search summary gave 17.7%. A different denominator cannot confirm what EPI said.
- everyman and expert both report the mismatch.

**Reich study.** The February 2025 brief (read from everyman's saved PDF) gives a price rise of 1.5 percent for a 25 percent floor increase. The linked September 2025 paper gives 2.1 percent. The article says "1.5% for every 20% increase".
- everyman and expert are right.
- askamerica did not cite the brief. It derived about 1.7% per 20% from the paper and graded "mostly true", while saying the paper prints no such ratio. The 1.5 figure belongs to a 25% increase, so the grade is too lenient.

**City ranking.** The Berkeley inventory shows West Hollywood $20.94, Emeryville $20.34, Mountain View $20.25 and Sunnyvale $20.05. askamerica's ordering is right. Its "Mostly false" on "big cities offer the highest floors" is a fair catch that the others only touched. I did not check its "below 28 listed localities" count.

**Local raises.** askamerica says 17 of 28 localities rose faster than the state; expert says 16 of 28. expert's chart has one point just at the line, so this looks like a threshold or rounding difference. It changes no verdict.

**Prop. 32.** askamerica gives 50.8% No (from ABC7); everyman and expert give 50.7%. Minor. None read the Secretary of State count.

**CPI-W.** askamerica's warehouse computation gives 2.99% only after filling the missing October 2025 index; it reports 3.08% without the fill. The match with the certified figure is good.

**expert sample sizes.** The text gives n=178,085 and the board n=41,658. These look like all employees and the low-wage subset, but the report does not say so.

**Coverage.** askamerica has no claim on high turnover in retail and food service, and none on Reich's "makes it easier to attract workers" quote. A grep of `claims.json` and `report.html` finds neither. everyman and expert cover both.

**Calibration.** askamerica graded the Reich and Neumark interview statements "unsupported" on whether the economic view is right. It did not separate that from whether the article relayed the person correctly. The recipe's own rules partly led there (see Recipe check), but readers will take it as a fault in the speaker or the article. everyman and expert say the wording cannot be checked and the view matches the person's record. That is the better reading.

**askamerica engine output.**
- `report.html` shows "Our reading: two Pinocchios", which matches `agent.md`. That line is the arm's prose. The engine computes no Pinocchio grade. It computes per-party scores: author Honesty 68/100 ("mixed"), Bias 0; Reich Honesty 75/100, Bias +83 ("very biased"); Neumark no honesty score, Bias -100 ("too few errors to characterize"). The author score of 68 is consistent with a grade of 2.
- The Reich and Neumark scores count the "unsupported" interview views and lenient or debatable grades as claims that fell short. Printing "very biased" for Reich on four claims from one news article reads as stronger than the evidence.
- The engine headline says "1 claim could not be confirmed". `claims.json` has five `unsupported` and one `not checkable here`. The arm noted this itself.
- Tally matches the file: 27 claims, 9 true, 5 mostly true, 4 partially false, 1 mostly false, 2 false, 5 unsupported, 1 not checkable.

**Stale data.** `fiscal.state_minimum_wage_history` ends 2024. askamerica used web pages for 2027 rates, so no verdict rests on the old table.

## Ranking rationale

1. **expert.** Most complete coverage. It read the EPI table through web.archive.org, where the others stopped at a 403. It tested "most are in healthcare, restaurants and retail" with ACS microdata (42%, with caveats). Verdicts on the attributed figures are correct. Its grade of 3 is harsher than the others but argued. A confirmed rate and date could also support 2.
2. **everyman.** Same main errors, correct on the Reich ratio, reports the EPI mismatch, and uses "not checkable here" well. It has no visual and relies on a search summary for EPI. It did not test the industry claim.
3. **askamerica.** The central verdict and both flat errors are right, and the CPI-W replication and city-ranking check are real strengths. It ranks last on the secondary claims: two lenient "mostly true" grades where the others found errors (EPI 15%, Reich ratio), two missed claims, and "unsupported" used on interview views.

**What would change the ranking.** askamerica would pass everyman if it had graded the EPI share against EPI's figure and the Reich ratio against the study's own pair of numbers, and covered the two missed statements. everyman could pass expert if the ACS industry estimate proved unsound and grade 3 were judged too harsh.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Cause: it replaced a source's attributed figure with its own recomputation (15.4% against EPI's 17.7%) and graded on that. It also graded the Reich ratio on a derived number, dropped two statements in the sweep, and did not try web.archive.org for the blocked EPI pages. It did try EPI four times, and it did search the web.

## Recipe check

Recipe id: `fact-check-a-news-article`.

- **Already covered, not followed:** item 30 (account for every sentence) covers the two missed statements.
- **Partly covered and pulls the wrong way:** item 15 says to recompute a share when the warehouse holds the denominator and report both. It does not say which figure decides the verdict when the article attributes the share to a named source. The arm recomputed, as told, then graded on its own number.
- **Gap:** the Wayback step is written for the article, its wire source and agency reports. It does not clearly cover a think tank's table. expert reached EPI this way.
- **Unclear for interview views:** the opening rule caps unconfirmed wording at "mostly true", step 1 lets a private remark with no published source go ungraded, and step 6 sends an unsupported factual claim to "unsupported". The arm followed the last. The rules need to say which applies to an expert's view given in an interview.

Proposed additions (process only):
1. A share or figure attributed to a named source is graded against that source's printed figure. A recomputation with another denominator sits beside it and cannot raise the verdict. If only a search excerpt shows the source's figure and it conflicts with the article, the verdict is not "mostly true".
2. A 403 on any cited source, including research organizations, triggers the web.archive.org fetch before secondary outlets.
3. An "X% effect per Y% change" claim is checked against the study's own pair of numbers, including earlier versions of the study, not a rescaled ratio.
4. Clarify interview views: grade whether the person said or holds the view; whether the view is correct is a separate note and does not count as the speaker falling short.

The warehouse has no tool route I confirmed for the industry mix of low-wage workers. Open item: check whether a loaded wage-by-industry or microdata table can test it.

Proposed resolution: b — broaden `fact-check-a-news-article` so attributed figures are graded against the named source's own number, with the Wayback step applied to any blocked cited source.

## Corpus gaps stated

Warehouse gaps:
- `warehouse_vintage`: "CPI-W through June 2026; fiscal.state_minimum_wage_history ends 2024".
- Missing October 2025 index in `econ.inflation_metrics`: "with the missing October 2025 index filled from September and November, and about 3.08% with it omitted".

Claims graded unsupported or not checkable (blocked pages or lack of studies, not shown to be warehouse gaps):
- Most affected workers in health care, restaurants, retail (unsupported): "No EPI industry breakdown for California could be read: EPI returned HTTP 403 and no outlet read carried one."
- Most economists agree (unsupported): "No survey of economists was offered or found."
- "It doesn't kill jobs, it kills minimum-wage vacancies" (unsupported): "Contested as a general statement. Reich's own paper finds no job loss; Neumark and Shirley find mostly negative estimates, and Clemens and co-authors find fast-food job losses. None tests this small raise."
- Neumark, fewer low-wage jobs (unsupported): "nothing read tests small annual indexed raises."
- Neumark, costs to prices to jobs (unsupported): "the step from small price rises to fewer jobs was not established by anything read."
- Neumark, "winners and losers" (not checkable here): "A figurative summary of his view that no evidence can test on its own".

Open item for the orchestrator: confirm by query that `fiscal.state_minimum_wage_history` has no rows after 2024.
