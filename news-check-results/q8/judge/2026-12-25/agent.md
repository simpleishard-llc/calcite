# Judge — news q8, 2026-12-25

**Question/claim:** Fact-check RFD-TV, "Stronger Agricultural Exports Mask Weakness in Grain Demand" (Tony St. James, Dec 21, 2026).

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A case-insensitive search for "askamerica" in the everyman and expert directories found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | AES-138, Dec WASDE, AgAmerica | AES-138, Dec WASDE, AgAmerica, `ag.fas_export_sales` | AES-137, AES-138, Aug/Nov/Dec WASDE, AgAmerica |
| Vintage/window | Nov outlook vs Aug; FY2026 | Nov outlook vs Aug; commitments mid-Dec 2024, 2025, 2026 | Nov vs Aug; FY2026; WASDE Aug to Dec |
| Claims graded | 14 (one is advice, not factual) | 15 (11 author true, 1 not checkable, 1 AgAmerica true, 2 fidelity mostly true) | 17 |
| Central claim | Numbers right; "weakness in grain demand" broader than the evidence | "True (export demand)" | Export expectations softened; "weak demand" only partly shown |
| Grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio |
| Visual | none | two-panel chart and report page | dashboard of KPI tiles and five charts, HTML report |

## Verification

**Dollar figures.** I extracted the text of the AES-138 PDF. The copy in the everyman folder is byte-identical to a fresh download from ers.usda.gov. Table values:
- Total exports 186.5 (Aug) and 188.5 (Nov). Imports 211.0 and 213.5.
- Soybeans 21.9 and 23.8. Corn 19.1 and 18.5. Wheat 6.3 and 6.1. Sorghum 1.2 and 0.7.
- China 21.5 and 20.0, with FY2026 at 12.485.
- Nov RMSE: grains and feeds 5.0, total 11.9, soybeans 2.3, corn 3.5, sorghum 0.4.

All three arms match. I found no wrong figure.

**December WASDE (extracted text).** Corn total use 16,451 to 16,155. Wheat 2,049 to 1,856. Sorghum 442 to 275. Production: corn 16,964 to 15,893, wheat 1,989 to 1,534, sorghum 437 to 274. Farm price: corn 4.16 to 4.60, wheat 5.06 to 6.10, sorghum 3.67 to 4.45. The everyman and expert figures match. The December report's November column (total use 16,255, 1,856, 275) also matches the expert. I did not check its August figures.

**Central claim.** USDA data support a cut in grain export forecasts since August and lower total use than last year. They also show smaller crops and higher forecast farm prices. Wheat export value is forecast above FY2026. "Weakness in grain demand" is therefore only partly shown. This supports the everyman and expert verdict (1) over askamerica's (0).

**AgAmerica.** A fetch of the recap confirms the words "Although still a substantial increase from 2026" in the China passage. RFD-TV reported the cut and dropped that clause. It also confirms "much of the improvement" for soybeans, "expectations weakened for corn, sorghum, and wheat", and no use of "relief".

**askamerica specifics.**
- Its own `claims.json` says of the headline "domestic demand is not addressed". It still graded it `true` and passed `misleading_framing: {"applies": false}`.
- It fetched the December WASDE but reported no total use, crop size or farm price. The only domestic point is that sorghum's lost exports moved to feed.
- The report summary leads with corn commitments down 27% from a year earlier. The 2025 base was unusually high (49.8 against 38.0 in 2024). `agent.md` gives the 2024 comparison (-4%), but the report summary does not. The `agent.md` sentence also leaves out sorghum's -45%.
- The export-sales data are a useful independent check that neither unaided arm has.
- The query raised a high `rollup_contamination` diagnostic. The SQL uses only code 107 ("All Wheat") for wheat and no class codes, so wheat is not double counted. The 16 rows of that query equal 4 commodities x 4 dates.
- No standalone check of "AgAmerica is an agricultural lender"; the other two arms checked it.

**Engine rating against stated grade.** `report.html` says "Rating: 0 Pinocchios" and `agent.md` says 0. No mismatch, consistent with the scoring code: `ClaimScoring.pinocchios` rates the headline block (the author claims, all checked ones `true`), so the two "mostly true" fidelity claims do not count, and framing that does not apply adds no floor.

**Open item for the orchestrator (live query).** Confirm commitments in million tonnes at Dec 19 2024, Dec 18 2025 and Dec 17 2026: corn 38.0, 49.8, 36.5; all wheat 16.8, 19.9, 15.3; sorghum 1.10, 1.99, 0.60; soybeans 39.5, 26.5, 38.8.

```sql
SELECT "year", commodity_name, week_ending_date, SUM(current_my_total_commitment)/1e6 AS commit_mmt
FROM ag.fas_export_sales
WHERE commodity_code IN (107,401,701,801)
  AND week_ending_date IN ('2026-12-17','2025-12-18','2024-12-19')
GROUP BY "year", commodity_name, week_ending_date
ORDER BY commodity_name, "year"
```

## Ranking rationale

1. **expert.** Widest claim coverage and the most primary sources. It tests "demand" against total use, crop size and prices. It shows that most revisions are smaller than the usual forecast miss. It states what it could not verify at AgAmerica. The board is dense but readable.
2. **everyman.** Same verdict, correct figures, clear on the China omission and the year-on-year context. It reads shorter and is easy to follow. It has no visual and no forecast-error context.
3. **askamerica.** Correct figures, the China omission, and a good independent sales check. Its central grade is the weakest of the three. It accepted a headline about grain demand on export evidence alone, noted that limit in prose, and left it out of the rating.

**What would change the ranking.** askamerica would move above everyman if it had graded the central claim below `true`, or recorded framing with `central_claim: false`, to reach 1, and reported the WASDE use, crop and price figures next to its sales data. It could then rival expert. If the headline is read as export demand only, 0 is defensible and askamerica would sit level with everyman or above it.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Concrete cause: the arm recorded that its evidence was narrower than the headline ("domestic demand is not addressed") but graded the central claim `true` with `misleading_framing.applies` false. The report then came out at 0 with the title ending "balanced and accurate". No wrong table and no skipped web search.

## Recipe check

- Patterns found by the unaided arms: test a "demand" headline against every part of demand and against supply (total use, crop size, farm price), not exports alone; compare a forecast revision with the publisher's forecast-error table.
- Existing recipe: `fact-check-a-news-article`. It was served in this run. It already says a headline that goes further than the source, or an omission that changes the conclusion, goes in `misleading_framing`. `McpServer.java` (near line 1003) says the same. The rule was present and not applied.
- A small broadening of that recipe is optional: a headline term wider than the measure tested (demand, income, costs) needs each component tested or the limit recorded as framing. Warehouse method: export sales from `ag.fas_export_sales`; current crop size from `ag.nass_crop_estimates_current` against `ag.nass_crop_production` for the prior year. I found no grain supply-and-use (WASDE) table in the ag schema, only a livestock one, so total use comes from the WASDE release.
- Cause class: (c). A repeated recipe sentence is unlikely to help where the same sentence was already served.

Note for that fix: `ClaimScoring.java` sets a floor of 2 when the misleading framing is of the central claim, and 1 otherwise. This judge and both unaided arms support 1. The reconcile step must therefore also accept framing with `central_claim: false`, or a changed verdict or support value, or it could rate pieces like this one too harshly.

Proposed resolution: c — at `create_report_artifact`, when `misleading_framing.applies` is false and a central claim's `reason` states that the evidence covers a narrower scope than the assertion, require the caller to reconcile the two (change the verdict or support, or set framing to apply, with `central_claim` true or false as the evidence warrants) before the report renders.

## Corpus gaps stated

- "the USDA forecast figures are not in the AskAmerica warehouse, so they were checked against USDA's own report, AES-138". (`agent.md`)
- Takeaway claim graded "not checkable here" in `claims.json`: "This is business advice, an opinion no evidence can test". (Not a data gap.)

Judge observations, not statements by askamerica:
- `describe_table` on `ag.agricultural_exports` failed with "column metadata is missing". Queries on the table worked. Worth a live check.
- The ag schema has no grain WASDE or ERS agricultural trade outlook table that I found.

## Orchestrator note: open item replayed live

`ag.fas_export_sales` reproduces the corn, wheat and sorghum commitments askamerica used: corn 36.5 against 49.8 million tonnes (-27%), all wheat 15.3 against 19.9 (-23%), sorghum 0.60 against 1.99 (-70%), week ending 2026-12-17 against 2025-12-18.
