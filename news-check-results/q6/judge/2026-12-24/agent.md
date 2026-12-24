# Judge — news q6 Wolf Street, core services PCE inflation, 2026-12-24

**Question/claim:** Fact-check https://wolfstreet.com/2026/12/23/second-wave-of-inflation-core-services-pce-price-index-keeps-surging-as-inflation-infests-the-broad-economy/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A case-insensitive grep for "askamerica" finds nothing in the everyman answer or in the expert answer and report. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 27 table rows plus 2 comment quotes; the 13 category rates (one row group) left unverified | 22 assertions: 9 true, 8 mostly true, 1 partly false, 2 unsupported, 2 not checkable | not numbered; about 30 table rows plus the Fed and opinion claims |
| Central claim | main story holds; "since Nov 2024" is the wrong month | "mostly true": 3.74% right, highest since Dec 2024 | level true, wrong month; the breadth thesis is weakly supported |
| Data | FRED republication of BEA, secondary reports; all services used as a stand-in for core services | BEA survey and underlying workbooks; warehouse for headline, core and pump prices | BEA underlying tables, BLS, ALFRED vintages |
| Window | current vintage | current vintage; headline and core back to 2021, core services back to Nov 2024 | current vintage, plus Sep-to-Sep and 24-month views |
| Visual | none | dashboard and report | dashboard and report |

## Verification

**Central claim.** I downloaded BEA's underlying detail workbook (Section 2, Table U20404, monthly) and computed line 376, PCE services excluding energy, year over year.

| Month | Core services y/y |
|---|---|
| Nov 2024 | 3.94 |
| Dec 2024 | 3.98 |
| Jan 2025 | 3.69 |
| Nov 2025 | 3.18 |
| Nov 2026 | 3.74 |

Every 2025 month and every month of January to October 2026 is below 3.74 (the 2026 high before November is 3.63 in October). November 2026 is the highest since December 2024. All three arms are right on the date. The level is 3.743 and the month change is 0.337%. askamerica and expert reproduce these figures. everyman reached the date by argument, without the core series.

Other checks:

- Shares: core services are 67.2% of PCE and 75.5% of core PCE. askamerica and expert match.
- Food: 2.34% in Nov 2026 and 2.43% in Apr 2026 (FRED DFXARG3M086SBEA). Feb 2026 was 2.35%, also above November, but April is the latest higher month. "Since April" is right in all arms.
- All 13 category rates: I recomputed them from the workbook and they match the article to one decimal. askamerica and expert are right. everyman graded them "not verified", though BEA publishes them.
- everyman's stand-in: all services are also 3.74% y/y in Nov 2026, so its level is right by that route. It could not give a core services path.
- expert's breadth counts reproduce: 6 of 9 major categories are higher than a year earlier, and 5 of 9 on Sep 2025 to Sep 2026. The ex-transportation and shutdown-adjusted rates are expert's own estimates and I did not rebuild them. Its 24-month figure of 3.46% checks.
- askamerica's streaming note is correct: the index rose from 135.98 to 162.52 in Dec 2025 and is 152.20 now.
- Article text: no quotes in the body. It never mentions the 2026 rate increases. "Rate-Hike Economy" appears only in the line above the text. The author's comment does say "hiked in October and hiked in December". everyman and askamerica caught this; expert did not report it.

**askamerica rating.** `agent.md` says 1 Pinocchio. The report summary says "about one Pinocchio". The engine's own score is Honesty 85/100 ("mostly honest") and Bias +65 ("biased"); it computes no Pinocchio figure. No mismatch.

**Grading weak points in askamerica.**

- The acceleration "since the cuts" claim is "mostly true", though its own figures show the rate fell during the cuts. expert's "partly true" fits better.
- The "infests the broad economy" sentence is "not checkable here" as a forecast and figure of speech. Its first half is a factual claim about spread that category data can test. This is also the article's headline thesis, and askamerica made a single figure the central claim instead.
- 0.33 against 0.337 and 0.24 against 0.246 are marked "mostly true". This is a small penalty for what looks like rounding or truncation.

**Vintage and tables.** No arm used a stale vintage or a wrong table. everyman's all-services stand-in is the weakest pick.

**Open item for the orchestrator.** askamerica states the warehouse holds only PCE, PCEPI and PCEPILFE for this subject. It ran two catalog searches, a `list_tables` call and one series query filtered on names like `%PCE%`, `DSER%` and `DGDS%`. That filter would miss IDs such as DNRGRG3M086SBEA or DFXARG3M086SBEA. My grep of the econ schema YAML found none of the eight component IDs I searched for. The schema's `econ.national_accounts` lists 19 NIPA tables, annual and quarterly, with no PCE price-index table by product, so the statement is supported by the schema. A live query of `econ.fred_indicators` would settle it.

## Ranking rationale

**1. expert.** Same numbers and grade as askamerica, and it tested the thesis. It counted how many categories rose, removed transportation and airfares, used a September comparison that avoids the missing October 2025 data, and checked the "already accelerating" line against the data as first published. These show that the rise is narrower than the headline says. Its weak spots: the adjusted figures are estimates, the March 2026 energy shock gets little attention, and the comment error is missed.

**2. askamerica.** All checkable figures are verified against BEA, with a clear per-claim table, two "unsupported" causal verdicts, the streaming distortion, the energy shock and the comment error. It did not test breadth or the distorted base, and it set the headline thesis aside as not checkable.

**3. everyman.** Both date errors and the omission of the energy shock are right. But the 13 category rates are unverified, core services is judged through all services, and three core goods items rest on secondary reports (year over year, month change) or are left unverified (the early-2024 path).

**What would change the ranking.** askamerica would tie or pass expert if it had graded the spread claim against category counts and a two-year comparison. It would pass expert if expert's ex-transportation result failed on a chain-weighted rebuild and expert's breadth point fell with it. everyman would pass askamerica only if askamerica's BEA category figures were wrong, and they are not.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Already covered, not run.** `fact-check-a-news-article` (served to askamerica) step 9 says a year-over-year change must also be set against the same period two years earlier, and it names government shutdowns as a cause of an abnormal base. askamerica did not do this. expert did the equivalent.
- **Already covered, partly run.** The same recipe says an opinion that implies a checkable fact must have that fact split out and graded. The spread sentence was not split.
- **Worth broadening** in `fact-check-a-news-article`: a test for claims that something has spread across the economy. Process only:
  1. Treat wording such as "broad", "infests", "spreading" or "across the board" as its own factual claim, including when it is in the headline.
  2. Take the full category set at one level of one table, with no parent and child counted together. For PCE, look for component series with `search_catalog` and a lookup in `econ.fred_indicators`; if none is found, `web_fetch` BEA underlying Table 2.4.4U (price indexes) and 2.4.5U (spending weights) with `find`.
  3. Count the categories whose year-over-year rate is higher than a year earlier, and report the count over the total.
  4. Recompute the aggregate without the one or two largest contributors, using spending weights, and label it an approximation.
  5. Repeat the count on an end month whose base has no missing or imputed data.

askamerica had the workbook through `web_fetch`, so the missing component series did not cause the loss. The pattern was within reach.

Proposed resolution: b — have `fact-check-a-news-article` test spread claims with a category count and contributor removal, and make its existing two-years-earlier step apply plainly to price index rates.

## Corpus gaps stated

- "The AskAmerica warehouse holds only PCE, PCEPI and PCEPILFE, so headline and core PCE were checked there, plus gasoline and electricity average prices."
- "Core services, core goods, food, energy and all component indexes are **not in the warehouse**; they were computed from BEA's survey and underlying-detail workbooks."

The two claims it graded "not checkable here" (spread and persistence forecast; "policy errors") were called opinion, not a corpus gap.
