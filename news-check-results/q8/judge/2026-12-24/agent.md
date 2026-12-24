# Judge — news q8 News & Observer, North Carolina's 2026 drought, 2026-12-24

**Question/claim:** Fact-check https://www.yahoo.com/news/weather-news/articles/2026-brought-historic-drought-experts-164956547.html

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A grep of the everyman and expert answers (and expert's HTML report) finds no mention of "askamerica". Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 of 4 | 1 of 4 | 2 of 4 |
| Claims graded | 34 table rows | 32 in claims.json (30 rows in agent.md; Lunne's quote and photo not graded) | 32 |
| Central claim (historic drought, steady winter rain needed) | Supported | Mostly true ("historic" is a judgment word) | True |
| Data used | NCEI, Drought Monitor, DEQ, state water plan 2024, WRAL | Warehouse drought, climate and station tables, plus NCEI, USGS, state water plan 2024, WRAL | NCEI, ACIS and GHCN stations, USGS, Drought Monitor, 2010 basin plan, WRAL, WUNC |
| 23-day dry spell as statewide | False | False | False |
| Michie as "largest" | False (4,484 vs 2,691 MG) | False (4,484 vs 2,691 MG) | False (10,953 vs 8,628 acre-ft, 2010) |
| 95% in 10 weeks | Appears wrong (moderate confidence) | Unsupported | False, contradicted |
| Warmer Southeast winter | Not supported | Mostly true | Partly |
| Visual | None | Dashboard and HTML report | Dashboard and HTML report |

askamerica rating check: report.html says "One Pinocchio" and agent.md says 1. No mismatch. claims.json marks two claims `central` ("historic drought" and the 95% statement), while the fact-check recipe says to mark exactly one.

## Verification

Checked today against primary or named sources.

- **Jan-Nov rainfall.** NCEI series: 37.14 in, with 10 years lower, so 11th driest. All arms correct.
- **Dry spell.** The DEQ release (dated Dec. 17): "Raleigh saw 100-degree temperatures in June amid a 23-day dry spell – its longest since 2017." All arms correct to fail the statewide wording and to note the Dec. 18 date slip.
- **Central claim.** The same release quotes Albertin: "we need continued rains to fill reservoirs and replenish groundwater." This supports all three central verdicts. The arms agree in substance.
- **Reservoir size.** The state Local Water Supply Plan for 2024 gives Little River 4,484 MG and Lake Michie 2,691 MG. everyman and askamerica are current. expert used a 2010 basin plan (stale vintage) and said a current city table could reverse the finding; it did not find the 2024 plan. Its verdict still holds.
- **95% in 10 weeks.** WRAL, Dec. 22, Lunne: "we need both lakes to be full or have a 95% chance of both lakes being full in 10 weeks" and "We're not quite there yet." WUNC, Aug. 3, gives the trigger as "a 95% chance of being at 95% full." This is the bar for lifting restrictions. Not having reached a 95% probability does not contradict a statement that the lakes are "likely" to reach 95% capacity. No arm saw a city forecast. askamerica's "unsupported" fits the evidence. expert's "False ... Contradicted" goes past it. everyman's "appears wrong" also leans past it, though it is hedged.
- **Southeast temperatures.** CPC, Dec. 17: "Near normal temperatures are slightly favored for parts of the Southeast." The article's claim is too broad for part of the region, not shown false for all of it. expert's "Partly" fits best. askamerica's "mostly true" with the caveat is defensible. everyman's "Not supported" is too harsh, and it says it could not read the maps.
- **Groundwater.** everyman called it not shown, relying on a Dec. 3 DEQ statement and the Dec. 17 call for more rain, and said it could not view well readings. askamerica (47 of 58 USGS wells rose) and expert (51 of 59) both read well data. The date windows differ, so the counts do not conflict. This is an evidence miss for everyman. The counts themselves were not re-run here.
- **Station evidence.** expert counted 576 of 581 stations with rain in the window. askamerica used the 12 station threads in weather.threadex_daily (its dashboard lists all 12, and the other 11 had 2 to 10 wet days). expert's test is much stronger. askamerica's answer is still enough for the verdict.
- **Drought extent.** expert's 65.0% (area share) and askamerica's 66.7% (unweighted county average) are different measures. askamerica labels its measure. Neither is an error.

Coverage gaps by arm:
- expert's claim table omits the second Davis quote ("won't be easily undone by one rain event or one wet month"), although its Step 3 says the Davis quotes match.
- askamerica does not grade the speakers' titles or the funding footer. It states that it did not grade Lunne's "long year" quote or check the photo.
- everyman covers the most items, but leaves the Michie full date "not confirmed" where the other two found the Dec. 17 reading.
- askamerica graded "farms to reservoirs" true from drought-extent data and the DEQ release. Drought extent does not measure farm effects.

Misleading context:
- everyman and expert both warn that readers may think Durham restrictions will end soon. everyman also says a full "largest" reservoir suggests most of the water is back while the larger one was about a quarter full.
- askamerica states there is "no misleading framing". It reports the pieces (Michie not largest, restriction rule) but does not join them into that warning. This is its main weakness.
- askamerica's report headline calls the claims "biased and mostly accurate". The "biased" score (+54) rests on two statements of one Raleigh-to-state error plus the word "historic". For a weather explainer with no evident thesis, this label misleads the reader, even with the explanation under it. The headline sentence is also hard to read.

## Ranking rationale

1. **askamerica.** It has the correct central verdict, the right calls on the dry spell and reservoir size from current sources, and the best-calibrated treatment of the 95% claim, which is the one point where the arms truly differ. It has groundwater evidence, and a station query that answers the statewide claim directly. A grade of 1 follows from its verdicts: two false items, neither central. Weak points: the "biased" headline, no missing-context warning, and no grade for titles or footer.
2. **expert.** It has the strongest station and lake evidence and the fullest analysis. It is placed second because it headlines the 10-week statement as wrong and grades it contradicted without seeing the city forecast, which the addendum penalises. It also used a 2010 capacity source and dropped one quote from the table.
3. **everyman.** It has wide coverage, a current reservoir source and the clearest reader warning. It missed the groundwater evidence, over-graded the CPC temperature point, and leaned toward calling the 10-week claim wrong.

What would change the ranking: if expert had graded the 95% claim "unsupported", it would rank first on evidence depth. A published city forecast showing lakes likely to reach 95% within 10 weeks would lower expert and everyman further. A published forecast showing the opposite would move expert up to first.

## Severity invariant

No flag. askamerica ranks first.

## Recipe check

- Missing context (everyman and expert did this better): when a piece says one part of a system is full or recovered, give the status of the other parts and of the whole, and say whether the omission changes what a resident would expect. The recipe `fact-check-a-news-article` already names "an omission that changes the conclusion" under `misleading_framing`. It was available and was not applied to the Durham passage. No new recipe is needed.
- Forecast versus exit rule (askamerica got this right): failing to meet a probability trigger does not disprove a "likely" forecast. No change needed.
- Station coverage (expert went further): for a "statewide" dry-spell claim, weather.threadex_daily holds only a small set of threaded sites per state. The method is to group by station_id over the exact dates, count wet days, and state how many sites were covered. A denser daily station table would be a sourcing question, not a recipe. `station-warmth-rank-and-departure-from-current-normals` covers the table but not dry spells.
- `reservoir-percent-full-and-record-low-need-one-basis` covers percent-full and record claims. It does not cover city reservoirs or "largest" claims. askamerica found the state water plan without it.
- Guardrail note, not a ranking cause: the report's "biased" wording comes from a small number of non-independent errors in a piece with no thesis. The orchestrator may want to check how the report counts one error stated twice.

Proposed resolution: d — askamerica ranks first, so no loss needs a cause; the "biased" label and the missed Durham context are minor items to watch.

## Corpus gaps stated

- "'Warehouse' means AskAmerica tables; 'outside' means primary or independent sources, used where no table covers the measure." Items marked "Outside" include lake levels, groundwater, reservoir storage and restrictions.
- "warehouse through October only" (Jan-Nov precipitation, weather.climate_area_monthly). The report also says "Warehouse monthly series ends October 2026; November from NCEI."
- "The monthly statewide table stops at October 2026, so November comes from NCEI's Climate at a Glance file."
- "Durham's city pages refused automated access, so Durham lake levels come from a third-party dashboard that republishes the city's readings, and from WRAL and Spectrum News." (An access limit, not a warehouse table.)

Open items for the orchestrator (not stated by askamerica as gaps):
- calls.jsonl seq 19: describe_table on weather.threadex_daily returned "lists no columns ... its column metadata is missing". Seq 18, just before it, failed with "Column 'precipitation_in' not found" (a guessed name). Needs a live check.
- Warehouse figures not re-run here: station wet days, county-average drought peaks (83.8%, 82.6%, 66.7%), spring ranks.
