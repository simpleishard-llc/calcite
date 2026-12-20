# Judge — news q2 — klcc-oregon-climatologist-warmest-jan-nov-start-to-year, 2026-12-19

**Question/claim:** Fact-check the KLCC article (2026-12-12) on Oregon state climatologist Larry O'Neill's talk: record warmth ("January to November this year was the warmest start to a year we have ever had"), a record El Niño, snow drought, Washington drought declaration, 2.4M Oregon acres burned "last year", and Portland's Aug. 6 AQI.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (fingerprint markers present); askamerica used the fixed news-check dispatch prompt. I grepped the everyman and expert files for "askamerica": no hits, and no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (Climate Central, WMO, NOAA CPC, NWCC, Ecology) | Warehouse: climate_area_monthly, enso_nino_monthly, wildfire_occurrence_by_state_year, drought_monitor_weekly, air_quality_daily; plus Ecology, OPB, NCEI attempts | Web only (NWCC, ODF, Ecology, NRCS, OPB, Axios, CPC) |
| Vintage | 2025 vs 2026 split drawn | Oregon temps through Oct 2026; fires through 2026 | 2025 vs 2026 split drawn |
| Overall grade | 2 Pinocchios (leaning 3) | None stated; engine "too few to rate" | 3 Pinocchios |
| Claims graded | 12 (6 "not checked here") | 11 (2 unsupported) | 9 in table (3 not verified) |
| Central claim (Jan-Nov warmest) | Partly verified: contiguous US yes, Oregon not found | Unsupported: warehouse shows 2015 warmer Jan-Oct (53.61F vs 52.77F); Nov 2026 not loaded; not confirmed, not refuted | Not verified for Oregon |
| Key finding | 2.4M acres is wrong for 2025 (about 324-350k); WA date year wrong | Same, with WFIGS numbers; ID 483,655 and WA 916,244 in 2026, so the ID/WA claim is half right; Portland "worst since 2001" false | 2.4M wrong for 2025; WA, AQI and snow drought misdated |
| Visual | None | Dashboard PNG and report.html | Dashboard PNG and agent-report.html |

## Verification

- **Central claim.** My own search (WebSearch) found Climate Central saying the contiguous US had its warmest Jan-Nov on record. It found no NCEI Oregon statewide Jan-Nov ranking. So the Oregon claim cannot be confirmed from a primary source today. All three arms ended at "not confirmed". askamerica went furthest: it added warehouse evidence that Oregon was behind 2015 through October, and a threshold (November would need to average above about 44.2F). That is the most useful form of "not checkable". Open item for the orchestrator: when NCEI posts Oregon Nov 2026, confirm the 44.2F threshold and the Jan-Oct means.
- **2.4M acres "last year".** Everyman, expert and askamerica agree: Oregon 2025 was about 324k (NWCC) to 343k (WFIGS) acres; the 2.4M scale belongs to 2026 (ODF 2.1M, NWCC 2.34M, WFIGS 2,488,559). Quote check: askamerica "2025 was 342,748 acres in WFIGS (324k in NWCC)" vs everyman "about 324,000 to 350,000 acres (NWCC and others)". Consistent.
- **Washington Apr 8 declaration.** All three: the statewide declaration was April 8, 2026, not "last year". Consistent.
- **ID/WA each over 900k.** Only askamerica resolved it with data: WA 2026 916,244 true, ID 2026 483,655 false. Expert said "not confirmed" and gave WA about 398k-770k "by early fall" (earlier snapshot, now stale against the warehouse total). Everyman did not check it.
- **Portland Aug. 6 "worst AQI since 2001".** askamerica graded it false using EPA daily AQI (Multnomah 517 on 2020-09-15). The caveat it states (hourly vs daily, warehouse starts 2009) is fair. "False" is firm given that caveat; "contradicted on a daily-AQI basis" would be better. Everyman partly verified; expert said "not checked".
- **El Niño "strongest on record".** Conflict. askamerica says true from weather.enso_nino_monthly (Nino 3.4 monthly anomaly +3.25C Oct, +3.20C Nov vs prior +2.72C Nov 2015; series starts 1982). Everyman and expert say overstated, citing CPC Dec 10 cutting the odds of historic strength to about 25%. These measure different things (monthly Nino 3.4 anomaly vs the ONI/CPC "historic" test). askamerica's "True" is stated without the CPC caveat; that is a calibration miss. Open item: orchestrator may check CPC's current ONI ranking.
- **Snow drought.** askamerica and expert both place Oregon's record low snowpack in winter 2025-26 and find no "worst in U.S. history" support. Everyman said "not confirmed" and did not date it.
- **Wrong-table / stale vintage.** None flagged. askamerica correctly used the fire table with incident_type_category='WF'.
- **askamerica engine rating vs agent.md.** report.html title: "too few to rate". agent.md: no Pinocchio stated. No mismatch. calls.jsonl seq 27 shows deliver_report first refused because a draft verdict stated "2 Pinocchios"; the final text complies. Per the orchestrator note, the missing number is engine behaviour and is not penalised.
- **No-evidence verdicts.** Everyman gave a numeric grade (2 Pinocchios) while marking half its claims "not checked here"; its "leaning 3" hedge is loose. Expert gave 3 Pinocchios on four checked misdatings plus one wrong figure, which fits the evidence. askamerica did not grade where the engine would not.

## Ranking rationale

1. **askamerica.** Covered 11 claims, including quotes the others skipped (ID/WA acreage, Portland AQI, drought share, the "previous record 2M"). Used primary warehouse data for the fires, ENSO, temperature and AQI claims, and web sources for Ecology and snowpack. Calibrated "unsupported" on the central claim with a concrete threshold. Weak points: the ENSO "true" without the CPC caveat, and the D0-or-worse drought comparison, which it correctly labelled "not like for like".
2. **expert.** Clean misdating story with NWCC, ODF, Ecology and NRCS sources, a sensible 3 Pinocchios, and the CPC caveat on El Niño. It left ID/WA and the drought share unverified and did not test the AQI "since 2001" part.
3. **everyman.** Caught the key errors (2.4M, WA year, El Niño caveat) but left six claims "not checked", did not date the snow drought, and gave a hedged grade.

What would change the ranking: if CPC data show the El Niño is not the strongest on record by ONI, askamerica's "true" becomes an error and it could fall to level with expert. If NCEI shows Oregon Jan-Nov 2026 was a record, all three remain "unsupported" and the order holds.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` was served at seq 2 and the run followed it (web fetch, find, query, report). `surface-known-dissent-on-contested-claims` was also served.
- Pattern worth teaching: when a speaker's quoted year ("last year") conflicts with the data, test both years (askamerica did this via windows_tested). Covered by `fact-check-a-news-article`; no new recipe needed.
- Possible broadening: for "strongest on record" ENSO claims, state that weather.enso_nino_monthly gives a monthly Nino 3.4 anomaly from 1982 and is not the CPC ONI "historic" test; add the caveat in the verdict. This is guidance for the existing recipe, not a new one.
- askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica ranked first; optionally add the ENSO monthly-anomaly vs ONI caveat to `fact-check-a-news-article`.

## Corpus gaps stated

- Central claim: "Unsupported ... Nov 2026 not loaded"; warehouse "holds Oregon through October 2026 only". NCEI Climate at a Glance rankings URL returned 404 and the time-series URL returned no data.
- Washington drought declaration: "The warehouse holds no declaration table (drought_monitor_weekly measures conditions, not declarations)." Graded from the Ecology release instead.
- "Nearly three-quarters of the Pacific Northwest in drought": unsupported; "depends on drought category and region definition ... not like for like"; no coverage of the Hatfield talk found.
- Quotes: "could not be matched to a transcript because no coverage of the Hatfield talk was found".
- ENSO series "begins 1982, so it covers 1997 and 2015 but not earlier events".
- AQI: "warehouse starts 2009" (history_floor caution).
- Lincoln Chronicle original returned HTTP 301 and was not read.
