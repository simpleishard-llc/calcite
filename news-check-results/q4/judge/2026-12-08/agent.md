# Judge — news q4 newsweek-homeownership-down-since-covid, 2026-12-08

**Question/claim:** Fact-check the Newsweek piece "Map shows where US homeownership has dropped since COVID" (Zoocasa analysis of Census data; central claim: the Midwest had the largest homeownership drop since 2021).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. A grep of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

Process note: askamerica's subagent was resumed once with a shape-only message (regroup the JBREC quote as subject_claims with speaker). Verdicts were unchanged. The warehouse has no HVS state homeownership table (govdata-ops #2032).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search (Census release, Freddie Mac, NAHB); no state tables opened | Census HVS Table 3 workbook, linked sources (Zoocasa, Redfin, JBREC, FRED), warehouse national/FRED/FHFA tables | Census HVS Table 3 and Table 14 workbooks, Redfin, Freddie Mac |
| Vintage/window | Q3 2026 national | Q3 2021 vs Q3 2025; Q1 vs Q3 2026; also YoY and annual means | Q3 2021 vs Q3 2025; Q1 vs Q3 2026 |
| Headline figures | 65.5% vs 67.9%; 7.21% rate; state figures not checked | State figures reproduced; VA 7.5 vs 7.8; DC base outlier 45.8; Midwest five of top ten, not six | State figures reproduced; VA 7.5 vs 7.8; 6 of 51 beat combined MOE |
| Pinocchio grade | 2 | 2 (engine: 2) | 3 |
| Claims graded | 7 (3 graded, 3 not checkable, 1 unverified) | 21 | 3 steps (about 6 claim groups) |
| Central claim verdict | Not checkable; flags noise and flat national trend | Mostly true on direction (Midwest lowest simple mean, -2.8%), unweighted and mostly within sampling error | Reproduces; "Midwest largest drops" partly wrong (DC, AL, ID, OR not Midwest) |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, primary source: the Census HVS Q3 2026 release (census.gov/housing/hvs/current) gives 65.5% for Q3 2026, 65.3% for Q3 2025, 65.0% for Q2 2026, and calls the Q3 2026 rate not statistically different from either. This supports all three arms on the national point and supports the "flat, framing overstated" reading that everyman and askamerica both state.

State figures: askamerica and expert both reproduce every Zoocasa figure from Census Table 3 and both find Virginia at 7.5, not 7.8. Numbers agree across the two arms. I did not re-open the Table 3 workbook. The Midwest-versus-other-regions claim rests on askamerica's own computation of the Table 3 data; expert did not test it.

Everyman marked the state claims "not checkable here". That is honest, but a primary table existed and two other arms used it. It also did not catch the Wyoming and Virginia region errors.

Pinocchio grade: expert's 3 is harsher than the evidence in the arm's own text, which says the figures all reproduce and the problem is framing. Askamerica's and everyman's 2 fit better.

askamerica claims.json versus report.html: report.html states "Pinocchio rating: 2"; agent.md states 2 Pinocchios. No mismatch. claims.json has 21 claims (12 author, 3 fidelity, 2 subject; 3 true, 6 mostly true, 5 partially false, 1 mostly false, 1 unsupported among author claims, matching agent.md). The engine headline "very biased and partly false" fits a 2.

Open items for the orchestrator (live check): askamerica warehouse numbers, such as housing.hvs_homeownership_by_age totals (2019 64.55, 2020 66.62, 2025 65.24), MORTGAGE30US annual means and MSPUS values, were not queried by me.

## Ranking rationale

1. askamerica. It covered the most claims, used the primary Census state table, and found concrete errors the others missed (Wyoming labelled Midwest, Virginia labelled Northeast, five not six Midwest states in the top ten, DC omitted from the 2026 list, single-quarter base outliers for DC and Rhode Island). It tested alternate windows. It used "not checkable" only where needed (JBREC resale supply) and still found the primary source. Its grade and engine rating agree.
2. expert. Same primary table, correct reproduction, good margin-of-error count, caught the regional mislabel. Fewer claims, left JBREC, Redfin 2019 and Zoocasa unchecked, and the 3 Pinocchio grade is high against its own findings.
3. everyman. Sound on the national figures and good on noise, but it left the whole state-level core unchecked and never opened a Census table.

What would change the ranking: a live check showing askamerica's regional mean or a warehouse figure is wrong would narrow the gap to expert. A showing that the DC or Rhode Island base-outlier figures are misread would do the same.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica followed the existing recipe `fact-check-a-news-article` and also used `make-the-before-and-after-windows-the-same-length` style window testing. Expert and everyman found nothing askamerica missed. The one pattern worth noting: both expert and askamerica used the Census workbook and a margin-of-error test; the warehouse lacks state HVS data, so askamerica had to go to the web. The warehouse-native fix is a state-level HVS table (Table 3 with margins of error) in the housing schema.

Askamerica is #1, so there is no loss to classify.

Proposed resolution: a — add the Census HVS Table 3 state homeownership rates (with margins of error) to the housing schema; tracked as govdata-ops #2032.

## Corpus gaps stated

- "The warehouse has no state-level homeownership table. It holds only the national by-age series, FRED, FHFA state HPI and the mortgage rate." (Method and limits)
- Midwest regional claim: "Warehouse has no state-level HVS table (search_catalog 'homeownership rate by state' returned only the national by-age table); graded on the primary Census workbook."
- JBREC supply claim: "Warehouse has no resale months-of-supply series (only new-house supply, MSACSR)."
- JBREC quote: "Warehouse has no regional resale price series."
- Unconfirmed in the final text: the "1 claim could not be confirmed" noted in the headline (the Q2 2020 67.9% figure came from a search summary).
