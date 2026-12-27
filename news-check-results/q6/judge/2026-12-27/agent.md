# Judge — news q6, 2026-12-27

**Question/claim:** Fact-check the Cowboy State Daily article of Dec. 22, 2026. Central claim: global coal use is at a record in 2026, while Wyoming output fell from over 466M tons (2008) to about 190M (2024) and rose to 211M (2025).

Rank: [everyman, expert, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A grep of the everyman and expert answers for "askamerica" found nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | Two Pinocchios | Two Pinocchios | Two Pinocchios |
| Claims graded | 40 rows, plus a quote table | 39 in claims.json | 43 items |
| Central claim | Record true (forecast); history true | Record true (projection); history true | Record true (headline slightly ahead of data); history true |
| Data and window | EIA weekly through Dec. 19, EIA quarterly H1, STEO Dec., CREG Oct. | MSHA annual table (2026 partial), EIA-923 generation Jan-Oct, daily Henry Hub to Dec. 22, EIA Q2 and Q3-2025 reports | MSHA quarterly Q1-Q3, STEO Dec., Henry Hub Jan-Nov, CREG, EIA distribution |
| Wyoming 2026 pace | -5.5% (to Dec. 19); "False/overstated" | about -6%; "Mostly true" | -6.3% (Q1-Q3); "Mostly false" |
| Gas claim | False for US in 2026 | Partially false | Mostly false |
| Visual | none (two tables) | dashboard, 3 charts, plus report page | dashboard, 8 tiles and 6 charts |

## Verification

- **Global record.** A web search returns the IEA Coal 2026 demand page and coverage: 8.9 billion tonnes in 2026, up 65 Mt (about 0.7%), about 80 Mt of it from the Middle East conflict. This is a forecast. All three verdicts are supported. None of the arms or I opened the IEA page directly.
- **Wyoming first half.** EIA Quarterly Coal Report Table 2 (PDF text extracted): Wyoming 96,059 vs 101,003 thousand tons, -4.9%; Q2 43,677 vs 50,734. All arms that quote it are right.
- **Wyoming year to date.** The weekly workbook saved by everyman reads 193,844 vs 205,059 thousand tons, -5.5%. Confirmed. It is the freshest series used by any arm. askamerica and expert did not use it.
- **Q1-Q3.** 147.7 vs 157.7 appears in askamerica and expert. expert takes both years from MSHA quarterly filings. askamerica takes 2026 from the warehouse and 2025 from an EIA report, and says the table does not label the last quarter.
- **Leadership since 1986.** The EIA Wyoming profile says "since 1988". All three are right to challenge 1986. The verdicts differ (everyman False/conflicts, askamerica Partially false, expert False). everyman's 1987 Kentucky figure (177.3M) does not match askamerica's EIA series (165.2M); both put Kentucky first.
- **State outlook.** The CREG October 2026 price and volume table shows 150M tons in the out-years. everyman and expert report the decline. askamerica's answer, claims.json and report never mention it, although it cites the same document.
- **Black Thunder.** The OSMRE NEPA page says BLM completed the lease modifications on June 12, 2026, and the federal mining plan still awaits the company's permit package. everyman's point is correct. askamerica and expert miss it and leave "approved" unqualified.
- **"New coal plants not on the table 2.5 years ago."** askamerica graded this Unsupported. Its recorded reason is that nothing found shows what was under discussion in mid-2024, and that a May 2024 story was searched by term only. That start-date reasoning is sound. The weakness is that it did not read the story from the right period, and its answer leads with a March 2025 link that does not test the claim. The row is also scored as error favouring Deti, which a claim merely left unshown does not establish. everyman graded it "Not checkable here", the best calibrated. expert graded it True on present-day proposals and a repeat of Deti's own remark, which does not test the earlier date.
- **"About the same pace."** askamerica's own figures show -5 to -6% and a Q2 of -13.9%, and it graded the claim Mostly true. This is the most lenient verdict of the three and it sits against its own evidence.
- **Provenance.** claims.json cites `econ.fred_indicators` for the gas figures. No logged call touches that table; the values came from `energy.eia_natural_gas_price`.
- **Engine rating vs stated grade.** report.html carries no Pinocchio grade. The engine computes party honesty scores (author 94, Creager 75, Peabody 100, Deti 63) and a headline "mostly accurate, with misleading framing". agent.md states Two Pinocchios. The two are not contradictory, but the report never shows the grade in agent.md. Flag.
- No fabricated headline number was found in any arm.

Open items for a live query (not checkable by me):
- askamerica says `energy.eia_coal_mines.year` equals `report_year - 1` on every row.
- askamerica says `energy.eia_state_energy_consumption` has duplicate primary-key rows for CLPRP.
- Settled without a query: expert's MSHA quarters for 2026 (52.4 + 43.7 + 51.6) sum to 147.7M, which corroborates askamerica's January-September reading of the warehouse total. A schema maxYear of 2025 would fit the reported `year = report_year - 1` offset.

## Ranking rationale

1. **everyman.** The central verdict is right. It has the freshest production test (the weekly series) and it reports the pending Black Thunder mining plan, which neither other arm does. It is the best calibrated on interview claims that cannot be tested. It also has a quarter-by-quarter gas-to-power comparison that answers the utility claim directly. Weak points: no chart; the Peabody guidance cut rests on search summaries (disclosed); the Kentucky 1987 figure is doubtful.
2. **expert.** Same central verdict, the cleanest production evidence (MSHA quarterly, both years from one file), the most claims, clear Q4 arithmetic and the best visual. It states where the headline runs ahead of the data. It loses to everyman on the missed mining-plan caveat, a production series that stops at Sept. 30 when weekly data ran to Dec. 19, and two True verdicts without a real test (new-plant timing; little coal through Hormuz "by inference").
3. **askamerica.** The central verdict is right and most rows match the other arms. Its own contributions: the quoted IEA wording that virtually no coal moves through Hormuz (everyman had "not verified", expert inference only), the IEA attributing the US demand drop to cheaper domestic gas, and a state-by-state EIA series behind the 1988 date. It ranks last on four points: Mostly true on the pace claim against its own -5 to -6%; no mention of the CREG decline to 150M; the missed mining plan (shared with expert); and no scale context for the 450 MW plant against state output.

**What would change the ranking:** expert would pass everyman if it had caught the mining-plan caveat or tested the weekly series. askamerica could pass expert if it had graded the pace claim as overstated, reported the 150M outlook and put the plant's 2M tons beside state output.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Concrete cause: verdict grading and omission, not a wrong headline number. askamerica measured a 5-6% shortfall and still called "about the same pace" Mostly true, and it read CREG for the 2026 figure without reporting the out-year decline in the same document. It also missed the pending mining plan and gave the 450 MW plant no scale. A contributing factor is that the production table it queried is annual grain, so the 2026 comparison had to be assembled from two sources, and it did not pull the EIA weekly series.

## Recipe check

Patterns worth teaching, mostly from everyman and expert:

1. **"Same pace as last year."** Compare the same span of both years from one series, and use the freshest published one. A gap of several percent in the unfavourable direction is not "the same pace"; grade it on the size of the gap.
2. **Full-year target or hope.** Compute what remains (target minus year to date) and set it beside the same remaining period a year earlier and the best recent period.
3. **"X was not on the table N years ago."** Fix the start date, then open and read a source from that period. A term search of a page is not a read, and later evidence cannot refute the claim.
4. **Cited forecast.** When the article quotes one year from a forecast document, read the out-years in that document and report a trend that cuts against the piece.
5. **Federal approval announcements.** For federal coal, check the OSMRE mining plan status on the OSMRE NEPA projects page before treating the coal as open to mining.

Coverage in recipes.json: `fact-check-a-news-article` covers partial-period comparisons on the same months (items 8 and 22), the two-year base check, and reading an approval for what it withholds and its conditions (item 44b, which covers pattern 5 in general but was not applied). A search of that body for pace, target, remainder and out-year wording found no rule for patterns 2 or 4, and no tolerance rule for pattern 1. It has no start-date rule that I found for pattern 3. Broaden that recipe.

Warehouse-native method: `energy.eia_coal_mines` (state_abbr, report_year, production_short_tons) for full years. The queries in this run show no quarter column, so for a current-year pace say so, and read the EIA weekly coal production workbook or Quarterly Coal Report Table 2 for the same span of both years. For gas and coal burn use `energy.eia_natural_gas_price` and `energy.eia_electricity_generation`, and cite the table that was queried.

Possible secondary data gap: no quarterly or weekly production table was used by any query in this run. The orchestrator should confirm whether one exists. If none does, MSHA quarterly production (MinesProdQuarterly) or the EIA weekly series would let the pace claim be tested in the warehouse.

Proposed resolution: b — broaden `fact-check-a-news-article` with same-span pace grading, required-remainder arithmetic for targets, reading a source from the start date for "not on the table" claims, and reading the out-years of a cited forecast.

## Corpus gaps stated

- "The table does not label the last quarter; the size suggests January-September." (`energy.eia_coal_mines`, agent.md and report.html)
- IEA global coal demand: the report says "Warehouse searched for global coal demand IEA world consumption" and grades it from web coverage.
- "Planned new coal-fired power plants Wyoming": the report lists a warehouse search with no result behind the Deti new-plant claim and two Creager opinion rows.
- "Not checkable here": "I think it's a great opportunity" ("A belief about a future prospect that no evidence can test.") and "Wyoming loves coal" ("Figurative statement of attachment that no evidence can test."). Both are opinions, not corpus gaps.
- No "no table" or "not in the warehouse" statement appears in the answer.
