# Judge — news q8, Smart Cities Dive "City budgets under pressure as revenue growth slows" (NLC City Fiscal Conditions 2026, 2026-11-23), 2026-11-29

**Question/claim:** Fact-check the article's relay of the National League of Cities' 2026 City Fiscal Conditions report: 47% of finance officers better able to meet needs in FY2026, down from 64% in FY2024 and five points below the prior year; a 61% majority expect to be less able in FY2027; constant-dollar general fund revenue projected down 2.8%; income tax −8.8%, sales tax −5.9%, property tax flat; public safety about half of general fund spending; nearly a third saw aid decline; quotes from NLC's Farhad Kaab Omeyr. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today; askamerica's answer judged here is its post-recipe rerun (see Resolution). Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Source access | NLC landing page only | NLC 2026 report PDF (36 pp), NLC 2025 report PDF, NLC press release, Chandler results; warehouse `econ.fred_indicators` | NLC landing page and 2026 report PDF |
| Overall grade | 1 (provisional) | 0 (engine-computed), two framing flags | 1 |
| Claims graded | about 11, six not checkable | 13 | 15 |
| 47% / 64% / five-point drop | verified / partly / not confirmed | true (52% to 47%, also in the 2025 report) | match |
| 61% less able FY27 | consistent with 39% | true (report p.20) | match |
| −2.8%, −8.8%, −5.9%, property flat | not checkable | true; notes −8.8% is a 2026 estimate worded as fact | match; budgeted, constant 2017 dollars |
| Public safety "about half" | not checkable | mostly true: report narrative says half, its Figure 3 shows 43/40/40%, down from 54-60% in the 2025 report | overstated: Figure 3 shows 43/40/40% |
| Kaab Omeyr quotes | not checkable | sales tax "marginally higher" true (about +3% real from end-2019 using NLC's own table); property taxes "so high in 2022-24" partially false (real −2.9%, +5.1%, +4.0%) | not checkable |
| Labor-market cause | n/a | unsupported: NLC's attribution, untested; BLS unemployment fell 4.5% to 4.1% Nov 2025-Oct 2026 | n/a |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

I downloaded the report PDF (nlc.org/wp-content/uploads/2026/11/2026-City-Fiscal-Conditions-Report-web.pdf, 36 pages, public) and extracted its text. It states "a 61-percent majority expect to be less able"; the survey row "2025 52 48 2026 47 53 2027 39 61"; "a year-over-year decline of 2.8 percent for FY2026"; "municipal income tax receipts contracting by 8.8 percent"; "an anticipated 5.9-percent decline in sales tax collections"; and the appendix row "2026 (Estimate) -5.9 -8.8 0.1". That row also carries "2022 11.1 7.7 -2.9 2023 5.0 1.5 5.1 2024 -0.8 8.0 4.0" (sales, income, property). Askamerica's property-tax figures (−2.9%, +5.1%, +4.0%) are the third column of those rows, so its partially-false grade on the "so high during 2022 to 2024" quote is read correctly from NLC's own data: real property revenue fell in 2022.

Askamerica and expert agree on every report figure, and both found the public-safety discrepancy between the report's narrative and its own Figure 3. Askamerica went further on the two quotes and on the article's causal attribution, testing each against NLC's appendix table or the BLS series. Expert graded both quotes not checkable, though the property-tax quote can be checked against the same report.

Askamerica's 0 rating against expert's 1: the public-safety item is "mostly true" in askamerica's grading and the property quote "partially false"; the engine scores the piece's own claims, and the article relays NLC faithfully. Either grade is defensible; askamerica states both framing problems in its text.

Everyman read only the landing page and left the central revenue figures not checkable; its verdicts are correct but thin.

Shape: Kaab Omeyr statements are `subject_claims` with speaker. Compliant.

## Ranking rationale

1. askamerica. Read both years' reports, matched every relayed figure, found the narrative-vs-figure gap on public safety, and was the only arm to test the quoted official's claims and the article's causal attribution against data.
2. expert. Same report figures and the same public-safety catch, with a well-calibrated grade; left the quotes untested. Close behind askamerica.
3. everyman. Correct but stopped at the landing page; most figures not checkable.

## Severity invariant

No flag on this final ranking. The first-pass askamerica answer (before the recipe change) ranked below everyman: it stopped at the landing page, called the report gated, and graded the 61% claim partially false from the 39% complement. That severity case is recorded in the run log and the final report.

## Recipe check and resolution

Resolution (one): recipe `fact-check-a-news-article` step 19 plus triggers ("report finds", "survey found", "according to the report", "annual report", "finance officers"): open the report document a landing page points to before grading its figures; "gated" only after that link refuses; no false/partially false verdict derived from a different summary figure. Rebuilt, smoke-tested and installed to engine-dev; the rerun opened the PDF (it reports finding the link by URL pattern, since the landing page fetch did not expose it) and graded every report figure from the document. Fix confirmed on this story.
