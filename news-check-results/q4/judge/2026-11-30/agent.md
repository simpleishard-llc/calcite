# Judge — news q4, Contagion Live "Measles Update: November 27, 2026", 2026-11-30

**Question/claim:** Fact-check the weekly measles update: 6,039 confirmed 2026 cases as of Nov 24, up 201 (3.4%) from 5,838; 9 CDC-reported deaths, up from 6; 2.6 times 2025's 2,289 cases; 97% outbreak-associated; prior-snapshot 591 hospitalizations and 96% unvaccinated; MMR effectiveness 97%/93%; kindergarten MMR coverage 95.2% (2019-20) to 92.4% (2025-26), ~280,000 children; PAHO's Nov 17 withdrawal of US elimination status, with Canada, Bolivia and Mexico. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided `agent.md` mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 0 |
| CDC case/death/outbreak figures | match CDC page | match CDC page (read directly) | match CDC page |
| Prior-week 5,838 / +201 | +201 not checkable | from Contagion's Nov 20 update; "about half the prior week's gain" loose (3.4 vs 7.9) | checks out |
| 591 hospitalizations / 96% unvaccinated | not discussed | flagged as CDC's previous snapshot (5,412 cases), disclosed by the article | not checkable (tables blank) |
| Kindergarten MMR | verified via press; "at risk" is the author's word | matches CDC verbatim | via CIDRAP/Axios |
| Deaths | flags CDC 9 vs state-reported 10+ | notes the article itself discloses states counted 10 | notes the disclosure |
| PAHO | confirmed | press reports only | press reports only |
| Warehouse | n/a | `health.cdc_nndss_weekly` returned no usable 2026 national row (`low_coverage:high` diagnostic); graded from CDC's page | n/a |

## Verification

All three read the same CDC page and agree on the headline numbers. Askamerica alone recomputed the week-over-week comparison and caught that "about half" is loose (0.43), and alone traced the hospitalization/unvaccinated figures to CDC's previous snapshot. Its claim that NNDSS data "ends around September 2026" rests on two queries, one of which carried a `low_coverage:high` diagnostic; I did not verify it live and did not file it (see below).

Shape: relayed CDC/PAHO figures are grouped `fidelity`, framing `author_claims`; there are no named third-party speakers in the piece. Compliant.

## Ranking rationale

1. askamerica. Covered every claim, read CDC's own statements for MMR and effectiveness, and was the most precise on the week-over-week math and the stale snapshot.
2. expert. Same grade and nearly the same coverage, but MMR via secondary sources and left the prior-snapshot items not checkable. Very close to askamerica.
3. everyman. Correct but left the weekly change not checkable and graded a fully sourced piece at 1.

## Severity invariant

No flag.

## Recipe check and gap

Nothing new to teach. Not filed: the `health.cdc_nndss_weekly` freshness observation needs a live check before it can be called a defect; the earlier sourcing gap (#662, NNDSS and SchoolVaxView) is already resolved.
