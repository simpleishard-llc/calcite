# Judge — news q3 NAHB Eye On Housing, U.S. softwood lumber imports on track for lowest level since 2013, 2026-12-21

**Question/claim:** Fact-check https://eyeonhousing.org/2026/12/u-s-imports-of-softwood-lumber-on-track-for-lowest-level-since-2013/

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A search of the everyman and expert answers for "askamerica" found nothing, so neither unaided arm leans on askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Comtrade through September; Federal Register notices; BC government report | econ.trade_imports (value only), econ.fred_indicators, Comtrade, Global Affairs Canada, Lesprom | Census bulk import files (country, port, state), FRED, Federal Register notices |
| Window | Jan-Oct, with Jan-Sep where Comtrade stops | Mostly Jan-Sep | Jan-Oct 2010-2026 |
| Grade | 2 Pinocchios | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 29 | 22 (21 scored, 1 source audit) | 29 |
| Central claim | "Plausible, partly a projection"; may go either way against full-year 2013 | True; full year about 11.1 vs 11.22 bbf, not settled | True as a forecast; 11.1-11.4 vs 11.22 bbf |
| 45% rate before Oct 19 | Found | Missed | Found |
| Port and state figures | Not checkable here | Unsupported | Reproduced from Census files |
| Visual | none | report.html with panels | dashboard and HTML page |

## Verification

**Central claim.** I fetched Comtrade (U.S. reported).
- 2013 annual, HS 440710: 26,474,779 m3, which is 11.22 bbf at 423.776 bf per m3.
- 2025 annual, HS 440711-19: the five world rows sum to 30,035,497 m3, which is 12.73 bbf. Canada sums to about 10.43 bbf.

These match the arms' full-year figures. All three say the year-to-date volume is the lowest since 2013 and that the full-year result is close to 2013. The September 2026 request returned HTTP 429, so I did not reproduce the 2026 year-to-date total or October. The 2026 total rests on the arms' agreement: 8.64 bbf Jan-Sep in everyman and askamerica, 9.59 bbf Jan-Oct in expert. The central verdict does not separate the arms much. Everyman is the most hedged; its "could go either way against 2013 itself" is about the full year, while the article's volume comparison is year-to-date.

**Duty rate, the main difference.** Checked on govinfo.
- Amended 2023 antidumping review: non-selected rate 20.53%, applicable September 11, 2025.
- 2023 countervailing review: 14.63%, applicable August 12, 2025.
- 2024 antidumping review: 10.64%, applicable October 19, 2026.

With the 10% Section 232 duty from October 14, 2025, the rate before October 19, 2026 was 20.53 + 14.63 + 10 = 45.16%. So "currently near 35%" is correct today, and about 45% applied for almost all of January to October. Everyman and expert both say this is the main omission. Askamerica grades the claim "true" and never mentions 45% in agent.md, claims.json or report.html. Its call log shows no AD or CVD Federal Register notice was opened; it relied on Global Affairs Canada for current rates. Its "causes" note therefore also misses that the tariff level fell late in the period. This supports the everyman and expert verdicts.

**Germany and Sweden.** All three found the 2026 reversal. The figures differ by window, not in conflict: Germany -37% Jan-Sep (askamerica) and -32% Jan-Oct (everyman, expert). Canada's share 82.2% to 84.5% (Jan-Oct) or 82.2% to 85.1% (Jan-Sep). Askamerica's warehouse value shares (13.4% to 11.3%) agree in direction.

**Consumption share.** All three say "nearly 25%" is a 2024 figure and 2025 was about 21%. Askamerica grades it "mostly true"; the others call it out of date.

**Port and state claims.** Expert reports exact matches from Census files (International Falls $56.7M, Texas $377.5M, Washington $339.7M, Hawaii $946,914, 50 of 50 states). It also found Blaine at $33.88M against $33.8M, 17 years of port data rather than 16, and Port Canaveral in the top six since 2022. Its parsing scripts read the Census IMDB fields; the raw files are not in its folder, so I did not rerun them.

- Askamerica grades five port and state claims "unsupported". The article names Census as its source, and expert shows the data is public. Everyman's "not checkable here", with the reason stated, is clearer to a reader.
- The engine's two definitions conflict, so this is not a clear askamerica error. The report key defines "not checkable here" as an opinion or attack no evidence can test. The preview_report check says to use it when the measure exists but no table carries it.
- The five claims are left out of Honesty 92/100 ("not scored"). They are counted in the "9 fell short" tally, while the prose says "unverified, not wrong".

**Claims graded without a direct reading.** Askamerica marks Canada "lowest since 2012 (7.93)" true while saying neither the October 2026 nor the 2012 year-to-date figure was read. It marks 8.5% for Germany and Sweden true with October by country unverified. Everyman labels the Canada claim "consistent, not fully reproduced". Askamerica's 2013 year-to-date figure (about 9.4) is an estimate from the annual total, and it says so.

**Claims others caught.** Everyman and expert note that Hawaii's dollar figure is called a "volume". Everyman and expert note the missing "million" on state figures. Askamerica notes neither.

**Grade match for askamerica.** agent.md and report.html both say 1 Pinocchio. No mismatch. The report also shows Honesty 92/100 and Bias +10.

**Where askamerica did well.** Warehouse housing starts (-1.2% total, -4.8% single-family, +8.6% in 5+ units) are primary data and match expert. Everyman relied on a secondary blog and said it could not read the Census tables. Askamerica also found an outside October 2026 check (Lesprom, about 9.59 bbf), which everyman lacked.

## Ranking rationale

1. **expert.** It reproduced the volume, country, port and state figures from Census files, so it graded the whole piece. It caught the 45% rate, the stale share and the 2026 reversal. It found small errors no other arm could find.
2. **everyman.** It caught all three material problems, including the rate omission, with Federal Register notices. It graded the port and state claims "not checkable here", which is accurate for what it could reach. Weaknesses: no port or state verification, a secondary source for housing starts, and a 2-Pinocchio grade that is harsher than the evidence needs.
3. **askamerica.** It got the reversal and the stale share, and used better housing data. It missed the largest omission in the piece and graded the 35% claim plain "true". Its five "unsupported" claims are not scored but appear in the "fell short" tally.

**What would change the ranking.** Askamerica would pass everyman if it had reported the 45% rate in force over the data period. Everyman would pass expert only if expert's Census figures failed to reproduce.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Cause: askamerica looked up only the current AD/CVD rate and never the rate in force over January to October 2026, the period whose imports the article explains with tariffs. It opened no duty notice.

## Recipe check

- **Pattern askamerica missed, found by everyman and expert:** when a piece pairs a "currently" rate with a period total or trend, list every change to that rate inside the period and test the claim against the rate that applied then.
- `fact-check-a-news-article` was served. A search of its body for "in force", "effective date", "currently", "duty" and "tariff" found no such step. `make-the-before-and-after-windows-the-same-length` is about baseline windows and does not cover it. Broaden `fact-check-a-news-article`.
- **Warehouse-native method:** query `fedregister.fr_documents` for the agency's notices on the product (here Commerce softwood lumber antidumping and countervailing final and amended results) over the article's data period plus the prior year. web_fetch each notice for the rate and applicable date, add any stacked duty, and state the rate by date range. `econ.usitc_tariffs` (annual, through 2025) gives calculated duties, but should not be read as the AD/CVD deposit rate without checking.
- **Second pattern, from expert:** Census publishes bulk import files with port and state detail that need no API key. This connector has no code tool to parse them, so the fix is ingestion, not a recipe.
- **Secondary observation:** the label definitions for "not checkable here" differ between the preview_report check and the report key. This is an engine wording issue, not a recipe fix.

Proposed resolution: b — broaden `fact-check-a-news-article` to require the history of any "current" rate across the article's whole data period, using `fedregister.fr_documents` to find the notices.

## Corpus gaps stated

- "The AskAmerica warehouse (econ.trade_imports) holds customs value only, no quantity, through September 2026." (agent.md)
- "October 2026 is in the article but not yet in Comtrade or the warehouse" (report.html)
- "No port-level lumber import data was accessible: the warehouse has none and the Census API requires a key." (claims.json, International Falls)
- "The port-of-entry figures and state-of-destination values are Census detail that the warehouse does not hold." (report.html)
- "No independent port-level data was accessible." (Blaine, Port Canaveral)
- "State-of-destination values by commodity could not be retrieved from any independent source." (states, Hawaii)

For the orchestrator: askamerica's warehouse values (Jan-Sep $3.78B in 2026, $5.18B in 2025, and the value shares) need a live query to confirm. None of them decides the ranking.
