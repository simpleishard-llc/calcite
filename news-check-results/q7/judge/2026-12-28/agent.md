# Judge — news q7, 2026-12-28

**Question/claim:** CBS Chicago, "Look back on 2026's most extreme weather events in Chicago area" (https://www.cbsnews.com/chicago/news/most-extreme-weather-events-in-2026/). Central claim: Illinois had a record 215 tornadoes in 2026, more than 50% above the previous state record (142 in 2024).

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A grep of the everyman and expert answers for "askamerica" finds nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | NWS event pages, NWS Storm Data PDFs, news, ACIS station data | Warehouse (ThreadEx, Storm Events, air quality, smoke), NWS pages, news, Wikipedia | NWS pages, NOAA Damage Assessment Toolkit (DAT), ACIS, AirNow, Cook County Medical Examiner |
| Window | Dec 28 pull | Station data through Dec 26; Storm Events through Aug | Station data through Dec 27 |
| Grade | 1 Pinocchio | 0 Pinocchios (engine-computed) | 1 Pinocchio |
| Claims graded | 45 numbered plus 3 page items | 30 | 46 |
| Central claim | True (preliminary) | True (preliminary) | Accurate |
| Snow wording | Wrong as written (latest first snow) | Mostly true | Needs context |
| Streator placed in Indiana | missed | caught | caught |
| 10.5 in as a single top report | caught | missed | caught |
| Aug 12 weaker than stated | caught | missed | caught |
| Heat deaths higher than "six" | partly (non-official count of 14) | says "later rose", no number | 15 for 2026, county data |
| Smoke "nearly doubling" | True | True | Wrong (2.2x) |
| Visual | none | dashboard, 3 charts | dashboard, tiles and 6 charts |

## Verification

**Central claim: true.** All three verdicts hold.
- NBC Chicago (Dec 8), re-fetched: "215 tornadoes so far in 2026", "previous record of 142, set in 2024". That is 51% higher.
- I queried the NOAA DAT track layer myself and counted tracks with any point inside Illinois: 215 in 2026 and 141 in 2024. That is 52% higher.
- Expert is the only arm with this primary count. The other two rest on media tallies. Everyman also cites the state climatologist (210 and 142).
- askamerica was right not to use its Storm Events county segments as a tornado count.

**Article wording.** Raw HTML says "including EF-3s in Streator and Kouts, Indiana" and "nearly doubling the fine particle pollution from the previous record set in 2023". A summarizing fetch tool silently moves Streator to Illinois. The Streator phrase can be read two ways, so this is a small wording point.

**Smoke: expert's "wrong" verdict does not hold up.** Expert compared Cook County monitors only (330.9 vs 148.0). The smoke sentence names no geography or metric; the article covers the Chicago area. In the same AirNow daily files:
- June 28, 2023: Joliet (Will County) measured 170.6 ug/m3. June 27: Naperville 158.8.
- July 16, 2026: Northbrook 330.9.
- 330.9 / 170.6 = 1.94.

On a metro-area basis "nearly doubling" is right. Everyman and askamerica reached about 1.9x by converting AQI 246 and 511, which lands on the same ratio. Expert's error sits in its headline tile, its "Errors" list and one of its three reasons for not giving 0.

**Heat deaths.** My query of the Cook County open data gives 15 heat-related records with 2026 incident dates (June 3, July 10, Aug 1, Sep 1). This matches expert. "At least six" is still literally true, so the point is missing context, not an error.

**Snow.** All arms agree Dec 14 was the latest first snow of any amount and not the latest first measurable snow. The article's "latest-ever snowfall" is loose.

**Warmest years.**
- I recomputed from ACIS. Full years: 2024 54.98, 1921 54.55, 2012 54.52; 2026 through Dec 27 is 54.51.
- Expert's chart shows 55.14, 54.84 and 54.83 and its caption says "other years are full". That is false: its `build.py` cuts every year at Dec 27. The 4th place holds either way, so this is a labelling error with wrong-looking values.
- askamerica's data ran through Dec 26, where 2026 is 54.55, level with 1921 to two decimals. Its chart lists 2026 second. Adding Dec 27 lowers 2026 to 54.51, which is 4th against full years, so one extra day of data explains the difference. The chart marks the partial year.

**askamerica rating.** `report.html` shows 0 Pinocchios and `agent.md` states 0. They match, but the grade was imposed by the engine.
- `deliver_report` seq 126: "the verdict states \"One Pinocchio\", and the engine's rating from the claim scores is 0 Pinocchios. The rating MUST be 0 Pinocchios." Seq 105 says the same.
- Seq 104 refused a "mostly true" on the rain claim. The arm's `inaccuracy` did give a difference: "NWS places the nearly 3-inch readings at Rockdale (2.92) and near Lockport (2.77), and O'Hare recorded 1.92." The validator said it "names no difference", and the arm moved to "true". `agent.md` discloses this. This is the same spot-report-against-official-station context that the recipe below would teach.
- The 10.5 in claim was already graded "true" at seq 93, before that refusal, so the engine did not cause that miss.
- The engine computes 0 from the claim grades. I did not test whether stricter grades would have moved it.
- The report headline reads "somewhat biased and accurate" beside 0 Pinocchios and "no material misleading framing". A reader will find that confusing.

**askamerica misses.**
- 10.5 in: graded true, "Confirmed". It did not say this was one spot report against 4.4 in at O'Hare.
- Aug 12 "destructive winds": graded true, "Confirmed", while its own warehouse rows showed 50-60 mph.
- Heat deaths: graded true with "total later rose" and no figure.
- March 10 width and duration: sourced to Wikipedia.
- iPhone comparison used the 17 Pro Max; the other arms used the 18 Pro Max. The result is the same.
- It did not list the photo credit or the unviewed video.

**Everyman misses.**
- It rated the Streator sentence True without noting the wording.
- "Wrong as written" for "The next day" is harsh. The storm began Jan 24, the day after the Jan 23 cold.
- Its season heat-death figure comes from a non-official site.
- Everyman's note that the article omits the Portage house explosion is consistent with the article text.

## Ranking rationale

1. **expert.** Widest coverage, the only own primary count for the central claim, official county data for heat deaths, station-level check of the January snow, and measured air data. It loses ground for the smoke verdict (county choice drove a false "wrong") and the false chart caption. It stays first because its central verdict has the strongest evidence and its context findings are the most complete.
2. **everyman.** Correct central verdict and correct smoke ratio. It caught the 10.5 in outlier, the weaker Aug 12 storms, the snow wording and the higher season death toll. It missed Streator. It has no visual and relied on a summarizing fetch tool, which it disclosed.
3. **askamerica.** Correct central verdict, good station-record work on autumn, September, snow and annual rank, and it caught Streator. It graded three items flat "true" that needed context (10.5 in, Aug 12, heat deaths), covered fewer claims, and ended at 0 with no misleading-framing note.

**What would change the ranking.** If askamerica had marked the 10.5 in and Aug 12 context from data it had already pulled and given a season death figure, it would pass everyman. If coverage and the DAT count were set aside, expert's smoke error and chart caption would bring it level with everyman.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Cause: unused evidence and lenient grading. The arm had the January station rows and the Aug 12 wind rows but recorded both claims as "Confirmed" without the context those sources carry. It also did not test "at least six" against a current season total.

## Recipe check

- **Worth teaching (everyman and expert found, askamerica did not):**
  - A local extreme given for "downtown" or a city may be the single highest report. Set it beside the official station value.
  - A repeat event described with the same words ("another round of destructive winds") should be compared in size with the first event.
  - A floor count taken mid-season ("at least N deaths") should be set beside the latest total.
- **Worth teaching (from expert's error):** for a "record" or "doubled the record" air-quality claim, state the geography, use measured concentrations for every county in the metro area for both dates, and report how the ratio changes with the county set.
- The context belongs in `reason`, or in `misleading_framing` if it changes the conclusion, because a downgrade on this ground may be refused.
- **Existing recipes:** `fact-check-a-news-article` covers partial-period comparisons, coverage of every sentence and misleading framing. I found no rule in it for single-report extremes or for comparing two events' magnitudes. `station-warmth-rank-and-departure-from-current-normals` covers the temperature ranks, which askamerica handled. No recipe mentions `environment.air_quality_daily`.
- **Warehouse-native method (broaden `fact-check-a-news-article`):**
  - For a local weather total, read `weather.threadex_daily` (`snow_in`, `pcpn_in`, `snow_trace`) for the official station on the event dates. State in the reason whether the article's figure is the station value or a higher spot report.
  - For two events described alike, compare `disasters.storm_events` `magnitude` by county for both dates and grade the second description against the difference.
  - For a death floor, search for the latest total from the same office and put it in the reason.
  - For an air ratio, query `environment.air_quality_daily` `arithmetic_mean` for PM2.5 across all metro counties, not one county and not AQI.

Proposed resolution: b — broaden `fact-check-a-news-article` so that single-report extremes, repeat-event wording and mid-season floor counts are set against station values, event magnitudes and current totals before a claim is graded "true".

**Secondary open item (validator).** Check whether the report validator should accept a spot-report-against-official-station difference as an `inaccuracy` (seq 104).

**Open items for the orchestrator (live query).**
- What did `calls.jsonl` seq 47 return (Cook County only, PM2.5, June-July 2023)? The arm reported an AQI-converted 171 rather than a warehouse value.
- Does `environment.air_quality_daily` hold Will County June 28, 2023 (AirNow shows 170.6) and any July 2026 rows?

## Corpus gaps stated

No claim was graded "not checkable here" and no "no table" statement appears. Stated limits, verbatim from askamerica's `agent.md`:
- "NOAA Storm Events through August 2026"
- "Storm Events counts county segments, not tornadoes, so it was not used to confirm 215."
- "The thread has gaps in early snow records, so its oldest late-first-snow entries were not used."
- "2026 smoke concentration, heat deaths, gusts and water levels rest on outside sources."
- "No official 2026 concentration was found."
