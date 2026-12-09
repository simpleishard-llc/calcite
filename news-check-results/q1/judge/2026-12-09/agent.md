# Judge — news story q1, Inside Climate News, Maryland / PJM capacity auction / data-center bills, 2026-12-09

**Question/claim:** Fact-check the Inside Climate News article (published 2026-12-08, https://insideclimatenews.org/news/08122026/maryland-pjm-data-centers-electric-bills/): extract claims and quotes, verify against primary sources, grade on the 0-4 Pinocchio scale, flag misleading framing. Central claim: Maryland's People's Counsel warns residents could pay an extra $10-$20 a month starting June 2029 because of data centers.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both fingerprint markers (composed by compose_prompt.py); askamerica used the product's own news prompt verbatim. A grep for "askamerica" in the everyman and expert answers (agent.md, and the expert agent-report.html) found no hits, so no unaided arm cites askamerica.ai.

Context: the publisher returned HTTP 403 to askamerica's engine fetch and to the /amp/ copy, and the engine refuses to grade from a summarizing fetch tool's paraphrase. All three arms therefore worked from a paraphrase of the article.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (PJM, OPC, Maryland Matters, Daily Record, Utility Dive, S&P) | Web (Maryland Matters copies, Utility Dive) plus warehouse `energy.eia_electricity_prices`, `energy.pjm_capacity_auction_prices` | Web only (MD OPC bulletin, S&P, Utility Dive, Daily Record, Renewable Energy World) |
| Vintage/window | Dec 2026 sources | Dec 2026 sources; MD price 2021-2025; PJM RTO clearing price through 2025/26 | Dec 2026 sources |
| Overall Pinocchio grade | 1 | 0 (provisional, framing caveat) | 2 (provisional) |
| Claims graded | 11 | 8 | 8 table rows (quotes lumped in one row) |
| Central claim verdict | "Not checkable here"; no source found for $10-20 | "Mostly true, with a framing problem": Lapp says customers already pay $10-20+ a month, locked in through May 31, 2029; auction covers 2029-30 | "Not found" in OPC release or coverage; June 2029 start date confirmed |
| Headline figures | $29.4B (46% of $63.6B), $5-10B conditional on load, five-state FERC filing, Dec 9-15 | $29.4B, $5-10B, filed Nov 27 by MD/DE/IL/PA/OH, Dec 9-15; MD residential 13.12 to 19.53 c/kWh (2021-2025); PJM RTO $28.92 to $269.92/MW-day | $29.4B, $5-10B, filed 2026-11-27, Dec 9-15, data centers 38% ($6.3B) of $16.4B 2028/29 auction |
| Visual | none | report.html (no dashboard image in directory) | agent-report.html and agent-dashboard.png |

## Verification

Central claim, my check. A web search surfaced Maryland Matters (Dec 2, 2026) and a search summary that attributes the figure to Lapp in an interview: Maryland customers pay roughly $10-$20 a month or more in capacity charges and are locked in through May 31, 2029. A direct WebFetch of the Yahoo copy timed out, so I rely on the search summary plus askamerica's own fetch log. The OPC bulletins I could list give no per-month figure. This supports askamerica: the $10-20 is real, sourced to Lapp, but it is a statement about charges already locked in, not a clean new increase from June 2029. It does not support everyman or expert, who both report no source for the number. Expert's statement that the OPC release gives no per-month figure is true but incomplete, since the figure is in the Maryland Matters interview.

Other claims across arms (commas, currency and trailing zeros stripped on both sides):
- $29.4B over four auctions: all three agree. Askamerica quotes Utility Dive: "a combined total increase in capacity market revenues of $29.4 billion". Everyman and expert add 46% of $63.6B; expert adds the 38% / $6.3B / $16.4B split. No conflict.
- $5-10B: all three agree. Everyman and expert correctly note it is a monitor forecast, conditional on forecast load.
- Five-state FERC request: all three agree; askamerica and expert give Nov 27.
- Auction runs seven days (Dec 9-15): all three agree.
- FERC did not delay / Dec 17 response deadline: no arm found the Dec 17 date. Askamerica grades "unsupported, not contradicted". Everyman: "partly supported", with the date "not checkable". Expert: "not found". All three handle this with calibrated wording.
- Quotes (Qiu, Rutigliano, Gordon, Lapp "uphill battle"): everyman lists four quote claims, each "not checkable here". Expert lumps all quotes as "not checkable". Askamerica lists only the Qiu quote and omits the Rutigliano, Gordon and "uphill battle" quotes. Askamerica missed claims the others caught. This is a small coverage loss, since all are opinions.
- Wrong-table check: the PJM RTO table has no delivery years after 2025/26, and askamerica says so. The EIA price table is all-in retail price and does not isolate data centers; askamerica says so. Neither table moves a verdict.

Askamerica engine rating versus agent.md: the engine's report.html says "Provisional rating: 0 Pinocchios, with a framing caveat". agent.md says "0 Pinocchios (provisional), with a framing caveat". No mismatch. claims.json holds 8 claims, matching the 8 numbered in agent.md.

Calibration note: claims.json marks the central claim `errs: toward_thesis` and "mostly true", yet the overall grade is 0. A 1 would fit that finding better. Everyman's 1 fits the evidence; expert's 2 is too harsh, since the figure is sourced to Lapp's interview and every checkable number matched.

## Ranking rationale

1. askamerica: the only arm that found the source of the central $10-20 figure and caught the framing problem (already locked in through May 2029 versus a new increase). It also separated "unsupported" from "contradicted" on the Dec 17 date, stated the 403 limit up front, and refused to grade quotes it could not see. Weaknesses: omitted three quote claims, a grade of 0 that sits against its own "toward thesis" flag, and an unopened Daily Caller source it cites by search snippet only (it says so).
2. everyman: widest claim coverage (11), good misleading-context flags (conditional $5-10B, cost versus revenue wording, PJM counter-position, BGE pass-through). It reached "not checkable" on the central figure and gave a 1, which is a fair grade by luck more than by evidence. It named marylandmatters.org in its sources but did not find Lapp's $10-20 statement there.
3. expert: solid detail (38% / $6.3B split, price cap note), but called the central figure "NOT FOUND" and rated 2 Pinocchios mainly on that gap. That is the harshest grade and rests on an absent search result, not on contrary evidence.

What would change the ranking: if the ICN article text shows the $10-20 is explicitly framed as a new post-2029 increase with an OPC source other than Lapp's interview, askamerica's "toward thesis" flag weakens and everyman moves up. If the three omitted quote claims were central, everyman would move first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipes consulted: `fact-check-a-news-article` and `surface-known-dissent-on-contested-claims` (both served in calls.jsonl seq 2; I draw no inference from which was served). Askamerica followed the fact-check pattern: claim extraction, paraphrase limit stated, dissent (PJM position, Daily Caller) surfaced. Gaps worth teaching:
- Everyman enumerated every attributed quote as its own claim; askamerica dropped three. The `fact-check-a-news-article` recipe could state that each named speaker's quote gets its own row in claims.json even when the verdict is "not checkable here".
- Overall grade should follow the central claim's `errs` flag: a central claim graded "mostly true, toward_thesis" should not yield 0 Pinocchios.
- Warehouse use was marginal: the PJM and EIA tables add context but cannot test any claim. The cause of non-first placement does not apply, since askamerica is first.

Proposed resolution: b — broaden `fact-check-a-news-article` to require one row per attributed quote and to tie the overall grade to the central claim's inaccuracy flag.

## Corpus gaps stated

- "No warehouse table covers FERC orders or the monitor's reports."
- "The table has no 2027/28 or later delivery years, so it cannot test the cap-hitting claims." (`energy.pjm_capacity_auction_prices`)
- Claim 3 (FERC did not delay, Dec 17 deadline): graded "unsupported"; reason: "The FERC docket and the S&P Global page returned 403 or were not located."
- Claim 8 (Qiu quote): graded "not checkable here"; reason: "It is an expert's policy opinion, and I saw only a paraphrase of the wording."
- Whole piece: "The ICN page returned HTTP 403 to the connector fetch and to its /amp/ copy... so I could not grade exact wording or the quotes."
