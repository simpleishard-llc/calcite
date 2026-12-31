# Judge — news q1, 2026-12-31

**Question/claim:** Fact-check Al Jazeera, "Trump's tariffs have been 'abject failure' in achieving any goals: Experts" (30 December 2026). https://www.aljazeera.com/economy/2026/12/30/trumps-tariffs-have-been-abject-failure-in-achieving-any-goals-experts

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim. A search of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 3 Pinocchios | 2 Pinocchios | 3 Pinocchios |
| Claims graded | 28 rows, plus a separate quotes section | 45 | 49 |
| Central claim ("failure on any goals", "experts agree") | Overstated: quote is about manufacturing growth, headline widens it | Partially false: one person, one goal | Misleading: one person, one goal |
| $162.7bn "goods and services" record | False, goods only | Mostly false, goods only | False, goods only |
| Section 301 tariffs "by the end of the month" | False or stale | Mostly false | False |
| 7.91% factory job share | False: 7.98% adjusted, 7.92% unadjusted | Partially false: 7.98% against 7.917% unadjusted | False: 7.975% against 7.917% unadjusted |
| Customs revenue | $77.0bn to $173.2bn net, 2.25 times | Same, "about 2.2 times" | Same, 2.25 times |
| Investment evidence | None | Equipment +19%, factory construction -16.8% y/y | Business fixed investment +12% nominal, factory construction -26% since March 2025 |
| BLS preliminary benchmark (-67,000) | Missed | Stated | Stated and applied (+31k becomes about -36k) |
| Data used | Web: BLS, FRED, BEA, Treasury, news | Warehouse payrolls, GDP, investment, PPI, exports; Census, Treasury and BLS files | BLS API, FRED, Census files, Treasury API, Federal Register |
| Vintage | Nov 2026 jobs, Oct 2026 trade | Same, plus Nov advance goods report | Same, plus Nov advance goods report |
| Visual | None | Three-panel board | Twelve tiles and six charts; crowded, some tile text overflows |

## Verification

**Central trade number, checked by me.** The Census advance report (CB26-208, 28 December 2026) is headed "Advance International Trade in Goods". It gives a deficit of $162.7 billion in November, up from $149.7 billion, with exports of $210.9 billion and imports of $373.6 billion. BEA's October release gives a goods-and-services deficit of $120.3 billion, year to date down $10.3 billion or 1.3%, with November due 7 January 2027. All three arms are right that the article used the wrong label.

**Job share, checked by me.** BLS Table B-17 gives 12,697 of 159,209 thousand adjusted (7.975%) and 12,695 of 160,354 unadjusted (7.917%). All three arms have the right levels. askamerica and expert explain the error as an adjusted/unadjusted mix. everyman gives both figures but does not draw that conclusion. Expert's summary writes 7.97%, which should round to 7.98%; this is trivial.

**Section 301, checked by me.** USTR's release of 23 July 2026 confirms the forced-labor action on 60 economies at 10% to 12.5%. The page does not state the effective date; the arms take 24 July from other sources. All three verdicts hold.

**Which verdict fits.** The central claim is an overreach, and all three say so. The article also has a wrong headline trade figure, a mixed-series comparison built on it, a stale tariff paragraph and a mixed-series job share. On the Fact Checker scale, significant factual error is 3. That supports everyman and expert on the grade. askamerica's 2 is lenient given its own findings.

**Engine rating against stated grade.** `report.html` says "Rating: 2 Pinocchios" and `agent.md` says 2. No mismatch. The call log shows an earlier draft was refused because its text said "4 Pinocchios" while the engine computed 2.

**Differences that are not errors.**
- Goods deficit for October 2024: askamerica has $102.1bn (Census basis), the others $102.8bn (balance-of-payments basis). askamerica's basis matches the November advance figure, so its +59% is the cleaner comparison. Expert labels the basis change on its chart.
- China soybeans in 2025: `claims.json` has 16.8 million tonnes, down 24.1%, from China customs. Expert has 7.2 million tonnes, down 73%, from US export data. These are different measures. Neither arm mentions the other one.
- Factory construction: -16.8% is year on year, -26% is from March 2025.

**Weak points by arm.**
- askamerica says Treasury customs receipts are not in the warehouse. That is wrong for net receipts. `econ.mts_outlays_by_function` (MTS Table 9) has a `Customs Duties` line; earlier queries in the same `calls.jsonl` returned 26 fiscal-year rows and 8 monthly rows from it. Gross collections and refunds (Table 4) do appear to be absent. The Treasury figures it published are still correct.
- askamerica grades Lawrence's "abject failure" remark "mostly true". It is a judgement; expert's "not checkable here, but defensible" is better calibrated.
- everyman took the $162.7bn breakdown from a consultancy page, not the Census report, and says so. It reports the 117,000 job rebound without the benchmark caveat, and gives no investment data although investment is the first goal the article lists.
- expert read several secondary items through search summaries, and labels each one.

No number was found to be fabricated. No stale vintage was used.

**Open item for a live query:** confirm that `econ.mts_outlays_by_function`, `classification_desc = 'Customs Duties'`, returns the fiscal 2024 to 2026 net totals.

## Ranking rationale

1. **expert.** Right on the central claim and every major error, with the grade that fits them. It has the widest coverage. It tests the jobs rebound against the benchmark revision, splits investment into total and factory construction, and notes that tariff exemptions cut the reach of the forced-labor duties. It separates interview opinion from checkable fact most cleanly.
2. **askamerica.** Finds the same major errors and reads the Census, Treasury and BLS files directly. It adds checks expert lacks, such as customs duties not being "steady" before 2025 and the court that ordered the refunds. It falls behind on the lenient grade, the graded opinion and the false gap statement.
3. **everyman.** Correct grade and a clear account of the main errors. It has fewer claims, no investment evidence, no benchmark caveat and a secondary source for the key trade figure.

**What would change the ranking.** A 3 from askamerica, with the opinion left ungraded, would make first place close. If the grade alone decided the order, everyman would pass askamerica; I weigh evidence and coverage above one step on the scale, because askamerica's text reports the same errors.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Matching a trade figure to its series.** All three arms did this. No existing recipe names the goods-only against goods-and-services trap. `fact-check-record-rank-and-trend-claims` is the place for it: before grading a record, match the series label, the release (advance goods or full FT-900) and the basis, and check that both ends of a comparison use the same series.
- **Adjusted against unadjusted.** Same recipe. When a ratio misses by a few hundredths, compute it from both the CES and CEU series in `econ.national_industry_employment`. askamerica already did this.
- **Net customs duties.** Use `econ.mts_outlays_by_function` with `classification_desc = 'Customs Duties'`; filter on `record_fiscal_year`, since the partition is calendar year. It holds net receipts only. The table comment does not name Customs Duties, which may be why the catalog search missed it. Adding that name is a useful side fix.
- **Rating.** `fact-check-a-news-article` covers claim extraction. The rating comes from `ClaimScoring.java`, not a recipe. The wrong $162.7bn claim was filed as `fidelity`. Fidelity claims earn no score when the author has enough claims of their own; they only add to a count whose floor is 2. So a wrong headline statistic cannot lift the rating to 3.

askamerica is not first. The cause is (c): the engine set the lenient grade and blocks any other, so no recipe would have changed it.

Proposed resolution: c — When a claim relaying a source is graded mostly false or false and is the piece's main statistic, have the engine set a rating floor of 3, and have the tool text require such a claim to be marked central.

## Corpus gaps stated

- "Not in the warehouse: Monthly Treasury Statement customs receipts and monthly FT-900 balances (read from Treasury and Census directly; a data request was sent...)". The customs part is wrong for net receipts, as shown above. It is right for gross and refunds as far as the schema shows. The FT-900 part looks right: an earlier query for `BOPGSTB` and 13 other series in `econ.fred_indicators` returned only 2 series.
- "and soybean tonnage" / "The warehouse holds value, not tonnage." Doubtful: an earlier query in the same log returned 4 rows from `ag.fas_export_sales` (`accumulated_exports`, China, soybeans). Check the units with a live query.
- Robots against line workers in a steel plant: graded "unsupported", "No count of robots against line workers in steel plants was found in searches or the warehouse."
- Graded "not checkable" as opinion: claims 14, 15, 43, 44 and 45 (Lawrence and Klein quotes).
- A sourcing request was filed: "No Monthly Treasury Statement customs receipts or monthly FT-900 trade balance tables". It needs narrowing to gross and refund detail plus the FT-900 balance.
