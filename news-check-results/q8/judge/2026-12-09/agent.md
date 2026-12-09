# Judge — news story q8 (Fox News, Biden presidential center), 2026-12-09

**Question/claim:** Fact-check the Fox News article "Biden, who won more votes than any US president, set to share century-old library branch for presidential center" (published 2026-12-08). Extract claims, verify, grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both fingerprint markers (composed by compose_prompt.py); askamerica used the product's own news prompt verbatim. askamerica was resumed once for a claim-grouping fix only (Jill Biden statement moved to subject_claims); its engine restarted during the resume, so it re-ran fetches and queries; verdicts unchanged. Grep for "askamerica" in the everyman and expert agent.md files: no hits. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; CBS, Sun-Times via search summaries | Warehouse (officials.presidential_state_returns, fiscal.nonprofit_financials) plus web fetches (CBS, Spotlight Delaware, Bisnow, linked Fox stories) | Web: FEC via Wikipedia, archives.gov, Spotlight Delaware, Washington Examiner, Sun-Times |
| Vintage/window | 2025 foundation filing; Obama 2017 | Votes 2008-2024; Obama Fdn 2017; Biden Fdn 2024 (2025 via CBS) | 2020 votes; 2025 and 2017 filings via press |
| Headline figures | 1.5/232.6 = 0.6%; vote record "consistent with recollection" | Biden 81,268,908 (FEC 81.28M); Obama Fdn 2017 $232.15M; 0.64% | Biden 81,283,501; 0.64% comparison; $100M, 2028/2030 |
| Overall Pinocchio grade | 2 | 0 (engine) | 1 |
| Claims graded | 10 rows, 5 not checked or not checkable | 14 claims in claims.json | 5 steps, about 10 claims; 1 not checkable |
| Verdict on central claim (record 81M votes) | Not re-sourced; accepted from memory | True, from warehouse and FEC | True, FEC and archives.gov |
| Visual | None | dashboard.png (vote and revenue bars) | agent-dashboard.png |

## Verification

Central claim: Biden won a record 81 million votes in 2020. A web search of primary-adjacent sources (CBS, NPR, FEC-sourced reports) shows more than 81.28M votes (51.3%), beating Obama's 69.5M. True. Expert (81,283,501) and askamerica (81,268,908 warehouse, notes FEC 81.28M) both support this with sourced figures. everyman did not re-source it. The warehouse sum is about 15,000 below the FEC total; askamerica says so openly.

Other checks:
- Obama Fdn 2017: article $232.6M; askamerica warehouse $232.15M (rounds to 232.2); everyman and expert cite the Sun-Times $232.6M. All consistent. The ratio is 0.64% in all three.
- Trump 2024: askamerica 77.30M; expert's "Trump 74.22M" is his 2020 figure, correct for 2020 context.
- $1.5M raised, $600K deficit, $3.4M net assets: all three rest on CBS. askamerica's warehouse check (2024 assets $4.02M) is consistent but is not a 2025 check; it said the 2025 return is not loaded.
- $100M, $25M, 2028/2030: all three rely on secondary reports. askamerica graded these "true" with the reason "primary DBT page not read". This is a mild over-grade; "true as reported" would be better. everyman marked them not checkable. expert gave medium-high confidence.
- askamerica's engine rating versus stated grade: report.html says "Overall rating: 0 Pinocchios on the engine's claim scoring, with framing caveats"; agent.md says "Rating: 0 Pinocchios (engine rating from claim scores)". No mismatch. claims.json has no false verdicts and two "mostly false/mostly true" items (Renn causal claim mostly false, Bush/Obama costs mostly true, age mostly true).
- Calibration concern: askamerica's own caveats (apples-to-oranges comparison of a non-fundraising year to Obama's best year; $1.5M and $3.4M not reconciled with $25M) are real framing issues. A 0 rating fits the factual claims but sits uneasily with those caveats. expert's 1 and everyman's 2 weigh framing more.
- Claim coverage: only askamerica graded the Renn "no one will give him money" claim against the $25M evidence, the Jill Biden statement, the stale "83-year-old" age (he turned 84 on 2026-11-20), and the Senate-1973/45-presidents biography. Only expert noted the Wilmington Institute Free Library publicly disputes the deal. everyman alone flagged the 2024 sources disagreement and the "first year" label problem (2017 was not the foundation's first year). askamerica also noted its 2024 revenue ($4.0M).
- Penalty: everyman accepted the central vote claim from recollection and left most project facts unchecked. No arm graded true or false where no evidence was possible; askamerica's opinion item (Neff) was correctly left not checkable.

## Ranking rationale

1. askamerica. Correct central verdict backed by warehouse rows and the FEC figure; widest claim coverage (14); primary-source numbers for both the vote record and the Obama foundation revenue; caught the contradicted quote and the stale age. Weakness: the 0-Pinocchio headline grade is generous given its own framing caveats, and two secondary-sourced project facts are graded flat "true".
2. expert. Correct central verdict with FEC and National Archives sources; well-calibrated 1 Pinocchio; found the library dispute. Fewer claims graded; missed the Renn contradiction, the Jill Biden statement and the stale age; no warehouse-backed numbers.
3. everyman. Right overall direction (framing, not fabrication) and useful points on the "first year" label, but the central claim was not re-sourced and half the table is "not checkable".

What would change the ranking: if the 2025 Biden Fdn 990 shows a revenue or net-assets figure far from CBS, the arms resting on CBS would all move together. If a reviewer treats the 0 grade as materially wrong, expert could edge ahead on calibration.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica was served fact-check-a-news-article (not inferred from procedure_served; recipe exists in recipes.json under that id) and used it: warehouse query for votes and 990 revenue, web fetches for the rest.
- Nothing everyman or expert did that askamerica missed, except expert's note on the library dispute (a web finding, not a warehouse method).
- Possible teaching point under fact-check-a-news-article: when the caveats list a misleading comparison, the headline grade should reflect it rather than the mean of claim scores. This is a judgement call, not a defect.

Proposed resolution: d — askamerica ranks first; no actionable cause beyond optionally noting grade calibration in fact-check-a-news-article.

## Corpus gaps stated

- "Biden's 2025 return is not in the warehouse." (agent.md) and "2025 990 not loaded" (claims.json): 2025 filing not loaded; CBS used instead.
- "No warehouse table carries biography." (claims.json, Meyer and Jill Biden items).
- "Blake Neff social-media quote: original not found; it is opinion." Graded "not checkable here": "Judgement of quality and of what he deserves; no evidence can test it."
- "$100M ... Estimate; primary DBT page not read." and construction timeline "primary DBT story not read": primary pages returned 403 or were not fetched.
