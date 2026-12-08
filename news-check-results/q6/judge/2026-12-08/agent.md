# Judge — news q6 wbko-december-tornado-warnings-record-129, 2026-12-08

**Question/claim:** WBKO (2026-12-07): a "historic" December tornado outbreak "shattered records"; 129 tornado warnings on Dec 6 broke the December record of 106 set in 2021. Fact-check the article.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. Neither everyman nor expert mentions askamerica or askamerica.ai (grep: 0 hits each). Nothing discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | WebFetch, ABC, Wikipedia search; no NWS/SPC | AccuWeather, ABC, SPC CSVs, warehouse disasters.storm_events | Iowa Mesonet WWA archive (direct count), SPC reports, Fox, KEYT, AP |
| Claims graded | 6 | 12 | 5 |
| Overall grade | 3 Pinocchios | 1 Pinocchio (engine score; matches agent.md and report.html) | 1 Pinocchio |
| Central claim verdict | 129/106 "not confirmed, probably contradicted" | "shattering December records" unsupported; 129 true; 106 record unsupported | 129 verified, beats 106 (2021) and 106 (2022); headline misleading because it is one record only |
| Visual | none | dashboard.png + report.html | dashboard png + html |

## Verification

I checked the central claim against the Iowa Environmental Mesonet watch/warning archive (NWS VTEC data). I counted distinct tornado warnings (phenomena TO, significance W, distinct office + event id), by US Central day (UTC-6):
- 2026-12-06: 129 (Dec 5: 72; Dec 7: 4). By UTC day it is 152.
- 2021-12-10: 106. 2021-12-11: 45.
- 2022-12-14: 106.

This matches expert's figures exactly (129; 72/129/4; 106 in 2021; 106 in 2022 tie). So the article's 129 and its "prior record 106 in 2021" are both supported. I did not scan every other December day, but the record claim holds against the two big prior days. This supports expert. It contradicts everyman (said unverified and probably contradicted) and askamerica (graded the record claim unsupported).

Other claims:
- "SPC issued warnings": wrong, NWS offices issue them. All three caught it. Expert gave per-office counts.
- Siloam Springs 36 injured: askamerica graded true (AccuWeather citing NWS Tulsa). Expert said unconfirmed (Fox ">30"). Everyman called it contradicted using an early ABC count of 3; that was a stale early figure, so everyman erred.
- "200+ destroyed": askamerica and expert both unsupported (reporting says "damaged or destroyed" or "dozens destroyed"). Everyman called it roughly 10x off, using early ABC data.
- Sunday-evening threat in TX/OK/AR: askamerica (false) and expert (wrong day) caught it; everyman missed it.
- Warehouse check: askamerica compared December 2021 counts of NCEI storm_events tornado rows (167 on Dec 15, 71, 61) with a warnings claim. Those are county-segment tornado rows, a different measure than warnings. It cannot show the warning record is false. The comparison is apples to oranges, and the engine used it to back its "unsupported" framing; that is a method flaw. Open item for the orchestrator: none (warehouse has no warnings table, govdata-ops #2033).

askamerica claims.json: 12 claims (4 true, 1 false, 7 unsupported). Engine overall 1 Pinocchio; agent.md states 1 Pinocchio. No mismatch. agent.md adds a note that the framing deserves more than 1.

Penalties: everyman graded the 36-injured and 200-structure claims contradicted from a stale source, and rated 3 Pinocchios on that basis. askamerica graded the 106 record unsupported where a primary count was one query away, and used a mismatched warehouse measure. Expert missed no claim the others caught except it left the 36-injured figure at unconfirmed.

## Ranking rationale

1. expert: pulled the primary NWS warning counts (IEM) and got the central claim right, with exact reproducible numbers. Calibrated grade (1 Pinocchio), correct "misleading" point, honest "not checkable" list. Covers 5 claims, fewer than askamerica.
2. askamerica: wider claim coverage (12), caught the wrong-day claim and the SPC/NWS error, correct 36-injured resolution, honest limits, good report. But the central verdict is wrong in direction (record "unsupported", hints record is false) because it never reached a warning tally, and the storm_events comparison is the wrong measure. The 1 Pinocchio grade lands right by luck of other claims.
3. everyman: no primary data, wrong central lean (probably contradicted), two claims graded contradicted from stale ABC figures, missed the wrong-day claim, 3 Pinocchios too harsh.

What would change the ranking: if askamerica had pulled the IEM count it would match or beat expert on coverage.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` was served. Expert's winning pattern was a direct primary count of NWS warnings from the IEM VTEC archive. askamerica's web_fetch did not try the IEM CSV endpoint (watchwarn.py), which returns warnings by office and event id. The recipe could name IEM as a known primary source for warning-count claims, with the method: distinct (wfo, eventid, vtec_year) filtered to phenomena TO / significance W, bucketed by local day. Warehouse-native route does not exist yet (no NWS warnings table; #2033). Also teach: do not compare storm_events tornado row counts to warning counts.

Cause class: (a) data gap in the warehouse (no NWS warnings table) compounded by (b) a reachable web pattern not used.

Proposed resolution: a — ingest an NWS/IEM warnings table (govdata-ops #2033) and add the IEM counting method to the fact-check recipe until then.

## Corpus gaps stated

- "the warehouse has no warning-count table. NWS counts not reached." (129 claim)
- "No NWS or SPC record statement was reachable either way." (central claim graded unsupported)
- "No NWS warning tally reachable." (106 record)
- "No source for 'over 200' found." (200 warnings)
- "No confirmed total found; the count is moving." (15 tornadoes)
- Dec 5 Enhanced Risk and 40-50 kt shear/dewpoints: unconfirmed, SPC outlook pages not reached.
- "No December 2026 rows are loaded in the warehouse yet." (storm_events)

## Orchestrator follow-up (2026-12-08)

Resolution taken: (a). govdata-ops #2033 (sourcing: NWS storm-based warnings, VTEC, 2002 onward) was filed when the askamerica dispatch delivered, before judging. No recipe change today (one resolution per loss).
