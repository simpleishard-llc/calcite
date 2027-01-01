# Judge — news q5, 2027-01-01

**Question/claim:** Fact-check Bridge Michigan (Robin Erb, Dec. 28, 2026), "Michigan aimed to shave drug costs by limiting GLP-1s. It worked — but only a bit." https://bridgemi.com/michigan-health-watch/michigan-aimed-to-shave-drug-costs-by-limiting-glp-1s-it-worked-but-only-a-bit/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. No everyman or expert answer mentions AskAmerica or cites askamerica.ai.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | Two Pinocchios | Two Pinocchios | Two Pinocchios, "close to Three" |
| Claims graded | 19, plus 5 quotes or views | 26 (18 claims, 8 on quotes and people) | 30, quotes included |
| Central claim | Holds; $240M and $40M "may not be like for like" | Partially false: the two figures are not shown to share a basis | Trend true; comparison unresolved, $40M looks closer to a net figure |
| Main data | News, KFF, plan bulletin, search excerpts | Warehouse (2023 drug spending, obesity), CMS drug data 2021, 2025 and 2026, state letter, state actuary | CMS drug data 2021 Q1 to 2026 Q2, BRFSS 2025 microdata, state letter, the article's own chart data |
| $240M | $5M general fund | $235M federal, $5M general fund | $235M federal, $5M general fund |
| Fall in spending before rebates | None | $104M to $188M a year, all GLP-1s | $133M to $194M for 2026, obesity drugs |
| BMI claim | False; no 35+ figure found | False; no 35+ figure given | False; 15.5% at BMI 35+ |
| User counts (54,258, 44,646, 34,632) | Not checkable here | Unsupported | True to the state series in the article's chart |
| Visual | None | Three-panel board | Tiles and four panels |

## Verification

**Central claim.** I opened the primary files.

- House Fiscal Agency, HB 4706 conference summary, item 91: "Conference reduces by $240.0 million Gross ($5.0 million GF/GP) to limit utilization of GLP-1 agonists." Federal share is $235,000,000. All three arms have this right. Everyman read it only in search excerpts.
- The $40M appears only as the spokesperson's statement. No arm found a document for it. All three say so.
- The comparison is therefore unproven, not disproved. Askamerica and expert support this best, because both measured the fall in CMS data. Everyman raised the doubt but had no measurement.
- Askamerica alone found the state actuary's estimate. I confirmed it in the Milliman rate amendment: "estimated to be a decrease of $100.4 million." This is the strongest single piece of evidence on the headline. Askamerica calls it "two and a half times the $40 million" without saying in that line that its rebate basis is also unstated.

**Eligibility.** Letter L 25-73 joins its conditions with "and": morbidly obese, and documented failure of other interventions, and use only to avert bariatric surgery. All three arms caught the article's error. Askamerica and expert read the letter. Everyman used a health plan's bulletin.

**User counts.** The article embeds an Infogram chart. I opened it. It holds 2025-DEC 54,258, 2026-JAN 48,099, 2026-FEB 44,646 and 2026-OCT 34,632. Expert read this series and matched it. Askamerica wrote "Not published where we could read it" and graded both claims unsupported. That is wrong: the series sits in the article page. Everyman said "I found no public copy", which is the same miss with a softer label. The chart is still the outlet's copy of state data, and expert says it is "Not independently published."

**BMI.** CDC has published 2025 data for Michigan. Expert used 2025 (35.1% at BMI 30+). Askamerica used 2023 and 2024 (35.4% and 36.15%), so its vintage is one year behind. Everyman used 2024. The verdict is the same. Only expert gave the true BMI 35+ share, 15.5%, which shows the size of the error. I did not recompute the 15.5%.

**Spending history.** Askamerica has $392.1M for 2023 and about $87.1M for 2021. Expert has $392.1M and $88.9M. Both match the article's $393M and $89M. The 2021 gap is likely a product-list difference. Quarterly totals also agree: $187.5M in Q4 2025 and $140.5M in Q2 2026 in askamerica, and the same heights on expert's chart.

**Sixteen states.** All three say the count is not supported for 2022. None found a 2022 list.

**Askamerica report versus answer.** `agent.md` and the `report.html` answer text both say Two Pinocchios. The engine's computed scores are Honesty 75/100 for the author ("mostly honest") and 75/100 for the health department. The engine headline says "mostly accurate, with misleading framing; 8 claims in the article could not be confirmed." `claims.json` holds 8 unsupported verdicts. No mismatch.

Nothing in any arm looks fabricated.

## Ranking rationale

1. **expert.** It settled the most claims with primary evidence. It alone verified the monthly counts, gave the real BMI 35+ share, and separated obesity drugs from diabetes drugs over the full period. Its net-of-rebate estimate is labelled as inference. Weak point: it missed the actuary's $100.4M. Its "overstated" on the 20,000 is a little harsh, since the article says "may".
2. **askamerica.** It has the best evidence on the headline: the $100.4M estimate, the CMS quarterly fall, and the rebate arithmetic. It read the state letter directly. It loses first place for grading the user counts unsupported when the series was in the article's own chart, and for giving no BMI 35+ figure.
3. **everyman.** Its verdicts are sound and its limits are stated plainly. It caught the eligibility error, the BMI error and the general fund point. Much of it rests on search excerpts. It measured no spending, so its doubt about the headline stays untested. It has no visual.

**What would change the ranking.** If askamerica had read the embedded chart and given the BMI 35+ share, it would be first on the strength of the actuary's figure. A state document on the basis of the $40M would favour whichever arm's reading it matched.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Embedded chart.** Expert opened the chart embedded in the article and read the agency series behind it. Askamerica did not, and two claims were misgraded as a result. `fact-check-money-pledges-and-funding-claims` step 5(b) says web_fetch lists embedded charts, but only for election vote shares. `fact-check-record-rank-and-trend-claims` step 5 mentions the author's own chart only for bands. The core recipe, `fact-check-a-news-article`, should carry the rule for every piece.
- **Method to add to `fact-check-a-news-article`.** After fetching the article, list its embedded charts, tables and data files. web_fetch each one that shows a figure the piece states. Compare every printed value with the series, and note the peak and the months around the start and end dates. Name the chart's stated source. Grade the match as `fidelity`, and say that the agency has not published the series separately if that is so. Do not grade a count "unsupported" before this step.
- **Threshold shares.** `health.cdc_brfss` groups everyone at BMI 30 and above together, so it can refute a BMI 35+ claim but cannot supply the right figure. This is a smaller, separate point.
- **Askamerica's own good step.** It looked for the actuary's rate certification to test a Medicaid savings claim. No recipe mentions Medicaid rate certifications. It is worth a line in `fact-check-money-pledges-and-funding-claims`.

Cause: (b). The chart was reachable with web_fetch, and the existing rule is scoped too narrowly to fire here. The single year of drug data in use from the warehouse did not cost the rank, because askamerica fetched the other years from CMS.

Open items for the orchestrator (live query needed): whether `health.medicaid_drug_utilization` holds only 2023, and whether `health.cdc_brfss` lacks 2025, which CDC has published.

Proposed resolution: b — broaden `fact-check-a-news-article` so that every chart, table or data file embedded in the article is fetched and compared with the printed figures before any count is graded unsupported.

## Corpus gaps stated

- "The AskAmerica warehouse covered two things: 2023 Michigan Medicaid drug spending (`health.medicaid_drug_utilization`) and obesity rates (`health.cdc_brfss`)."
- "No matching table covers the policy, the budget, the savings, other years of drug spending or the Medicare Bridge."
- User counts for December, February: "Not published where we could read it" (unsupported).
- October count: "Public data read run through Q2 2026" (unsupported).
- $40M savings: "No published basis; not contradicted" (unsupported).
- Rebates of 80% and 65%: "No published state document found for the 65%" (unsupported).
- Sixteen states by 2022: counts read "are from 2024 and 2025, none for 2022" (unsupported).
- Eligible people who stopped: "Internal review, nothing published" (unsupported).
- Causes of the $40M: "No published analysis apportions it" (unsupported).
- Oshman's patients calling: "first-hand anecdote" (unsupported).
- Three Oshman statements and one Fendrick quote: "Opinion, not checkable".
