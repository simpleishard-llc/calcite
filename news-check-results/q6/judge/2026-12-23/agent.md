# Judge — news q6 Wolf Street, single-family home prices 11% to 26% below peak in 20 bigger markets, 2026-12-23

**Question/claim:** Fact-check https://wolfstreet.com/2026/12/22/oh-dear-prices-of-single-family-homes-fell-by-11-to-26-in-20-bigger-markets-already-and-the-one-that-got-away/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep for "askamerica" in the everyman answer, the expert answer and the expert report found no hits, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Search excerpts of Zillow all-homes pages, NAR, FRED, earlier Wolf Street editions | Zillow county and metro files, warehouse (ACS, FRED, FHFA), NAR | Zillow city, county, condo and rent files, chart images, NAR, FRED, Census |
| Window | Through Nov 2026 | Through 30 Nov 2026 | Through Nov 2026 |
| Grade | 1 (provisional) | 1 | 1 |
| Claims graded | About 40 table rows and statements; no total given | 27 (12 true, 8 mostly true, 1 partially false, 6 unsupported) | 8 grouped sections covering all 20 and 38 rows |
| Central claim | Not checkable (primary file) | Mostly true, 8 of 20 markets recomputed | True, 20 of 20 recomputed |
| Visual | None in agent.md | Report and dashboard | Report and dashboard |

## Verification

**Central claim.** I downloaded Zillow's city and county single-family mid-tier files and recomputed. All 20 markets sit between -10.5% (Collier) and -25.9% (Austin) from their highest month since 2021. The headline holds. This supports expert's verdict. askamerica's "mostly true" agrees as far as its 8 rows go. everyman left it open.

**Expert's findings, checked.**
- Aurora chart: confirmed. The image peaks near 414,000 dollars in May 2024 and ends near 374,000. Those are St. Petersburg's values (413,940 and 374,462). Aurora's own peak is 521,972 in July 2022.
- Salt Lake City: the article says -5%, the file gives -0.5%. Confirmed.
- Other 38-table rows: Katy -8.9 (article -7), Las Vegas -5.7 (-5), Jacksonville -6.5 (-5), Nashville -5.7 (-4). Confirmed.
- Detroit: the article says 2% since 2000; the file gives +47% from March 2000. It is -14.9% from its 2006 peak. Confirmed.
- Manhattan 298% and Boston 261% against 334% and 282%: confirmed for the current file.
- San Francisco monthly rise 2.29%, not 3.0%: confirmed. askamerica also found this.

**Errors and weak spots.**
- askamerica graded "3.0% above the April 2022 high" true. The file's high is May 2022 (1,622,826). November is 3.0% above May and 3.6% above April. Expert caught the month.
- askamerica supports "#4 in July 2025 at -15%" with the author's later retelling ("August edition"). That is not independent. everyman and expert both cite a July 2025 edition showing -16%. I did not confirm those pages.
- everyman says the San Francisco recap "does not match". Expert says a June 2025 edition showed #4 at -15%, so everyman may have missed that edition. Not confirmed by me.
- everyman and askamerica both missed the Aurora chart, Salt Lake City and Detroit. These are the piece's largest errors.
- everyman's city comparisons use all-homes figures from excerpts, some months old. It says so.

**Calibration.**
- askamerica graded the 12 city rows, the 38-city table and Boston "unsupported". Its legend defines that as no evidence offered and none found. The article cites Zillow and the data exists. "Not checkable here" was the right label.
- Its title says "1 claim could not be confirmed", while claims.json has 6 unsupported. The body says the count covers only the author's own claims, which a reader will find hard to follow.
- Its title also calls the claims "biased and mostly accurate". The evidence shown supports missing context, not bias.
- everyman's "not checkable" use is honest, but it gave up on the file that decides the grade.

**askamerica rating.** report.html states "1 Pinocchio" and agent.md states 1. No mismatch. I found no separate engine-computed score in the report text.

**City file access.** The city file is 96 MB. askamerica and everyman could not read it through fetch tools. Expert and I downloaded it with a shell.

## Ranking rationale

1. **expert.** Recomputed every market in both tables from the publisher's file, and was the only arm to find the wrong-city chart, the Salt Lake City error and the Detroit error. The items I checked held. Its grade of 1 is defensible; the chart and Detroit errors could also argue for 2.
2. **askamerica.** Read primary data for 8 of 20 markets, found the San Francisco monthly error and added a national benchmark (+0.9% year over year). It left 12 rows and the 38-city table open, mislabelled them, and passed the wrong high month.
3. **everyman.** Verified no from-peak figure against the primary series. It was clear about that. It did add a useful bound on the Compass listing effect (89,000 homes, months of supply about 5.2 to 5.5) and FRED's single-family supply of 5.0 months, which askamerica saw only in the author's own article.

**What would change the ranking.** If expert's Aurora, Salt Lake City and Detroit findings had failed, it would still lead on coverage but by much less. everyman would pass askamerica if askamerica's county recomputation were wrong; it was not.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Expert did two things worth teaching: it compared each chart's level and peak month with the series it is labelled as, and it recomputed peak month and base-year change for every row, not only the headline percentage.
- `fact-check-a-news-article` is the existing recipe to broaden. Add: when a piece reprints a provider's series in tables or charts, recompute every row, check peak month and base year, and check that each chart's level matches its label. When the series cannot be read, grade "not checkable here", not "unsupported".
- Warehouse-native cross-check today: `housing.house_price_index` (FHFA, metro level, different method), which cannot confirm city figures. With a Zillow table loaded, the check is one query per market for latest value, maximum since 2021, and the values 1 and 12 months back.

Cause: (a). askamerica's catalog searches (calls 3 and 9) led it to state that the warehouse has no Zillow data. It then had to read the files through web_fetch, which handled the 13 MB county file but not the 96 MB city file. The missed chart is a separate recipe point.

Proposed resolution: a — load Zillow ZHVI single-family mid-tier city and county series (with source attribution) into the housing schema, which closes the 12-city, 38-city and Boston gap.

## Corpus gaps stated

Warehouse gap:
- "AskAmerica's warehouse has no Zillow data, so Zillow's files were read directly."

Fetch-limit failures, graded unsupported:
- "Rows for Austin, Oakland, Birmingham, McKinney, Hayward, Phoenix, Aurora, San Antonio, Glendale, Fort Worth, Detroit and Memphis; the 38-city table; Boston. Zillow's city file is about 96 MB, above both fetch tools' limits."

Other unconfirmed items:
- Manhattan since 2000: "the article's January 2000 base is not in it."
- New Orleans since 2007: "The 2007 base was not computed." (not a data gap; it was not run)
- Compass listings: "No figure was found for the size or growth of those listings."
- "The methodology page did not load."
- "The city file itself was not read." (San Francisco)

Open items for the orchestrator: none need a live warehouse query for the ranking. The FHFA metro figures in askamerica's "Other context" were not checked.
