# Judge — news q7, HousingWire "New home sales surge in October, but demand signals remain soft" (2026-11-25), 2026-11-30

**Question/claim:** Fact-check HousingWire's read of the October Census/HUD new residential sales release (701k SAAR, +14.2% m/m, +7.5% y/y, median $391k, 470k for sale, 8.0 months' supply, "largest monthly gain since November 2025", "above expectations"), demand signals (NAHB index lowest since April 2012, MBA new-home applications -13.6% y/y, NAR pending sales record low), an inventory/construction link, a 14-builder earnings tally (Toll +2.4%, Hovnanian +0.4%), and quotes from First American's Odeta Kushi, D.R. Horton's Paul Romanowski and Century's Dale Francescon. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided `agent.md` mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 1 |
| Census figures | match release | match release CB26-188 (read in full) and the warehouse | match via secondary reports (release tables unreadable) |
| Statistical significance | ±22.6 / ±23.0 MOE; "surge" overstated | same; supply improvement driven by noisy sales | 90% CI -8.4% to +36.8% |
| September revision | 676k to 614k; vs original, +3.7% only | piece flags revision risk | noted |
| "Largest gain since Nov 2025" | not discussed | true (+16.1% then) | not discussed |
| Construction link | not discussed | partially false: linked story is about August starts | not discussed |
| "Above expectations" | not discussed | unsupported (no consensus found) | not discussed |
| Builder tally | not checkable | unsupported (reporter's own count) | Toll +2.4% doubtful (avg contract ~$1.003M vs $1.010M) |
| Other context | average price -12.1% y/y omitted | — | only the South gained; YTD sales ~-3% |

## Verification

All three agree on every Census figure and on the margin-of-error problem. Each added something the others did not: askamerica the misdirected construction link and the "since Nov 2025" check; expert a numeric reason to doubt Toll's +2.4% and the regional/YTD context; everyman the average-price drop and the revision arithmetic. Askamerica's figures rest on the primary release plus warehouse values; expert's rest on secondary reports.

Shape: Romanowski and Francescon are `subject_claims` with speakers; Census/NAHB relays and framing are `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Primary release read in full and matched against the warehouse; caught a sourcing error in the piece's own link and tested two claims the others skipped.
2. expert. Strong context and the only arm to put a number against a builder claim, but its Census figures are secondhand.
3. everyman. Primary-sourced and sharp on the revision, but fewer claims tested. The three are close.

## Severity invariant

No flag.

## Recipe check and gap

The unaided arms' builder-level checks came from company releases, which the warehouse's `sec` filings could also support; not strong enough on one story to justify a recipe. No gap filed: MBA application and NAR pending-sales indices are proprietary, not missing public datasets.
