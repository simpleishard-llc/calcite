# Judge — news q4, Inside Climate News "Florida's quiet hurricane season", 2026-12-06

**Question/claim:** Fact-check the article (https://insideclimatenews.org/news/30112026/florida-quiet-hurricane-season/): one Atlantic hurricane in 2026, fewest since 1925, plus November Florida flooding. Central claim: 10 named storms, 1 hurricane (Isaias), fewest hurricanes since 1925.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. A grep of the everyman and expert answers (agent.md, agent-report.html) for "askamerica" found no match. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; no primary agency page reached | Warehouse `weather.tropical_cyclone_season_summary` and `weather.enso_oni_seasonal`, plus WUSF, Fox13, FOX Weather | Web: CSU via WUSF, Scripps, NWS, news outlets |
| Vintage | 2026 season | 2026 season; warehouse 2026 row "not loaded" per report banner | 2026 season |
| Pinocchio grade | 1 | 0 | 1 |
| Claims graded | 10 (3 not checked or not confirmed) | 4 in claims.json (3 author, 1 subject); about 8 in prose | About 12 items in 4 groups |
| Central claim verdict | Not tested. Said 10 storms / 1 hurricane "supported"; never tested "fewest since 1925" | TRUE, backed by warehouse (1925 has 1 hurricane, all later seasons 2 or more) and CSU | Confirmed, "fewest since 1925", CSU via WUSF and Scripps |
| Headline numbers | up to 28 in. in Brevard; ~500 rescues; Cat 2 at Destin | 15-20 in., some Brevard 28; ~500 rescues; ONI SON 2026 +2.73 C | 16-25 in. reported; Okeechobee 14.41 ft on 12 Nov; named storms fewest since 2014 |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim. WebSearch result: CSU's season verification says 10 named storms and one hurricane (Isaias), the fewest hurricanes since 1925; sources note 1907 and 1914 had none, so "since 1925" is the right phrasing. The article's central claim is true. Expert and askamerica both confirm it. Everyman does not test the "fewest since 1925" part, so it never gives a verdict on the piece's headline claim.

Cross-arm numbers:
- Isaias Cat 2 near Destin on 9 Oct, 105 mph: all three agree. Everyman adds that Isaias was also the season's only major hurricane (peak Cat 3), which matches the search result.
- Nearly 500 rescues (DeSantis, 23 Nov): all three agree.
- "Up to 20 inches": everyman and askamerica note 28 in. in places; expert says 16-25. All three flag understatement or imprecision. Consistent.
- "Biblical" quote: everyman not confirmed, askamerica unsupported, expert not checkable. Consistent and calibrated.
- Expert alone caught three items: Panhandle "about 50 inches" annual rainfall likely low, Lake Okeechobee 13 ft is datum-dependent (NWS 14.41 ft), and "quiet" refers to hurricanes, since named storms (10) were fewest since 2014, not a record. Nobody else raised the datum or named-storm point.
- Everyman also left Lake Okeechobee, El Niño peak timing and the king tides "not checked", which is honest but thin.

askamerica claims.json vs report. Engine rating in report.html: "Rating: 0 Pinocchios." Grade stated in agent.md: "0 Pinocchios." No mismatch. The report also shows Honesty 92/100, 3 author claims graded (2 true, 1 mostly true). The report banner reads "weather.tropical_cyclone_season_summary; 2026 (1) not loaded", so the warehouse supports the 1925 comparison but does not hold the 2026 season row; the 2026 figures rest on CSU/WUSF. claims.json has 4 claims only. The prose in agent.md also grades the no-September-hurricane claim, the El Niño suppression claim (warehouse ONI +2.73 C), Isaias damage and the Klotzbach quotes. These are not in claims.json or the computed rating, so the engine rating of 0 does not include them. The Walker quote is graded unsupported in prose, not in claims.json. Coverage is incomplete.

Open item for the orchestrator: a live query of `weather.tropical_cyclone_season_summary` for 2026 and a check that 1925 is the last season with 1 hurricane, to confirm the report's "2026 not loaded" note. Also a check whether `weather.ghcnd_daily` holds Nov 2026 rainfall for Brevard stations (Melbourne, Cocoa). askamerica ran a catalog search for rainfall (seq 12) and never queried ghcnd_daily, though the served recipe named it. I cannot query the warehouse.

## Ranking rationale

1. expert. Correct central verdict with a primary-ish source (CSU). Widest claim coverage, and caught the datum, named-storm and Panhandle points. Grade of 1 Pinocchio fits: all checkable facts hold, rainfall and quotes are loose or unverified. "Not checkable" is used on the verbatim quotes with a reason. Weakness: read the article through a summarizing fetch and did not reach CSU's own table for the damage figure.
2. askamerica. Correct central verdict, and the only arm that tested "fewest since 1925" against a warehouse series (1925 = 1 hurricane, later seasons 2 or more). Added ONI +2.73 C for the El Niño claim. Weaknesses: only 4 claims recorded in claims.json; a 0 Pinocchio grade sits uneasily beside an understated rainfall figure (graded mostly true) and two unverified quotes; it missed the Okeechobee, Panhandle and named-storm points; the 2026 row was not in the warehouse. Not tested: the rainfall claim against `weather.ghcnd_daily`.
3. everyman. Never tested the central "fewest since 1925" claim and never reached a primary source (it says so). Claim list limited to what a summary surfaced. Several claims left "not checked". Grade of 1 Pinocchio is reasonable and its framing note is sound, but the thinnest evidence.

What would change the ranking: if a live query shows the warehouse does hold 2026 rainfall for the flood area and askamerica skipped it, that is a further miss. If askamerica had recorded all of its prose claims in claims.json and graded 1 Pinocchio, it would tie or pass expert on the strength of warehouse evidence for the central claim.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` was served twice and was followed; it already names `weather.ghcnd_daily` for rainfall and requires listing searched queries. Gaps not covered:
- Recording every claim the report discusses in claims.json, so the computed rating covers the same set as the prose. Covered in spirit by `fact-check-a-news-article` but not enforced.
- Datum and definition checks (Lake Okeechobee stage datum; "quiet" meaning hurricanes, not named storms). Expert found these without any connector. A short addition to `fact-check-a-news-article`: for a measured level or a record, state the datum or definition and test a second measure (named storms vs hurricanes) from `weather.tropical_cyclone_season_summary`.
- Rainfall for a flood event: method is `weather.ghcnd_daily` station rows for the event window, if the 2025-2026 rewrite (govdata-ops #1494) has loaded them. askamerica did not try.

Cause of not being #1: (b), reachable pattern not used. Claims were left out of claims.json, and the datum and named-storm cross-checks were not done.

Proposed resolution: b — add to `fact-check-a-news-article` a rule that every claim graded in prose must also be in claims.json, and a datum/definition cross-check step (named storms vs hurricanes from `weather.tropical_cyclone_season_summary`; rainfall from `weather.ghcnd_daily` when loaded).

## Corpus gaps stated

- Report banner: "weather.tropical_cyclone_season_summary; 2026 (1) not loaded" (freshness gap; the 2026 season row is missing, so 2026 figures came from CSU/WUSF).
- agent.md: "the engine's fetch of insideclimatenews.org returned HTTP 403" (fetch failure, not a warehouse gap).
- agent.md: "The syndicated WUSF copy carries the season facts but not the rain or quote claims, so the DeSantis 'biblical' and Don Walker quotes were not verified." (source gap).
- claims.json: DeSantis "biblical" graded unsupported: "No source found using the word; may be accurate."
- Per the orchestrator note, askamerica said the warehouse has no rainfall table for the event; this is not in agent.md or report.html as written. Its catalog search for "Florida November 2026 rainfall Brevard County" returned nothing used. `weather.ghcnd_daily` exists, so this is possibly a catalog miss; if the table lacks Nov 2026 rows, it is the known #1494 rewrite gap.
