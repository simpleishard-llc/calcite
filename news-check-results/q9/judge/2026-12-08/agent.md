# Judge — news q9 edweek-universal-school-choice-18-states, 2026-12-08

**Question/claim:** Fact-check the EdWeek article "School choice is universal in 18 states. What a new watchdog report says about it" (Dec 2026): extract claims, verify against primary sources, grade 0-4 Pinocchios, flag misleading framing.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers (123456789 at the start, 987654321 at the end); askamerica received the product's own news-check prompt verbatim. A grep of the everyman and expert answers for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | GAO product page, KTAR, Axios snippet; GAO PDF unreadable | GAO PDF and page, NCES table, KJZZ, EdWeek tracker, warehouse `edu.f33_district_finance` | GAO PDF and page, Axios, KTAR |
| Vintage | SY2025-26 (GAO) | SY2025-26 (GAO); FY2023 F-33 | SY2025-26 (GAO) |
| Headline figures | 24 programs/19 states; AZ $1.1B, FL $2.4B (KTAR) | AZ $1.09B, FL $2.37B, 211%, 23%, AZ 8.3%, FL 9.2%, AZ disabilities 17.9% vs 14.0% | AZ $1.09B, FL $2.37B, IN 23% ($673.3M), 8.3%/9.2% |
| Pinocchio grade | 0 (provisional) | 0 | 0 |
| Claims graded | 19 rows, about 6 "not checkable" | 18 in claims.json | 15 rows (about 20 claims per report) |
| Central claim verdict | GAO 19 confirmed; EdWeek's 18 not checked | "Mostly true": 18 is EdWeek's tracker, GAO says 19, both stated in body | "Not checkable" for the 18; GAO 24/19 true |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim: the headline's 18 states. I fetched the GAO product page. It states 24 universal programs in 19 states, published Nov 19 and publicly released Dec 3, 2026. So the 18 versus 19 gap is a definitional difference between EdWeek's tracker and GAO, and the article states both. A 0 Pinocchio grade with a note on the count is supported. All three arms reached 0. Askamerica's "mostly true" on the headline is the most precise. Expert's "not checkable" is weaker because it did not open the EdWeek tracker. Everyman marked the 18 as unchecked.

Spot checks across arms:
- AZ 8.2% vs GAO 8.3%: askamerica and expert both caught it. Everyman called it "not checkable" because it lacked the PDF.
- FL "1 in 10" vs GAO 9.2%: askamerica and expert caught it.
- 211% AZ growth, 23% IN rise: askamerica and expert confirmed from the PDF. Everyman said "not checkable". Penalty: everyman left verifiable claims ungraded because it did not get the PDF text.
- Requesters (Sanders, Kelly, Murphy, Scott, Huffman) and the Thursday release: askamerica confirmed from the PDF (p.21). Expert confirmed via press coverage. Everyman could not name requesters.
- Askamerica alone caught that the article's "spent $15.9B / $43.5B" comes from NCES Table 235.20, which reports revenue. Its warehouse comparison (F-33 FY2023 expenditure AZ $12.58B, FL $39.38B) is stated as indicative only. I cannot re-run this; open item: the orchestrator may re-run the SQL in claims.json (state_fips 04 and 12, year 2023) to confirm the two totals.
- Askamerica alone caught that GAO names the federal credit "Education Freedom Tax Credit" and that Florida's $250,000 independent-accountant report is not a routine audit. Everyman noted the same Florida public-reporting point from the GAO page.
- Expert graded "AZ first universal program, 2022" as True citing GAO for the 211% figure. That figure supports the year of growth, not "first state". Askamerica graded it "unsupported" and said why. Expert overreached on this claim.
- Askamerica graded background checks and testing true from KJZZ's reading of a GAO image figure and said so. That is a secondary source, disclosed. Expert and everyman left these unverified or consistent only. Reasonable.
- Askamerica agent.md says accreditation "could not be confirmed", but claims.json has no accreditation claim. Minor gap in the ledger, not a verdict error.

Askamerica engine rating versus agent.md: report.html says "Rating: 0 Pinocchios"; agent.md says "Rating: 0 Pinocchios." No mismatch. agent.md says 1 claim could not be confirmed; claims.json has exactly one "unsupported" (first state in 2022). Consistent.

## Ranking rationale

1. askamerica. Read the GAO PDF, graded 18 claims with primary-source figures, and found two issues the others missed (revenue labelled as spending; "first state in 2022" unsupported). Used "unsupported" and secondary-source disclosure carefully. The warehouse was used where it applied (public-school finance) and the gap was stated as indicative.
2. expert. Also read the PDF and got most figures right, with correct rounding nits and the sample-size caveat. Missed the revenue-versus-spending issue, over-graded the "first in 2022" claim, and left the central 18-state claim ungraded.
3. everyman. GAO PDF was unreadable, so it relied on the product page and KTAR. About a third of the claims were "not checkable" that the PDF could verify. Its grade is labelled provisional, which is calibrated, but coverage is lowest.

What would change the ranking: if the F-33 totals do not reproduce, askamerica's revenue/expenditure point weakens and expert moves close; if "first state in 2022" is shown to be well sourced, askamerica's one unsupported grade becomes a miss.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica followed the existing recipe `fact-check-a-news-article` (calls.jsonl shows procedure_served for it). The revenue-versus-expenditure catch on a linked NCES table is a good pattern; the existing recipe `teacher-pay-from-f33-instruction-salaries-per-teacher-fte` shows F-33 is already a taught source for school finance. A short addition to `fact-check-a-news-article` would help: when an article cites a "spent" figure from an NCES Digest table, check whether the table title says revenue or expenditure, and compare with `edu.f33_district_finance` total_expenditure_thousand versus total_revenue_thousand. No cause for demotion since askamerica is #1. Expert's weak spot (accepting a GAO growth figure as proof of "first state") is not a pattern askamerica needs.

Proposed resolution: d — askamerica ranked first; no actionable cause, with an optional note on the existing news fact-check recipe about revenue versus expenditure labels.

## Corpus gaps stated

- "The warehouse holds no school-choice program data, so those claims were graded against GAO." (agent.md)
- claims.json, first-state claim: "No warehouse table carries school-choice program history."
- "Accreditation could not be confirmed." (agent.md; reason: GAO figure is an image, no other source)
- "I could not confirm the Alaska explanation." (agent.md, 18 vs 19 states)
- F-33 comparison: "That universe differs slightly, so the gap is indicative only."
