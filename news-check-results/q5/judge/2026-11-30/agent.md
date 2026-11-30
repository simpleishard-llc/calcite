# Judge — news q5, Common Dreams (via ScheerPost) "'Numbers Continue to Climb': Food Banks See Demand Surge on Thanksgiving Amid Trump SNAP Cuts" (2026-11-27), 2026-11-30

**Question/claim:** Fact-check the piece: about 5.5 million people have lost SNAP since summer 2025; USDA's proposed rule would cut 6.3 million people by FY2029 and threaten ~1.7-1.8 million children's free school meals; Groundwork Collaborative's 11% rise in Thanksgiving staples vs the Farm Bureau's $58.63 (+6%) dinner, diesel prices tied to "the war in Iran"; Tarrant Area Food Bank 4,000 vs 5,400+ families; Feeding America's Linda Nageotte (25% more people than pre-pandemic, nine SNAP meals per food-bank meal); Central Texas Food Bank's Mark Jackson ("worst in 16 years", 1 in 4 kids); Rep. Jim Himes's statement. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided `agent.md` mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 1 |
| 5.5M lost SNAP | not checked | mostly true: warehouse persons participating 41.60M (Jul 2025) to 36.11M (Jul 2026), -5.49M; a net caseload decline, not removals by the law | consistent with USDA 5.3M (Jun) and CBPP 5.7M (Aug) |
| 6.3M rule projection | verified | true (USDA analysis via Reuters) | verified (17.6% of participants) |
| School meals | 1.78M; ~97% could still apply | mostly true (WaPo 1.7M; FRAC nuance) | not discussed |
| Groundwork 11% | not checked | relayed accurately (Groundwork's 2026 "staples up 11%" page); BLS food at home ~1.8% y/y | unconfirmed; found only a 2025 9.8% report |
| Nageotte quotes | not checked | verbatim in NPR transcript | 25% unsourced |
| Tarrant 5,400 | not confirmed | matches CBS | plausible (5,417, year unclear) |
| Mark Jackson | not checked | "worst in 16 years" unsupported outside Common Dreams | 16 years real; 1 in 4 was a summer figure |
| Iran/diesel | not confirmed | Farm Bureau cites diesel but not Iran | not confirmed |

## Verification

Askamerica's 5.49M drop is a warehouse computation and is the only arm to test the central number directly against participation data; its caveat (net decline from all causes) is the right one. On Groundwork, askamerica cites a Groundwork page whose URL is "thanksgiving-staples-up-11-as-soaring-prices-gobble-up-paychecks", which supports its reading over expert's "only a 2025 9.8% report"; on Nageotte, askamerica cites the NPR transcript URL, while expert found no source. Expert's point that "1 in 4 kids" was a summer figure is a catch askamerica did not make.

Shape: Mark Jackson and Rep. Himes are `subject_claims` with speakers; relayed figures are `fidelity`; framing `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Tested the central claim against SNAP participation data, sourced the Nageotte quotes and the 11% figure, and pinned the price-framing gap with BLS food-at-home inflation.
2. expert. Good corroboration of the 5.5M from USDA/CBPP and the summer-figure catch, but missed two sources askamerica found.
3. everyman. Several central claims left unchecked.

## Severity invariant

No flag.

## Recipe check and gap

Nothing to teach: the only unaided-arm catch (seasonal "1 in 4") is ordinary web reading, not a warehouse method. No gap: the unsupported quote and Himes's opinion are not data gaps.
