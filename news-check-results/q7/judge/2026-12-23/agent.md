# Judge — news q7 Governing (Joel Rose column), math and the limits of the "Mississippi Miracle", 2026-12-23

**Question/claim:** Fact-check https://www.governing.com/policy/math-and-the-limits-of-the-mississippi-miracle

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. Neither everyman's nor expert's answer mentions "askamerica", so no unaided arm leans on askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | NAEP Data Service, state and agency pages, PDFs | edu.naep_scores, NAEP Data Service, web | NAEP Data Service, bill texts, web |
| Window | 2013, 2019, 2022, 2024 (math) | 2013-2024 (math and reading), 2019-2024 | 2013, 2019, 2022 to 2024 (math and reading, net of national) |
| Grade | 2 Pinocchios | 3 Pinocchios; headline "very biased and mostly false" | 3 Pinocchios, 2 named as nearest alternative |
| Claims graded | 20 | 28 | 35 |
| Central claim | not graded as a claim; "comparison is argument"; no reading comparison | "Partially false" | "The central comparison fails" as evidence for a math-only fade; the forecast has no ledger row of its own |
| Montana conflict of interest | yes, plus Illinois and Roadmaps links | yes | yes |
| Visual | none | report and dashboard | report and dashboard |

## Verification

I pulled NAEP average scores from the NAEP Data Service (nationsreportcard.gov) for the nation (public), Mississippi, Louisiana and Tennessee.

| | 2013 g4 / g8 | 2024 g4 / g8 | Change g4 / g8 |
|---|---|---|---|
| MS math | 231.1 / 271.2 | 239.2 / 269.1 | +8.1 / -2.1 |
| MS reading | 208.5 / 253.1 | 218.5 / 253.5 | +10.0 / +0.4 |
| LA math | 231.4 / 272.8 | 234.5 / 266.8 | +3.1 / -6.0 |
| LA reading | 210.5 / 257.4 | 216.0 / 256.5 | +5.5 / -0.9 |
| Nation math | 241.2 / 283.6 | 237.3 / 272.2 | -3.9 / -11.4 |
| Nation reading | 220.7 / 266.0 | 214.3 / 256.7 | -6.4 / -9.3 |

- The column's statements that grade 4 math rose and grade 8 did not keep pace are correct. All three arms agree with the source.
- Reading shows the same grade 4 to grade 8 fade. This supports expert and askamerica: the state scores do not show a fade special to math. Everyman never makes this comparison, which is the main test of the column's thesis.
- In raw points the grade 4 minus grade 8 change is larger in math than in reading in all three windows for both states, which leans the column's way:

| Window to 2024 | MS math / reading | LA math / reading |
|---|---|---|
| 2013 | 10.2 / 9.6 | 9.1 / 6.4 |
| 2019 | 3.1 / 2.1 | 8.0 / 7.0 |
| 2022 | 2.1 / 0.7 | 4.7 / 3.8 |

- The "reading fades as much" finding therefore depends on netting out the national change. Expert error: it calls the 2022 raw scores "the one view that leans the article's way", but 2013 and 2019 lean that way too. Askamerica's agent.md table shows the raw 2013 changes but its text never says the raw gap is larger in math. Its claims.json records those raw figures beside the reason "neither did reading gains".
- Differences of 0.1 point from the arms' figures come from my subtracting rounded scores.
- Stale vintage or wrong-table picks: none found. All arms use NAEP 2024 and the June 2026 long-term trend release.
- Missed claims: everyman omits the Teach to One evaluation and third-grade retention. Askamerica omits Alaska's Dec. 7 swearing-in, which qualifies "take office in January".
- The central sentence is a forecast ("far less likely to work"). Cross-cohort averages cannot show it true or false. They can show that the offered contrast is weak. Askamerica's "partially false" with support "contradicted" goes further than the evidence. Expert's "the state evidence for a math-only fade does not" is the better-bounded verdict.
- Grade 8 math national 281.0 (2019) to 272.2 (2024) and Tennessee 280.1 to 276.0 match all arms.
- "Mississippi took a similar approach": everyman and expert "Misleading", askamerica "Mostly false". All rest on SB 2294 being signed April 2026.
- Askamerica grades the forthcoming book "Unsupported". It is a bio item that could not be confirmed; expert and everyman use "Not checkable here", which fits better.
- Only everyman reports that New Classrooms also submitted recommendations on Illinois' numeracy plan. I did not verify it. If correct, the other two arms missed a second interest tie.

**Askamerica rating check.** agent.md and report.html both state Three Pinocchios, so the number matches. The engine headline does not match the ledger: "very biased and mostly false", while the same answer says "Most individual figures check out" and tallies 19 of 28 claims true or mostly true. The cause is in ClaimScoring.java. The central claim carries support "contradicted", which gives it zero credit, and CENTRAL_CAP_MARGIN then caps accuracy and honesty at 25 (71 honesty before the cap). The report prints "Honesty 25/100 — dishonest". One claim graded "partially false" therefore sets the headline, the 3 Pinocchios and a "dishonest" label on the author.

**Open item for the orchestrator.** Askamerica reports that edu.naep_achievement_levels rows labelled below_basic hold the Basic share and that true Below Basic is absent. It filed a report through report_issue. This needs a live query to confirm.

Expert's agent-report.html states Three Pinocchios, matching its agent.md.

## Ranking rationale

1. **expert.** Widest coverage (35 claims, opinions marked as opinions). Tests the central contrast against reading over three windows net of the national change, and discloses that the 2022 raw scores lean the column's way (incompletely, see above). Primary sources for bills and scores. States that 3 against 2 is a judgment. Weakness: no separate grade for the forecast sentence.
2. **askamerica.** Finds the reading fade, the law-timing problem, the Montana tie and the Teach to One evaluation, with SQL behind the score claims. Weaknesses: the headline overstates the finding by a wide margin, the forecast is graded as contradicted, and the book is graded "Unsupported".
3. **everyman.** Accurate, careful tables and the fullest account of the author's interest. It argues that the 2024 scores cannot test the reading playbook in math because the law came in 2026, which bears on the thesis. But it gives the central claim no grade of its own and never checks whether reading fades the same way.

**What would change the ranking.** Askamerica would move to first with a headline that matches its ledger and the forecast graded "unsupported" or on the narrower contrast. It would fall behind everyman if the brief weighted the headline a reader sees above coverage of the central test.

## Severity invariant

No flag. Askamerica ranks above everyman. The headline defect is still worth fixing.

## Recipe check

- Worth teaching: run the same grade, window and place comparison on the other side of the article's contrast (here reading). Askamerica and expert both did this. `fact-check-a-news-article` and `test-the-mechanism-behind-a-reported-pattern` are the nearest ids.
- From everyman: for an opinion column, check the author's organisation against every example the column praises (Montana, Illinois, the proposed remedy), not only the first hit. The keyword grep of recipes.json showed no author-disclosure step; broadening `fact-check-a-news-article` by one line would cover it.
- From expert: when data can only weaken the contrast offered for a claim, say the evidence does not carry it, not that it is contradicted. State raw and net-of-national results when they point different ways.

Askamerica is not #1. The cause is a missing guard at the point of use: the report's claim check accepted `support: contradicted` on the central causal claim from cross-cohort averages. That gives the claim zero credit, which caps accuracy and honesty at 25 and sets the headline "mostly false". The schema's `kind` has no forecast value, so this claim was logged as `causal`.

Proposed resolution: c — in the claim validation (ClaimScoring.java, called from McpServer.java), require a central causal or forward-looking claim marked `support: contradicted` to rest on evidence that tests the cause itself, and otherwise require "overreach", so one such claim cannot cap the piece at "mostly false".

## Corpus gaps stated

- "Warehouse = checked in AskAmerica; outside = no matching table, checked against outside sources." Claims marked outside: governor and legislator turnover; math bill counts and content; reading law targeting; Tennessee and Louisiana praise; decoding threshold; math skill chain; Mississippi math policy; June 2026 long-term trend results; Illinois, Indiana and Montana actions; author bio and book.
- NAEP percentiles and significance tests: "percentiles and significance tests from the NAEP Data Service" (not taken from edu.naep_scores).
- "The AskAmerica table edu.naep_achievement_levels looks wrong: rows labelled below_basic hold the Basic share, and true Below Basic is absent."
- No claim was graded "not checkable here".
