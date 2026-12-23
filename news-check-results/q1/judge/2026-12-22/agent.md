# Judge — news q1 Inside Climate News, Florida record rainfall since mid-October, 2026-12-22

**Question/claim:** Fact-check https://insideclimatenews.org/news/16122026/florida-el-nino-record-rainfall/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep for "askamerica" finds nothing in the everyman answer, the expert answer or the expert report. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 33 table rows (25 claims, 8 quotes) plus the photo caption | 38 | 40 (about 6 are publisher and author background) |
| Central claim (unprecedented rain, persistent flooding) | True; says December records are less established | Mostly true; not statewide | Verified with caveat; not statewide |
| Data used | Florida Climate Center, NASA, news, CPC | ThreadEx, GHCN-Daily, NCEI file, NOAA gauges, NWS, web | ACIS stations, NWPS, nClimDiv, USACE, CPC, web |
| Window | Mostly others' totals (Sep-Nov, November) | Oct 15-Dec 16 totals; records ranked for November | Oct 15-Dec 16 ranked against station history; November statewide |
| Headline figures | Melbourne 23.43 in. November; lake 15.55 ft Dec 9 | 9 of 23 station records; statewide 6.02 vs 6.14 in.; 308-527% of normal | 6 of 12 station records; 35 gauges at 30 in. or more; 314-579% of normal; lake 15.79 ft Dec 16 |
| Interview quotes | Not checkable, or wording not confirmed | Three graded True | Not checkable |
| Visual | None | Board and report | Six-panel board and report |

Rating match for askamerica: `report.html` shows "Rating: 1 Pinocchio", and `agent.md` states 1. No rating appears in the logged `preview_report` arguments checked, so it appears to be engine-computed. No mismatch.

## Verification

**Central claim.** NCEI `climdiv-pcpnst-v1.0.0-20261207`, Florida row `0080012026`, gives November 6.02 in. The 1987 row gives 6.14 in. The Florida Climate Center November summary says it was "the wettest November on record for most stations across eastern Florida" and lists Pensacola 2.03 in. below normal. NWPS gauge COCF1 shows 18.77 ft on Nov 21 as the highest crest (preliminary). The flood is real and record-setting in the east. It was not a statewide record. This supports the qualified verdicts of askamerica and expert. Everyman's plain "True" omits the limit.

**Cocoa prior record.** NWPS gives 17.43 ft (2017), matching askamerica and expert. Everyman says 17.55 ft (1953), which is what the NASA Earth Observatory page says. This is a conflict between sources, not a fabrication. Everyman did not check the gauge record.

**Lake level.** The USACE report shows 15.71 ft Dec 15, 15.79 ft Dec 16 and 16.02 ft Dec 19. Expert is right. Askamerica ("15.62 ft about Dec. 15") and everyman ("15.55 ft on Dec. 9") used older values.

**Lake releases.** The USACE daily table shows S-77 discharge of about 1,000 to 2,600 acre-feet a day on Dec 11-14 and near zero from Dec 15.
- Everyman correctly says releases had begun. It does not say they had stopped by publication.
- Askamerica gives releases from Nov 21 and zero flow in the week to Dec 22. "Into early December" ends a few days too soon.
- Expert reports only near-zero flow on Dec 21. It never says releases had occurred, and marks "possibility of lake releases" with no note on this. This is its main miss.

**El Niño.** The CPC ONI file gives SON 2026 +2.73, the series maximum (expert). CPC's Dec 10 discussion gives November Niño-3.4 +2.3, says the event "rivals the strongest events" and will likely peak "in the next month or two" (all three). NWS Tampa Bay says El Niño winters there average slightly below normal in temperature. All three were right to fault "Winters are milder". On causation, expert and everyman say "overstated". Askamerica says "mostly true" on a remark that El Niño is "helping", which is lenient but defensible.

**Calibration.**
- Askamerica grades claims 6 (Harris, "never... in recorded history"), 9 (flooded another four or five weeks) and 20 (Rinaman, "never seen anything like this") True. Its own note says interview quotes matched no published wording and that "whether the words were spoken was not" tested. Quoted wording that no source carries cannot be graded True, even where gauges or forecasts support its substance. This is the largest fault in that arm.
- NWS "300 to 600 percent": no arm found an NWS text. Askamerica grades the attribution True. Expert marks it Verified and says the article links only to a generic map. Everyman splits it (magnitude supported, NWS statement not checkable), which is the best calibration, but it computed no percent of normal.
- Askamerica's percent figures use its own normals (Daytona Beach 5.73 in., 527%). Expert uses 5.95 in. for the same station, which gives about 508%. Both fall within the article's range.

**Coverage.** Everyman misses the statewide second-place rank and the Panhandle exception. All three catch the lake-level staleness in some form. All three catch the 50 in. rounding or near it. Everyman and expert both say they worked from excerpts and may have missed text; askamerica read the Wayback capture.

## Ranking rationale

1. **expert.** Correct and qualified central verdict. It ranked the article's own window against station history, checked four river records on NWPS, used the current lake level and kept quotes as not checkable. Weaknesses: it omits the releases that had already run, and its claim count is padded with publisher background, which earns nothing.
2. **askamerica.** Correct and qualified central verdict, with its own station ranking, the statewide rank, four river records and the fullest account of the releases. It loses first place for grading unconfirmed quotes True, a stale lake level, and record ranks for November rather than the article's Oct 15 window.
3. **everyman.** Clear and well calibrated on quotes, and it was the plainest on the releases. It leaves the central claim unqualified, relies on other people's totals, repeats a prior-record figure that conflicts with the gauge service and gives no visual.

Second against third is the closer call. Askamerica over-grades quotes; everyman misses the main limit on the headline claim and has thinner primary evidence. The central-claim difference weighs more.

**What would change the ranking.** Everyman would pass askamerica if quote calibration were weighted above the statewide qualification. Askamerica would pass expert if it had marked unconfirmed quote wording as not checkable and used the Dec 16 lake level.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- Recipe `fact-check-a-news-article` covers the main fault. It says unconfirmed quoted wording is graded no higher than "mostly true". `calls.jsonl` shows the recipe was served on the first call, and the arm still graded interview quotes True. More recipe text is unlikely to help.
- A check at submission is missing. `preview_report` refused other grading errors (a verdict with no evidence, an `inaccuracy` naming no difference) but accepted True for quoted `subject_claims` whose evidence supports the substance but not the wording.
- Secondary tool issue: the data-quality check flagged a percent-of-normal column as `broken_field` for exceeding 100, and `preview_report` then required a caveat on it. A computed percent of normal can exceed 100.
- Pattern from expert worth teaching: rank the article's own date window (here Oct 15-Dec 16) against the same window in every year. Askamerica computed totals for that window but ranked records for November only. This can be added to the same recipe using `weather.threadex_daily` with a month-and-day filter grouped by station and year.

Askamerica is not #1. The cause is a guardrail missing where claims are submitted.

Proposed resolution: c — in McpServer.java, have `preview_report` refuse a "true" grade on a `subject_claims` entry in quotation marks unless a cited source carries the wording, capping unconfirmed quotes at "mostly true" or "not checkable here".

## Corpus gaps stated

- "The warehouse statewide series did not yet include November 2026, so that value comes from NCEI's Dec. 7 file, read directly." (`weather.climate_area_monthly`)
- "The GHCN-Daily table ran through Dec. 12." (`weather.ghcnd_daily`)
- `agent.md`: "outside" means "no suitable table, or the table did not reach the date". This applies to river crests and forecasts, lake level and releases, El Niño statements, county home counts and response items.
- Filed through `report_issue` in the same run: `climate_area_monthly` lacks November 2026 "and holds pre-revision October 2026" (7.40 in. against NCEI's 6.92).
- Filed through `report_issue`: `describe_table` returns no columns for `weather.threadex_daily` and `weather.threadex_stations` (metadata defect, not a data gap).
- Not checkable here: claim 8 (Harris, "horrible situation": opinion), claim 24 (Samples on land for storage: opinion), claim 38 (Harris, "scared to death": feeling).
- Unsupported: claim 36 (debris drop-off: "No 2026 drop-off site confirmed; nothing contradicts it").

**Open items for a live query:** the 9 of 23 November station records, the 2 of 23 December 1-16 records, and the statewide second-place rank over all years (the NCEI rows for 2026 and 1987 were confirmed; the full ranking was not).
