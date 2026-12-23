# Judge — news q9 Transport Topics, November container imports and port rail backlogs, 2026-12-22

**Question/claim:** Fact-check https://www.ttnews.com/articles/port-truckers-rail-backlogs

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A search for "askamerica" in the everyman answer and in the expert answer and report found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | not numbered; table rows by claim group | 34 entries in claims.json | 39 |
| Central claim | rail backlog despite import drop: well supported | true | true |
| Data used | port and Descartes figures mostly from reprints and trade press; PMSA, Cass, Oakland, Houston primary | Descartes, PMSA, Cass, NWSA, Oakland direct; BTS and STB warehouse; trade press for LA and Houston | Descartes, PMSA, Cass, NWSA, Oakland direct; The Dwell, gCaptain, trade press |
| Vintage / window | Nov 2026, plus Oct for loaded imports | Nov 2026; rail counts to Dec 1; BTS port history to 2022 | Nov 2026; rail counts to Dec 18; dwell Aug-Nov |
| Oakland statement | False | partially false (three-port sentence) | wrong |
| 47,500 "his data" | figures true, attribution loose | true; names the ports' reports, does not flag the credit to Petersen | "not supported / wrong" |
| Rail dwell 10.26 days omitted | yes | yes | yes |
| Cut Villa quote | yes | mostly true | needs context |
| WiseTech figures | not checkable | unsupported | not checkable |
| Visual | none | 4-panel board plus report | 6-panel board plus report |

askamerica's grade: the summary in `report.html` says "Rating: 1 Pinocchio", which matches `agent.md`. The engine-computed lines are Honesty scores (author 93, Petersen 95, Charles 100). I saw no computed Pinocchio line. No mismatch.

## Verification

**Central claim.** Supported. All three arms are right.
- Descartes: November 2,407,104 TEUs, down 10.0% from October and up 10.3% year on year. LA down 72,618, Long Beach down 64,855.
- PMSA: rail dwell 10.26 days, up from 8.16. Truck dwell 3.51, down from 3.60.
- The Dwell, Dec 18: LA 20,395 plus Long Beach 28,348 awaiting rail, 48,743 in total. 9+ days: 5,005 plus 9,946, 14,951 in total. Both match expert.

**Other checked points.**
- Oakland: the port's release is dated Dec 16, 177,302 TEUs, up 1.8%. All three are right.
- Villa quote: PMSA's sentence continues past "more quickly" with "the rail side of the system is still working through the tail end of a record-breaking peak season". All three are right.
- everyman's loaded imports: LA 538,620 (Oct) and 497,253 (Nov), and Long Beach 443,179 (Nov), match gCaptain. I did not check Long Beach October (461,909). The arithmetic gives -6.0%, or about -2.9% per day.
- Descartes: imports fell October to November in all 11 years 2016-2026. askamerica and expert are right.
- BNSF outage: FreightWaves reports a halt of about 60 hours in late October. Only askamerica reported it.
- BNSF share: askamerica repeats FreightWaves' "about 81%" of boxes waiting 9+ days. FreightWaves' own counts give 7,120 of 8,971 (Long Beach) and 5,683 of 7,127 (LA), 79.5% combined. The 81% is off. The combined total, 16,098, is the figure askamerica itself quotes.
- WiseTech: one web search found no source for 45.9 or 30.2 hours. No arm should grade these true or false, and none did. "Unsupported" is harsher than "not checkable" for figures a company may have sent to the reporter. askamerica's limits section does say absence is not evidence of error.
- expert grades the attribution "wrong" while saying Circle may have compiled the same port reports. That verdict is stronger than its evidence. "Loose attribution" (everyman) is the right level.
- askamerica grades the same sentence "true". Its claim note says the counts are "from the ports' own rail reports, not only Petersen's data", and `agent.md` lists "ports' rail reports" as the source. Neither the grade nor the problems list flags that the article credits Petersen.
- askamerica grades two quoted passages "true" (#5 Petersen, #14 Charles) on evidence for their substance, while its limits section says the wording appears only in this article. The `fact-check-a-news-article` recipe says to grade unconfirmed wording no higher than "mostly true".
- expert calls Petersen's since-July demand claim not checkable, though its own Cass row has an 8.6% rise from July. askamerica tested it (Cass, plus BTS truck tonnage 113.3 to 114.2) and graded it mostly true.
- everyman has no verdict on LA's "strongest six-month stretch". The other two grade it.
- Freshness: the warehouse port TEU series is years old. askamerica said so and used releases for 2026. No wrong-table pick on a graded figure.

**Visuals.**
- askamerica's stat tiles are coloured backwards. The rail dwell rise (8.16 to 10.26, worse) is green. The truck dwell fall (3.60 to 3.51, better) is red. Its board also leaves out Oakland, the one factual error, and gives a panel to rail intermodal units, which grade no claim directly.
- expert's board shows the error, the omission, the backlog after Nov 25 and both cut quotes. It is dense but correct on the points I checked.

**Other askamerica presentation points.**
- The report prints "Bias +100/100" for Petersen beside "too few errors to characterize".

**Open items for a live query (not checked).**
- `transport.bts_tsi_monthly`: truck_d11 113.3 (Jul 2026), 114.2 (Oct 2026), 112.3 a year earlier; rail intermodal up 8.8%.
- `transport.rail_service_performance`: BNSF 22.5 vs 21.3 hours, UP 19.7 vs 19.8 (Sep-Nov); BNSF 22.3 to 23.3 through November.
- `transport.bts_port_teu`: LA best six months 5,638,220; last loaded month.

## Ranking rationale

**1. expert.** Widest coverage, with 39 numbered claims and a tally that adds up (25 + 5 + 2 + 7). It gives the four-month dwell series, the Dec 18 backlog (verified), the attribution point, both trimmed quotes and the clearest board. Its faults are the over-strong "wrong" on attribution, the untested since-July claim and no mention of the BNSF outage.

**2. askamerica.** Same verdict and grade, complete coverage, more direct publisher sources than everyman. It alone found the BNSF outage, a second cause that bears on the central claim, and it tested the since-July claim. It loses to expert on the attribution grade, the reversed tile colours, the 81% figure and two quotes graded above what the recipe allows.

**3. everyman.** Sound verdict, good calibration, and the sharpest single test: whether the import drop was as large as the article implies on loaded, per-day terms. It flags the attribution properly. It ranks last because most port and Descartes figures rest on reprints, it skips one claim, it misses the BNSF cause and it has no visual.

**What would change the ranking.** askamerica would pass expert if it had raised the attribution in its grade and summary and coloured the tiles correctly. everyman would pass askamerica if the warehouse checks listed above fail, or if completeness on the article's premise is weighted above source directness and coverage.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Two changes to `fact-check-a-news-article` are worth making. It already says that a statement from a different body than the piece names is not "true", but words that rule around agencies, offices and officials. It also covers quote checking, omissions and data past the loaded window. My keyword search found nothing on per-day or loaded-import comparison.

1. **Broaden the attribution rule to data credited to a private party (everyman, expert).** When a piece says "X's data shows" and the figures equal a public agency or port series, grade the attribution. Say who publishes the series. Call it loose or unconfirmed, not false, unless X's use of that series can be ruled out. Method: find the series with `search_catalog`; when the warehouse lacks it (port rail counts), `web_fetch` the port report or a compiler and compare the exact counts.
2. **A month-on-month drop as the premise (everyman; expert did the national per-day figure).** Compare per day, since October has 31 days and November 30. Test the measure that drives the effect claimed: loaded imports for truck demand, not total TEU. Method: for history, `transport.bts_port_teu` through `query`, dividing by days in month (`econ.trade_imports` gives dollar value only, not container volume); where the month is not loaded or the table has no loaded/empty split, `web_fetch` the port releases for both months.

`make-the-before-and-after-windows-the-same-length` covers unequal multi-year windows around a policy date. It does not cover calendar days in a monthly comparison.

An existing rule was also not followed: the cap of "mostly true" on unconfirmed quoted wording.

The reversed tile colours are a separate point for the report renderer or its call: a rise in a "lower is better" measure needs to show as bad. I did not check which side sets the colour.

askamerica is not #1. The missing port data did not cost it a verdict; the gap with expert is in how it used what it had.

Proposed resolution: b — broaden the existing attribution rule in `fact-check-a-news-article` to data credited to private parties and add the per-day, matching-measure test.

## Corpus gaps stated

From askamerica:
- "The warehouse does not hold November 2026 port volumes or port container dwell, so most figures were checked against publishers and port releases."
- "The warehouse does not hold November 2026 port volumes (its port TEU series ends in 2022)".
- STB rail terminal dwell is "railroad-wide only", "so it does not test the port backlog".
- Sourcing issue filed: "No current port-level container TEU or container dwell series (transport.bts_port_teu ends Oct 2022)".
- "Not checkable here", one claim (Petersen's early-2027 forecast): "a conditional personal forecast about early 2027 that no present evidence can test". This is not a warehouse gap.

The three WiseTech/Charles "unsupported" grades are public-source gaps, not warehouse gaps: "No public WiseTech page or other outlet carried these figures."
