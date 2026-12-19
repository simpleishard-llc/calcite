# Judge — news q5 wolfstreet-money-market-first-decline-since-q2-2022-large-cds-record, 2026-12-18

**Question/claim:** Fact-check Wolf Richter's 2026-12-11 Wolf Street article on money market fund (MMF) and CD balances. Central claim: the roughly $12T in MMFs and CDs is yield-seeking money, not "cash on the sidelines".

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (askamerica-news-desktop, no compose_prompt fingerprint by design); everyman and expert prompts composed by compose_prompt.py today with fingerprints. A grep of the everyman and expert answers (and expert's report) for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Fed Z.1, H.8, FOMC statement, BLS CPI, web | Warehouse (FRED DFF/CPI, Treasury auctions, DFA household MMF) plus direct Z.1, H.8, H.6, NY Fed SOFR | Fed press release only; Z.1, FRED, Treasury failed to load |
| Vintage | Z.1 Q3 2026, H.8 Oct | Z.1 Q3 2026, H.8 Oct (notes Dec 18 benchmark), H.6 Oct | Dec 9 FOMC only |
| Headline figures | MMF -56.2 to 8,385.2; HH -41.6; large CDs NSA +85.6 | Same, plus H.6 small CDs +26.5 to 1,532.5; HH MMF 2.02x since 2022Q1 | Fed 4.00-4.25% only; small CDs "conflict" ($3,045.5B) |
| Overall grade | 1 Pinocchio | 1 Pinocchio | provisional 1 Pinocchio |
| Claims graded | 13 rows | 12 claims (claims.json) | 5 rows, 1 verified |
| Central claim verdict | Framed as opinion; $12T aggregate "loose"; no thesis grade | Mostly true with overreach; sum $12.5T, double counting, intent not shown | Not addressed |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim and key numbers, checked against the Fed Z.1 F.521.s page myself (WebFetch):
- Total MMF Q2 2026 8,441.4 to Q3 8,385.2 = -56.2. Household 5,419.6 to 5,378.0 = -41.6. Both match everyman and askamerica exactly, and the article's "$56B" and "$41B".
- Every earlier quarter I could see (2025Q2 to 2026Q2) was a rise, so a first-decline claim is consistent with the table, though the table does not reach 2022.
- Expert said Z.1 pages returned 404. The page loads, so expert's "not checkable" was a tooling miss, not a data absence.
- Expert's H.6 "small time deposits $3,045.5B" conflict is unreconciled. askamerica read the SA small-denomination series (1,506.0 to 1,532.5, +26.5), which matches the article's $27B and $1.53T. Expert likely read a different line (total time deposits). I did not re-fetch H.6.
- Large CDs: askamerica and everyman both report NSA +85.6 to 2,615.3, matching "+$87B to $2.62T" within revision. askamerica adds that H.8 was benchmarked Dec 18 and SA now reads +103. This supports the article.
- The 6-month yield "well below 4%" claim: askamerica found 26-week auctions at 3.91-4.08% July to Sept 8 and graded it partially false. It is a real catch from the warehouse (fiscal.treasury_auction_results). Everyman and expert missed it. I did not re-query the warehouse; open item: the orchestrator may confirm the auction series.
- "Rates rose in October": askamerica flagged (hikes were in September and December). Others missed it.
- Core services CPI 3.6%: everyman verified 3.58% from BLS via web. askamerica did not test it, saying the warehouse has only all-items CPI. The orchestrator confirms the warehouse has core CPI but no services series (govdata-ops #2211), so this is a real gap; askamerica could also have read BLS on the web and did not.

Which arm the evidence supports: all three land on 1 Pinocchio (expert provisional). askamerica's version is best supported: it matches Z.1 and H.8 and adds two real errors in the article. Everyman's "no material factual error" misses those two.

Central claim: askamerica graded it and flagged the overreach (balance data cannot show intent, $12.5T sum, double counting). Everyman treated it as opinion and noted the loose aggregate, which is fair but less checked. Expert did not touch it.

askamerica engine rating vs agent.md: report.html says "Rating: 1 Pinocchio"; agent.md says 1 Pinocchio. No mismatch. Minor: the agent.md headline calls the article "biased", which no claim row supports.

Penalties: askamerica marked "large CDs nearly doubled since March 2022" unsupported and the "first since Q2 2022" history untested, which is calibrated. Everyman did the same. Expert rated provisional with a stated confidence, calibrated, but five rows is thin coverage.

## Ranking rationale

1. askamerica: correct central verdict, most claims graded with primary data (12), found two real errors the others missed, handled the H.8 benchmark vintage, and rated consistently. Misses: core services CPI not tested.
2. everyman: same correct numbers and rating, independently verified core services CPI and the SEP, but found no article error and gave no verdict on the central thesis beyond "opinion".
3. expert: reached only the Fed decision; Z.1 pages failed, article read via summarizer, and the small-CD "conflict" is a likely misread left open. Calibrated but low coverage.

What would change the ranking: if the warehouse auction series did not show 3.91-4.08% for Q3, askamerica's headline catch would fall and it would tie with everyman. If expert's H.6 figure proved to be the right small-CD series, the article's $1.53T would be wrong and expert would rise.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` was served (calls.jsonl seq 1-2) and covers this pattern. It worked: trend phrases ("well below 4%", "first since") were tested at the article's grain. Two things worth teaching:
- Everyman verified core services CPI from the BLS release on the web; askamerica skipped it after the warehouse lacked a services series. The recipe should say: when a linked-article figure has no warehouse series, read the primary release (BLS) directly rather than leaving it untested. This is a method gap, partly a data gap (#2211).
- Direct Fed Z.1/H.8/H.6 reads worked through web_fetch; a warehouse table for those would help, but the Z.1 F.521.s page is reachable.

askamerica is #1, so the classification is moot for rank; for the one unchecked claim the cause is (a) data gap (no core services CPI series in econ.inflation_metrics) combined with an unused web path.

Proposed resolution: a — add the core services CPI series (SAS/SASLE) to econ.inflation_metrics (govdata-ops #2211), and add a line to the fact-check recipe to fall back to the BLS release when no series exists.

## Corpus gaps stated

- "core-services CPI at 3.6% (the warehouse has only all-items CPI)" — listed under "Not tested". Orchestrator confirms real gap (#2211).
- "the 'first decline since Q2 2022' history for total MMFs" — "could not be tested" (the Z.1 table read starts in 2023).
- Large CDs "nearly doubled since March 2022": UNSUPPORTED — "I did not retrieve H.8 history before 2025, and no warehouse table carries it."
- 6-month T-bill 4.55% this week: "The Treasury API has no December auction rows"; the warehouse auction table ends Oct 13.
- Footnote in the report: "Warehouse lacks Z.1, H.8, H.6 and SOFR; those were read directly."
