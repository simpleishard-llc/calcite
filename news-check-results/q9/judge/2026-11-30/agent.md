# Judge — news q9, AP (via ABC News) "United Fidelity Bank seized in biggest US bank failure since 2024" (2026-11-27/28), 2026-11-30

**Question/claim:** Fact-check the AP story: the OCC closed United Fidelity Bank, fsb (Evansville, IN) on Nov 27 citing an "unsafe or unsound condition", FDIC receiver; the largest bank failure in more than two years / since Republic First (~$6B, April 2024); First Citizens takes over deposits and assets; 22 branches in IN, IL, FL, CO and the Virgin Islands reopen by Monday; ~$5.9B assets and $5.4B deposits at Sept 30; deposits insured to $250,000; $1.83B cost to the Deposit Insurance Fund; a First Citizens statement by Frank Holding. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided `agent.md` mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 0 (borderline 1) |
| Closure, receiver, acquirer, branches, $1.83B | confirmed | true (OCC release 2026-106, FDIC release and list) | verified |
| Assets / deposits | $5.4B "disputed" vs CNBC $4.5B (conflates held vs assumed) | true: `banking.institutions` 5,915,451 / 5,369,687 (thousands) | verified; explains $4.5B is what First Citizens assumes |
| "All" deposits and assets | FDIC says "substantially all" | mostly true ("substantially all") | omission: ~$0.9B of deposits not assumed; assets bought at ~$2.6B discount |
| Largest since 2024 | holds narrowly; Republic First ~$6B slightly bigger | mostly true: from `banking.failures`, Republic First $5.87B vs United Fidelity $5.92B, so strictly the largest since 2023 | true by assets (Republic ~$6.0B) |
| Severity | — | cost is ~31% of assets vs ~12% for Republic First | — |
| Holding quote | — | matches NPR's report | in First Citizens' own release |

## Verification

The Republic First comparison turns on which asset figure is used: the warehouse's FDIC failure record gives $5.87B, while FDIC's 2024 press release said about $6 billion as of an earlier date. Askamerica's reading is sourced and defensible; the others' "~$6B" is too. The substantive differentiator is expert's account of the deal terms: First Citizens assumed about $4.5B of $5.4B deposits and bought assets at a ~$2.6B discount, so AP's "takes over deposits and assets" omits a material carve-out. Everyman saw both numbers but read them as a factual dispute. Askamerica noted "substantially all" but did not quantify what was excluded.

The warehouse could not see this failure: `banking.failures` ends 2026-07-17 with 4 of the year's 7 failures (verified live through the connector; filed govdata-ops #1728).

Shape: first pass all `author_claims` (non-compliant); after a resume, 6 `subject_claims` (OCC, FDIC, Frank Holding/First Citizens), 1 `fidelity`, 2 `author_claims`. Compliant on the final file.

## Ranking rationale

1. expert. Every core fact verified, the quote traced to First Citizens' own release, and the one material omission in the story identified with numbers.
2. askamerica. Primary releases plus warehouse figures for size and a severity ratio nobody else computed, but missed the deposit carve-out. Close behind expert.
3. everyman. Same facts, but misread the deposit figures as a dispute.

What would change it: if the deposit carve-out is judged context rather than a material omission, askamerica's warehouse-sourced size comparison would put it first.

## Severity invariant

No flag: askamerica ranks above everyman.

## Resolution

askamerica lost to expert on reading the acquirer's terms, not on data or a product guardrail; this is the first instance of the pattern, and one instance below expert does not meet the bar for a recipe. No recipe or McpServer change. The data shortfall it hit is filed as govdata-ops #1728 (`type:defect`, `kind:gap`, `schema:banking`, `status:open`).
