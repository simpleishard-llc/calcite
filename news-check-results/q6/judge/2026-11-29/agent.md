# Judge — news q6, Dairy News Today (WSAW rewrite) "Wisconsin dairy herds fall below 5,000 as regenerative farming gains support" (2026-11-23), 2026-11-29

**Question/claim:** Fact-check the article: Wisconsin has fewer than 5,000 dairy herds, a third of its 2005 total; the state loses hundreds of farms a year; the cow population has stayed near 1.2 million; USDA raised regenerative funding to $1 billion and paid $851 million to more than 5,000 farms; ARS expects cover crops to raise yields; farmer Mike Fischer's history; Darin Von Ruden's quote. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Search summaries of USDA and trade press | Article (fetched directly); NRCS release; Vita Plus profile; warehouse `ag.nass_livestock_inventory` | Trade press; DATCP; NRCS |
| Overall grade | 1 | 0 | 1 |
| 4,991 herds (Aug 1, 2026) | supported | true | supported |
| "A third of 2005" | unverified: no 2005 count found | true: NASS Dec 2005 about 15,300 operations, 32.6% | about 15,000 in 2005, about 33% |
| Cows "near 1.2M" | slightly off, about 1.29M | mostly true: 1.235M (2005), 1.265M (Jan 2025) | imprecise: DATCP 1.29M Jan 2026 |
| $851M / 5,000 farms | contracts, not farms | obligated, not paid; contracts not farms | same; NRCS chief gave $860M |
| Quotes and Fischer | not checkable | unsupported; Fischer farm 750 cows in 2018 | not checkable; about 1,000 cows |
| Framing | headline implies link to regenerative funding; consolidation drives decline | same | same |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Askamerica's 2005 baseline comes from the warehouse (NASS milk-cow operations, Dec 2005, about 15,300). 4,991 / 15,300 = 0.326, matching its 32.6%. It disclosed that NASS operations and Wisconsin licensed herds are different counts. Expert's "about 15,000" agrees but cites no source table. Everyman could not find a 2005 figure and left the central claim's second half unverified.

On cows, askamerica's latest warehouse figure is Jan 2025 (1.265M); expert found DATCP's Jan 2026 figure (1.29M). Both say "nearer 1.3M than 1.2M, but stable", so the verdicts agree; the warehouse is one annual release behind.

All three call the headline's implied link between herd decline and regenerative funding unsupported. Askamerica nonetheless rated 0; the two unaided arms rated 1. Given that all three flag the headline framing, 1 is the better calibrated overall grade.

Shape: Fischer and Von Ruden are `subject_claims` with speakers; NRCS/ARS figures are `fidelity`. Compliant. No new corpus gap: licensed-herd counts are a Wisconsin DATCP series, and the NASS series the claim compares against is in the warehouse.

## Ranking rationale

1. askamerica. The only arm that tested the central "third of 2005" claim and the cow trend against a federal series, with the operations-vs-licensed caveat stated; also the obligated-vs-paid and contracts-vs-farms distinctions and a dated source for the Fischer farm. Weak point: 0 rating despite its own framing flag.
2. expert. Same verdicts with a newer cow figure (DATCP Jan 2026) and calibrated grade, but the 2005 baseline is unsourced. Close; grade calibration favours expert, sourcing favours askamerica.
3. everyman. Correct on what it found, but left the central comparison unverified.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Third story today where askamerica's overall grade is a step more lenient than the unaided arms' while its own text flags misleading framing (q1, q5, q6). The rating is engine-computed from claim verdicts, so framing flags that are not attached to a graded claim do not move it. Noted for the end-of-run review; no change on a per-story basis. Askamerica is #1, so no loss resolution applies.
