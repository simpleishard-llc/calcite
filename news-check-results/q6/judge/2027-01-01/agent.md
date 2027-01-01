# Judge — news q6, 2027-01-01

**Question/claim:** Fact-check "Top 2026 Posts: The Size of the Housing Shortage" (NAHB, Eye on Housing, Dec. 29, 2026). Central claim: about 1.2 million more housing units are needed to return 2024 vacancy rates to their long-run norms. Article: https://eyeonhousing.org/2026/12/top-2026-posts-the-size-of-the-housing-shortage/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither everyman nor expert mentions AskAmerica or cites askamerica.ai. Nothing to discount.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | About 25 rows, 9 of them metro rows; every metro row left unverified in whole or part | 29 | 29 |
| Central claim (1.2M) | "Consistent, not reproduced; dated" | True; national check only, metro sum not rebuilt | True for 2024, stale at publication; metro sum re-added to 1.167M |
| Data used | ACS 1-year national 2005-2025; a few metro-years; HVS | ACS 1-year national 2005-2025; ACS 5-year for metros, plus 1-year 2006-2009 for three; HVS and completions from the warehouse | ACS 1-year national and metro, 2005-2025; HVS; NAHB's own chart data files |
| 2025 rates (rental, owner) | 5.9%, 1.08% | 5.94%, 1.08% | 5.94%, 1.08% |
| Gap on 2025 data | About 0.97M (national) | 0.98M (national) | 0.976M (national); 1.026M (226 metros) |
| Rental/for-sale split | Unverified | Unsupported | True: 583.7k / 583.3k |
| Chicago, New York, Philadelphia rental | Unverified | Mostly true: about 32k, 13k, 14k | Match NAHB data: 40,100; 20,910; 19,245 |
| Visual | None | Three-panel board, clean | Large board; useful panels, a big blank band and some tight labels |

## Verification

**Central claim, checked by me.** The article embeds two maps. I downloaded the data behind them and summed the positive values, leaving out Puerto Rico.

- Rental shortfall: 583,741 units across 267 metros (surplus metros: -76,791).
- For-sale shortfall: 583,250 units (surplus metros: -14,978).
- Total: 1,166,991. This rounds to 1.2 million and is split almost exactly in half.

This supports the expert's verdict in full. It confirms that NAHB's text matches NAHB's data. It does not prove that NAHB's norm is the right one. askamerica's "true" is the right verdict on weaker evidence. Everyman's "consistent, not reproduced" is honest but less useful.

**National rates, recomputed by me** from Census ACS 1-year tables B25003 and B25004:

| Year | Rental | Owner |
|---|---|---|
| 2022 | 5.06% | 0.84% |
| 2023 | 5.48% | 0.83% |
| 2024 | 5.67% | 0.96% |
| 2025 | 5.94% | 1.08% |

All three arms match. The expert prints 5.07 for 2022; this is rounding. All three caught the main fault: the repost says owner vacancy "remain[s] below 1%" two months after Census published 1.08% for 2025.

**Almost equal split.** The claim is true. askamerica graded it "unsupported" and everyman "unverified". Everyman also wrote that "NAHB publishes no for-sale subtotal in the post". The second map's data gives it.

**Metro shortages.** NAHB's file has Chicago 40,100, New York 20,910 and Philadelphia 19,245. The article's text is accurate. askamerica marked both rental claims down to "mostly true" and logged them as errors "toward_thesis". The gap came from its own method: 2005 missing, and one-year and five-year data mixed. It said so, but a method difference is not an author error. The expert also found that the plain formula runs low for rentals (about 35k for Chicago) and explained why.

**For-sale leaders.** NAHB's file ranks Chicago 28,637, Atlanta 26,126, New York 21,136 and Phoenix 20,523. The expert has all four. askamerica has the same order with lower values from nine metros.

**Long-run metro averages.** The expert used yearly data: Panama City 20.0%, Sebastian 18.2%, Myrtle Beach 28.3%, owner rates of 4.16% and 3.96% for Sebastian and Naples. askamerica used 2010-2024 five-year data, which drops the 2005-2009 years the claim covers. That is why it shows about 3.3% for owners against the article's 4%. I did not recompute these averages.

**Completions.** The expert says 590k units in buildings of five or more, "most since 1974". FRED COMPU5MUSA averages 590k in 2024 and 697k in 1974, with no higher year between. Correct. askamerica's 607k covers two or more units and is labelled so.

**askamerica rating check.** The engine's `report.html` says "Rating: 1 Pinocchio". `agent.md` says 1 Pinocchio. No mismatch. `claims.json` holds 29 claims: 17 true, 8 mostly true, 3 unsupported, 1 not checkable. The headline says "3 claims could not be confirmed"; that leaves out the one marked not checkable. Small point.

**Fabrication.** None found in any arm.

**Open item for a live query.** HVS annual averages and completions from `econ.fred_indicators`. The completions figures fit FRED. I did not run the warehouse SQL.

## Ranking rationale

1. **expert.** It is the only arm that tested the central number against its source data. It confirmed the split and the metro figures, and it rebuilt the estimate for 267 metros. It then showed what 2025 data does to a metro-based total, which is closer to NAHB's method than a national gap. It also graded the chart and maps. Weak points: the answer is dense, several outside estimates rest on search excerpts, and the rental formula is its own inference, which it states.
2. **askamerica.** It reached the right grade and the right main fault, and it covered as many claims as the expert. It tested every metro claim, where everyman tested almost none. Its yardstick comparison (1.20M, 0.98M, 0.76M, 0.6M) is a good reader aid, and it was the clearest to read. It loses to the expert because it never opened the map data. So it called a true claim unsupported and marked two accurate claims down.
3. **everyman.** Its national section is accurate and its limits are honest. It also set out the earlier 1.5 million estimate and the trade-group interest, which askamerica did not. But the metro section is a list of claims it did not finish, it made no visual, and it did not check the chart or maps.

**What would change the ranking.** If askamerica had read the two map files, its central verdict would rest on the same evidence as the expert's and the top two would be close. If everyman had finished the metro averages, second place would be close.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

**The pattern to teach:** read the data behind the article's own charts before grading its totals. Only the expert did this.

**An existing recipe already says it.** `fact-check-a-news-article` has "EMBEDDED CHARTS AND DATA, EVERY PIECE". It tells the agent to fetch each embedded chart before grading a count or share "unsupported", and says the `web_fetch` result lists them. askamerica was served this recipe. Its call log has no request to a chart data file.

**Likely cause: the tool did not list the charts.** `embeddedCharts` in `McpServer.java` (pattern at lines 17362-17363, method at 17369) matches a Datawrapper address only when it holds a version number, such as `datawrapper.dwcdn.net/u6Q9B/3`. This article loads its maps with `<script src="https://datawrapper.dwcdn.net/u6Q9B/embed.js">`, which has no version. The pattern cannot match, so no data address is offered. I read this from the code and the page source; I did not see the live tool output.

**Fix.** Accept the form with no version (`/<id>/embed.js`, `/<id>/` and `/<id>/full.png`). Then look up the current version, because `/<id>/dataset.csv` returns 404. The page at `https://datawrapper.dwcdn.net/<id>/` names it (`u6Q9B/3/`). Return `https://datawrapper.dwcdn.net/<id>/<version>/dataset.csv`. Note that the file can be comma- or tab-separated; the two here differ.

**Secondary gap.** The warehouse has no ACS vacancy-by-type table. The census housing table holds total vacant units from B25002, not units for rent or for sale (B25004). That forced over 200 web calls for national and metro rates. ACS 1-year B25004 with B25003, national and metro, from 2005, would answer most of this article. It is worth a sourcing request, but it did not decide the rank: the Census files were reachable, and the lost claims turned on the chart data.

No new recipe is needed. Cause class: (c).

Proposed resolution: c — make `web_fetch` in `McpServer.java` list Datawrapper charts embedded with no version number (`/<id>/embed.js`), resolving the current version to its `dataset.csv`.

## Corpus gaps stated

- "The AskAmerica warehouse has no ACS vacancy-by-type table. ACS rates were computed from Census Bureau files." (`agent.md` and `report.html`)
- "Gap could close 2026-2030": "Not checkable". Reason: "A conditional forecast of 2026-2030 cannot be tested against any evidence yet."
- "Total almost equally split rental/for-sale": "Unsupported". Reason: "Metro sum not rebuilt". This is a method limit, not a stated warehouse gap.
- "Mobile, high-turnover areas have higher vacancy": "Unsupported". Reason: "Not tested in the article or here".
- "As a result, owner vacancy fell through 2023": "Unsupported". Reason: "no link shown; rate lock-in omitted".
