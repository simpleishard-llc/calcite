# Judge — news q10 Agri-Pulse, APHIS staff cuts and foreign animal disease response, 2026-12-23

**Question/claim:** Fact-check https://www.agri-pulse.com/articles/25690-staff-cuts-could-impede-aphis-response-to-foreign-animal-diseases

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert `agent.md` files and the expert report finds no mention of "askamerica". No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 27 table and error rows, one overlapping | 27 (16 true, 6 mostly true, 1 partially false, 1 false, 3 unsupported) | 32 |
| Central claim (GAO finds cuts could impede response) | True | True | Mostly true |
| Data used | GAO report, OPM separation files | GAO-27-108210, GAO-27-108734, APHIS FY2025 annual report, warehouse OPM headcount and flows | GAO report, OPM headcount, accessions and separations files |
| Window | Dec 2024 to Jun 2026 | Dec 2024 to Oct 2026 | Dec 2024 to Oct 2026 |
| 74% claim | False; about 50% | False; 52.4% to Mar 2026 (GAO), about 48% to Jun 2026 | False; 48-50% |
| Flagged as misleading | CBP "not affected" omitted; recommendation split; timing | None | CBP agriculture specialists -2%; CBP "not affected" omitted; concern shown as finding |
| Visual | None | Dashboard (headcount line, 74% bar, vet card) | Five-panel dashboard |

## Verification

**Central claim.** True. GAO-27-108210 has a section headed "Decrease in APHIS Staff Could Hamper APHIS's and CBP's Risk Management Efforts". The body attributes the concern to "APHIS officials and stakeholders". The headline is backed. This supports the True of askamerica and everyman. Expert's "Mostly true" is stricter than needed.

**Headcounts.** The GAO PDF reads "from 8,637 to 6,856" and "from 774 ... to 633". All three match.

**74%.** All three call it false and explain it the same way: 1,324 divided by the net drop of 1,781. GAO-27-108734 Table 16 (checked) reads "DRP total 1,324 52.4" for January 2025 to March 2026. askamerica alone found this.

- Table 16 reaches 1,324 by March 2026. Dividing 1,324 by separations through June mixes two windows. askamerica said so ("counted to March, over 2,757 OPM separations to June"). Expert and everyman did not.
- Expert and everyman report 1,370 flagged departures through June. The extra three months may explain the gap from 1,324. Expert left this unresolved.
- Separations: everyman 2,746, askamerica and expert 2,757. The difference does not change any verdict.

**CBP agriculture specialists.** Expert's claim is correct. GAO appendix II reads: "decreased by about 2 percent from 2,868 at the end of December 2024, to 2,821 at the end of June 2026." The same passage says the count is up about 20% since 2010, which expert did not mention. askamerica and everyman missed the 2% fall. askamerica's GAO reads covered PDF pages 1-48 (`calls.jsonl` seq 4, 7, 22, 36, 37). The figure is on page 50. Page 4, which it read, lists "Figure 9" on agriculture specialist staff levels.

**Recommendations.** Everyman is right that only Recommendation 1 is about workforce planning. The other ten concern APHIS-CBP coordination.

**USDA training figures.** The APHIS FY2025 annual report (checked) states 120, 1,944, 620, 24, 13, 13 and 40. askamerica read it and is correct. Expert graded the same figures True from search excerpts, also correct. Everyman graded the 24 field trainers "Not checkable here"; that was checkable and is a miss.

**"APHIS did not respond to GAO."** GAO says APHIS "did not comment". askamerica (mostly true) and everyman ("misstated") are calibrated. Expert's flat False is harsh.

**Unprovable items.** Expert uses "Not checkable here" for the lead time, the zero detections and the 13 hires. askamerica grades the same three "unsupported". Expert's label fits the first two better, since no source could settle them here.

**Engine rating against stated grade.** The report summary says "One Pinocchio", which matches `agent.md`. No mismatch. The engine's own panel shows Honesty 82/100 for the author and 92/100 for the USDA spokesperson.

**askamerica report problems.**
- The panel labels the spokesperson "Bias +100/100 — very biased". That label rests on items graded unsupported or mostly true, mostly for lack of evidence. A reader would take it as a finding against USDA.
- It prints "Citejacking" on the 74% claim. The article's error is bad arithmetic.
- The report summary says the veterinarian numbers "check out against OPM data". `agent.md` and the report's coverage note say the warehouse has no veterinarian headcount and that 774 and 633 were checked against GAO only.
- The dashboard line chart spaces gaps of two years, one year and four months equally.

## Ranking rationale

1. **expert.** Widest claim coverage. Rebuilt all four headcounts from OPM, including veterinarians. Found the CBP agriculture specialist fall, which GAO confirms and which undercuts the article's "+5%" comparison. Used "Not checkable here" well. Weak points: the flat False on "did not respond", a grade of 2 that rests heavily on one figure, and reliance on search excerpts for USDA numbers.
2. **askamerica.** Right central verdict and a better calibrated grade. Best primary sourcing on two points: GAO's own 52.4% and the FY2025 annual report. It opened the USDA action plan, which the others did not. It ranks second because it reported "No materially misleading framing" and passed `applies: false`, although its own context list held CBP's statement that inspections were unaffected. It missed the specialist fall. The report also carries the labelling problems above.
3. **everyman.** Correct and concise, with its own OPM separation count. It caught the recommendation split. It has less coverage, no visual, a missed checkable figure, and it read the article in excerpts.

**What would change the ranking.** askamerica would rank first had it reported the CBP specialist fall and flagged the omitted CBP counter-finding as framing. A reader who weighs primary documents and grade calibration above coverage and omissions could already put askamerica first; the margin is small.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Aggregate versus the group that does the work (expert).** When a piece compares agency-wide headcounts to make a point about one function, check the occupation that performs it. Here CBP rose 5% while its agriculture specialists fell 2%. `share-of-total-driven-by-one-subgroup` is related. `fact-check-a-news-article` should be broadened. Warehouse method: `officials.federal_workforce_flows`, filtered on `agency_subelement_code` and `occupational_series_code` (0401 for agriculture specialists), separations against accessions. Flows give the direction of change, not headcount. Also read the GAO report's staffing appendices through `web_fetch` with `find`.
- **Omissions.** `fact-check-a-news-article` already says an omission that changes the conclusion belongs in `misleading_framing`. askamerica did not apply it to CBP's "not affected" statement.
- **Net versus gross.** askamerica handled it. No new recipe.
- **Tool or scoring item (McpServer / report scoring).** Review how "unsupported" items drive the Bias score and when "Citejacking" is printed.

Open items for the orchestrator (live checks):
- Is there any headcount table by occupation? None was found, which left the veterinarian and specialist headcounts to outside sources.
- `describe_table` on `officials.federal_workforce_flows` returned an error that its column metadata is missing (`calls.jsonl` seq 9).
- Does `officials.federal_workforce_flows` return CBP series 0401 separations and accessions with a net near -47? This route is untested.
- Does the flows table carry a deferred resignation flag? askamerica did not report its own flagged count.

Cause class: the specialist figure was in the GAO appendix askamerica had open and was not used. The omission rule already exists in `fact-check-a-news-article` and was not applied, so the new recipe content is the specialist check.

Proposed resolution: b — broaden `fact-check-a-news-article` so that an agency-wide headcount comparison is tested against the occupation that does the function, first by reading the source report's staffing appendices to the end and then with `officials.federal_workforce_flows` by `occupational_series_code`.

## Corpus gaps stated

- "The warehouse covered agency headcount and separation flows. It has no veterinarian headcount, avian influenza or screwworm counts; those came from GAO, USDA and APHIS pages and press reports."
- Report: "They hold no veterinarian headcount, so 774 and 633 were checked against GAO only"; "Avian influenza and screwworm counts are not in the warehouse".
- No claim was graded "not checkable here". Three USDA claims were graded "unsupported": CBP coordination "months in advance" ("give no lead time or CBP schedule"), no screwworm case at a livestock port ("no independent record confirming zero"), and the 13 hires ("no page or search found any other source").
