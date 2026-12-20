# Judge — news q8 wolfstreet-treasury-bills-7-61t-6mo-yield-highest-since-sep-2024, 2026-12-19

**Question/claim:** Fact-check Wolf Street, "The Treasury Market Last Week: T-Bills, Notes and Bonds" (2026-12-13). Central claim: the 6-month Treasury yield ended Friday at 4.58%, 44bp above the post-hike EFFR, the highest since mid-September 2024. Other headline claims: $703B sold in nine auctions ($585B bills, $119B notes and bonds); T-bills outstanding $7.61T, 23.4% of marketable debt, the highest share since Covid.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (123456789/987654321 markers present); askamerica used the fixed news-check dispatch prompt. A grep of the everyman and expert answers (and expert's agent-report.html) for "askamerica" finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web press (Vault Report, InvestingLive, Morningstar, Crypto Briefing, Newsquawk), one Treasury auction result | econ.fred_indicators (DGS10, DGS30, DGS3MO, DGS6MO, DFF, T10Y3M), econ.interest_rate_spreads, fiscal.treasury_auction_results (no December rows), Treasury daily yield-curve CSV 2024 and 2026 | TreasuryDirect auctions API, Treasury par yield curve XML, Fiscal Data MSPD Table 1, NY Fed EFFR |
| Vintage/window | Dec 7-11 2026 auctions; no yield-curve data | Yields Nov 5-Dec 15 2026 and Sep 2024; auctions not reached | Auctions Dec 7-10 and Nov 2026; yields Sep 2024 and Nov-Dec 2026; MSPD Nov 30 2026 |
| Headline figures | 3y 4.819, 10y 4.977, 30y 5.300 verified; $119B notes/bonds summed | 6-mo CMT 4.55 Dec 11 (4.58 Dec 14-15); EFFR 4.14; 10y 4.88; 30y 5.26; 10y range 4.84-5.15 | Auctions $703.10B, bills $584.1B, 3y/10y/30y exact; bills $7,608.6B, 23.41% (last higher Jan 2021, 23.54%); 6-mo 4.55 Dec 11 |
| Central claim verdict | Not checkable here (yield page did not render) | Mostly true (4.55 vs 4.58 on the stated day; "highest since" holds) | Roughly right / verified (3bp off for the day; "highest since" holds) |
| Claims graded | 13 rows (4 not checkable, 2 not checked, 1 partial) | 12 (4 true, 3 mostly true, 5 unsupported) | 13 rows (11 graded, 2 not graded) |
| Overall grade | 1 Pinocchio | 1 Pinocchio (engine: honesty 89, "mostly honest"; chart label "Pinocchios 0-1") | 0-1 Pinocchio |
| Visual | None | Engine report with article-vs-data bar chart | Dashboard PNG + HTML report |

## Verification

Central claim, checked against Treasury's daily yield-curve CSV (fetched today):
- 6 Mo: 12/11/2026 4.55; 12/14 4.58; 12/15 4.58. So Friday Dec 11 was 4.55, not 4.58. The 4.58 print is the Monday value. askamerica and expert both say this exactly.
- 2024 6 Mo: 09/12 4.68, 09/13 4.60, 09/16 4.55, 09/17 4.55, 09/18 4.50, then lower through 09/30. "Highest since mid-September 2024" holds on either 4.55 or 4.58. askamerica's "4.55-4.60% on Sep 13-17, 2024 and 4.50% on Sep 18" matches; expert's "4.68 on Sept 12" matches.
- 10 Yr 12/11 4.88 and 30 Yr 5.26: both askamerica and expert match. Article's 4.91 is 3bp off the CMT close.
- The primary source supports askamerica's and expert's verdict (mostly true / roughly right). everyman graded the central claim "not checkable here" because a page did not render. The data was public and checkable, so that is a missed check, not a calibrated abstention.

Auctions, checked against TreasuryDirect securities API (fetched today): 13-week 4.255/4.361, 26-week 4.390/4.552 (Dec 7), 6-week 4.130/4.208, 17-week 4.335/4.459, 4-week 4.105/4.175, 8-week 4.200/4.286. These match the article's bill table and expert's "4.552 vs 4.293" figure. everyman's 3y/10y/30y auction yields (4.819, 4.977, 5.300) match expert's TreasuryDirect values exactly. askamerica graded all auction figures "unsupported"; they were true and public.

T-bills outstanding, checked against Fiscal Data MSPD Table 1, record_date 2026-11-30: Bills 7,608,574.8 million; Total Marketable 32,497,893.3 million; ratio 23.41%. Matches expert ($7,608.6B, 23.41%) and the article ($7.61T, 23.4%). askamerica graded this "unsupported"; everyman did not check it.

$703B / $585B: expert $703.10B and bills $584.1B (with SOMA add-ons). askamerica's arithmetic on the article's own table (583-584B) agrees in substance. Rounding-level gap; no arm calls it false.

askamerica engine rating vs agent.md: the engine report computes honesty 89/100, "mostly honest", bias 0, 12 claims, 4 true, 3 mostly true, 5 unsupported. The engine shows no Pinocchio count. The "Pinocchios 0-1" chart caption comes from the chart spec askamerica passed in, not from the engine. agent.md states 1 Pinocchio, which is consistent with honesty 89. No mismatch flagged. claims.json has 12 entries with one central claim (the 6-month claim), consistent with report.html.

Orchestrator live checks (2026-12-20):
1. A live query confirms fiscal.treasury_auction_results ends at 2026-10-22 (last auction with results 2026-10-15). askamerica's "ends Oct 2026" is right; the December auctions are not in the warehouse. Filed as govdata-ops #2281.
2. askamerica's agent.md says "the warehouse dates the 3-year auction Dec 7". No December row exists in that table, so this sentence is unsupported by its own query (seq 6 returned 7 rows, all before December). It is a small invented detail in an otherwise careful answer.
3. No warehouse table holds marketable debt by security type (filed #2282). askamerica's "No warehouse table ... carries the November 2026 figures" is right.

Other notes:
- askamerica's two Fiscal Data calls to the `accounting/od/auctions_query` endpoint timed out at 30s each. This judge fetched a different endpoint on the same host (`debt/mspd/mspd_table_1`) and it answered; the auctions endpoint was not retested. askamerica only fetched the MSPD landing page, never the MSPD API. For auctions it fetched the TreasuryDirect HTML page, not the `TA_WS/securities/auctioned` JSON that expert and this judge used. askamerica did record why_no_page, which is honest handling, but a reachable primary source was missed.
- Claims expert missed that askamerica graded: the 3-month to 10-year spread of about 54bp (T10Y3M 0.47-0.57), the 25bp hike (DFF 3.89 to 4.14 on Dec 10), and CPI at 3.7%. expert set the inflation point aside as opinion, but 3.7% is a checkable figure.
- askamerica's CPI evidence is circular. Its econ.inflation_metrics query errored (seq 8), and it then graded "CPI 3.7%" mostly true using Wolf Street's own Dec 10 CPI article, so the author's blog served as evidence for the author's claim. CPIAUCSL is in econ.fred_indicators, the table askamerica had just queried.
- everyman's 30y-auction figures came from secondary press; correct but not primary. everyman's possible "internal inconsistency" note (author bought 10-year at 5.30%) rests on a summary and is not checkable.
- No arm graded a claim true or false without evidence. everyman's "not checkable here" on public data (6-mo yield, Friday closes, bill auction rates) is miscalibrated: the measures exist and were reachable.

## Ranking rationale

1. **expert** — verified the central claim, every auction figure and the MSPD share against primary sources, and found the last higher month-end (Jan 2021) to test "highest since Covid". Every number I spot-checked matches. Gaps: it skipped the 3m-10y spread, the hike and the CPI 3.7% figure, which askamerica graded. Personal trades and opinion are correctly left ungraded.
2. **askamerica** — got the central claim right with primary data (warehouse DGS6MO/DFF plus Treasury CSV for 2024), checked Friday closes, the 10y four-week range, the hike and the 3m-10y spread. It left auction yields and the T-bill share "unsupported", which is calibrated given the stale auction table, the missing MSPD table and API timeouts, but those were the article's headline facts and they were true. One unsupported sentence (the Dec 7 warehouse date for the 3-year auction).
3. **everyman** — verified the coupon auction yields from press and summed the notes/bonds total, but did not check the central claim, the Friday closes or the T-bill share, and marked public data "not checkable here". Its 1-Pinocchio grade lands near the right answer without testing the article's main claim.

askamerica vs everyman is close on raw claim count: everyman covered the auction yields askamerica could not, askamerica covered the central claim and secondary-market figures everyman could not. The central-claim rule decides it for askamerica.

What would change the ranking: if askamerica had reached TreasuryDirect or the MSPD API (or the warehouse auction table were current), it would match expert's coverage and could take #1 on provenance. If the central claim were weighted no more than the auction figures, askamerica and everyman would be near a tie.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- expert's pattern: TreasuryDirect auction API for auction yields and offering amounts, and MSPD Table 1 for bills as a share of marketable debt, with a scan back for the last month-end above 23.4%. askamerica did not reach either. Both are warehouse data questions: the auction table exists (fiscal.treasury_auction_results) but is two months stale, and no MSPD-by-security-type table exists.
- askamerica's own pattern worth keeping: for "highest since <date>" on a yield, query econ.fred_indicators (DGS6MO, DGS10, DGS30) for the stated day and scan back to the named date, and note that a Friday "last traded" quote may differ from the CMT close. expert reached the same method by web.
- Reachable pattern askamerica did not use: CPI year-over-year from CPIAUCSL in econ.fred_indicators after econ.inflation_metrics errored, instead of citing the article author's own CPI post. The existing recipe prediction-market-forecast-cpi-pce-food-prices names CPIAUCSL (econ.fred_indicators) and CUUR0000SA0 (econ.inflation_metrics). It is framed for prediction markets, so broadening its trigger to news fact-checks of a CPI figure would cover this. This is a secondary miss, not why askamerica is not #1.
- Recipe grep (auction, mspd, marketable, yield curve, constant maturity, DGS6MO): no recipe covers Treasury auctions or debt composition. The closest hit is prediction-market-forecast-oil-price-barrier (mentions "yield curve" only). A recipe is not the fix here; once #2281 and #2282 land, a short recipe "treasury-auction-and-debt-mix-claims" could point to fiscal.treasury_auction_results (by auction_date and security_term, high_yield / high_investment_rate, offering_amt summed by week) and the new MSPD table (bills / total marketable by record_date).

Cause of askamerica not #1: (a) data gap. fiscal.treasury_auction_results ends 2026-10-22 (#2281), and no warehouse table holds marketable debt by security type (#2282). Those two gaps cover exactly the claims expert verified and askamerica could not.

Proposed resolution: a — refresh fiscal.treasury_auction_results through December 2026 (#2281) and add an MSPD Table 1 marketable-debt-by-type table (#2282).

## Corpus gaps stated

- Auction yields (3y 4.819, 10y 4.977, 30y 5.30, six-bill table, month-ago and October comparisons): "fiscal.treasury_auction_results ends in Oct 2026"; "Fiscal Data API timed out twice"; "TreasuryDirect results page had no match for these figures". Graded unsupported. (Confirmed: #2281.)
- T-bills outstanding $7.61T and 23.4% share: "No warehouse table or fetched page carries the November 2026 figures" / claims.json: "No warehouse table of November 2026 marketable debt by type". Graded unsupported. (Confirmed: #2282.)
- Haven-demand attribution: "no series isolates haven flows". Graded unsupported as interpretation.
- report.html "What This Report Does Not Answer": "fiscal.treasury_auction_results stops at Oct 2026; Treasury Fiscal Data API timed out twice; TreasuryDirect and MSPD landing pages did not carry the figures."
- Side note: econ.inflation_metrics query errored (seq 8); askamerica did not state it as a gap and used Wolf Street's own CPI piece for 3.7% instead.
