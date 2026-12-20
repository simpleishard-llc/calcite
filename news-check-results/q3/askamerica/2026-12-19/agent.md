# The HousingWire article's claims about November single-family housing starts and 2027 forecasts are accurate.

Article under test: https://www.housingwire.com/articles/single-family-starts-2027-forecast/ (HousingWire, Tyler Williams, Dec 18, 2026; displayed headline "Single-family starts plunge to COVID-level low, with no relief in sight").

**Rating: 0 Pinocchios.** This describes this article only.

Report page: http://127.0.0.1:61020/a/e97d75805e2de8823bb27cb03bd416a0.html (report_id 20261219-120254-the-housingwire-article-s-claims-about-n; served locally, restore_report re-serves it).

## Summary
Every Census figure checks against the agency release and the warehouse (econ.fred_indicators HOUST1F). Single-family starts were 786k SAAR in November 2026, the lowest since May 2020 (740k). The change was -6.5% m/m and -15.4% y/y. Total starts were -7.1% and -9.7%. Single-family permits were -18.2% y/y, completions -26.4% and under construction -1.2%. The multifamily gain of 3.8% (390k to 405k) also matches.

The weaknesses are these:
- Several forecast and attribution figures could not be verified.
- One survey remainder is mischaracterized.
- The piece does not say that three headline declines fall inside Census's 90% margin of error.

## Scores (engine)
- Author claims: 11 graded, honesty 98 (honest). Tally: 10 true, 1 mostly true.
- Selma Hepp: 2 graded, both true.
- Joel Berner: 1 mostly true, 1 unsupported.
- Odeta Kushi: 1 mostly true.
- Source audit (not scored): 2 true, 2 mostly true, 3 unsupported.

## Claim-by-claim (condensed)
| Claim | Verdict | Note |
|---|---|---|
| 786k SAAR, lowest since May 2020 (central) | True | The next-lowest month since June 2020 is 791k, so the margin is thin and revisions could erase it. |
| -6.5% m/m, -15.4% y/y | True | The monthly change is not significant (+/-10.2); the y/y change is significant (+/-11.1). |
| Total starts -7.1% / -9.7%, driven by single-family | True | Single-family is about 60% of the drop. Both changes are inside the 90% interval. |
| Multifamily +3.8% y/y | True | Multifamily fell 8.2% m/m (not mentioned). |
| Under construction -1.2%, completions -26.4%, permits -18.2% | True | All are single-family figures. |
| Builder confidence near 15-year low; new-home median price -3.2% | Mostly true | HMI 24 is the lowest since April 2012. The -3.2% is not significant (+/-9.2). |
| Existing sales lowest since 2010 | True | 3.49M, the lowest since July 2010. |
| Pending sales -18.8%, record low | True | -18.8% is confirmed. The record low follows from October's record (63.0) and November's 62.7. NAR's own page redirected, so the index values come from RISMedia. |
| NAHB's February forecast (+1% in 2026, +5% in 2027, rates below 6%) | Mostly true | Issued about ten months earlier, not "a year ago". |
| Rate about 7.2%; NAHB expects about 7.0% | True | Freddie Mac weekly series: 7.15 on Dec 17, 7.23 on Dec 10. |
| NAHB 2027 forecast -2.1% single-family / -3.7% total | Unsupported | Direction confirmed (NAHB expects further drops in 2027). The figures are in an .xls the fetch tool cannot parse. Dietz said "about 3%" in October. |
| Realtor.com -2.5% | True | About 877k from 899k. |
| Goldman -3.33% | True | 900k to 870k, taken from search summaries only. |
| Fannie Mae -0.9% / -3.8%; S&P -4.0% | Unsupported | The Fannie Mae PDF returned 403. No S&P figure found. |
| "Most forecasters 1% to 4% decline" | True | Consistent with every forecast verified. |
| Pew: 45% negative, 16% positive, "the rest are unsure" | Mostly true | Pew shows 30% "equal mix" and 9% unsure. |
| Apollo: AI powered 65% of GDP growth | Unsupported | IBTimes reports Slok at roughly half of 2026 growth. No source for 65%. |
| Hepp: GDP a bit north of 2.0%, reliant on AI | True | BEA 2026 Q1-Q3 annualized: 2.5, 2.2, 4.3. Annual-average growth is near 2.4%. |
| Hepp: rate "floor at about 7%" in 2027 (central) | True | Substance matches her published view and other forecasters. Exact wording unpublished. |
| Berner: down-payment time about 10 years vs 5.7 (central) | Mostly true | Realtor.com figures are 10.5 and 5.7 years, for the typical household, not first-time buyers. |
| Berner: price-band shares of new-home sales | Unsupported | No published source. Direction is plausible. |
| Kushi: builders bridging via lower prices and lower mortgage rates (central) | Mostly true | Market rates rose in 2026, so this can only mean builder buydowns. Wording unpublished. |
| Hovnanian shift to move-up and 55+ | True | Matches the CEO's earnings-call statement. |

## Framing review (not misleading overall)
- "COVID-level" is shorthand for "lowest since May 2020". 786k is above the April 2020 trough of 688k.
- The two-years-earlier base check shows November 2024 was 1,010k, so the y/y drop is not a base artifact.
- A stray "*TBD*" appears in the Berner attribution (editing artifact).

## Not verified, stated plainly
- Fannie Mae primary document (HTTP 403).
- NAHB December forecast table (unparseable .xls).
- NAR's own pending-sales release (redirect).
- Interview and conference quote wording (Hepp, Berner, Kushi).

## Sources
- Census/HUD New Residential Construction, Nov 2026: https://www.census.gov/construction/nrc/pdf/newresconst_202611.pdf
- Census program page: https://www.census.gov/construction/nrc/index.html
- AskAmerica warehouse tables: econ.fred_indicators (HOUST1F, MSPNHSUS, MORTGAGE30US, EXHOSLUSM495S) and econ.gdp_statistics
- NAHB release: https://www.nahb.org/news-and-economics/press-releases/2026/12/single-family-starts-fall-to-six-year-low-as-affordability-challenges-persist
- HousingWire NAHB Dec, new-home sales Oct, existing-home sales Nov, Hovnanian Q1, NAHB Feb outlook
- RISMedia pending sales: https://www.rismedia.com/2026/12/17/pending-sales-down-18-northeast-west-soften-the-blow/
- Pew: https://www.pewresearch.org/internet/2026/12/09/americans-views-of-ai-turned-more-negative-in-2026/
- Scotsman Guide (Dietz); Realtor.com 2027 forecast (PR Newswire via Finviz); MPA (Hepp interview; down-payment analysis); IBTimes (Slok); Norada (Fannie Mae summary)
