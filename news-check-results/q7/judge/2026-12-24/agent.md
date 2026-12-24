# Judge — news q7 NC Health News, North Carolina jail population record, 2026-12-24

**Question/claim:** Fact-check https://www.northcarolinahealthnews.org/2026/12/21/nc-jail-population-hits-record-high-crowding/

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A case-insensitive search for "askamerica" finds nothing in the everyman answer, the expert answer or the expert report. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | about 55 table rows plus 10 quote rows | 70 in claims.json | 49 claim rows plus 16 quote groups |
| Central claim | holds | true | holds; record rests on the SCSJ series |
| Data used | DHHS Dec. 10 report, SCSJ, crime report, news | own transcription of the DHHS report, sheriff slides, crime report, Vera, warehouse crime and arrests | DHHS report, sheriff slides, SCSJ, statute, DAC memo, crime report, Vera |
| Window | Jan–Nov 2026 | Jan–Nov 2026 | Jan–Nov 2026 |
| September total | 24,256 (wrong) | 24,256 (wrong; article graded loose) | 24,285 (correct) |
| Visual | none | report and dashboard | report and dashboard |

## Verification

**Central claim (checked by me).**
- The SCSJ release gives 22,956 for July 2026 and 19,531 a year earlier. It gives a prior peak of 20,726 in 2019 and calls the rise the largest one-year jump since 1986.
- The Crime Commission PDF gives violent -5.8%, property -11.9%, murder -12.4%, robbery -17.7%, firearm homicide -14.1%, from 221 agencies covering 60% of residents.
- This supports all three arms' verdict on the central claim.

**September total.** I extracted the DHHS PDF and placed cells by their column position. Clay County has a blank August and 29 in September. The correct September sum is 24,285, exactly the article's figure. July is 23,883.
- Expert is right: "Reproduced exactly".
- Everyman is wrong: "I get 24,256 from the same report, 29 short". It put Clay's 29 in August. Its Bladen remark (September "about 24,030", August 24,034) rests on the same shift.
- Askamerica is wrong and it cost more: "Claim says at least 24,285; own transcription sums to 24,256." Its transcription puts 29 in August. It published a mismatch against a correct figure and graded the article "mostly true" for it.

**Jail North, 721 beds.** The DHHS report lists "Mecklenburg County Jail North Capacity 721". Askamerica's own transcription has the row ('Meck Jail North', 721). It still graded the claim "unsupported" and wrote that "the 721-bed size appears only in this outlet". This is false. Everyman graded it True from the state report. Expert graded it Supported.

**Vera 2020 to 2021.** The state file shows 11,113 (2020) and 17,214 (2021), as askamerica says. It also shows 20,343 in 2019, and rated capacity in the same file falls from 22,873 (2019) to 12,248 (2020). That points to incomplete county reporting in 2020 and after. I did not confirm this in Vera's documentation. Askamerica used the jump, with no coverage check, to grade the article's "largest since 1986" line and a Sussman quote as overreach, and put it under "Misleading framing". Expert looked at the same file and said it "neither confirms nor refutes". Expert's handling is the sound one.

**Other figures.**
- 40 jails over capacity, 21 more at 90% or above, 16 over in every reported month, 23 under 70%, capacity 26,567: all reproduce from the PDF.
- Nash capacity 261, April 330: reproduce. All arms flag the 307.
- Mecklenburg uptown October 2,033 and Jail North 191: reproduce.
- Union County voters rejected the $200 million jail bond on Nov. 3 (web search: WBTV, WFAE). Expert caught this. The other two did not.
- The Mecklenburg legistar slides returned 403 to me. I could not confirm 2,050 and 194. Expert and askamerica quote the same values. Everyman could not read them and reached the same scope concern from October state data, and labelled it an inference.

**Askamerica report versus answer.** report.html contains no Pinocchio rating. It shows per-party Honesty scores (author 88/100). So there is no engine grade to set against "1 Pinocchio" in agent.md. The report headline says "1 claim could not be confirmed", but claims.json has 14 "unsupported" (1 author, 13 subject). agent.md discloses this; the headline still misleads.

**Grading without evidence.** Askamerica graded some claims "true" on the same outlet alone, for example the Scotland three-to-a-cell account ("Same outlet only"). Expert marked that "Not checkable here". Everyman marked it "Secondary (same outlet)".

**Coverage.**

| Point | everyman | askamerica | expert |
|---|---|---|---|
| Union bond rejected | no | no | yes |
| Closed prison beds rose despite reopenings | yes | no | yes |
| Property tax amendment already passed | yes | yes | yes |
| Rise began before Iryna's Law | partly (its date is a week after the law) | yes | yes |
| Arrest evidence limits | no | yes | yes |
| Bladen outlier in September | yes | no | yes |

## Ranking rationale

1. **expert.** It is the only arm with the correct September total. It has the Union bond omission, the closed-bed rise, the prison backlog series that bears on cause, the statute text on cashless release, and calibrated "not checkable" marks. It reads the Mecklenburg primary source. Its weakness is length and dense prose.
2. **everyman.** Right grade and right central verdict. It catches the closed-bed rise, the stale tax framing and Bladen, and states its limits. It has the same 29-person slip as askamerica, so that error does not separate the two. It misses the Union bond and could not read the sheriff's slides. It also says it read pages through a summarizing tool and did not see the article verbatim.
3. **askamerica.** Same grade. It read the sheriff's slides, which everyman could not, and it states the arrest limits well. It is placed third for two errors everyman did not make: a false "unsupported" on 721 against its own loaded row, and an unchecked Vera jump used as counter-evidence against the article and a named person. It also misses the Union bond, the closed-bed rise and the Bladen outlier.

**What would change the ranking.** Askamerica would pass everyman if it had graded 721 true and had dropped or qualified the Vera comparison. Everyman would pass expert only if expert's September total or Union finding failed a check; both held.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Concrete cause: unverified handling of its own evidence. A PDF table with blank cells was transcribed with a value in the wrong month. Its own transcribed 721 row was not consulted before grading "unsupported". An external series with a likely coverage break was used as counter-evidence without a coverage check.

## Recipe check

- `fact-check-a-news-article` already covers reading the primary release, trend and record claims, and grading "unsupported" only after a search. My keyword scan of it found no step for transcribing a table with blank cells or for checking an external series' coverage before using it against a claim.
- `crime-series-reporting-coverage-instability` covers coverage breaks for the crime tables only. `unfetchable-source-is-unverifiable` does not apply to these faults.
- Broaden `fact-check-a-news-article` (process only):
  1. When loading a PDF table with define_dataset, keep one column per period. Where a row yields fewer values than columns, do not assume which column is blank; refetch with `find` on that row or mark the cell unresolved. Before calling a total off, check whether the gap equals a single cell in a short row.
  2. Before grading a figure "unsupported", query the loaded table for it, including capacity and descriptor columns.
  3. Before using an outside series as counter-evidence, query its row counts or a fixed descriptor total (such as rated capacity) by year. If it breaks, do not grade on it.
  4. Before summing, list cells far from the same row's other periods.
  5. Match a population to the same facility scope as its capacity.
  6. For each county or project the article lists as planning construction, search for a referendum or board vote.
- Patterns from expert worth teaching: items 4 and 6, and reading sentenced-person backlog counts as part of a jail population cause claim.

Cause class is (b). A jail table in the warehouse would have prevented the two transcription faults, but not the Vera one or the missed omissions, and both other arms worked from the same PDF.

Proposed resolution: b — broaden `fact-check-a-news-article` with table-transcription checks, a query of the loaded data before "unsupported", and a coverage check before using an outside series as counter-evidence.

## Corpus gaps stated

- agent.md: "AskAmerica has no county jail population or capacity table."
- claims.json, central claim: "The warehouse holds no county jail population table."
- report_issue (sourcing): "No county jail population / capacity table (NC DHSR confinement reports, Vera incarceration trends)".
- report_issue (defect, diagnostics, not a data gap): "preview_report treats an earlier (July 14) issue of a report as a later issue than the Dec 10 issue".
- agent.md: "Warehouse arrests rose 3.7% in 2025 (agency coverage not checked). 2026 is a partial total with no month coverage."
- "Not checkable here" grades (all opinion or judgment, none blamed on the warehouse):
  - "I'm very concerned that the numbers are going to keep climbing": "An expression of concern about the future, which no evidence can test."
  - "100 percent attributed": "Her stated judgment about how much weight one cause deserves."
  - McFadden "bad situation for safety": "A judgment about risk that no evidence here can test."
  - Woollard big jails "concerning": "A statement of concern and general judgment."
  - Moore tension in dorms: "His personal observation of mood inside the jail."
  - Earnhardt on budgets: "A general judgment about how budgets ought to respond."
  - "can't just build your way out of it": "A policy judgment."
  - Perdue "get us to 2029": "His statement of his own aim."
  - Sussman "not thoughtfully addressing": "A policy judgment."

## Open items for the orchestrator (need a live query)

- `crime.cde_arrests` NC totals 234,727 (2024) and 243,337 (2025) behind "arrests rose 3.7%". The logged query (seq 90) reads the 'Arrestee Sex' section. Agency coverage was not checked, yet the figure was used, together with SCSJ's two-city arrest figures, to grade a Sussman claim as overreach.
- Whether the engine's web_fetch PDF text drops blank cells without warning. If it does, a tool-side note is worth adding as well.
