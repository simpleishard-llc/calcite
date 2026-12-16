# Judge — news q2 governing-fire-truck-prices-20b-above-inflation-since-2016, 2026-12-16

**Question/claim:** Fact-check the Governing/Bloomberg article "Soaring fire truck prices prompt local governments to sue manufacturers" (https://www.governing.com/finance/soaring-fire-truck-prices-prompt-local-governments-to-sue-manufacturers). Central claim: Ann Arbor's suit says local governments paid nearly $20B more for fire trucks since 2016 than inflation alone would explain.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. A grep for "askamerica" in the everyman and expert answers found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (Insurance Journal, San Diego release, FindLaw JPML order, Warren release) | Article fetch, San Diego complaint (p. 105), Wis. Law Journal, Firehouse merger release, Insurance Journal; warehouse `econ.new_vehicles_cpi` as a proxy | Web only (Wis. Law Journal, CourtListener, Terex/REV releases, mlive via News Minimalist, Terex Q3 release) |
| Vintage | Current | Current; CPI 2016 to 2025 | Current; Terex Q3 2026 |
| Headline figures | $20B is a plaintiff estimate; prices "plausibly" doubled | San Diego $670K (2015), $898K (2021), $1.53M now = +128% vs CPI new vehicles +21% (147.4 to 178.5); $425M is only the cash part of the Terex-REV deal | $20B is an allegation; Ann Arbor $2.4M approved with a ~4-year wait; Terex Q3 total backlog $7.0B |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 14 rows (9 verified or supported, 5 not checked or not checkable) | 6 structured claims plus smaller items: 3 true or mostly true, 1 partially false, 2 unsupported groups | About 9 verified, 1 unclear, 6 not checkable |
| Central claim verdict | $20B: plaintiffs' estimate, not fact | $20B: mostly true as a contention; the engine's flagged central claims were Ann Arbor's $2.4M (unsupported) and San Diego prices (true) | $20B: allegation, not a finding |
| Visual | None | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

- Central claim. A web search found the same wording ("Ann Arbor's lawsuit contends that since 2016 local governments have paid nearly $20 billion more...") in syndicated copies, and the case is real (MDL 3179, E.D. Wis.). I found no primary document that derives the $20B. All three arms treat it as a plaintiff allegation, which is correct. No arm separates the verdicts here.
- Consolidation in E.D. Wis. before Judge Griesbach: all three confirm it (Wis. Law Journal, CourtListener, JPML order). Agreed.
- San Diego prices ($670K, $898K, $1.53M): askamerica read the complaint and quotes page 105. Expert called the same figures not checkable because the city PDF was unreadable. Everyman did not check them. askamerica is ahead.
- Terex-REV "$425 million": askamerica says $425M is the cash piece ($8.71 per share) and REV holders also get 0.9809 of a Terex share, with about $9B enterprise value. My search could not confirm those terms from the SEC snippets, but the figures match what the merger documents are described as saying. Open item: the orchestrator should check the Terex 424B3 text. Everyman accepted $425M as the purchase price without that nuance. Expert called "bought REV this year" correct.
- Ann Arbor $2.4M truck: expert found mlive coverage (approved, ~4-year wait, 2029 consistent). askamerica graded this unsupported because it found no off-article page. Everyman said not checkable. Expert is ahead here; askamerica's "unsupported" is calibrated to what it found but missed a reachable source.
- Terex backlog $4.5B vs $2.2B: askamerica and expert both left it unconfirmed; expert added the Q3 total backlog of $7.0B and noted the five-year comparison spans the merger. Everyman did not check it.
- REV 44% share in 2017: only askamerica examined it (no match in the San Diego complaint; Stateline cites up to 30% now).
- Everyman covered FAMA data sharing, the FTC resolution (Warren), and the doubling claim with IAFF and Warren figures. These were not checked by askamerica ("Not read: hearing testimony and the Hawley and Warren actions"). Expert listed FAMA as not checkable.
- Wrong-table check: no fire-apparatus price series exists in the warehouse. CPI new vehicles is a loose proxy; askamerica labelled it as a proxy. SQL logged in calls.jsonl: `SELECT "year", avg(value) ... FROM econ.new_vehicles_cpi WHERE series='CUUR0000SETA01'`. The numbers (147.36 to 178.46, +21%) are consistent with the stated 147.4 and 178.5. Open item: a live query to confirm; I cannot run it.
- Rating match (askamerica). agent.md states 1 Pinocchio. claims.json holds no overall rating field, and report.html text contains no "Pinocchio" string, only the headline "mostly accurate with misleading framing". No numeric mismatch found; the engine did not compute a visible grade to compare.
- Process note: askamerica's calls.jsonl shows about 20 web_fetch calls to unrelated Governing section pages (seq 11 to 30) that add nothing to the check. Not a ranking factor.

## Ranking rationale

1. askamerica. It reached primary documents for the figures that drive the "soaring prices" thesis (San Diego complaint p. 105) and quantified them against a CPI baseline (+128% vs +21%). It caught the one materially loose item (the $425M is the cash component). It marked unreachable claims as unsupported with stated reasons, and noted that the Insurance Journal copy is not independent. Weaknesses: it missed the mlive corroboration for Ann Arbor's $2.4M, did not read the Ann Arbor complaint, and skipped the FTC and hearing claims.
2. expert. It found more outside corroboration (mlive for $2.4M, Terex Q3 backlog, merger closing date, Wis. Law Journal) and flagged the non-like-for-like backlog comparison. It failed to read the San Diego prices and missed the $425M cash-versus-stock nuance. It had broader sourcing but less primary evidence on the price claims.
3. everyman. Widest claim list and the FTC and FAMA items, but "Not checked" on five items, accepted $425M as the price, called the doubling claim "plausible" without reading a series, and cites mostly search-result snippets. It was honest about its limits.

What would change the ranking: if the $425M cash-component reading is wrong, askamerica loses its best catch and expert (more corroboration) moves first. If the live CPI query does not return 147.36 and 178.46, askamerica's proxy comparison drops out.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` was served (calls.jsonl seq 1) and covers the method. askamerica followed it.
- Expert found a local-news corroboration path (mlive, News Minimalist) for a quoted official's figure that askamerica did not try. A web-method point, not a warehouse one. The recipe can say: when only the syndicated copy states a figure, search for the original local story before grading "unsupported".
- Warehouse method: there is no fire-apparatus price series. The proxy `econ.new_vehicles_cpi` is reasonable only when labelled as a proxy; a PPI search returned nothing. No new warehouse recipe is warranted.
- askamerica is #1, so no cause classification is needed beyond the note above.

Proposed resolution: d — askamerica ranked first; the only gap (a missed mlive corroboration) is a minor web-search habit already covered by `fact-check-a-news-article`.

## Corpus gaps stated

- "The catalog has no fire-apparatus price series (search 'fire apparatus price index producer price fire truck' returned none, 'apparatus' unmatched)" (Ann Arbor $2.4M claim, graded unsupported).
- "Warehouse check: the catalog has no fire-apparatus price series. I ran econ.new_vehicles_cpi (CPI new vehicles) as a proxy."
- "Company filings and a marketing claim; no table in the catalog and no independent copy found" (Terex $4.5B backlog, Pierce $150M, San Diego $118M deficit, 1,300 hours).
- "Not read: the hearing testimony and the Hawley and Warren actions. Those items were not graded."
