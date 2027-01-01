# Judge — news q3, 2027-01-01

**Question/claim:** Fact-check "Dollar posts best year in a decade" (Reuters text on Global Banking & Finance Review, December 31, 2026): https://www.globalbankingandfinance.com/dollar-heads-best-year-since-2015/. Central claim: the US dollar posted its best year in over a decade, with the dollar index up 9.32%.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither everyman nor expert mentions AskAmerica or cites askamerica.ai. Nothing was discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | MarketsGrid index history, FRED broad index, Fed H.10 rates, Fed minutes, Labor Department release, news | Warehouse (broad index, jobless claims, GDP, inflation, interest rates), Fed H.10, Fed minutes, CFTC, Japan MOF, news | Yahoo index history, FRED, Fed minutes and projections, CFTC, Japan MOF, Labor Department, Coinbase, Kraken, Bitstamp |
| Window | 2014-2026; broad index to December 24 | 2014-2026; broad index to December 24 | 2014-2026; broad index to December 24; hourly bitcoin for December 30-31 |
| Dollar index 2026 | +9.32% | +9.32% | +9.32% |
| Fed broad index 2026 / 2024 | +4.7% / +9.2% | +4.70% / +9.17% | +4.7% / +9.2% |
| Dollar index 2014 (article: 12.56%) | 12.78%, "could not reproduce it" | 12.8%, mostly true | 12.78%, wrong |
| Bitcoin $48,297 | Not checkable at that timestamp | Price not graded; annual fall graded true | False for December 31 |
| Claims graded | 30 table rows plus 2 quotes | 34 | 29 table rows |
| Central verdict | True for the index, needs context | Mostly true | True for the index, framing incomplete |
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Visual | One chart, both indexes by year | Two tiles and a broad-index bar chart; no yearly history for the ICE index | Board with four charts and a verdict table |

## Verification

**Central claim.** The index closed 2026 at 107.44 against 98.28 a year earlier, which is +9.32% (portfolio-terminal.com, read by me). That is vendor data, not ICE's own table. The Fed's broad index, from the FRED file saved by everyman, went from 119.7456 to 125.3748, or +4.70%. In 2024 it went from 118.4208 to 129.2775, or +9.17%. All three arms have this right: true of the six-currency index, not of the dollar against all trading partners. The warehouse figures match FRED.

**Bitcoin price.** I read Coinbase hourly data. The lowest price on December 31 (UTC) was 48,800. The last hour that traded at 48,297 began at 21:00 UTC on December 30. The expert is right that the article's price does not fit December 31. This is the best single catch in the three answers. Everyman saw that sources disagreed and declined to grade it. askamerica used the $49,310 close for the annual change, noted that $48,297 implies nearer 45%, and did not say the price was out of line.

**Fed minutes.** The minutes say "almost all participants judged that further increases" would be needed, so "solid majority" is too weak. All three caught this. They also say increases above 25 basis points "could become appropriate". The article's "ready to move" is stronger. askamerica and expert caught that; everyman wrote "Matches the minutes".

**Drivers of the dollar.** askamerica graded two causes "unsupported":
- Safe-haven demand: "nothing read establishes that stock volatility moved the dollar". The Fed minutes it fetched say foreign equity prices fell on technology-sector worries and the broad dollar index rose "amid relatively strong data for U.S. economic activity and safe-haven demand for U.S. assets". That is direct support. The expert cited it. Everyman missed it too, and called the haven share unproven.
- AI investment: "No test tying capital inflows for AI to the dollar was found." A Goldman Sachs estimate says AI accounts for about a third of the dollar's 2026 rise through October (Yahoo Finance, read by me). Everyman found it. The expert said it did not test the effect.

**Yen positioning.** The CFTC file for December 28 shows non-commercial traders 154,940 long and 154,474 short, net +466. askamerica and expert both report this. The expert adds leveraged funds and asset managers, both net short. Everyman did not test the premise.

**Publisher's "outpaced" line.** "The dollar's annual gain outpaced the euro's 10.23% decline" is in the Key Takeaways. 9.32 is less than 10.23. askamerica graded it false and everyman flagged it. The expert missed it, and its statement that bitcoin is the only outright false current figure is therefore wrong.

**Other figures.** Jobless claims of 188,000 from a revised 182,000 agree across all arms. Oil differs by time of day: askamerica has Brent +6.69% in late morning, the others about +7.1% at settlement. Both fit "nearly 7%".

**Engine rating against stated grade.** The engine does not print a Pinocchio grade. `report.html` gives the author's claims "Honesty 91/100 — honest", with a bias of +4/100. `agent.md` says 1 Pinocchio. These agree in direction; no mismatch. The counts also agree: 22 true, 9 mostly true, 1 false, 2 unsupported.

No fabricated number was found. No stale vintage was used: December 24 was the latest broad-index date in all three arms.

## Ranking rationale

1. **expert.** Right on the central claim and the only arm to show the bitcoin price was out of date, using exchange data. It used the minutes' safe-haven line, split yen positioning three ways, and gave intervention amounts from Japan's finance ministry. It said that 2026 mostly won back a 9.4% fall in 2025. It missed the "outpaced" line and Donnelly's remark on early-year data.
2. **askamerica.** Right on the central claim. It graded "outpaced" false, caught "ready to move", settled the 2014 figure, tested yen positioning at the CFTC and tested the early-year data claim, which no other arm did. It loses to the expert on the bitcoin price and on two causes wrongly left unsupported. A "broken_field: pct" caveat, which it says does not reflect a real fault, is repeated across its board.
3. **everyman.** Right on the central claim, with the clearest single chart. It had the best evidence on AI flows and checked the daily currency moves that askamerica left unchecked. It passed "ready to move", left the 2014 figure open, and did not test the yen premise. It relied more on aggregator sites.

The gap between second and third is small. askamerica tested more of the attributed claims against primary files. Everyman was better on the AI cause.

**What would change the ranking.** askamerica would be close to the expert had it used the safe-haven passage in the minutes, found the Goldman estimate and tested the bitcoin price. Everyman would pass askamerica if the two causal verdicts were weighted above the quote and positioning checks.

**Open item.** The US-Japan rate gaps askamerica took from `econ.international_interest_rates` (3-month gap 2.67 to 2.34 points, 10-year gap 2.08 to 2.33) were not checked here. They need a live query.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Two patterns are worth teaching, and both come from the other arms.

- **A stated cause for a market move over a whole year (everyman and expert).** `fact-check-events-under-way-and-causal-claims` step 4 covers a dated decision that "pushed" a price. It does not cover an undated driver such as safe-haven demand or capital inflows. Broaden it: give each named driver its own claim. Query the daily series for the price in `econ.fred_indicators` (DTWEXBGS for the dollar) over the full year. Check which volatility, equity and yield series are loaded there, and compare the price's moves in the windows when they jumped. Then web_fetch the latest Fed minutes with find on the driver's own words ("safe-haven", "dollar index") and read the staff review of financial markets. Then web_search for a published estimate of that driver's share. Grade "unsupported" only after all three.
- **A quoted market price (expert).** No recipe found by keyword covers this. A price quoted for a given day should be its own claim, tested against that day's low and high from an exchange or vendor page. A price outside the range is a stale quote. The warehouse has no bitcoin series, so this step needs the web.

askamerica is not first. The cause is (b). The minutes page was already open, and the AI estimate was one search away. The missing exchange-rate and bitcoin series are a real gap, but the arm got the year-end exchange rates from the Fed's own pages, so the gap did not decide the rank.

Proposed resolution: b — broaden step 4 of `fact-check-events-under-way-and-causal-claims` to cover undated drivers of a market move, requiring a daily-series check, a search of the Fed minutes for the driver's own words and a search for a published estimate before grading "unsupported".

## Corpus gaps stated

- "Not in the warehouse, so checked outside: ICE Dollar Index, bilateral exchange rates (Federal Reserve H.10 for year-end rates), bitcoin, Brent on December 31, FOMC minutes, Labor Department release, CFTC positioning." (`agent.md`)
- "AskAmerica does not hold the ICE index, daily bilateral exchange rates or bitcoin, so those were checked on outside pages (some of them low-profile market sites)." (`report.html`)
- Sourcing request sent by the arm: "No ICE Dollar Index, daily bilateral FX rates (H.10 DEXUSEU/DEXJPUS/DEXUSUK/DEXUSAL) or bitcoin price series in econ.fred_indicators". Reason given: a catalog search returned only DTWEXBGS. (`calls.jsonl`, call 62)
- Defect report sent by the arm: "broken_field fires on a computed percent-change column (pct) that is legitimately negative". (`calls.jsonl`, call 74)
- No claim was graded "not checkable here". Two were graded "unsupported": AI investment flows and safe-haven demand.
