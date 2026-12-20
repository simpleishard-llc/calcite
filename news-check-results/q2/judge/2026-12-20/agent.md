# Judge — news q2 stlpr-2026-heat-records (St. Louis Public Radio / Harvest Public Media, 2026-12-18), 2026-12-20

**Question/claim:** Fact-check the STLPR article "It's likely the nation's hottest year on record — and the 'super' El Niño is only partly to blame": extract claims and quotes, verify against primary sources, grade 0-4 Pinocchios, flag misleading items.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). Grep of everyman and expert answers for "askamerica": no hits. Neither cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; Climate Central and secondary reports. NCEI report not retrieved | Web (NCEI Nov release, Climate Central, Yale, News On 6) plus warehouse `weather.climate_area_monthly` | Web with primary sources (NCEI, Mesonet, MRCC, Copernicus/NASA) |
| Vintage | Through Nov 2026 via secondary pages | NCEI through Nov; warehouse only through Oct 2026 | Through Nov 2026 |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 12 (6 "not checkable here") | 11 (8 true, 1 partially false, 2 unsupported) | 24 (15 verified, 1 wrong scope, 1 misleading, 2 overstated, 5 not checkable) |
| Central verdict (record US year) | Supported (Climate Central); 1F margin "not checkable" | True, NCEI: Jan-Nov about 1F above 2024 | True, NCEI: about 1F above 2024 |
| Main flaw found | Nov record wrong nationally (5th); "as of September" timing doubt | Nov record is global, CONUS Nov 5th-warmest | Same, plus Hausfather global quote; USDA "most of Texas and Nebraska" overstated |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

Engine rating check (askamerica): report.html and agent.md both say 1 Pinocchio. No mismatch. Engine shows author honesty 88/100 (4 claims, 1 fell short). Bias line reads "too few errors to characterize", which is engine behaviour.

## Verification

Central claim, checked at https://www.ncei.noaa.gov/news/national-climate-202611: Jan-Nov 2026 "approximately 1°F warmer than the previous record, set in 2024"; fall 2026 58.3F, warmest on record, 0.7F over 2016; CONUS November 46.7F, +5.0F, fifth-warmest of 132 years. This supports expert and askamerica fully. Everyman reached the right conclusion on the record year but called the 1F margin "not checkable" when the NCEI page states it.

- Nov record: all three agree it is not a CONUS record (5th-warmest). Askamerica and expert both identify the record and quote as global. Everyman left that open ("fine if the article meant a region"). Askamerica and expert are sharper.
- Disaster tally 21 / $50.3B / 201: all three match Climate Central. Everyman noted the "as of September" timing doubt. Expert noted 171 deaths came from one January storm and the tally ends in September. Askamerica noted it is Climate Central's own tally, not a government series.
- Oklahoma claims: askamerica confirmed McManus's winter, Feb, Mar, Sep records in the warehouse (e.g. Sep 83.0F vs 80.1F in 1931). Expert verified via Mesonet (fall 67F, +5.8F). Askamerica marked the 67F claim unsupported because November is not loaded. Everyman marked all Oklahoma items not checkable.
- Winkley El Niño claim: only askamerica tested it with data (warehouse RONI negative in DJF-FMA, +2.15 only in SON). That is a real value-add. The expert and everyman did not test it.
- Pearson MRCC 63.5F vs 62.9F: expert and askamerica both could not reproduce; askamerica showed a Jul-Oct record in the warehouse. Calibrated.
- No arm graded true or false without evidence. Everyman's "Supported" for claim 1 rests on Climate Central, which is secondary but consistent with NCEI. I could not verify expert's 24-claim table beyond agent.md; the per-claim detail is in its HTML.
- Askamerica's warehouse Jan-Oct 59.19F vs 2024 Jan-Nov 57.06F is flagged by the arm itself as not like-for-like. Fine, and honest.
- Open item for the orchestrator: the Oklahoma winter 44.47F and MRCC Jul-Oct 68.7F rankings need a live query to confirm. I could not run them.

## Ranking rationale

1. expert. Widest coverage (24 claims), primary sources for nearly every headline number, correct central verdict, correct diagnosis of the November flaw with the exact quote's global origin. It also found overstatements (USDA, "all" Oklahoma counties) the others missed. Not-checkable items are stated plainly.
2. askamerica. Correct central verdict from NCEI, correct main flaw, and the only arm to test the El Niño causal claim with warehouse data. Used the warehouse for Oklahoma and seasonal ranks. Weaker on coverage: 11 claims, missed the USDA and Drought Monitor items (it tried but got stubs and left them out of the graded set) and the Hausfather attribution. It left the 67F Mesonet claim unsupported where expert verified it. The warehouse stopping at October forced the NCEI release to carry the November items.
3. everyman. Right overall grade and found the November discrepancy, but never reached the NCEI release, so the central margin and several items stayed "not checkable here" that primary pages settle. Half its claims were left ungraded.

What would change the ranking: if expert's per-claim table has errors on live check, askamerica moves to first. If the El Niño causal test is judged worth more than coverage, askamerica closes the gap.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- Askamerica served `fact-check-a-news-article` and `surface-known-dissent-on-contested-claims`. It used the first.
- Expert did something askamerica did not reach: fetch Mesonet, MRCC and Copernicus/NASA pages for the Oklahoma fall mean, the Midwest July-Nov mean and the global November record, and attribute "gobsmackingly" to its speaker. `fact-check-a-news-article` covers the method. A small broadening is warranted: when a claim is a regional or seasonal mean the warehouse lacks (month not loaded), name the primary agency page to fetch before grading unsupported. Warehouse-native part: `weather.climate_area_monthly` state and regional means by `area_name`, `area_type`, `element='tmpc'`.
- Askamerica's RONI test of the causal claim (`weather.enso_roni_seasonal`) is worth keeping as a pattern.
- Cause of not being #1: partly (a) the warehouse table loaded only through Oct 2026 (stale month), partly (b) the Mesonet/MRCC/USDA primary pages were not pursued to a verdict and the claim list was shorter.

Proposed resolution: b — broaden `fact-check-a-news-article` so unsupported items from a missing month get a primary-agency fetch before grading, and extract every quoted figure as its own claim.

## Corpus gaps stated

- "the warehouse table weather.climate_area_monthly is loaded only through October 2026" (agent.md); reason for the NCEI release carrying November figures.
- Mesonet 67F fall mean: "Mesonet data not fetched ... November is not loaded, so the 67F full-fall mean is plausible but unconfirmed" (unsupported).
- Pearson MRCC 63.5F vs 62.9F: "figures were not reproduced and the MRCC release was not read; Nov not loaded" (unsupported).
- Claim 1 warehouse value: "warehouse lacks Nov; not like-for-like".
- data_coverage returned `history_floor:caution` for the table.
- USDA drought designations "FSA link is a PDF stub"; Drought Monitor "page returned empty"; quote wording "not matched to a transcript" (web gaps, not warehouse gaps).
