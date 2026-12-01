# Judge — news q9, Miami Herald (via Yahoo) "FEMA unlocks aid for South Florida homeowners" (2026-11-29), 2026-12-01

**Question/claim:** Fact-check the Herald piece: FEMA declared the Nov. 16-onward Florida flooding a major disaster, with individual assistance for Broward and Brevard and public assistance for eight counties; about 80% of Floridians lack flood insurance; a congressional report puts average individual assistance grants under $5,000; Trump approved the "emergency declaration" six days after DeSantis's request, unusually fast per an AP analysis. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 2 |
| DR-4957-FL, counties | verified (FEMA) | verified (live OpenFEMA API) | verified (OpenFEMA) |
| "Six days" | not found; one outlet suggests ~3 | partially false: requested 11/23, declared 11/26 = 3 days | contradicted: 3 days |
| "Emergency declaration" | flagged as major disaster | partially false (lede itself says major disaster) | mislabeled |
| Average grant < $5,000 | not found | true: CRS IF13127, $3,446 | consistent with CRS $3,446 |
| 80% uninsured | not found | mostly true as the Herald's own estimate; no federal series | no source found |
| DR-4956-FL context | mentioned | quantified: requested Nov 9, declared Nov 24 (15 days), already covered Brevard IA | mentioned |
| "Unusually fast" | rests on unnamed AP | mostly true; FEMA intervals 3 vs 15 days | AP analysis not found |
| Visual | none | report.html | agent-report.html, agent-dashboard.png |

## Verification

The warehouse could not grade the central claim: I queried `disasters.disaster_declarations` on the engine-dev stack and its latest 2026 declaration date is 2026-09-25, so neither DR-4956 nor DR-4957 is loaded (askamerica's report says the table stops at 2026-04-23; my query says September, so its figure is off, but the conclusion that the November declarations are missing holds). Askamerica routed around this to the live OpenFEMA API, as did expert. Both reach the same three-day interval and the same CRS figure. Askamerica's added value is putting the two Florida declarations' request-to-declaration intervals side by side (3 vs 15 days), which tests the "unusually fast" framing with FEMA's own dates.

The 80% uninsured figure would need NFIP policies in force by state against housing units; `disasters.nfip_policies` is currently truncated (tracked in #1661/#1664), so no arm could compute it.

Claim shape: relayed figures are `fidelity` / `author_claims`; no quoted named person makes a factual claim. Compliant.

## Ranking rationale

1. askamerica. Same corrections as expert (3 days, major vs emergency declaration), plus the 15-day DR-4956 comparison and an attributed reading of the 80% figure. Its 1-Pinocchio grade is defensible: the errors are process details, not the aid facts.
2. expert. Same core corrections; its 2-Pinocchio grade weighs the process errors more heavily, which is a judgment call rather than an error.
3. everyman. Verified the declaration and counties but did not establish the three-day interval or the CRS figure.

What would change it: if a Broward-specific request dated Nov. 20 exists (expert raises this), "six days" becomes correct and both askamerica and expert over-penalized it equally.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

Nothing an unaided arm did that askamerica missed. Defect filed: #1799 (`disasters.disaster_declarations` max date 2026-09-25 on R2, about two months behind OpenFEMA). The 80% figure is blocked by the open NFIP policies truncation (#1661), not filed again.
