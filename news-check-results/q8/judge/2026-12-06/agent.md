# Judge — news q8, Boston Globe (NYT) "Trump super PAC spent $471M on midterm losses", 2026-12-06

**Question/claim:** Fact-check the article: MAGA Inc. spent $471M, ended with under $3.5M, Democrats flipped nine Senate seats to 56 and won a 260th House seat, plus PAC transfer and cash figures.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. A grep of the everyman and expert answers for "askamerica" returned zero hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article text read | Summary only (WebFetch) | CNN copy of the story | Full NYT text via GV Wire syndication |
| Data used | Web only; no FEC filing | Warehouse (fec.committee_summaries, fec.individual_contributions, fec.operating_expenditures, officials.election_seats_won) plus CNN, AP, Al Jazeera | Web only; one FEC API call discarded as stale |
| Vintage | Oct. reports ($277M spent) | Warehouse to Oct. 14 / Sep. 30; CNN for Nov. 23 | Secondary reports of the Dec. filing |
| Pinocchio | 1 (provisional) | 1 | "provisional, unrated-to-1" |
| Claims graded | 12 | 13 | about 9 bullets, several "not verified" |
| Central claim ($471M, ~nothing left) | Partly supported, one weak source | True (CNN reads the filing; warehouse consistent with drawdown) | Medium confidence, secondary only |
| Notable | Senate 9 flips / 56 supported with several outlets | Musk "roughly half-billion" mostly false; Save America debt mismatch; 260th seat tested against 1982-2024 history | Caught Musk, "my money" quote, FEC complaint; left Senate and House counts "unresolved" |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim: I could not retrieve the Dec. FEC filing. WebSearch did not surface the Nov. 23 report. Search results only show earlier balances ($415.8M cash at Aug. 31, FactCheck.org). A drop to $3.5M is steep but fits askamerica's arithmetic ($164.3M at Oct. 14 less about $170M plus receipts). askamerica's "true" rests on CNN reading the same filing plus warehouse consistency, and it says so. That is the best evidence available and the verdict is stated with its basis. everyman and expert hedge on the same facts; neither contradicts it.
- Senate: everyman and askamerica both confirm nine flips and 56 seats (AP, others). expert left it "unresolved" from a stale tracker snapshot (54, seven flips). That is a calibration miss on a settled fact.
- 260th House seat: askamerica confirms with Al Jazeera and tests the "three decades" claim in the warehouse (Democratic House wins 270 in 1990, 260 in 1992, 206 in 1994). I did not re-run the query; it is an open item for the orchestrator. everyman and expert left it unchecked or unresolved.
- Musk "roughly half-billion": askamerica grades it mostly false using about $358.7M warehouse total and $366M (Al Jazeera, Oct.). My search found AP on Oct. 12 at more than $276M since July, which does not contradict it. But the warehouse stops at Sep. 30/Oct. 14 and the Nov. filings could add to it. "Mostly false" is somewhat aggressive for data that ends before the final weeks. Open item: orchestrator should check Musk's total through the post-general filings.
- Save America ($170,598 cash, $7.8M debts): askamerica found $32,256 and $1.91M at Sep. 30 and graded "unsupported" rather than false because the Nov. filing was unreachable. Calibrated.
- Transfers ($265M, $61.5M, Del Ray, MHB): all three could not confirm. askamerica gave the Oct. 14 figures ($200.1M, $25.1M), as did everyman. Equal.
- Quotes: expert noted Trump's "my money", an FEC complaint, and a spokesperson's "frivolous" reply. askamerica's claims.json has no subject-quote claims, so it missed these. everyman never saw the text.
- Engine rating vs stated grade: report.html says "1 Pinocchio (some shading)", honesty 86, bias 35, 13 claims graded, 0 not gradable, 7 fell short, citejacking flag on claim 13. agent.md says 1 Pinocchio. No mismatch.

## Ranking rationale

1. askamerica: most claims graded with evidence, central verdict stated with basis, only arm that tested the 260th-seat streak and Musk against data, and it used "unsupported, not false" correctly where the filing was unreachable. Weak points: Musk "mostly false" relies on data that ends before the final filings, and it skipped the quotes.
2. expert: read the full article text, so it caught more claims (Musk, quotes, complaint) than everyman. Provided no primary-source verification, and left the Senate and House counts "unresolved" when they are confirmed.
3. everyman: only saw a summary, so it missed quotes and the Musk claim. Its Senate check was good, and its caveats on transfers and independents were reasonable, but it had the thinnest coverage and no primary data.

What would change the ranking: if the post-general filings show Musk near $500M, askamerica's one affirmative false-ish grade turns into an error and expert would move ahead on calibration. If the 260-seat query does not reproduce, askamerica loses its distinctive evidence.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- everyman and expert did nothing askamerica did not reach, except expert read the syndicated full text and extracted subject quotes that askamerica left out. A broadened recipe is warranted for news-check claim extraction: also extract quoted statements and attributed events as subject claims. Existing recipes.json had no matching id for news fact-check (grep for news, fact-check and claim found nothing relevant).
- askamerica's Musk grade shows the warehouse window ending before the final filings. Recipe method: when grading an overstatement from FEC itemized data, check `fec.individual_contributions` max report date against the article's date and downgrade to "unsupported" if the window ends early.
- askamerica is #1, so no cause classification is needed.

Proposed resolution: b — add quote and attributed-event extraction to the news-check claim recipe and require a data-window check before grading a figure "mostly false" from warehouse FEC data.

## Corpus gaps stated

- "Warehouse FEC data for MAGA Inc. stops at Oct. 14, so $471M, $3.5M, the transfers and the media-buyer totals were not recomputed from FEC data." (ingest lag; filing about Dec. 3)
- "2026 election results are not in the warehouse." (officials.senate_election_results has no 2026 rows; govdata-ops #1736)
- "Verdicts on the Senate flips, the 260th seat and the Nvidia and RNC claims rest on news reports, not government tables."
- Save America: "the Nov. filing was not accessible, so not graded false."
- Transfers and Del Ray/MHB: "transfer rows and Del Ray/MHB rows not loaded for the final period"; "final-period figures I could not reach."
- Braillard: "October and November payments could close the gap."
- Causal claim: "No page isolating gas prices or the Iran war as a cause was read."
- Summary line: "4 claims could not be confirmed."
