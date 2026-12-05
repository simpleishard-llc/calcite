# Judge — news q8, Wisconsin Examiner "New report says Wisconsin is in historically strong position but suggests caution for next budget" (2026-12-03), 2026-12-05

**Claim:** The Examiner on the Wisconsin Policy Forum (WPF) report:
- a $4.18B projected 2026-27 ending balance and an about $2.1B rainy day fund, about 9% of spending against a 13% national median (NASBO);
- a record $7B surplus in 2023, originating from COVID aid;
- agency requests of $4.2B (18.1%) for FY28 and about $1.7B (6%) for FY29;
- Medicaid needs $1.8B and DCF requests $691.8M;
- ending tax on tips and overtime would cost about $430M;
- incoming leadership.

Grade on the 0-4 Pinocchio scale.

Rank: [expert, everyman, askamerica]

**SEVERITY: askamerica ranks below everyman.** askamerica is everyman plus the connector, so this is a product defect, not a fair result. See Resolution.

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. The askamerica answer judged here is the rerun on today's 511 fix. The first run is kept at `~/askamerica-daily/q8-askamerica-prefix-1205/`. Neither everyman's nor expert's answer mentions askamerica.

## Answers in brief

| | everyman | askamerica (rerun) | expert |
|---|---|---|---|
| Grade | 1 | 0 | 0 |
| WPF report read | yes, via client WebFetch | no: engine web_fetch HTTP 511, client fetch not tried | via WPF page and secondary summaries |
| $4.18B / $2.1B | true (WPF) | true (DOA report $4,177.5M; DOA release $2.07B) | true (DOA gross balance, excludes rainy day fund) |
| 9% vs 13.1% median | true | true (NASBO table, computed 9.1%) | true |
| $7B 2023 record | WPF $7.1B | true, about $7.1B (DOA via WPR) | true, $7.07B (DOA) |
| Agency requests 18.1% / 6% | true | true (DOA Table 1) | true |
| Medicaid $1.8B, DCF $691.8M | true (WPF) | **unsupported** | true (WPF; $443.9M of the DCF sum replaces federal funds) |
| Tips/overtime $430M | true, $429.8M (WPF) | **unsupported** | true, $429.8M |
| Context | agency requests double-count at least $1.28B a year; "historically strong" may be a paraphrase | gross balance assumes full spending; LFB's earlier $2.37B; requests are not funded spending | total reserves 23.7% vs a 21.9% median (above, not below); double-count; "unthinkable" quote refers to total reserves |
| Visual | none | report.html | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. expert.** It confirmed every figure from DOA, NASBO and the WPF report summaries. It added the context that changes the reading most: Wisconsin's total reserves are above the national median even though the rainy day fund alone is below it. It also caught the double-count in the agency requests and the misapplied "unthinkable" quote.

**2. everyman.** It read the WPF report itself through WebFetch and matched every figure in the article, Medicaid, DCF and the $429.8M tips cost among them. Its context points (double-count, paraphrased quote, fund balance vs surplus) are correct.

**3. askamerica.** It did strong primary-source work on the DOA figures and NASBO, and its framing notes on the gross balance are useful. But it graded three of the article's figures "unsupported" because it never read the report the article is about: Medicaid $1.8B, DCF $691.8M and tips/overtime $430M. Both unaided arms read that report with the client's WebFetch and found all three. Those are three wrong-direction grades on a short piece, against a strictly weaker arm that got them right.

## Rating-shape check

Both runs used `author_claims` for every figure, with the WPF characterisation as an extra `fidelity` audit, which is correct. report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

The warehouse has no state general fund balance or rainy day fund table. No existing issue (searched "rainy day fund", "general fund balance", "NASBO"). Filed **#1976** (type:sourcing, kind:gap, schema:fiscal, status:open), verified open. The first askamerica run also called `report_issue`. Check later for an auto-filed duplicate and close it against #1976.

## Resolution (exactly one) and outcome

**Cause.** The engine's web_fetch got HTTP 511 from wispolicyforum.org. `isAccessBlockStatus` covered only 401/403/429/451, so neither the "retry with the client's own fetch" instruction nor the refused-fetch guidance applied.

**Change (McpServer.java):**
- added 511 to `isAccessBlockStatus`;
- added 511 to the client-fetch retry instruction;
- extended `WebFetchBlockedStatusTest` (2/2 pass).

Rebuilt, verified by content, ran the smoke test (OK), and installed to engine-dev with backup `.bak-2026-12-05-http511-blocked`. A live probe confirmed the new refused-fetch message for the WPF URL.

**Outcome: NOT confirmed.** The rerun received the refused-fetch message. That message says "do not substitute a summarizing fetch tool's paraphrase", which contradicts the server instruction to retry with the client's own fetch. The agent followed the message, did not use WebFetch, and graded one more claim unsupported than the first run did.

The contradiction is filed as a defect: **#1978** (type:defect, kind:core, status:open). The 511 change itself is correct and stays.
