# Judge — news q6, 2026-12-28

**Question/claim:** Washington Sun, https://washingtonsun.com/metro/dc-carjackings-homicides-decline. Central claim: D.C. carjackings (957 in 2023, 136 by Dec. 26, 2026) and homicides fell for the third year in a row.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided arm cites askamerica.ai; a grep of the everyman and expert answers and the expert report found no mention.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | MPD crime page, press, search excerpts | FBI Return A (`crime.cde_reta`), MPD page, DC open data incidents, press, council filings | MPD page, DC open data incidents, MPD quarterly clearance rates, MPD 2023 carjacking chart, press |
| Window | YTD to Dec. 28; 2023 to 2026 | Same, plus Jan to Oct Return A | Same, plus Q1 to Q3 clearance rates |
| Pinocchios | 1 | 1 | 1 |
| Claim rows graded | 52 (11 numbers, 26 events, 15 quotes) | 47 in `agent.md` (discloses 2 more than the report) | 54 |
| Central claim | Right | True | Accurate |
| +12% violent crime omitted | Yes | Yes | Yes |
| "Firearm use, which is down" | "Supported in part"; no weapon breakdown found | "Mostly false"; gun weapon assaults 491 to 545 | "Mixed"; gun weapon assaults up, all gun violent crime down |
| Visual | None | Board (2 tiles, 4 charts) and report | Board (6 tiles, 6 charts) and report |

## Verification

**Central claim.** I fetched the MPD "District Crime Data at a Glance" page. It shows homicides 126 to 92 (-27%), and annual counts 274 (2023), 187 (2024), 127 (2025). This supports all three verdicts on homicides. The 2026 count is year to date.

**Carjackings.** I found no MPD table for the 2024 to 2026 totals. 136 is attributed to police by the article. A search shows 134 reported earlier in December. No arm had an MPD table for the 2024 to 2026 totals; expert takes 2023 from MPD's monthly chart and askamerica also cites an MPD Council filing for the 2025 drop. None is penalised.

**Violent crime.** The same MPD page shows 2,474 to 2,773 (+12%). I read the whole article text: it gives no D.C. violent-crime total. The omission finding holds for all three. The page prints 1,310 weapon assaults for 2026, which does not add to the total; 1,270 does. Everyman and askamerica disclose this and use 1,270, and so does expert.

**Firearms.** I queried the DC open data layers for Jan. 1 to Dec. 26.

- Weapon assaults with a gun: 491 (2025), 545 (2026).
- Homicide, robbery, sex abuse and weapon assaults with a gun: 1,173 (2025), 1,018 (2026).

The article says the assault increase "is not driven by firearm use, which is down". Gun weapon assaults rose. All gun violent crime fell. Expert reports both scopes and so gets this most right. Expert's 546 against 545 is feed or cutoff drift. Askamerica found the rise and noted that gun share and shootings fell, but its "mostly false" rests on the narrower scope. Everyman wrote "I found no weapon-type breakdown" and missed it. That breakdown is in a public feed.

**Closure rates.** Expert compares MPD quarterly rates like for like (homicide 66% vs 69%, robbery 40% vs 46%). The other two use press annual figures (85% to about 76%). I did not re-check either set. All three reach "needs context" or weaker.

**"Public health approach".** Askamerica graded this unsupported ("wording and detail not found") and made it one of the two items in its headline "2 claims could not be confirmed". That is wrong. A web search returns her public-health framing of gun violence, and search summaries report a Dec. 18 transition report naming a public-health approach. I did not read that report itself. Everyman and expert both graded the platform true. Even on askamerica's own reading (wording unconfirmed, substance found), the recipe caps the grade at "mostly true" and does not call for "unsupported".

**19 charged.** Askamerica says 19 officials were charged. An NBC4 page says 19 face misconduct charges, 13 of them facing termination. This is correct. These are misconduct charges, not criminal ones. The other arms give 13 or 10.

**Article omissions claimed by arms.** Everyman says the piece omits the temporary extension of pretrial detention. The article text has no mention of a sunset or 2027. The WUSA9 page returned 403 to me, so I did not check the date; askamerica's claims file also records an extension to August 2027. Expert says the piece omits that Lewis George does not view her stance as a change. The article says she "has since reversed her stance" and gives no such view.

**Calibration.** Askamerica grades private anecdotes and private-sourced statements "unsupported" (the carjacking-free streak, the homicide-vehicle remark, the Toyota/Honda/Ford data sharing, the rap-beef account). The streak counts against the author although nothing could test it beyond the reporter's own sources. Everyman and expert mostly use "not checkable here" or "unverified", which fits better. Its report says this labelling is deliberate.

**Engine rating.** "One Pinocchio" appears in the `report.html` summary prose and matches `agent.md`. I found no separate engine-computed Pinocchio grade. The engine scores shown are Honesty 91/100 and Bias +18.

**Open items for the orchestrator (live query needed).**

- Return A D.C. Jan to Oct: three-offense total 4,299 to 4,612, and gun aggravated assault 624 to 729.
- Whether `crime.cde_reta.total_cleared_murder` for ORI `DCMPD00` is populated for 2024 to 2026. Askamerica selected it (calls 22 and 23), the values are not logged, and its report says the warehouse holds no case-closure figures for this period.

**Visuals.** Askamerica's board is clear, but it colors the homicide drop red and the violent-crime rise green. That reads backwards. Expert's board is denser and labels its caveats.

## Ranking rationale

**1. expert.** It gives the most exact reading of the firearm sentence, with both scopes. It uses MPD's own clearance rates. It states the recording caveat on every assault comparison. It grades the platform correctly and keeps private remarks as not checkable. Its weak spots: several rows rest on search summaries, and it did not find the study behind Kyle's "small percentage" remark.

**2. askamerica.** It has the right central verdict and grade, finds the gun-assault rise, adds an independent Return A series, finds the offender-concentration study and the 19 charged detail. It loses to expert on the wrong "unsupported" for the incoming mayor's platform, on grading untestable private material as unsupported, and on the narrower firearm reading.

**3. everyman.** The central verdict and grade are right, and its labels for private quotes are the best of the three. It caught the pretrial sunset. But it missed the main factual problem in the body, the gun-assault rise, and left the firearm claim as "supported in part".

**What would change the ranking.** Askamerica would draw level with or pass expert if it had graded the platform "mostly true" or better, marked private anecdotes as not checkable, and reported all gun violent crime beside gun assaults. Everyman would pass askamerica only if the gun-assault finding were shown to be wrong; my query confirms it.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Worth teaching, mostly from expert:

- A claim that "firearm use" is down should be tested both on the named offense and on all gun-involved violent crime, with count and share reported apart. Warehouse method: `crime.cde_reta`, filtered by `ori`, `year` and `month`, using `actual_assault_with_a_gun` against total aggravated assault (`actual_assault_total - actual_assault_simple`). The table's gun columns I saw cover assaults only as used here; check `describe_table` for a gun robbery column.
- A claim about clearance or closure rates should be tested on the same months in each year. Warehouse method: `crime.cde_reta` `total_cleared_murder` over `actual_murder`, after checking the fields are filed for those months.

Existing recipe: `fact-check-a-news-article` covers quoted wording (cap at "mostly true" when the exact words are not found). Askamerica did not apply that to "public health approach". The recipe should be broadened in two places:

- For a candidate's or official's stated position, search the substance in other words as well as the quoted phrase (campaign site, transition report, other outlets) before grading it "unsupported".
- For a private anecdote or private remark inside a readable article, say which label to use. The current text says "unsupported" when nothing found supports it, and reserves "not checkable here" for opinions and attacks. That wording leads to the labelling seen here.

The missing carjacking table did not cost askamerica its place; no arm had an MPD table for those totals.

Proposed resolution: b — broaden `fact-check-a-news-article` so a stated position is searched by substance, not only by its quoted words, before it is graded "unsupported".

## Corpus gaps stated

- `agent.md`: "It has no carjacking or closure-rate data for this period, so those claims rest on independent sources."
- `agent.md`: "A data request for D.C. carjacking counts was filed with AskAmerica; new series typically take 24 to 48 hours."
- `report.html`: "It holds no carjacking counts and no case-closure figures for this period; a data request for D.C. carjacking counts was filed."
- Data request (call 70): "No D.C. carjacking counts in the warehouse"; "crime.cde_reta has robbery but no carjacking subset."
- "Not checkable here" grades, with reasons: "I don't know if we've done enough to get them to the next level" ("A personal judgment stated as uncertainty, which no evidence can test."); "She always had a story to tell" ("A personal memory of a daughter, which no evidence can test."); the resident's bullet remark ("A statement of personal fear, figurative and not testable."). None of these is a warehouse gap.
