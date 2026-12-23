# Judge — news q6 NAHB Eye On Housing, parking and garages in newly built single-family homes 2025, 2026-12-21

**Question/claim:** Fact-check https://eyeonhousing.org/2026/12/parking-garages-in-newly-built-single-family-homes-2025/ . Central claim: one-car garages reached their highest share in more than three decades.

Rank: [everyman, expert, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers (and expert's report) for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | expert | askamerica |
|---|---|---|---|
| Data | Census parking table; SOC microdata 2021, 2024, 2025; NAHB's three charts | Census parking table; SOC microdata 2021-2025; NAHB 2024 post | Census parking table; warehouse SOC microdata; NAHB 2024 post |
| Pinocchios | 1 | 1 | 1 |
| Claims graded | 23 | 22 (one not checkable: the map) | 20 (18 true, 1 mostly true, 1 partially false) |
| Central claim | True (highest since 1989) | True (highest since 1989) | True |
| "2-car leads 1,200-4,999 sq ft" | Misleading: fails at 4,000-4,999; NAHB merges 3,000-4,999 | False for 4,000-4,999; NAHB's bands unknown | Partially false |
| "Declining steadily" | Overstated | Mostly true, overstated | Mostly true |
| Attached vs detached | Yes | Yes | No; found no misleading framing |
| Visual | None linked in the answer (NAHB chart copies saved) | Board and report | Report and three-panel board |

## Verification

**Central claim.** I downloaded the Census table (parking_cust.xls). Completions in thousands, one-car over total: 2025 102/1,005 = 10.1%; 1991 80/838 = 9.5%; 1990 94/966 = 9.7%; 1989 107/1,026 = 10.4%. The last higher year is 1989, so "more than three decades" holds. All three verdicts are supported.

**Article text.** I fetched the page. The sentence reads "Two-car garages were the leading choice for homes between 1,200 and 4,999 square feet". There are no quotes from people.

**4,000-4,999 sq ft.** I recomputed from soc25.xlsx. Three-plus leads two-car 54.9% to 40.9% (SQFS, n=676) and 54.3% to 41.4% (FSQFS, n=662). Everyman and expert quote the first pair; askamerica quotes the second. Both are correct on their field. Pooled over 1,200-4,999, two-car leads 67% to 14%.

**NAHB's bands.** NAHB's home-size chart has a single 3,000-4,999 band (57% two-car, 38% three-plus). On the author's own bands the sentence is true. The defect is that the pooling hides a reversal. Everyman's "Misleading" is the best-calibrated grade. Expert and askamerica did not know the banding. Askamerica's report says flatly "One statement is wrong", and its answer says the claim fails "band by band". Neither mentions NAHB's 3,000-4,999 band.

**Map.** I retrieved the static image. Its division values match all three arms' figures. Everyman checked it. Expert marked it not checkable, but it was retrievable. Askamerica has no map claim and does not list it as a limit.

**Townhouses.** I recomputed from soc21 and soc25. The attached share of completions rose from about 12.7% to 18.3%. In 2025 the one-car share is 34.6% for attached homes and 4.6% for detached. In 2021 it was 24.9% and 3.7%. Mix shift accounts for about 1.2 to 1.7 of the 3.8-point rise. Attached homes are about 63% of one-car homes in 2025. Everyman and expert are correct. This is material context for the headline trend, and askamerica missed it.

**Other figures.** National, division and size figures agree across arms within rounding and field choice. The trend chart shows the 2018 and 2021 rises in three-plus. No fabricated or stale figure found. The table used (SOC microdata, 2025) is the current one.

**Askamerica engine rating.** agent.md says 1 Pinocchio and the report's Summary says 1 Pinocchio. No mismatch. The report's computed score is Honesty 96/100, consistent with (18 + 0.75 + 0.5) / 20.

**Open items (not checkable without a live query).** Whether `housing.soc_new_single_family_houses` exposes an attached/detached column. The warehouse-only values (for example the 2024 4,000-4,999 split, 55.9% to 38.7%) were not re-run.

## Ranking rationale

1. **everyman.** Correct central verdict. Widest coverage, including the map. It is the only arm that read NAHB's charts, so it graded the range claim with the author's banding in view. It reported the townhouse context with a decomposition. Weak points: no sensitivity tests on the contested claim, and "Not checkable: nothing" with no statement of retrieval limits.
2. **expert.** Same core findings, sample sizes, sampling error, townhouse decomposition and the best board. It loses on the banding (its rating is left conditional on something it could have checked), on the map wrongly marked not checkable, and on claim wording it says is paraphrased.
3. **askamerica.** Accurate numbers, verbatim claims and a useful five-basis sensitivity table for the 4,000-4,999 result, with sampling-error notes. It missed the townhouse composition, stated that it found no materially misleading framing, skipped the map without saying so, and did not see NAHB's banding.

**What would change the ranking.** Askamerica would pass expert, and contest first, if it had split attached from detached and graded that omission, and checked the charts (map and size bands). Expert would contest first if it had read the charts.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Concrete cause: askamerica checked each stated figure but never split the one-car trend by attached versus detached homes, and never opened the article's embedded charts. Its queries group by year, division, size and parking only, and it set `misleading_framing` to `applies: false`.

Related, not shown to be causal: `describe_table` failed at call 4 because the column metadata for `housing.soc_new_single_family_houses` is missing. The agent read columns through `SELECT *` instead. This is a separate defect to file.

Minor: the first `preview_report` refused "partially false" because "1,200" also appears in NAHB's 2024 post. The agent answered it in `why_not`.

## Recipe check

Worth teaching:

- **Split a share trend by structural subtype.** Both unaided arms did this and askamerica did not. `share-of-total-driven-by-one-subgroup` covers the idea but was not served in this run. `fact-check-a-news-article` covers omissions that change the conclusion, but does not tell the agent to test composition.
- **Read the article's charts before grading a range claim.** Everyman did this. The author's bins can differ from the checker's.

Proposed broadening of `fact-check-a-news-article`:

1. When a piece reports a trend in a share, list the subgroup columns of the same table and split the trend by the main structural one. Warehouse method: `housing.soc_new_single_family_houses`, `completion_year = "year"`, group by year, the attached/detached column (Census `DET`; warehouse name to be confirmed) and `parking`, weighted by `weight`, or `subgroup_contribution`. Add the omission as a claim and grade it in the framing.
2. Before grading a range claim, find the author's own bands in the embedded chart or its static image. Report both the pooled result and the finer-band exception.

Proposed resolution: b — broaden `fact-check-a-news-article` to require a subgroup composition split for share trends and a check of the author's chart bands before grading range claims (if the live check shows no attached/detached column, the composition part becomes a data gap, a).

## Corpus gaps stated

- "The microdata table folds carports into 'other', so this was checked against the publication."
- "Carports and the years before 1999 came from the Census table only."
- "We found no published Census table that crosses parking with house size or Census division, so those figures were checked only against the public microdata."
- Tool error, not stated in the answer: "The data server lists no columns for housing.soc_new_single_family_houses ... its column metadata is missing".
- No claim was graded "not checkable here".
