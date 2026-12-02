# Judge — news q7, KJZZ "Firearms trafficked from Maricopa County to Mexico more than tripled from 2021 to 2025" (2026-11-30), 2026-12-02

**Question/claim:** Fact-check KJZZ's report of a Stop US Arms to Mexico study of ATF trace data (2021 through May 2026): US-traced guns recovered in Mexico nearly doubled 2021-2025; guns traced to Maricopa County more than tripled; Mexico says at least 70% of recovered guns come from the US; Arizona and Maricopa are a dominant source; AK-47-style rifles fuel cartel violence (John Lindsay-Poland). Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 | 2 | 2 |
| "Nearly doubled" | matches the study's wording; ATF counts not checked | partially false: ATF US-sourced total 15,084 to 22,817 (+51%); only purchaser-identified traces nearly doubled (7,608 to 13,609, +79%) | supported by the study's +85%; ATF counts not checked |
| Maricopa "more than tripled" | study contradicts itself (tripled/41% vs quadrupled/36%) | unsupported: study not found, ATF publishes no county table | same internal contradiction; study compares 2021-22 with 2024-25, not 2021 with 2025 |
| "At least 70%" | ATF ~67-71%; GAO 68% (2020-24) | mostly true: ATF 65-67.5% 2020-23, 70.0% 2024, 71.0% 2025; GAO 68% | not checked; notes it is usually a share of traced guns |
| AK-47-style rifles | finding supported, violence link is opinion | mostly true: rifles 29% to 39% of traces; no AK-specific share | 2,184 of 4,027 short time-to-crime guns were 7.62-caliber |
| Framing | traces show first retail sale, not trafficking; more trace requests; single source | traces are not a sample (ATF's own warning); purchaser-identification rate rose 50% to 60%; 2025 spike year; single source | traced is not trafficked; single source |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

The deciding evidence is ATF's own published Mexico tables, which only askamerica read. Its figures (US-sourced 15,084 in 2021 to 22,817 in 2025; purchaser-identified 7,608 to 13,609) explain why the study's +85% and ATF's headline total disagree: the study counts a narrower set of traces, and the share of traces with an identified purchaser itself rose from about 50% to 60%, which inflates any growth figure built on that subset. That is the most important caveat on the piece's central numbers, and neither unaided persona had the data to make it.

Askamerica did not find the study, so it graded the Maricopa claim unsupported. Both unaided personas found the study text and its internal contradiction (tripled/41% in the executive summary vs quadrupled/36% elsewhere). Expert also found that the study's "tripled" compares two-year blocks (2021-22 vs 2024-25), not the single years KJZZ's headline names. These are real findings askamerica missed.

Claim shape: Lindsay-Poland's statements are `subject_claims` with `speaker`; the study and Mexico's government figure are `fidelity`. Compliant.

## Ranking rationale

1. **askamerica** — the only answer that tests the study's figures against ATF's primary tables, with a specific, quantified reason the advocacy figure overstates the rise. Its gap is not locating the study for the county claim.
2. **expert** — read the study, found its internal contradiction and the period mismatch, and added caliber data; did not check ATF's own counts.
3. **everyman** — found the contradiction and ATF's 70% shares; no period or count analysis.

What would change it: if the county claim is weighed as the central question (it is the headline), the unaided personas' study reads would count for more, and expert could lead. Askamerica's ATF analysis bears on both the national and county figures, which keeps it first.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Askamerica's failure to locate the advocacy study is the pattern item 19 of `fact-check-a-news-article` already covers (open the named report before grading its figures); this is a recurrence, but askamerica ranked first and the rule exists. ATF trace data is not in the warehouse; filed as govdata-ops #1845.
