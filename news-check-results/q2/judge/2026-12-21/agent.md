# Judge — news q2 (wolfstreet-core-goods-ppi-worst-since-january-2023), 2026-12-21

**Question/claim:** Fact-check Wolf Street (2026-12-15) on November PPI. Central claim: core goods inflation, "powered by AI infrastructure buildout mania", is 5.5%, the worst since January 2023.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim. A search of the everyman and expert answers for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | BLS release, BLS API, Fed transcript and minutes | econ.ppi_commodity, ppi_industry, inflation_metrics; BLS pages; some aggregators | BLS tables, FRED, Fed transcript and minutes |
| Vintage | Nov 2026 (preliminary) | Nov 2026 (preliminary) | Nov 2026 (preliminary) |
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 28 rows | 34 (33 scored, 1 source audit) | 37 rows |
| Central claim | 5.5% true; AI driver "largely supported" | 5.5% true; AI driver "mostly true" | 5.5% true; AI driver "partly supported" |
| Errors found | core PPI record, transport, trade, CPI, PPI-as-business-cost | same, plus transport series identified and food 0.7% | same, plus transport series identified and weak machinery claim |
| Visual | none | dashboard and report | dashboard |

## Verification

Central claim, checked against BLS Table 1 and FRED:

- Core goods (final demand goods less foods and energy) rose 5.5% over 12 months.
- FRED WPUFD413 gives 5.48% for November 2026 and 5.65% for January 2023. No month between them was higher.
- All three arms are right on the figure. None can measure AI's share of it, and the expert states this most clearly.

Other headline numbers:

| Item | Primary source | Arms |
|---|---|---|
| Core PPI, less foods and energy | 4.9% (Table 1); FRED PPICOR gives 5.07% Sep and 4.94% Nov | all three call "worst since June 2023" false, correctly |
| Transport and warehousing services | 17.5% y/y, 0.9% m/m | all three correct |
| Trade services | 5.1% y/y | all three correct |
| All-items CPI | 3.7% | all three correct |
| Food | 0.7% y/y (Table 1) | everyman says "0.8%, all match" (miss); askamerica and expert note 0.7% |
| Iron and steel WPU101 | FRED gives 29.7% | askamerica correct; expert's 20.0% is scrap, a different series |

Arm-specific points:

- **Transport series.** askamerica and expert both show that 13.3% and 0.29% are the industry index (PCUATRNWRATRNWR). everyman calls both figures false and does not say where they came from.
- **Transport "worst since October 2022".** askamerica grades it True on the industry index, after saying the article names the services component. expert calls it the wrong series.
- **Power equipment.** BLS Table 2 shows electrical machinery (code 11-7) +19.2% and electronic components (11-78) +47.8%. By code hierarchy the first contains the second. So +19.2% is not separate support for the power-equipment claim. Transformers rose 5.9% and general machinery 4.1%, against 5.5% for core goods.
  - askamerica cites +19.2% as support. Its query at seq 29 asked for general machinery (WPU114) and transformers (WPU1174) and got 12 rows for 12 codes. Neither figure appears in agent.md or claims.json.
  - everyman also cites +19.2%, but does report that general machinery rose only 4.1%.
  - expert reports both weak series.
- **"Core services +4.8%".** askamerica grades it plain true. expert questions the label, since the figure includes retail margins. This is debatable.
- **"Trillions of investor-dollars".** askamerica grades the whole sentence true. everyman and expert call the phrase loose or exaggerated.
- **Expert's ceiling.** "At most about 1.6 of 5.5 points" rests on two assumptions: the rest of core goods did not fall on net, and all-stage commodity indexes track final demand. The expert discloses them. It is a rough estimate and should not sit beside the measured figures in the summary.
- **"17 months".** everyman could not reproduce it. expert calls it supported, although its own last higher reading (July 2025) is 16 months back. askamerica did not grade it.
- **Quoted phrase.** askamerica and expert note that "tighter financial conditions" is not Warsh's exact wording. everyman does not say so.

askamerica engine output versus agent.md: report.html says "Rating: 1 Pinocchio" and agent.md says 1. No mismatch. The engine also gives Honesty 83/100 and Bias +50/100 ("biased"), which drives the headline wording "biased and mostly accurate".

Report defect: report.html prints "Citejacking: #23, #33 lean on cited evidence that does not carry them." Both claims rest only on another claim in the same article (#22 and #1), not on an outside source. `ClaimScoring.isCitejacked` fires on any non-empty `rests_on` with overreach. The reader is told the author misused a source when the fault is an inference.

No arm graded a claim true or false where no evidence was possible.

## Ranking rationale

1. **expert.** Widest coverage. It tests the AI explanation item by item and shows which named drivers are weak. It handles the two transport indexes correctly and marks AI's full share as not checkable. Weak points: the 1.6-point ceiling and a dense layout. The 2 versus 1 grade is a judgment call and did not decide the rank.
2. **askamerica.** All the main errors, the transport series explained, the food 0.7% and quoted-phrase points, SQL for its figures, and a readable chart. It trails expert on the causal claim: it offers a parent index as support and omits weaker series it had queried. Several figures lean on aggregator pages.
3. **everyman.** Correct on the main errors, concise, almost all primary sources, and a useful note on what Warsh did not say. It has no chart, does not explain the transport numbers, misses the food figure, and has fewer separately graded rows. The gap to askamerica is narrow.

**What would change the ranking:** askamerica would move to first if it had reported general machinery and transformers and graded the machinery claim down. everyman would pass askamerica if the judge weighted the omitted series and the "citejacking" label above everyman's unexplained transport figures.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Worth teaching: when a claim names several product groups as drivers, query each one and compare it with the aggregate. Do not cite a parent code and its child as two pieces of support. Report the named groups that rose less than the aggregate.
- `fact-check-a-news-article` has no step of this kind that a keyword search found. `share-of-total-driven-by-one-subgroup` is related but applies to additive totals, not price indexes. `test-the-mechanism-behind-a-reported-pattern` is also too general.
- Proposed method: broaden `fact-check-a-news-article`. For PPI, pull titles from `econ_reference.ppi_commodity_series`, values from `econ.ppi_commodity`, and check code nesting by prefix (WPU1178 sits inside WPU117).
- Separate engine fix, whatever the ranking: limit the "citejacking" label to claims that rest on a cited outside source.

Proposed resolution: b — broaden `fact-check-a-news-article` so every named driver is queried and reported against the aggregate, without counting a parent index and its child as separate evidence.

## Corpus gaps stated

none

Closest statements, not declared gaps: "The commodity indexes cannot say what share of the 5.5% is due to AI." and "BLS blocked the connector's fetch (HTTP 403)". The second is a fetch failure, not a missing table.

## Open items for the orchestrator

- The values returned by askamerica's seq 29 are not logged. A live query on WPU114 and WPU1174 in `econ.ppi_commodity` would confirm they read 4.1% and 5.9%.
- calls.jsonl seq 38 failed with "An I/O error occurred while sending to the backend", and seq 33 took 210 seconds. The same `econ.ppi_industry` series was read successfully at seq 56 (71 rows), so seq 38 did not affect the answer.
