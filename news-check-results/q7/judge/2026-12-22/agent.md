# Judge — news q7 The Star (SCMP), China's purchases of US agricultural products and the truce extension, 2026-12-22

**Question/claim:** Fact-check https://www.thestar.com.my/aseanplus/aseanplus-news/2026/12/20/chinese-progress-on-purchases-of-us-agricultural-products-bodes-well-for-truce-extension

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A grep for "askamerica" in the everyman and expert answers (and expert's HTML report) finds no hits. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 Pinocchios | 2 Pinocchios (report shows Honesty 75/100 and no Pinocchio line) | 2 Pinocchios |
| Claims graded | 25 rows | 24 | 24 rows |
| Central claim ("strong progress") | Partly supported: true for soybean bookings and sorghum, not shown for the US$17bn pledge or beef | Partially false: soybeans on course, other goods lag | True for soybeans, "not shown and probably not true" for the rest |
| Data used | Web, mostly secondary reprints | USDA FAS export sales to 10 Dec, Census exports to Sep, NASS, web | USDA FAS API to 10 Dec, China customs November table, NBS, White House, web |
| Non-soybean progress | US$5.2bn Jan-Oct (S&P via reprint) | US$7.2bn Jan-Sep (Reuters); Census proxy May-Sep US$2.26bn | US$7.2bn Jan-Sep (Reuters), notes it predates the article |
| 73% soybean share | "Probably wrong period", about 70% | Unsupported | True, 72.6% from the customs table |
| Visual | None | 3 charts and a figure card, HTML report | Dashboard with tiles, 4 charts and a timeline, HTML report |

## Verification

**Central claim, checked here.**
- The White House sheet of November 2025 commits China to at least 12 Mt of soybeans in the last two months of 2025, and at least 25 Mt in each of 2026, 2027 and 2028.
- The Poultry Site (2 November 2026) reports US$7.2bn of non-soybean purchases for January to September. A search result for the same Reuters analysis calls it the lowest for that period since 2019.
- The Star's own 12 December story (the 10 December URL) says other farm purchases have "lagged behind", at US$7.2bn.
- So the soybean side shows progress and the headline phrase overreaches for farm products as a whole. All three arms reach that reading. It supports each arm's substance; "partly supported" (everyman) and expert's split wording fit best.

**73 per cent share: expert is right, the other two are not.** I read the China customs table "Major Imports by Quantity and Value, Nov 2026" (10,000 tons, January to November). "Grain food" is 13,725.2 and "Soya beans" is 9,962.7. That is 72.6%. The article's claim is true for the 11 months it names.
- askamerica: "No 11-month total found", graded unsupported. The official table holds it. This is a miss.
- everyman: "Probably wrong period", using a single-source 143.1 Mt total to get about 70%. This is worse, because it asserts an error that is not there.
- expert: "99.63 Mt of 137.25 Mt = 72.6%". Matches.

**askamerica's soybean-against-pledge figure is not a valid comparison.** agent.md: "Warehouse: 23.46 Mt soybeans shipped 1 Jan-10 Dec against a 25 Mt pledge". claims.json: "Soybean data show the soybean pledge on course". The chart is titled "2026 soybeans vs pledge".
- The SQL (calls.jsonl seq 21) sums `weekly_exports` by calendar date. That takes in beans shipped in early 2026 under the separate late-2025 12 Mt commitment.
- The arm's own customs figure shows 11.52 Mt of US soybeans arriving January to October. Arrivals trail shipments, so the two are not the same measure, but the gap should have prompted a check.
- expert saw this trap and said so: calendar 2026 shipments "include beans bought under the earlier 12 Mt late-2025 pledge, so I did not use them to score the 25 Mt target".
- The figure is the arm's main evidence for the "true" half of the central claim. So this is a mismatched measure (shipments against a purchase pledge), size unverified. Open item: in `ag.fas_export_sales`, sum `current_my_net_sales + next_my_net_sales` over the 2026 weeks (country 5700, commodity 801), check how sales carry over at the 1 September rollover, and compare with 25 Mt. A split by marketing year alone would not separate the two pledges.

**Figures that agree across arms.** 19.77 Mt against 4.03 Mt (4.9 times). Sorghum sale 351,000 t. Sorghum imports 3.92 Mt. US soybeans 11.52 Mt and 12.3%. Grain output 722.35 Mt, up 1.0%. Beans down 5.8%. Trump's "We'll extend it, yeah, we'll do better". All three flag the stale summit framing.

**Other points.**
- everyman's US$5.2bn is quoted correctly from the UkrAgroConsult page (January to October, up 16.3%). It cannot be on the same basis as Reuters' US$7.2bn for January to September, and everyman neither found nor reconciled the Reuters figure. It did report beef commitments (11,400 t against 35,300 t), which the others did not.
- expert alone notes a timing slip in the article: the 19.8 Mt release came out on 10 December, in the same week as the 106,000 t notice, not the week before it.
- askamerica grades Song Guoyou's first quote "partially false" while saying the wording was found nowhere else. It grades the content of an attributed opinion, which the other two leave as not checkable.
- askamerica has no claim on Song's Fudan title. everyman and expert check it.
- askamerica's HTML headline reads "are biased and mostly accurate, with misleading framing". The wording is awkward and "biased" is stronger than agent.md.
- Rating match: agent.md says 2 Pinocchios. report.html shows only Honesty 75/100 (capped by central claim #1). This is the known engine behaviour, not treated as a mismatch.

## Ranking rationale

1. **expert.** Correct on the one claim the other two got wrong, from the official table. Reads USDA data directly. Handles the pledge periods with the most care, shows that the non-soybean shortfall was public before the article was written, and separates what was knowable on 14 December from what was knowable on 20 December. Its main fault is length.
2. **askamerica.** Has USDA primary data, the US$7.2bn shortfall, the same-outlet 12 December point, a chart and a report. Its 73% grade is a miss that says what it did not find. Its 23.46 Mt comparison is a mismatched measure, size unverified, in the central evidence and in a chart.
3. **everyman.** Careful central wording and no mismatched pledge comparison. But it tells the reader the 73% figure is probably wrong, when it is right. It relies on secondary reprints for the USDA figures, misses the Reuters shortfall analysis and has no visual.

The margin between second and third is narrow.

**What would change the ranking.** everyman would pass askamerica if the 23.46 Mt comparison were weighted as a wrong central finding rather than flawed support; the verdict "partially false" holds without it, so I did not. askamerica would close on expert if it had read the customs table and scored soybeans on a matching period.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Customs share (expert reached it, askamerica did not).** For a ratio of another government's statistics that the warehouse does not hold, open that agency's monthly year-to-date table and take numerator and denominator from the same table. Here: GACC "Major Imports by Quantity", rows "Grain food" and "Soya beans". Rule 15 of `fact-check-a-news-article` covers recomputing a share only where the warehouse holds the denominator. Broaden it: when the warehouse lacks both, web_fetch the publishing agency's table before grading "unsupported".
- **Pledge progress (askamerica did it wrong).** Rule 24 of `fact-check-a-news-article` says a pledge must be read with its period and graded on every condition. It does not say how to measure progress. Broaden it with a warehouse method: the pledge is to purchase, so measure new sales in the pledge's calendar year, not shipments. In `ag.fas_export_sales` (country_code '5700', commodity_code 801) sum `current_my_net_sales + next_my_net_sales` over that year's `week_ending_date` values, after checking the 1 September marketing-year rollover for double counting. Sales dated before the year belong to the earlier pledge (here 12 Mt for late 2025). State which of purchases, shipments or arrivals is measured. `econ.trade_exports` (HS 1201, China, by month) gives shipments only.

Cause of not being #1: both gaps are reachable with tools askamerica had.

Proposed resolution: b — broaden `fact-check-a-news-article` so a foreign-agency ratio is read from that agency's year-to-date table, and pledge progress is measured on the pledge's own period without counting earlier-pledge shipments.

## Corpus gaps stated

- "The non-soybean US export figures in the chart ... are a Census HS-chapter proxy, not USDA's definition, and are not comparable with the Reuters figure." (agent.md)
- "China's 11-month grain import total, the basis of the 73% share ... the 11-month figure itself is graded unsupported." (report.html)
- "A full-year 2025 figure for China's US sorghum imports. The five-times comparison rests on an estimate from partial months." (report.html)
- "Song Guoyou's quoted words: no other source carrying them was found." (report.html)
- Claim 13, "not checkable here": "A forecast and judgement about what each side will risk, which no evidence can yet test." (claims.json)

Engine note, not a stated gap: `describe_table` on `ag.agricultural_exports` returned "The data server lists no columns" for a table the catalog declares (calls.jsonl seq 11).
