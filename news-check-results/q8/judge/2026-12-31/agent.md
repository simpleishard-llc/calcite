# Judge — news q8, 2026-12-31

**Question/claim:** Fact-check the Boston Globe's year-end weather review by Ken Mahan (29 Dec 2026): https://www.bostonglobe.com/2026/12/29/metro/2026-top-weather-events-new-england-boston/ . Extract every claim and quote, check each against primary sources, grade 0-4 Pinocchios, and flag anything materially misleading. Central claim: 2026 was a year of record snow, record heat, a historic September nor'easter and record November warmth in New England.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A search for "askamerica" in the everyman and expert answers found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios ("close to Three") | 2 Pinocchios | 2 Pinocchios |
| Claims graded | About 40 (8 numbered problems plus a table); no tally given | 50: 27 true, 7 mostly true, 3 partially false, 4 false, 8 unsupported, 1 not checkable | 51: 25 true, 9 mostly true, 7 misleading, 5 false, 1 unsupported, 4 not checkable |
| Central claim | Holds; rankings are the weak point | Holds in outline; specific rankings wrong | Holds; five statements false, some framing inflated |
| Data used | ACIS, NCEI, IEM airport data, Blue Hill, NWS | Warehouse ThreadEx, GHCN-Daily, nClimDiv, Drought Monitor, hurricane table; Blue Hill, NCEI, state memo | ACIS, NCEI, IEM hourly and daily wind, storm reports, Drought Monitor, Blue Hill, CPC |
| Data runs to | Boston through 28-29 Dec | Warehouse city records through 26 Dec | Through 30 Dec |
| "Fourth snowiest January" | False: 11th at best, 9th | False: 11th of 136, 9th of 132 | False: 11th of 136, 9th of 132; storm itself 3rd |
| September rain "closer to 10 than 5" | False, from interim totals and three cities | False: 8 of about 450 stations above 7.5 in | False: 11 of 326 gauges at 7.5 in or more |
| Autumn wind | Not reproduced; mean speed about 15th of 31 | Unsupported; mean speed 7th of 17 | Boston gust claims reproduced: 2nd only to 2010, and 3rd; mean speed 66th of 84 |
| Heat index 115 | Unsupported; airport peak 107.7 | Unsupported; about 102-104 found | Unsupported; 42 airports peaked at 107.8 |
| "Final numbers haven't been reported" | Missed | False | False |
| November "like early September" | Missed | False | Misleading |
| Visual | None | Three-panel board, clean | Eight-panel board; useful, but with large blank bands and one clipped caption |

## Verification

I checked these against primary data today.

- **January snow rank (ACIS, threaded stations).** Boston 29.8 in ranks 11th. Worcester 37.6 in ranks 9th. All three arms are right and the article is wrong.
- **September rain (ACIS, 24-30 Sept).** Stations above 7.5 in: Massachusetts 12 of 366, Rhode Island 0 of 104, Connecticut 0 of 163. The maximum is 9.27 in. My station filter is looser than the arms' filters, so the counts differ slightly. The "false" verdict stands. askamerica and expert proved it with a full station distribution. everyman relied on interim totals.
- **Autumn wind at Logan (NCEI daily summaries, 1996-2026).** I averaged the daily peak 5-second gust (WSF5).
  - 1 Sept-15 Oct: 28.4 mph, second only to 2010 (29.55). "Windiest in 16 years" is supported.
  - Sept-Nov: 28.21 mph, third behind 2010 and 2025. "Third windiest" is supported for gusts.
  - Mean speed for Sept-Nov ranks 15th of 31, which matches everyman's figure.
  - Only expert confirmed the two Boston claims. askamerica and everyman left them open. Neither called them false, which was correct handling.
- **86 hours at Blue Hill.** The observatory's page says "86 consecutive hours with a trace or more of precipitation". All three arms caught this. everyman and expert say false; askamerica says partially false. Either is defensible.
- **November official numbers.** The NCEI release is dated 8 December and lists all six New England states as warmest on record. The article's "haven't been officially reported" is false. askamerica and expert are right; everyman did not raise it.
- **20 days above average.** ACIS gives 24 days above normal in Boston, on mean temperature and on highs. All three found 24.
- **Meteor speed.** Search results on NASA's updates put the first figure near 75,000 mph and the revised one near 42,000. NASA's own page returned no text.
  - everyman has this order right.
  - askamerica calls 42,000 "NASA's first estimate", which is wrong.
  - expert calls it a "superseded early estimate" and grades the claim false. That is too hard: 42,000 is NASA's revised figure and the 58,000 figure comes from a preprint. expert does show that the Globe itself reported 58,000 in October, which supports a lower grade than "true".

**Engine rating against stated grade (askamerica).** `report.html` says "Grade: 2 Pinocchios" and `agent.md` says 2 Pinocchios. No mismatch. The verdict counts in `claims.json` match `agent.md`. The call log shows an earlier draft said 1 Pinocchio; the engine refused it and the arm corrected it.

**Fabrication check.** I found no invented numbers in any arm.

**Open items for a live query.**
- The 26 December end date for warehouse city records.
- Whether `weather.ghcnd_daily` carries any peak-gust column. askamerica said the warehouse has average wind only.

## Ranking rationale

1. **expert.** It has the widest coverage and the best evidence. It is the only arm that tested the gust claims on the right measure, and my check supports its Boston results. It also ranked gusts for five of the seven other cities. It measured the heat index at 42 airports. It caught both November errors and the dry August behind the "drought to deluge" heading. Its main fault is grading the meteor speed false. It also uses Wikipedia for the hurricane season and says so.
2. **askamerica.** It graded 50 claims, quoted word for word in its report. It caught both November errors that everyman missed, and its rain test is much stronger than everyman's. Its "unsupported" grades are honest. It falls behind expert on wind and heat index, where it had no gust history or hourly humidity. It has the NASA sequence wrong. One storm-gust source is a trade blog where NWS reports existed.
3. **everyman.** Its main verdicts are right and it explains the wind-measure issue well. It pulled airport heat-index data that askamerica did not have, and it has the NASA sequence right. It missed two checkable errors, proved the rain claim with thin data, gave no claim tally and made no chart.

**What would change the ranking.** If askamerica had tested the gust claims and the airport heat index, it would be level with expert or ahead. If everyman had caught the two November errors and used a full station count for rain, it could have passed askamerica.

## Severity invariant

askamerica ranks above everyman. No flag.

## Recipe check

- **Pattern askamerica did not reach.** expert ranked autumns by average daily peak gust and set that beside mean speed. askamerica had only mean speed. It tried the Iowa archive once, with a 3,000-character limit, and got a truncated file. Averaging decades of daily gusts from a web page is not practical without a shell, so the fix is to hold the data.
- **Existing recipes.** `station-warmth-rank-and-departure-from-current-normals` covers the temperature ranks. `fact-check-record-rank-and-trend-claims` covers full-record ranks. A search of `recipes.json` for "peak gust" and "wsf" found nothing.
- **Recipe to broaden once the data exists.** Add a wind step to `fact-check-record-rank-and-trend-claims`:
  - Decide whether "windiest" means gusts or mean speed, and say which.
  - In `weather.ghcnd_daily`, average the daily peak-gust element and `awnd_ms` separately, over the same dates in every year.
  - Keep only years with nearly all days present, rank both, and state the record length.
  - Known trap: a mean-speed rank does not test a gust claim.
- **Cause of not ranking first: (a) data gap.** GHCN-Daily publishes the peak-gust elements WSF5 and WSF2 for Logan. By askamerica's account, the warehouse offers only average wind from that source. Hourly humidity for Massachusetts, needed for the heat index, is a second gap.

Proposed resolution: a — add the GHCN-Daily peak-gust elements (WSF5, WSF2) to `weather.ghcnd_daily`, after a live check that they are absent, so gust rankings can be tested.

## Corpus gaps stated

- Wind gusts: "The warehouse has average wind only (Logan ranks 3rd since 2010 for 1 Sept-15 Oct and 7th of 17 for the full autumn), which does not disprove a gust ranking."
- City gusts: "No gust history for the cities named, and the gust archive the Globe used (Iowa Environmental Mesonet) returned a truncated file."
- Heat index: "The warehouse has no hourly humidity observations for Massachusetts, so an observed 115 could not be confirmed or ruled out."
- Statewide series: "The warehouse's statewide monthly series ends in October 2026."
- December: "Warehouse city records for December run through 26 December."
- Coastal storm count: "No official count of coastal storms was found." Graded unsupported.
- Ski resorts: unsupported, "only the Globe's own reporting".
- Not checkable here: the Max Cote quote, "A personal statement of how the speaker felt, which no evidence can test."
