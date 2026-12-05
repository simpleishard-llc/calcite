# Judge: news q8, 2026-12-05

**Story:** Wisconsin Examiner, 2026-12-03, "New report says Wisconsin is in historically strong position but suggests caution for next budget". The piece reports on a Wisconsin Policy Forum (WPF) report.

**Claims in the piece:**
- a $4.18B projected general fund balance at the end of 2026-27, and a rainy day fund of about $2.1B;
- the rainy day fund is about 9% of spending, against a 13% national median (NASBO);
- a record $7B surplus in 2023, which originated with COVID aid;
- agency requests of $4.2B (18.1%) for FY28 and about $1.7B (6%) for FY29;
- Medicaid needs $1.8B and DCF asks $691.8M;
- ending tax on tips and overtime would cost about $430M;
- three revenue options from WPF Table 2;
- incoming leadership.

Graded on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

**Provenance:** everyman and expert ran fresh on 2026-12-05 with composed prompts. askamerica ran the production news-check prompt verbatim. It ran on engine-dev, rebuilt from main at merge 850b9cd231, which adds the single refused-fetch rule from #1978. Earlier askamerica runs from today are kept at:
- `~/askamerica-daily/q8-askamerica-prefix-1205/`
- `~/askamerica-daily/q8-askamerica-511rerun-1205/`

Neither everyman's nor expert's answer mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (provisional) | 0 | 0 |
| WPF report read | yes, client WebFetch | yes: engine web_fetch HTTP 511, then client WebFetch, disclosed as a summarizing fetch | WPF page and secondary summaries |
| $4.18B / $2.1B | supported (WPF) | true (WPF; Fox 11 on the FY26 report); notes the $4.18B excludes the rainy day fund | confirmed (DOA release; gross balance excludes the rainy day fund) |
| 9% vs 13.1% median | supported | true (NASBO Spring 2026 pp. 25-26, read directly) | confirmed (NASBO table) |
| $7B 2023 record | supported ($7.1B) | true ($7.1B) | confirmed ($7.073B, DOA AFR) |
| Agency requests 18.1% / 6% | supported, plus the double-count | true; no double-count | confirmed, plus the double-count |
| Medicaid $1.8B, DCF $691.8M | supported | true | confirmed; $443.9M of DCF replaces federal funds |
| Tips/overtime $430M | supported ($429.8M) | true ($429.8M) | confirmed ($429.8M) |
| Table 2 revenue options | not checkable | unsupported, not contradicted | not checkable |
| Leadership / election | not checked | Crowley win checked; leaders not checked | checked, including chamber margins |
| Context | double-count at least $1.28B a year; "historically strong" may be a paraphrase; fund balance vs surplus | the $4.18B excludes the rainy day fund; NASBO notes incomplete WI projections | total reserves 23.7% vs a 21.9% median (above, not below); double-count; "unthinkable" quote refers to total reserves |
| Visual | none | report.html | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. expert.**
- It confirmed every checkable figure, from DOA primaries for the balance and the 2023 surplus.
- It added the context that changes the reading most: Wisconsin's total reserves are above the national median even though the rainy day fund alone is below it.
- It caught the agency-request double-count, the federal-fund replacement inside the DCF figure and the misapplied "unthinkable" quote.

**2. askamerica.**
- It read the WPF report after the engine's fetch was refused, said that the text came through a summarizing fetch, and confirmed every figure the other two arms confirmed.
- It read NASBO directly and checked the election and the failed surplus deal.
- Its 0 grade matches the evidence.
- It missed the double-count in the agency requests, which both other arms flagged. It also missed the total-reserves context.

**3. everyman.**
- It matched every figure in the article from the WPF report and flagged the double-count.
- Its 1-Pinocchio grade is provisional and not supported by its own findings: every checkable figure matched, and it attributes the deduction to the double-count omission and a possibly paraphrased quote.
- It did not check the election or leadership claims.

askamerica ranks above everyman, so there is no severity flag.

## Rating-shape check

`report.html` and `agent.md` both state 0 Pinocchios, and every figure is graded as an author claim. No resume needed.

## Corpus-gap audit

The warehouse has no state general fund balance or rainy day fund table: already filed as **#1976**. The run called `report_issue` again for the same gap, so check later for an auto-filed duplicate of #1976.

## #1978 verification

This rerun confirms the #1978 fix:
- The engine fetch of wispolicyforum.org returned HTTP 511.
- The agent then retried the same URL with the client's WebFetch and graded Medicaid $1.8B, DCF $691.8M and tips/overtime $429.8M from it.
- Its claim text says the quotes came through a summarizing fetch.

No further resolution is needed for q8.

## Recipe check

No recipe applies beyond fact-check-a-news-article, which the agent used. A recipe hint to look for double counting in agency budget-request totals is worth considering if the miss recurs. This is the first instance, so no change is made.
