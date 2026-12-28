# Judge — news q10, 2026-12-28

**Question/claim:** Women's economic security varies widely by Colorado county; women in Routt County earn 74 cents for every dollar men earn, and the Eastern Plains, San Luis Valley and Pueblo generally lag the I-70 resort corridor. Article: https://coloradosun.com/2026/12/28/women-economy-data-colorado-child-care-children-income/

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided answer (everyman, expert `agent.md`) mentions askamerica or cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade (own agent.md) | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 34 table rows, plus interview quotes as a group | 33 (15 true, 5 mostly true, 2 partly false, 10 unsupported, 1 not checkable) | 47 (19 true, 10 mostly true, 9 needs context, 2 false, 7 not checkable) |
| Central claim | 74 cents true; regional gap supported in substance | 74 cents true; regional gap true | 74 cents needs context; regional gap mostly true |
| Data used | WFCO PDFs, ACS B20017 and B19126, state license registry, demography office child counts, 2025 health survey sheets, SOS | WFCO PDFs, ACS B20002, state license registry, warehouse ACS and house price tables | WFCO PDFs and the dashboard's data files, ACS summary files, license registry, SOS, NAR, FHFA |
| Visual | none | 2 tiles, 2 bar charts | 12 tiles, 6 panels |

## Verification

**Central claim, checked by me.**
- ACS 2024 5-year B20017, Routt: women $44,850 (±4,301), men $60,378 (±2,004). Ratio 74.3. All three arms match. Full-time year-round is $69,323 / $77,541 = 89.4, which expert alone reported.
- The WFCO report and press release say women in many Southern and Northeast counties face more challenges than women in many Front Range and mountain resort communities.
- Dashboard county data, medians over county groups I chose (not the index itself). Women's median earnings: I-70 $47,406, Eastern Plains $34,531, San Luis Valley $29,517, Pueblo $37,173. Women's poverty rate: 9.2, 16.1, 18.2, 15.7.
- This supports all three verdicts. Expert's qualifier (mostly true, with Plains exceptions) is the best calibrated.

**Dashboard data (`/data/county-data.json`, `/data/hsr-data.json`).** Only expert read it. I fetched it and checked:

| Article claim | Dashboard | everyman | askamerica | expert |
|---|---|---|---|---|
| Half of counties 12.6 to 26.5 | 33 of 64 in range; median 18.45 | roughly consistent | unsupported | true |
| Southeast lowest housing-stability concern | 4.1, lowest of 19 regions; next 4.3 | not checkable as stated | unsupported | true |
| Pueblo 19%, El Paso 16% | women 19.4, 16.0 | not checkable | unsupported | needs context (women only) |
| Eight far-northeast counties | the article's map shades seven (Weld plus six) | not checkable | unsupported | false |
| Morgan most paid-leave claimants | 45.1, highest; Pueblo next at 41.0 | not checkable | unsupported | true |
| Female turnout tracks women's degrees | r = 0.53, n = 64 | proxy r = 0.43 | unsupported, proxy r = 0.48 | true, r = 0.53 |
| Women out-voted men (expert's addition) | 63 of 64 counties | not reported | not reported | reported |

"Unsupported" reads as if the article had no basis. Six of askamerica's ten unsupported grades are on figures the publisher's own data settles. Everyman's "not checkable here" wording is closer to the truth for the same gap.

**Child care range.** The dashboard has San Juan 104.2, Hinsdale 60, San Miguel 48.4, Cheyenne 45, Lake 2.0. The press release says supply "ranges from 2.0 slots per 100 children in Lake County to 45 in Cheyenne County". The release is the outlier. askamerica made this one of its two "misleading framing" points against the article and charted it. The article's 104.2 and 0 match the publisher's data. everyman raised the same conflict as something to reconcile. Expert reported 104.2 as matching.

**Sedgwick.** The state registry lists two centers with 60 seats, all "preschool and school age". All three arms are right that "zero" reflects a narrow count. everyman and expert rebuilt the count for all 64 counties. askamerica stated the exclusion as inference and did not recompute.

**86%.** B19126_010 for Routt is $37,321 ±18,168. Both unaided arms reported it. everyman said the use of this table is its own inference; expert's summary states it without that flag. askamerica noted the wide margin in `claims.json` ("near 49%") but its `agent.md` does not.

**askamerica's statewide 74.2.** The query reads `census.acs_earnings_by_education`, which is table B20004: population 25 and over, state only. It is shown beside Routt's 74.3 (all earners 16 and over) with no label,. The like-for-like Colorado figure from B20017 is $44,398 / $60,488 = 73.4, which agrees with expert's 73.

**askamerica's board and report.**
- The chart title says "single mothers' median earnings". The source and askamerica's own text say median income of female-headed households with children.
- The headline says 3 claims could not be confirmed; the body says 10.
- Engine rating (`report.html`) is 1 Pinocchio, same as `agent.md`. No mismatch.
- Proposition NN is given as 55.3% in `claims.json`. The Colorado Sun page shows that as the election-night count at the time of the race call. Expert's 57.07 (NN) and 51.72 (Amendment 87) cite the SOS abstract; my text extraction did not find them, so I have not confirmed them.

**Index.** The report says colors compare with the state average. All three caught "state median". everyman's quote "should not be interpreted as a definitive ranking" is in the report verbatim.

**Misses.**
- everyman graded the 11-hour wait and the lost preschool day as having no independent record. The WFCO story the article links confirms them; askamerica and expert used it.
- everyman's "undisclosed connection" point is overstated: the article links the foundation's own story about Carroll and credits the photo to the foundation. It does not mention the launch event.
- everyman's 2025 all-respondent housing figures are a different population and period from the article's women-only 2023 to 2025 values. It labelled this a caution.
- everyman and askamerica did not find a Sedgwick opening date. Expert cites the linked Facebook post (not re-checked by me).
- askamerica alone among the two non-expert arms caught that paid leave counts claimants ages 16 to 66, not claims per resident.

**Open items.** Whether `econ.childcare_prices` (2022, Routt) reproduces the 86% price figure. askamerica queried it and reported no result. This needs a live query.

**Open item for the orchestrator.** Run `web_fetch` on `https://wfco-map-d3hhazgta6fcb2dm.z02.azurefd.net/index.html` with the production engine. Check whether it returns the script address, and whether it can fetch that script and `/data/county-data.json`. If the production tool already shows the script address, the cause class below is (b), not (c).

## Ranking rationale

1. **expert.** It read the data behind the map, so it graded the figures the others left open, and those I rechecked hold. It found the seven-county caption error, the full-time pay ratio and the female turnout test. Weak points: long; the B19126 inference is not flagged in the summary; the remark that "two Front Range counties" undercounts because of Weld is a stretch.
2. **everyman.** It did not read the map data, but it said so in calibrated terms. It rebuilt the slot measure for all 64 counties, put the margin of error on the 86%, and checked the housing figures against newer sheets. Its quote handling is weaker than askamerica's.
3. **askamerica.** Good coverage and two correct catches (state average, claimant definition). But ten claims are graded unsupported, several of them settled by the publisher's data. One of its two framing criticisms rests on the press release, which the dashboard contradicts. The statewide comparison uses a different population without saying so, and the chart title mislabels the income measure. Its grade of 1 is also more lenient than the evidence in the caption error supports.

The gap between second and third is narrow.

**What would change the ranking.** askamerica would pass everyman if it had read the dashboard data, or had graded those claims "not checkable here" and left the press release range as an unresolved conflict between two foundation sources.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Concrete cause: askamerica reached the map's host and fetched `index.html`, then guessed `data.json` and `app.js`. The real script is named in a `<script src>` tag in that page, and that script names `/data/county-data.json` and `/data/hsr-data.json`. `web_fetch` removes `script` elements before converting HTML (`McpServer.java`, `parseHtmlBytes`, the `doc.select("script, style, ...").remove()` line) and does not list their addresses. Per the source in this checkout, the tool strips script addresses, so the arm very likely could not see the path. It then graded map values unsupported and leaned on the press release. It also did not rebuild the slot measure from the license registry it had queried.

## Recipe check

- Pattern from expert that askamerica did not reach: read the data files behind a script-drawn dashboard before grading its values. No recipe id covers this (searched recipes.json for "interactive", "dashboard", "data file behind"). `fact-check-a-news-article` is the one to broaden.
- Pattern from everyman and expert: reproduce a publisher's per-capita measure from the raw registry under each plausible inclusion rule, and report the margin of error on a ratio built on a small county estimate. `close-ranking-needs-a-significance-test-not-just-moe` covers rankings only.
- Secondary, and dependent on the tool fix. Proposed recipe text, process only:
  1. When a claim cites an interactive map or dashboard, `web_fetch` the embedded app's address, then the script it loads, then the data files the script names. Grade a map value unsupported only after that fails.
  2. When a release and a dashboard from the same publisher disagree, compare the release figure with the full dataset before treating it as a fault in the article.
  3. `census.acs_earnings_by_education` is B20004: age 25 and over, state level only. Do not set it beside a county or all-earner figure without saying so.

Cause class: (c). Step 1 depends on the tool showing script addresses. When a page converts to almost no text, `web_fetch` should return the addresses of its same-origin scripts, and the data paths named in them if practical.

Proposed resolution: c — `web_fetch` drops `<script src>` addresses, so askamerica very likely could not reach a script-drawn dashboard's data files; return those addresses for near-empty app pages.

## Corpus gaps stated

From `agent.md`: "It has no county tables for Colorado child care capacity, earnings by sex or turnout by sex, so those were checked against state, Census and foundation sources. A data request was sent (typically 24-48 hours), as was a report on missing column metadata for econ.childcare_prices."

- Sourcing request filed: county licensed child care slots per 100 children 0-5; county median earnings by sex (ACS B20002); county voter turnout by sex.
- Defect filed: "econ.childcare_prices describe_table returns no column metadata".
- Turnout claim (`claims.json`): "Female turnout by county was not available; the total-turnout proxy points the same way but does not test the claim."
- Map-value claims (Pueblo and El Paso, eight counties, southeast): "shown only on a map that could not be read" / "the map values could not be read." These are a fetch limit, not a warehouse gap.
- Quartiles of 12.6 to 26.5 (`claims.json`): "the map values could not be read."
- Morgan paid-leave ranking (`claims.json`): "State FAMLI pages refused access."
- Myrland quote, "not checkable here": "A hope about how the tool will help, which no evidence can test yet."
