# Judge — news q9, 2026-12-30

**Question/claim:** Fact-check "Extreme drought conditions grip areas across Texas" (Spectrum News, Dec. 29, 2026). Grade every claim and quote, rate the piece 0-4 Pinocchios, and flag anything materially misleading.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither unaided arm mentions or cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 2 | 2 | 2 |
| Claims graded | 22, plus 5 quotes for substance | 22 in `claims.json` | 21 rows |
| Central claim (extreme and exceptional drought, worst in the northeast) | True | True for the northeast; headline "mostly true" | True |
| Drought data | Drought Monitor, Dec. 22 map | Same map, from the warehouse and the Drought Monitor service | Same map, plus map polygons |
| Share of state in drought | 37.3%; "half" overstated | 37%; "half" partially false | 37.25%; "half" overstated |
| Burn bans "not in the exceptional areas" | False: Franklin, Hopkins, Delta | Mostly false: same three | False: same three |
| Burn-ban source | Forest Service list (Dec. 17), local reports of Dec. 26 and 30 | Two third-party trackers, local report of Nov. 24 | Forest Service map layer (Dec. 30) and list (Dec. 17) |
| Houston airport rain | 44.26 in, 7.35 below, through Dec. 29 | 44.26 in through Dec. 26; 7.35 below on Dec. 29 if no rain fell | 44.26 in, 7.35 below, through Dec. 29 |
| "7.5 in below" for Texas and Houston | True for Houston, wrong for Texas | True; graded for Houston only | True for the airport only |
| Northeast deficit, 12-16 in | Three stations: 13.63, 17.18, 18.06 | Three stations: 13.3, 16.8, 16.4 (last one to Dec. 16) | 19 counties, median 14.0 (Jan-Nov) |
| "Up from a few inches last year" | Not supported at the stations | Mostly true | Prior year overstated |
| Reservoirs | State, northeast region, Jim Chapman Lake | State, Houston-area and western lakes | State and seven named lakes, five in or near the northeast |
| Visual | None | Two-panel board | Six-panel board |

## Verification

I checked these against the agencies' own data on Dec. 30.

- **Central claim.** The Drought Monitor's Dec. 22 figures for Texas are D1 or worse 37.25%, D3 or worse 4.68%, D4 1.89%. Nineteen counties have some D4, all in the northeast. This supports all three arms.
- **Year-ago comparison.** D1 or worse was 53.49% on Dec. 30, 2025 and 49.59% on Dec. 23, 2025. everyman and expert use the first date and askamerica the second. Both are sound.
- **Burn bans.** The Forest Service map layer shows bans in Franklin (from Nov. 17), Delta (from Dec. 9) and Hopkins (from Aug. 26). Its Dec. 17 list names all three. D4 shares are 100%, 11.03% and 59.36%. The quoted statement is false, as everyman and expert say. askamerica's "mostly false" points the right way but is softer than its own evidence.
- **Hopkins on Dec. 29.** KSST reports the county issued a *new* 90-day ban on Dec. 30. expert notes that a Dec. 22 agenda reportedly included lifting the old one. Hopkins is therefore the weakest of the three on the publication date. Franklin alone, at 100% D4, settles the point: KSST wrote on Dec. 26 that its ban "remains in full effect".
- **Houston.** The National Weather Service report for Dec. 29 gives 44.26 in, normal 51.61, departure -7.35. All arms match.
- **Northeast stations.** The Weather Service reports for Dec. 29 give Tyler -13.63, Longview -17.18 and Texarkana -18.06. everyman matches exactly. askamerica's Texarkana figure stops at Dec. 16, which it states. Two of the three stations are now beyond 16 in, and askamerica's own table has both above 16 (16.8 and 16.4). It graded the range "True" without comment; everyman said "possibly understated".
- **Last year's deficit.** askamerica's own figures put calendar 2025 at +1.1, -1.1 and +1.8 in against normal. It still graded the claim "mostly true" by using a Sept.-Dec. window of about 6 in. The 2026 deficit it compares against is a calendar-year figure, so the two windows do not match. everyman and expert read this better.
- **Statewide rain.** The article says drought is "keeping a tight grip on Texas and Houston, where rainfall levels are roughly 7.5 inches below average" (checked in the raw page). askamerica's `claims.json` quotes only "where rainfall levels are roughly 7.5 inches below average" and grades Houston. It had the statewide shortfall (about 2.3 in, Jan-Nov) and used it under another claim, but never said the 7.5 figure fails for Texas.
- **Reservoirs.** The state site shows the northeast region at 79.6% on Dec. 30, matching everyman. askamerica did not report the northeast lakes, where the drought is worst.
- **September trend.** askamerica says drought fell from about 92% on Sept. 29 to 37% on Nov. 24. The source gives 91.86% and 37.41%. This is correct, useful, and missing from both other arms.
- **Cracked soil and dry leaves.** everyman and expert call this not checkable. askamerica grades it "true" from county-level drought data, which makes the cause plausible but does not test the observation.
- **Rating match.** `report.html` says 2 Pinocchios and `agent.md` says 2. No mismatch.
- **askamerica's title line.** It says the claims about "Texas drought extent, Houston rainfall and burn bans are accurate in the article's own voice, with misleading framing; 3 quoted claims are partially false or worse." It never says that the burn-ban statement is one of the three, so the main safety error is hard to see from the title. The summary below it is clear.

No figure I checked was fabricated. I did not re-run the warehouse queries. The warehouse drought and rainfall figures agree with the public sources above, so no open item affects the ranking.

## Ranking rationale

1. **expert.** It has the best evidence on the main error: the state's own map layer, on the day of the check, with start dates, tested against all 19 D4 counties. It tests the 12-16 in range on 19 counties, not three stations. It splits Harris County and finds severe drought in 43.5% of the eastern half, which is the only direct test of that quote. It says what would change the rating. Weak points: it did not compute a statewide rainfall departure, and it missed the fall trend.
2. **everyman.** It reaches the right "false" on burn bans from the official list plus two late-December local reports. It catches the Texas/Houston rainfall error with a statewide figure, reads last year's deficit correctly, and reports the northeast reservoir decline. It marks what it could not check. Weak points: no visual, and it did not look at where in Harris County the severe drought lies.
3. **askamerica.** The overall grade and main findings are right, and the fall trend is a real addition. It ranks last for four reasons: it used third-party copies for the key burn-ban finding, dropped "Texas" from the 7.5 in claim, graded last year's deficit generously on a mismatched window, and missed the northeast reservoirs. Its title line also does not name the burn-ban error. It was open about the tracker limits.

The gap between second and third is modest. All three give the same grade and catch the same main error.

**What would change the ranking:** proof that all three bans were lifted before Dec. 29 would remove the main finding from every arm equally. If askamerica had graded Texas and Houston apart and used the state's burn-ban list, second and third would be close to level.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Concrete cause: three attempts at one Forest Service web page failed to give the list, and it settled for tracker sites when the agency's text file and map layer were both open. It also narrowed a two-place claim to the one place that fit, and chose a window that favored the "few inches last year" claim.

## Recipe check

- `fact-check-a-news-article` already covers three of the misses. It says a figure stated for a state and a city must be tested for each, naming `weather.climate_area_monthly` for the state. It also says to read a state agency's own list or map layer before any copy, and that one exception makes a "none in these areas" statement false. Its rules on to-date figures and year-to-date records call for the same months or days in each year compared, which covers the "few inches last year" window.
- askamerica was served that recipe id in its first call. I cannot tell whether the production text it received included these passages. The orchestrator should check that.
- One pattern from the unaided arms did not turn up in a keyword search of that recipe, and would broaden it: **test impact claims where the drought is worst.** For "no major impacts" or "reservoirs faring well", list the counties with `d4_pct > 0` in `weather.drought_monitor_weekly` for the week, check impacts there first, then give the state figure. The warehouse has no Texas reservoir table, so the storage step needs the state water agency's regional page.
- No new recipe is needed.

Proposed resolution: b — broaden `fact-check-a-news-article` with a worst-area-first rule for impact claims, and confirm that its two-place, agency-list-first and same-period passages are in the version production serves.

## Corpus gaps stated

- "Outside the warehouse (no table there): burn bans and Texas reservoirs."
- "The 1991-2020 rainfall normals also came from NCEI." The call log shows a defect report that `weather.climate_normals_daily_1991_2020` is named in metadata but not listed.
- Report page: "The warehouse has no table for burn bans or Texas reservoirs, so those were checked outside it."
- The call log also shows a sourcing report: "No Texas county burn-ban status or Texas statewide reservoir storage tables."
- Source access, not a corpus gap: "the official Texas A&M Forest Service file could not be retrieved."
- Claims graded "not checkable here": none.
