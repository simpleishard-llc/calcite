# Judge — news q4 cnbc-household-net-worth-lost-1t-q3-main-street-squeezed, 2026-12-16

**Question/claim:** Fact-check the CNBC article of 2026-12-15 (https://www.cnbc.com/2026/12/15/us-economic-growth-wages-small-business.html): extract claims and quotes, verify against primary sources, grade 0-4 Pinocchios, flag misleading framing.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. grep for "askamerica" in the everyman and expert agent.md files found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search snippets only | Warehouse (gdp_statistics, national_accounts T11000, fred_indicators, employment_statistics, wage_growth) plus Fed Z.1, NFIB PDF, NAR, Clarify pages | Web: BEA, BLS, Fed Z.1, NFIB, Clarify, FOMC |
| Article text | Summary only (fetch gave a summary) | Fetched directly via connector | Summary only |
| Vintage | Q3 2026 second est.; Nov NFIB | Same, plus data through 2026-12-11 | Same |
| Headline figures | GDP 4.3%, NFIB 95.2, Fed 12-0 | GDP 4.3, labor share 49.58%, claims 181k, net worth -$1.3T to $196.3T, NFIB 95.2, S&P +3.2%, wages 3.0% vs CPI 3.7% | GDP 4.3, labor share 53.0% BLS, claims 181k, net worth -$1.3T, NFIB 95.2, Fed +25bp |
| Pinocchio grade | 1 (provisional) | 0 | 1 |
| Claims graded | 3 verified, 7 listed unchecked (10 rows) | 13 in claims.json (engine report says 11 graded); 6 listed not graded | 9 verified or partly, 4 not checked or not checkable |
| Central claim verdict (GDP 4.3%) | Supported, with caveat (second est.) | True | Verified, with caveat (second est.) |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

- Central claim. BEA's second estimate (released 2026-11-25) shows real GDP +4.3% in Q3 2026, up from 3.4% advance; third estimate due Dec 23 (BEA release page found by web search). All three arms agree and are correct. everyman and expert add the revision caveat; askamerica checked the warehouse value (4.3, 2026Q3) but did not state the caveat in agent.md.
- Net worth (the item label's claim). askamerica and expert both give Fed Z.1: -$1.3T to $196.3T, equities -$1.0T. Consistent. everyman did not check it.
- NFIB 95.2, lowest since Oct 2024: all three agree.
- Fed unanimous hike Dec 9: askamerica 12-0 via news; everyman 12-0 via the Fed release (per its text); expert says +25bp "to 4-4.25%". The rate range is not confirmed by the other arms; everyman states it was not confirmed. Open item, minor.
- Labor share: askamerica used compensation/GDI from T11000 (49.58%, lowest in table) and said it did not test the BLS measure. expert cites BLS 53.0% preliminary (52.7% in one secondary report). Both support "record low"; the measures differ. everyman: not confirmed.
- Jobless claims: askamerica 181k with series low 162k in Nov 1968 (warehouse); expert 181k, lowest since 1969, holiday-distorted. Consistent.
- Wages vs inflation: askamerica found wages ahead of CPI in Jan-Mar and behind from April (3.0% vs 3.7% in Nov), graded "mostly true". expert: not checked. everyman: not mentioned as a claim.
- S&P +3%: askamerica 7066 vs 6845.5 = +3.2% from fred_indicators. Others did not check.
- askamerica engine rating versus agent.md: report.html shows "Honesty 98/100 — honest, Bias 0/100 ... 11 claims graded, 0 not gradable, 1 fell short". agent.md says 0 Pinocchios. No mismatch. Minor count difference: claims.json lists 13 entries, the report says 11 graded; the extra two may be Source Audit rows (fidelity group). Not a defect in the verdict.
- Penalties. everyman graded a provisional 1 Pinocchio while leaving 7 of 10 claims unchecked, so the grade rests on three claims; it labeled this provisional. expert labeled unverified items honestly. askamerica left quotes ungraded for lack of primary transcripts, which is calibrated. askamerica's Fed vote and NAR checks rest on news and search summaries and are labeled so. Open item for the orchestrator: warehouse values (49.58%, 7066.17, wage and CPI series) need a live query to confirm; the SQL is in claims.json.

## Ranking rationale

1. askamerica. Highest coverage with evidence per claim (13 claims, most with warehouse SQL or a fetched primary page). Central verdict correct. Read the article text directly, which the others could not. Calibrated "not graded" list. Gaps: no revision caveat on GDP in agent.md, labor share measure differs from BLS (disclosed).
2. expert. Correct central verdict with the revision caveat. Good primary-source detail (BLS labor share, FOMC, Business Roundtable). Quotes partly verified. Left home sales, S&P and wages unchecked, and rate range 4-4.25% is unconfirmed. Worked from a summary, not the article text.
3. everyman. Correct on three claims and honest, but 7 of 10 claims not checked and the Z.1 and S&P claims were not reached. Thinnest coverage.

What would change the ranking: if the live query showed the warehouse labor share, S&P or wage figures were wrong, expert would move to first. If expert's 4-4.25% range is wrong, expert drops toward everyman.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica served recipe `fact-check-a-news-article` (and `surface-known-dissent-on-contested-claims`) and followed it; the pattern worked.
- expert found the BLS labor share (53.0%, series since 1947) and the FOMC press conference; askamerica used a GDI-based proxy from national_accounts T11000. A broadened `fact-check-a-news-article` note could point to the BLS nonfarm-business labor share series if the warehouse carries it (check econ schema); otherwise it is a data gap to log.
- askamerica hit two SQL errors from guessing columns (line_number on gdp_statistics, date on employment_statistics) and recovered with describe_table. Minor.
- askamerica is #1, so no cause classification is required.

Proposed resolution: d — askamerica ranked first; only a possible BLS labor-share series check remains as a low-priority item.

## Corpus gaps stated

- "I did not test BLS's nonfarm-business labor share." (labor share graded on compensation/GDI instead)
- "October 2025 is missing from the table." (employment_statistics)
- "I did not test the Iran-war cause." (wage claim)
- Not graded: "The attributed quotes from Warsh, Vance, Long, Grooms and Dunkelberg. I did not find their exact wording in primary transcripts." and "The Ipsos 'one in four' figure, the AAA travel forecast, the length of the bull market, and the Iran-war cause."
- Fed vote: "confirmed through news outlets rather than the Fed's statement."
- NAR: "This is from search summaries."
