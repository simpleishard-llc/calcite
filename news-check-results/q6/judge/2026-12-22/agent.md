# Judge — news q6 Colorado Sun, reservoir levels at Blue Mesa, Lake Granby and Dillon, 2026-12-22

**Question/claim:** Fact-check https://coloradosun.com/2026/12/18/colorado-reservoir-water-levels-drought-blue-mesa-lake-granby-dillon/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
A search for "askamerica" finds nothing in the everyman answer, the expert answer or the expert HTML report. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Reclamation, NRCS, Northern Water, Denver Water, KUNC | NRCS, Reclamation, Denver Water; warehouse climate and SNOTEL tables | NRCS, Colorado DWR, Reclamation, Denver Water (archived Water Watch), NOAA NCEI |
| Window | Dec. 17-18; end-November for Granby history | Dec. 16 for selected years; monthly series | Dec. 14 for every year (Blue Mesa 59, Granby 69) |
| Grade | 3 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 25 rows plus 3 quote rows | 26 | 30 |
| Central claim ("record lows") | "Half wrong" | "Partially false" | "Misleading" |
| Blue Mesa 33% | False; 25% (says percent of median was printed, labelled inference) | Partially false; 25% live, about 34% total, basis unlabelled | False; 24.9% usable, 33.8% total, origin unconfirmed |
| Granby 42.2% vs 71.1% | 71.1% "Inaccurate", should be 74.4%; mix of bases missed | Mix of bases found; 75% like for like | Mix of bases found; 71 to 33 or 75 to 42 |
| Visual | none | 3 charts | 8 tiles, 6 charts, scorecard |

**Engine rating check.** report.html carries "My rating: 2 Pinocchios", which matches agent.md. It also shows Honesty 75/100 and Bias +64/100. No mismatch.

## Verification

**Central claim, checked against NRCS AWDB and the Reclamation daily file.**
- Blue Mesa, Dec. 18, 2026: 208,147 AF. The next lowest Dec. 18 values are 226,783 (2021) and 234,247 (1977). Dec. 14 gives the same order. It is a record low for the date.
- Granby, Dec. 18, 2026: 149,230 AF usable. 1977 was 111,309 and 2002 was 70,380. It is not a record low.
- This supports the split verdict all three arms gave. The central claim does not separate them.

**Blue Mesa.** Dec. 14 206,574 and Dec. 17 207,622 AF match all arms. 207,622 / 829,500 = 25.0%.
- Everyman also says this is "22%" of the 940,700 total capacity. That divides live storage by total capacity. With the 111,200 AF dead pool counted, the figure is about 34%. This is an error of the same kind the article made.
- Everyman never raises dead storage for Blue Mesa, so it misses the other explanation for 33%. Its "percent of median" reading (196,323 / 598,500) is one candidate. Total contents on Nov. 30 (32.7%) is another.

**Granby.**
- NRCS 2025-12-14: 330,790 AF. Over usable capacity 465,600 that is 71.0%, so the article's 71.1% is a usable-basis figure. With 74,190 AF dead storage it is 75.0%.
- Everyman quotes "401,773 AF on Dec. 17, 2025 = 74.4%". That is a total-basis figure. Its "Inaccurate" verdict has the right direction for the size of the drop and the wrong cause.
- Askamerica and expert both state the cause correctly.

**Blue Mesa's low point.** The Reclamation file gives 138,661 AF on Oct. 19, 2026. Expert is right. Askamerica's "a record low in September (143,498 acre-feet at month end)" is a month-end value, not the low.

**Dillon and Denver Water.**
- Expert read the Dec. 14 Water Watch report from an archive copy: 57%.
- Askamerica graded 57% true and said it had not read that report.
- Everyman called 57% "slightly stale". The Dec. 14 report does not support that label.
- Everyman left the 19% figure "Unconfirmed". Both other arms sourced it to Denver Water's Dec. 11 post (26,000 of 131,000 AF).

**Precipitation.** NOAA NCEI today:
- Water year 2026: 15.0 in, 17th driest of 131. Matches expert. Askamerica has 15.24 in, 18th. This is a small gap.
- Jan.-Oct.: 15.22 in, 54th. Matches askamerica.
- Jan.-Nov.: 16.8 in, 68th. Matches expert. The warehouse query returned only 10 months of 2026, so askamerica's calendar-year window is one release behind.

**Quotes.**
- Askamerica graded the Domonkos quote "true" and the Stahla "C-BT was really built for" quote "true". Its own notes say the wording is unconfirmed and appears only in this story and reprints. These grades have no evidence for the thing graded.
- Everyman and expert marked the wording "not checkable".

**Claim coverage.** Askamerica does not grade the CPW-boat or Middle Bridge captions. Expert covers both; everyman covers the bridge.

**Other weak points.**
- Expert grades 33% flatly "False" while its own table shows 33.8% on the total basis. Askamerica's "partially false, unlabelled basis" is better calibrated.
- Askamerica's headline sentence calls the article's claims "biased", and the report shows Bias +64. Its own text says the basis mixing makes the drought look smaller. A reader would take "biased" to mean the piece exaggerates throughout. The score also leaves out the two basis errors, which sit in the unscored source-audit group.
- Askamerica's Blue Mesa chart compares six picked years. Its text says "lowest for mid-December". The full series bears this out, but the chart alone does not.

## Ranking rationale

1. **expert.** It found both basis mixes. It ranked every year on the same date for both reservoirs, dated the true low, read the Water Watch report, fixed the caption figure and left quote wording as not checkable. It states what would change its grade. Its weak spot is the flat "False" on 33%.
2. **askamerica.** It reached the same central verdict and found both basis mixes, with the best-calibrated wording on 33%. It trails on the record test (selected years), the September low, the unread Water Watch report, two quotes graded true without evidence and the "biased" framing.
3. **everyman.** It missed the Granby basis mix, gave a wrong 22% total-basis figure, left the 19% claim unsourced and set its grade at 3 partly on the Blue Mesa reading. It did good work on Granby's long history.

What would change the ranking:
- Askamerica would draw level with or pass expert if it had ranked the full same-date series, marked quote wording as unconfirmed and dropped the "biased" label.
- Everyman would not pass askamerica without the two basis fixes.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- `fact-check-a-news-article` already says that a quote no source carries is unconfirmed and graded no higher than "mostly true". Askamerica graded two such quotes "true". The wording should also say that a reprint of the same piece is not a second source. Askamerica applied that to figures (it set aside reprints) but not to quotes.
- The same recipe requires a year-to-date record to be tested on the same months in every year compared, and says sampled months do not test it. Its "own series" line concerns prior vintages of a place's figures. Extend the first rule to daily or monthly physical series. Expert's method is the one to teach: the same calendar date in every year of record, plus the daily minimum. Warehouse-native form for this item: none for Colorado reservoirs; `environment.usbr_reservoir_conditions` is reported to hold only Lake Mead and Lake Powell. The method is web_fetch of NRCS AWDB daily data for the full period.
- New pattern worth adding to the same recipe: for any reservoir "percent full", state whether numerator and denominator include dead storage, and put both years on one basis. Askamerica and expert both reached this; everyman did not.
- Askamerica fetched Denver Water's Water Watch web page but the call log shows no fetch of the report PDF. This was not a blocked source, so no access recipe applies.
- I read the newer recipes.json. I cannot confirm that the served version held the same quote wording.

The reservoir data gap is real but did not cost rank, since askamerica fetched the data live.

Proposed resolution: b — Broaden `fact-check-a-news-article` so reprints never count as quote confirmation, record claims are ranked on the same date across every year, and reservoir percentages are put on one capacity basis.

### Open items for the orchestrator
- `describe_table` on `environment.usbr_reservoir_conditions` returned "column metadata is missing", and the call log shows no query of the table after it. Check live that it holds only Lake Mead and Lake Powell, and whether the missing metadata is a defect.
- Check `weather.climate_area_monthly` for Colorado: November 2026 absent, and water year 2026 at 15.24 in against NCEI's 15.0.
- The SNOTEL 25% and 31% April 1 figures need a live query. The 31% variant sums snow water from stations with no median into the numerator, so it is not a like-for-like percentage.

## Corpus gaps stated

- "The AskAmerica warehouse has no Colorado reservoir data (only Lake Mead and Lake Powell)." A sourcing request was filed: "No Colorado reservoir storage (NRCS AWDB BOR network / USBR Upper Colorado) in warehouse".
- Pope's "30% full" quote graded "not checkable here": "This is a forecast about a hypothetical future, which no evidence can yet test. The capacity basis of his 30% is not stated."
- SNOTEL: "13 of 118 Colorado stations have no median and were excluded".

Source-access failure, not a corpus gap: the NRCS December reservoir report returned 403.
