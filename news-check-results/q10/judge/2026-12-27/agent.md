# Judge — news q10, 2026-12-27

**Question/claim:** Fact-check Willamette Week / OJP, "New Law Unmasks Oregon's Absenteeism Problems Far Earlier in the School Year" (Dec. 21, 2026). Central claim: nearly a quarter of Oregon students were chronically absent in the first month of 2026-27, in a state ranked second-worst nationally in 2023.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
A grep of the everyman and expert answers (and expert's HTML report) for "askamerica" finds nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | about 28 (23 table rows plus quotes) | 20 table rows in agent.md, 22 in claims.json | 27 |
| Central claim | True, 24.4%. "Second to last" imprecise | True, 24.4%. Rank "mostly true" | True, 24.4%. Rank "mostly true" |
| Data used | ODE first-period file, ODE 2025-26 annual file, AHR | ODE release and press, article's own chart, EdFacts 2020-21 to 2022-23 | ODE files (current and annual), AHR, FutureEd, statute, testimony |
| Statewide grade and race rows read | Yes | No | Yes |
| Visual | none | report and board | board and page |

Report rating versus agent.md for askamerica: report.html says "Rating: about 1 Pinocchio" and agent.md says "1 Pinocchio". No mismatch.

## Verification

I downloaded both ODE spreadsheets and the ODE explainer and read them.

- **Central claim.** State of Oregon, Total, July 1 to Oct. 1: 524,230 enrolled, 396,502 regular attenders, 75.6%, so 24.4% chronically absent. All three "True" verdicts are supported. The copy at the /transparency/ address askamerica used holds the same statewide rows.
- **Rank.** AHR (2022-23) lists Oregon 50th of 50 at 43.8%, with D.C. at 46.7% unranked. All three arms state this correctly.
- **Grades and groups.** Grade 12 has 61% regular attenders (39.0%). Grades 2, 3, 4 are 19.1, 19.1, 19.6%. Asian is 14.3%, White 22.3%. These match everyman and expert. askamerica wrote that the grade figures were "matched only against the article's own chart of ODE data and are not independently confirmed" and that the current statewide Asian and race rows were "not read". Those rows are in the file: they are the last 29 of 29,739 rows (29711 to 29739). Its report goes further and states that "the ODE workbook showed no statewide row" and that "the statewide race rows were not found". The first statement is false. askamerica still graded grade 12 "True". Its only same-figure source was the article itself, so that verdict was not earned by its evidence, although it turns out to be right.
- **Race claim.** askamerica graded it on 2022-23 rates it built itself (EdFacts counts divided by CCD enrollment), plus a district story. The report prints these ("Pacific Islander 64.8 ...") labelled "approximate". The current ODE file answers the claim directly.
- **Annual rate.** 2025-26 State Level, All Students: 514,147 enrolled, 165,616 chronically absent, 32.2%. everyman and expert report it. askamerica's agent.md does not.
- **ODE explainer.** It says the periodic reports "supplement, but do not replace" the annual release, are "not directly comparable", and that "Attendance rates typically decline over the course of the year". All three give the first two points. everyman gives the third. expert says rates usually rise (absence) during the year. askamerica's agent.md omits it.
- **Same window, 2022.** askamerica says about 32% chronically absent. OPB's Dec. 17 story says the same. Only askamerica reports this figure. It is a useful addition. KATU confirms a slight rise in regular attendance from last year, which everyman and askamerica report and expert leaves out.
- **OJP "past year".** askamerica says "Series dates to May 2025". The series page says only that the team has been talking to people "Since May 2025". The earliest listed story is Nov. 12, 2025, as everyman and expert say. The verdict (True) is unaffected but the stated fact is wrong.
- **Dec. 15 caption.** OPB confirms the meeting date and a "Save Our Schools" display. It says nothing about illumination. everyman's "partly checkable" is the most careful. askamerica and expert both graded the caption True on a display alone.
- **Calibration.** askamerica graded two Pope quotes True (the "49th state" line and "slows down the scope and sequence", the latter with a note that the linked story lacks the wording). everyman and expert marked the quotes not checkable and assessed the substance separately, which is better calibrated.
- **Coverage.** askamerica did not grade the author bios. everyman and expert did.
- **Law change.** everyman and expert treat the "law changed the calculation" sentence as materially misleading. askamerica grades it "mostly true" with the same facts. The article does say "in the reports", so either weight is defensible.

The BIE rate behind "third worst" (54.4%) is printed in askamerica's report from its warehouse query; I did not check it elsewhere.

Open item for the orchestrator (live query needed): whether edu.edfacts_chronic_absenteeism has no rate_pct for race subgroups. askamerica's CCD division suggests so, but I cannot tell from the log.

## Ranking rationale

1. **expert.** It read the current statewide rows and two years of annual data, graded 27 claims in one numbered table with evidence for each, and separated "misleading" (the method sentence) from "unsupported" (more students, mobile groups). Its rank discussion shows why "second to last in 2023" depends on source and year, and it noted that a 75-day rule cannot apply to a window ending Oct. 1. Weaknesses: it omits the slight improvement over the same period last year, it is long, and 2 Pinocchios is a judgment call, which it says itself.
2. **everyman.** It read the statewide rows, so every subgroup verdict rests on the primary file. It gives the two main faults and the two key cautions briefly, and marks the unconfirmable quotes and photo detail as not checkable. Weaker than expert on rank history and rigor about the mobile-student claim.
3. **askamerica.** Its central verdict, law reading, resignation timing and same-window comparison are good. It places last because it did not read the current statewide rows: grade and Asian claims rest on the article's own chart, the race claim rests on old proxy rates, and the annual 32.2% is missing. It also misdates the OJP series. Its summary line ("biased and accurate") reads badly, and the list of excluded jurisdictions adds little to a fact check.

**What would change the ranking:** had askamerica read the State of Oregon rows, its 2022 comparison would likely put it above everyman.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Concrete cause: the statewide rows of the ODE first-period spreadsheet never reached askamerica. It asked for them correctly: calls.jsonl seq 45 and 53 call web_fetch with the right sheet name, max_rows_per_sheet=40000 (above the 29,739 rows) and `find` terms that include "524230" (seq 45) and "State of Oregon" (seq 53). Both match rows 29711 onward. It still concluded the workbook had no statewide row. My inference is that `find` on a spreadsheet searches only a size-capped part of the sheet and does not make that clear. The log records no tool responses, so this needs confirming. askamerica then fell back to the article's own chart and 2022-23 proxy rates.

## Recipe check

- `fact-check-a-news-article` already says to check sub-national figures against the release's own table, and mentions `rows_containing` for large data files in the vote-share step. The method was reachable; the tool call that should have worked apparently did not.
  - Guardrail (McpServer.java, web_fetch on spreadsheets): `find` must search every row, or say plainly that the sheet was cut off and how many rows were not searched. A pointer to `rows_containing` is secondary. The orchestrator should replay seq 45 and 53 to confirm.
  - Recipe broadening (same id): an article's own chart is a fidelity check only, not confirmation of its figures.
- From expert, not reached by askamerica: EdFacts chronic absenteeism and a state's own annual rate can use different enrollment floors. New or broadened recipe (no existing id found by keyword): in edu.edfacts_chronic_absenteeism, treat rate_pct as the federal-criteria measure; before comparing it with a state-published rate, read the state's definition (enrollment floor, snapshot date) and report the gap between the two for the same year. ODE's explainer says its periodic reports use the EdFacts criteria.
- From everyman and askamerica: an early-year rate needs the same-window prior figure and the agency's caution about how rates move during the year.

Proposed resolution: c — web_fetch `find` on a large spreadsheet must search all rows or state that the sheet was cut off and how much was not searched.

## Corpus gaps stated

- "The AskAmerica warehouse holds U.S. EdFacts chronic absenteeism for 2020-21 to 2022-23 only." (No current-year ODE periodic data; current figures, the law and the resignation were checked outside it.)
- "Current statewide Asian figure not read" / "Current statewide race rows not read"; report: "the ODE workbook showed no statewide row" (a fetch failure and a false statement about the source, not a warehouse gap).
- "If you wait..." graded not checkable: "A policy judgment about timing that no evidence can settle."
- "This is a wake-up call..." graded not checkable: "A recommendation and judgment of urgency that no evidence can test."
