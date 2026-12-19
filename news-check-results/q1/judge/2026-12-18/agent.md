# Judge — news q1 the74-preschool-suspensions-up-45pct-2021-22-to-2023-24, 2026-12-18

**Question/claim:** Fact-check The 74, "Preschool suspensions rose 45%, with just 10 states driving most of the surge" (Dec 17, 2026). Central claim: a 45% jump in preschool suspensions from 2021-22 to 2023-24 in the new CRDC data.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (askamerica-news-desktop, no compose_prompt fingerprint by design); everyman and expert prompts composed by compose_prompt.py today with fingerprints. A grep for "askamerica" in the everyman and expert answers (agent.md and the expert report) found no hits. No unaided arm cites askamerica.ai, so nothing is discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article, K-12 Dive, web search. EdTrust PDF text not extracted. | EdTrust/AdvancED Equity PDF read in full where it matters (pp.3, 9, 10), article, Federal Register, The 74 follow-up. Warehouse used for arithmetic only. | Article, K-12 Dive, The 74 explainer. EdTrust PDF called "graphic only". |
| Vintage/window | 2021-22 to 2023-24 | 2021-22 to 2023-24 | 2021-22 to 2023-24 |
| Overall grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios (confidence low) |
| Claims graded | 13 listed | 12 in claims.json (8 author, 2 subject, 2 fidelity) | 11 rows in report |
| Verdict on central claim | "Internally inconsistent": 2,700 to 4,500 is +67%, basis for 45% not found. Unresolved. | Mostly true. 45% is a rate adjustment. +66.7% raw, +49.2% per enrolled child on rounded counts, 44.9% on 2,750 to 4,450. Wording blurs count and rate. | "Not confirmed". K-12 Dive says 67%; article's own counts imply 67%. |
| Headline figures | 0.3% consistent with 4,500; expulsion direction supported; Black 18% of enrollment, 37% of suspended | 0.3% = 0.29%; 370 to 600 matched to report p.10; 71/230 = 30.9%; race 2.9x and 1.9x are K-12 ratios; preschool Black ratio 2.1x | Black 2.05x; 370 to 600 "not checkable" |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked by web search against primary-adjacent sources. The EdTrust/AdvancED Equity report gives 2,700 to 4,500 suspensions and 370 to 600 expulsions. K-12 Dive (the 875526 story) says suspensions rose 67% while preschool enrollment grew 12% over the same years. A second write-up gives 45% "after adjusting for enrollment growth". So 67% is the raw count change and 45% is the enrollment-adjusted rate change. They are not in conflict. Arithmetic: 1.667 / 1.12 = 1.488 (+49%) on rounded counts, and 2,750 to 4,450 gives +44.9%. This supports askamerica's verdict (mostly true, wording blurs count and rate).

Both unaided arms called the 45% unreconciled or inconsistent. Neither reached the report's enrollment figures (everyman: "may measure something else, such as a rate adjusted for enrollment", which is the right guess, but it left the claim unresolved). The expert arm leaned on K-12 Dive's 67% as a contradiction when the same K-12 Dive story gives the 12% enrollment growth that reconciles it.

Other checks:
- 370 to 600 expulsions: askamerica quotes the report p.10; web search returns the same figures. Expert graded this "not checkable", which is a miss. Everyman gave direction only.
- 0.3%: 4,500 / 1.53M = 0.29%. Askamerica true. Everyman checked arithmetic. Expert "not checkable" (counts not found), although the counts are in the report.
- Black boys "nearly three times": askamerica traced 2.9x and 1.9x to K-12 Figure 6 and gave the preschool ratio (18% to 37%, about 2.1x). The unaided arms found the same preschool shares but could not place the 3x. Askamerica's catch is the most precise.
- Head Start: all three support the ratio-rule removal. Everyman and expert both flag the "loosened suspension documentation" point as contested or unverified (K-12 Dive says current limits kept). Askamerica did not grade that sub-claim and did not use K-12 Dive. This is a coverage point for the other two.
- "10 states 75-78%", Florida 466 to 0, 80% of expelling schools in Florida, 50% above 2017-18: no arm verified them. Askamerica graded them "unsupported" and tied them to private interviews or missing state tables; the unaided arms said "not checkable". The calls are comparable. Askamerica's separate point is sound: a share of the level says nothing about which states drove the change, so "driving most of the surge" is not shown.
- Open item: the report says 53 + 18 = 71 errors; I did not re-open the PDF to confirm the school-level counts. Askamerica says they were not independently seen.

Askamerica engine rating versus stated grade: report.html shows "Rating: 1 Pinocchio" and agent.md states "Rating: 1 Pinocchio". No mismatch. The report header counts "8 claims graded, 0 not gradable, 6 fell short; 2 true, 3 mostly true, 3 unsupported" for the author group. The agent.md line "3 claims could not be confirmed" matches that group. Two more subject-claim items (Wester, Alexander) are also graded unsupported in claims.json, so five unsupported in total. The summary understates this slightly, not a defect in the rating.

No wrong-table pick. Askamerica searched the warehouse four times and found no CRDC preschool discipline table (edu.crdc_schools has directory, absenteeism, offenses and staffing, through 2022).

## Ranking rationale

1. askamerica. Correct central verdict, with the arithmetic that reconciles 45%, 49% and 67%. Read the primary report and tied each number to a page. Caught the K-12 versus preschool mix-up in the race ratios. Calibrated "unsupported" use for private interview claims. Weak spots: no check of the Head Start suspension-documentation sub-claim, and the 1 Pinocchio grade is generous given that five claims are unsupported. The grade is defensible because the verified claims hold and the unsupported ones are interview quotes.
2. everyman. Wider claim list (13), including the Head Start documentation sub-claim and the K-12 Dive cross-check. Wrong on the central claim: it calls the number internally inconsistent and unresolved when a 12% enrollment rise explains it. Honest about not reaching the CRDC data. 2 Pinocchios is too harsh on the central number but the method is clear.
3. expert. Same central error, plus more "not checkable" grades on claims that the report states directly (370 to 600, 0.3%, 2,700 to 4,500). Said the EdTrust PDF was graphic only, which askamerica showed was readable. Confidence "low" is stated, which is honest, but it left more of the piece ungraded. Good point on the "weakened protections" contested claim.

What would change the ranking: if the 45% were shown to be an error rather than a rate adjustment (for example if the reporter's inputs cannot yield 45%), everyman and expert's "inconsistent" call would gain weight. If everyman's Head Start finding were material to the central claim, the gap with askamerica would narrow. Expert would move above everyman only if its low-confidence grades were judged more careful than everyman's wider list.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- Askamerica served `fact-check-a-news-article` and `surface-known-dissent-on-contested-claims` (calls.jsonl, seq 2). Its handling of the 45% (counts versus rate, check for rounding, use the report's own enrollment) is worth teaching as an addition to `fact-check-a-news-article`: when a headline percent differs from a raw count change, test an enrollment- or population-adjusted rate with the source report's own denominators, using unrounded counts, before grading.
- Askamerica also traced a ratio to the wrong population (K-12 figure used as preschool). A line in the same recipe, "confirm the figure's population and level match the sentence", would cover that.
- The unaided arms did one thing askamerica did not: they cross-checked the Head Start suspension-documentation sub-claim against K-12 Dive. That fits `fact-check-a-news-article` ("grade every sub-claim in a sentence"), not a new recipe.
- Cause classification: askamerica is #1, so no loss to classify. The only warehouse limit seen is that edu.crdc_schools carries no discipline topic for 2023-24; that is a data gap (a) but did not cost askamerica the rank.

Proposed resolution: d — askamerica ranks first; optional broadening of `fact-check-a-news-article` with the rate-versus-count and population-match checks, and no defect is implied.

## Corpus gaps stated

- "No AskAmerica table carries CRDC preschool discipline. edu.crdc_schools holds directory, absenteeism, offenses and staffing topics, through 2022 only. I searched four times." (agent.md)
- 45% headline claim: table "none (edu.crdc_schools lacks discipline topic); arithmetic only".
- Florida 466 expulsions / Wester: "CRDC profile pages did not render data text to the fetch tool"; "CRDC Florida profile page is script-rendered" (reason: private correspondence plus no reachable state data). Graded unsupported.
- "80% of expelling schools in Florida in 2021-22": "No state-level 2021-22 preschool expulsion data reachable (CRDC pages returned no data text; report has no state table)". Graded unsupported.
- "10 states 75-78%" (Alexander): "No state-level preschool suspension table reachable; the EdTrust report has no state breakdown and the CEP homepage lists no such figure." Graded unsupported.
- "10 states driving most of the surge": "Shares of the level (75-78%) say nothing about which states drove the rise ... no state-by-year change is shown". Graded unsupported.
- 50% above 2017-18 (Gopalan): "The analysis was supplied privately to the reporter; the public report states no 2017-18 preschool suspension figure". Graded unsupported.
- Interview quotes (Gopalan, Losen, Barnett, Meek, Hamm): "private interviews with no published source I could reach".
- Head Start rule: "The Federal Register page returned no searchable text, so I did not read the rule itself." Graded mostly true on the strength of The 74's follow-up.
