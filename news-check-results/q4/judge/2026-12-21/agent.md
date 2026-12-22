# Judge — news q4 (cardinalnews-lynchburg-airport-passengers-76000-vs-56000), 2026-12-21

**Question/claim:** Fact check of Cardinal News, Dec. 15, 2026: Lynchburg airport serves thousands more flyers after adding United flights to Chicago and Washington Dulles (more than 76,000 departing passengers in 2026 against about 56,000 a year earlier).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim.

A grep of the everyman and expert answers (and expert's report) for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web pages, search summaries, Wikipedia and aggregators | Warehouse T-100 (2007-2025), on-time, OPSNET tower counts; web pages | BTS T-100 downloads through Sep 2026; FAA; web pages |
| Latest passenger data | Route data Aug 2025-Jul 2026, relayed by Wikipedia | 2025 | Sep 2026 |
| Grade | One Pinocchio (provisional) | One Pinocchio | Two Pinocchios |
| Claims graded | 24 table rows, plus quotes and captions | 40 | 30 |
| Central claim (thousands more) | Holds; gain unproven | Mostly true; part of it is recovery | True (+15,815 Jan-Sep); "20,000" likely too high |
| 2025 base of 56,000 | Questioned | Mostly true (BTS 59,072) | Wrong on public data (BTS 59,336) |
| First three destinations since 2001 | Consistent, year uncertain | Mostly true | False |
| Visual | None | Two charts: passengers, tower operations | Six stat tiles and four panels |

## Verification

**Central claim, my own check.** The BTS release page (transtats.bts.gov/releaseinfo.asp) says T-100 Segment data run through September 2026, added Dec. 10, 2026. So public 2026 passenger data existed on the run date. Only expert used them. I did not re-derive expert's LYH figures; the BTS airport page returned 404. The FAA enplanement PDF returned 403, so 71,780 and 81,477 rest on agreement between arms (askamerica and expert give both; everyman gives 71,780 from a search summary).

Expert's arithmetic is consistent: 67,414 - 51,599 = 15,815; 67,414 - 58,024 = 9,390; 10,190 (O'Hare and Dulles) + 6,578 (Charlotte) - 953 (other) = 15,815; 76,000 - 67,414 = 8,586. This supports expert's verdict: traffic is clearly up, and the stated gap looks too wide.

**2025 base.** askamerica says 59,072 for Jan-Oct 2025; expert says 59,336. The 2024 figure matches exactly (66,964). Neither number looks invented. The 264 gap needs a live query. Both show 56,000 is about 3,000 low on BTS. askamerica still graded it "mostly true".

**First since 2001.** Virginia Places, which I fetched, says Pittsburgh, Charlotte and Atlanta remained after United left Dulles in 2002. That supports expert. The page gives no exact end date for Pittsburgh; the "into 2004" date comes from expert's T-100 pull. askamerica fetched the same page and wrote that the Pittsburgh end date was not established, then graded the claim "mostly true". Too lenient. Its warehouse starts in 2007 and could not test this. everyman raised the doubt but did not settle it.

**Charlotte frequency and load.** askamerica and expert agree: 5.8 departures a day in October 2025, not five; 80.5% outbound load that month. everyman missed both. everyman cited a third-party schedule listing five daily flights and questioned "seven".

**O'Hare 79%.** Expert alone found Charlotte ahead through September (78.6% to 77.1%) and called the claim doubtful, while saying October could change it. The other two computed or graded it without 2026 load data.

**askamerica statements about data availability.** "No public 2026 count found" and "T-100 ends in 2025" describe the warehouse copy, not BTS. The report also says no public DOT release was found for the article's October data; October was indeed not out, but January-September was, and askamerica did not say so. This left the 2026 total, load factors and Charlotte claims "unsupported".

**askamerica engine rating.** report.html's summary reads "One Pinocchio", matching agent.md. I found no separately computed rating that differs. The headline says "3 claims could not be confirmed" while the table has 11 unsupported; agent.md discloses this.

**Grading calls.** askamerica marked several items "unsupported" where no public evidence could exist (for example how travelers saw the Dulles flight). "Not checkable here" fits better. everyman and expert handled the director's quotes correctly.

**Expert weak points.** "Most seats since 2010" admits 2014-22 was not fully pulled. askamerica shows 124,489 annual seats in 2019, so 2019 January-September may well exceed 91,602. Treat that line as doubtful. Expert's table also merges some claims.

**everyman weak points.** Several confirmations rest on search summaries, Wikipedia and aggregators, which it says openly. It did not find the fall from 2024 to 2025. Its doubt that the south-site text is muddled with the North Apron grant is not confirmed by the other arms.

No figure in any arm was found to be fabricated.

## Ranking rationale

1. **expert.** Reached the newest primary data, tested the 2026 claims, caught the false history claim, and set the gain against both 2025 and 2024. Its limits are stated. The rank does not rest on its harsher grade, which is a judgement.
2. **askamerica.** Found the weak base year from primary data (66,964 to 59,072), corrected the Charlotte frequency and load figures, added tower counts, and covered the most claims. It lost ground on missing 2026 data and on the lenient history verdict.
3. **everyman.** Right in direction: it questioned the baseline and noted the new routes cannot explain the whole gain. But the evidence is mostly secondary, and it missed the 2024 comparison and both 2025 Charlotte errors.

**What would change the ranking.** If expert's September 2026 figures failed a check against BTS, askamerica would move to first. askamerica would likely tie or pass expert with 2026 T-100 loaded and the history claim graded false. everyman would pass askamerica only if the warehouse's 2024 and 2025 figures proved wrong.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Expert's winning moves were reading current T-100 data and testing "first since 2001" year by year on destinations served.
- `fact-check-a-news-article` already requires "first time since" claims to be separate claims and asks for an independent series. A new recipe is not the main fix.
- The blocker was data. `transport.t100_segments` returned 19 yearly rows, 2007-2025 (calls.jsonl seq 16). BTS has published through September 2026. The 2007 floor also blocks the 2001 test.
- Warehouse method once loaded: in `transport.t100_segments`, sum passengers and seats for `origin='LYH'` over the same months of each year; count destinations with regular departures per year and check for any year since 2002 with three.
- Smaller item: `describe_table` on `transport.faa_opsnet_airport_operations` failed for missing column metadata (seq 37), though queries on the table worked.
- Open items for the orchestrator: run `MAX(year)`, `MAX(month)` on `transport.t100_segments` live; reconcile Jan-Oct 2025 (59,072 against 59,336).

Proposed resolution: a — `transport.t100_segments` lacks the published January-September 2026 months (and years before 2007), which left askamerica unable to test the 2026 passenger, load and Charlotte claims or the 2001 history claim.

## Corpus gaps stated

Numbers are zero-based positions in claims.json.

- #0: "No 2026 passenger data is available here."
- #6: "BTS T-100 here ends in 2025, and no other source gave a 2026 passenger count."
- #8: "No public DOT release with October 2026 Lynchburg passengers was found."
- #12: "No 2026 load data could be read; a flight tracker returned 429."
- #13: "No 2026 load data could be read."
- #23: "No 2026 Charlotte passenger or departure data could be read, and tower totals sit uneasily with a large rise in Charlotte flights."
- #24: "Charlotte's operator does not file on-time data and T-100 ends in 2025."
- #27: "No 2026 Charlotte seat or passenger data could be read."
- Limits: "BTS passenger data in the warehouse end in 2025. On-time data do not cover the Charlotte operator."
- "Not checkable here" (2 claims, both forecasts or opinion): "if the market doesn't support it, that service will go to other airports" and "These projects add more infrastructure ...". These are not data gaps.
