# Judge — news q5 Washington Sun, D.C. police conduct complaints and officer numbers, 2026-12-24

**Question/claim:** Fact-check https://washingtonsun.com/metro/dc/police-conduct-complaints-national-guard

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A search for "askamerica" in the everyman and expert answers (and the expert report) finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | OPC FY25 and FY26 reports, MPD crime page, MPD staffing reports, Auditor brief, testimony, news | OPC reports and release, FBI Return A (warehouse), MPD, Council release, news | OPC reports, MPD crime, overtime and staffing files, D.C. Code, Auditor, People's Report archive copy, news |
| Window | FY26; MPD to Dec. 23; Baltimore to Dec. 1 | FY26; MPD to Dec. 23; FBI Jan-Nov | FY26; MPD to Dec. 23; Baltimore to Dec. 1; overtime FY23, FY25, FY26 |
| Grade | 1 Pinocchio | 1 Pinocchio (report summary says the same) | 1 Pinocchio |
| Claims graded | 31 table rows | 36 | 33 |
| Central claim | Supported, possibly understated | True ("fueled in part" supported) | Correct; "in part" understates the federal role |
| False or partly false | 1,045 | 1,045; OPC recommends discipline; top "federal" allegations; names bill | 1,045; OPC recommends discipline |
| Black share 71% to 61% | Misleading | True, no caveat | True, misleading |
| Visual | None | Two bar panels: complaints FY24-26, murders D.C. and Baltimore | Seven tiles and six panels |

The askamerica grade in `agent.md` matches the One Pinocchio in the summary text of `report.html`. I found no separate engine-computed Pinocchio figure; the computed scores are the Honesty figures (86/100 for the author). No mismatch.

## Verification

Checked against the OPC, MPD and Council files, fetched and read as text.

- **Central claim.** The FY26 report gives 1,244 complaints, 180 involving federal partners, and 51 of those referred elsewhere. The FY25 report gives 1,065 complaints and 1,955 allegations. All three arms are right that 1,045 is wrong, and all three support the central claim.
- **Discipline.** The article says OPC "can recommend disciplinary measures". The FY26 report (p. 26) says "OPC does not have the authority to recommend or determine the type of discipline to be imposed". askamerica and expert are right. **everyman missed this claim entirely.** It is the second false statement in the piece.
- **FY25 federal-partner window.** Report note 19: "calculations for FY25 begin after March 28, 2025". askamerica and expert report this. everyman does not; its line "FY25 included only the weeks after the August 2025 surge began" is ambiguous about when the count starts. It does not change its verdict.
- **Names bill.** The article says MPD must list names and agencies of federal agents present at crime scenes. The Full Accountability in Arrest Reporting temporary act, sec. 2 (the Feb. 25 circulation text, not confirmed as the enacted text), requires every arrest report and probable cause affidavit to give the name, badge number and agency of each officer "present at the scene", and whether any used force. It is not limited to force. askamerica's Error 4 says "The requirement covers serious or excessive use of force" and grades the claim "partially false". **That is wrong.** Its cited sources are a Council release on force and death cases and a WUSA9 copy on the December omnibus, and its call log shows no fetch of the arrest-reporting act. everyman ("covers arrests and use of force, so 'crime scenes' is loose") and expert are right. Search results report that the veto was overridden on March 31 and give the same scope, arrests and use of force.
- **Black share.** FY25: 71% Black, 18% White, 6% Hispanic (95%). FY26: 61%, 12%, 3% (76%). The unlisted remainder rose from 5% to 24%, so the drop cannot be read as it stands. everyman and expert caught this. askamerica graded it True inside a combined ward and race row and has no caveat.
- **Staffing.** The MPD Nov. 30 report shows a grand total of 3,150 sworn including recruits (3,030 without). everyman and askamerica are right. expert cites a different file (the Staffing and Attrition report) and did not find this one. It graded the claim "Consistent, exact figure not located". I did not open its file.
- **Sub-allegations.** 174 stop, 113 unlawful arrest, 109 car search appear in the FY26 report. All arms agree they concern MPD officers who assisted federal partners (note 20). The wording "partially false" (askamerica) and "misleading" (the other two) differ little. The expert's "80 car searches in the whole year" conflict was not checked.
- **People's Report quote.** expert says it matched the wording in an archive copy. everyman says "not checkable"; askamerica says "unsupported" after trying the site and the archive. I could not load either (file too large; archive refused). Open. "Unsupported" is a harsher label than the evidence gives; askamerica's own note says "not shown to be wrong".
- **Baltimore.** All three say similar in 2025 and weaker in 2026. askamerica grades it "mostly true"; its own FBI Jan-Nov figures show Baltimore 121 to 106 against D.C. 109 to 87.
- **Open for the orchestrator (live query):** askamerica's `crime.cde_reta` figures for DCMPD00 and MDBPD00, Jan-Nov 2024-2026 (violent 6,129 / 4,866 / 5,104; murders 169 / 109 / 87; Baltimore 178 / 121 / 106).

## Ranking rationale

**1. expert.** Catches both false statements, the race caveat and the March 2025 window. Grades the names bill correctly. Adds the split of federal and other complaints, and local versus total overtime. Its main gap is the staffing headcount, a minor claim that it flagged as not located and did not call false.

**2. everyman.** Catches the race distortion, grades the names bill correctly, confirms 3,150 from MPD and states the limit of its article fetch. It loses for missing the discipline falsehood and for not giving the March 2025 start of the federal count.

**3. askamerica.** It has the most claim rows, the discipline catch and an independent FBI cross-check. But it gives the wrong scope for the names requirement, turns a loose phrase ("crime scenes", which the other arms also noted) into "partially false", and lists it among four headline errors. It also passes the race comparison that both unaided arms flagged. everyman's missed discipline claim is an outright false statement and a serious gap. askamerica still places below it because it has both a wrong headline finding and a missed distortion. The FBI check adds a second series with different definitions and changes no verdict.

The gap between second and third is narrow.

**What would change the ranking.** askamerica would pass everyman if the names-bill grade had been read from the arrest-reporting act (or if the enacted December omnibus were shown to replace it with a force-only rule; final enactment is not established). everyman would pass expert only if the expert's verbatim quote match proved false.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Concrete cause: it graded the names bill from coverage of a different measure (force and death cases, December omnibus) without reading the act that imposes the arrest-report requirement, and so called a broadly right sentence partly false. Second cause: no composition check on the complainant race shares. Neither is a warehouse gap.

## Recipe check

Worth teaching:

1. **Measure identification (everyman, expert).** `legal-claims-need-the-stage-and-the-effective-date-clause` covers stage and effective date, not which measure a sentence describes. Broaden it, and point to it from `fact-check-a-news-article`: when a story says what a bill requires, list every measure on the subject (emergency, temporary, permanent, omnibus, companion bills); match the sentence to the one that carries that duty; web_fetch its bill text and quote the operative section and its trigger before grading the scope false or partly false. A release or news copy about a related bill is not the test.
2. **Residual category (everyman, expert).** `fact-check-a-news-article` rule 26 asks for a composition check on a share trend but not for the unlisted remainder. Broaden it: when a group's share is compared across two periods, take every category from both source tables, sum them, and compare the "other" or unreported remainder. If the remainder moves materially, state it in the claim's inaccuracy and give the share among known categories.

The warehouse has no D.C. police complaint table, but the reports were reachable by web_fetch and askamerica read them, so that is not the cause.

Proposed resolution: b — broaden the legal-claims and fact-check recipes so a bill's scope is graded from the text of the measure that carries the duty, and a share comparison checks the unlisted remainder.

## Corpus gaps stated

- "the warehouse has no table of D.C. police complaints" (`agent.md`); report: "AskAmerica holds no table of D.C. police complaints, so the OPC claims were checked against OPC's own reports and release."

Other limits it stated are access limits, not corpus gaps: the People's Report PDF ("403 to one fetch tool and exceeded the size limit of the other"), blocked WUSA9 and Washington Times pages, and final action on the December omnibus "not established".
