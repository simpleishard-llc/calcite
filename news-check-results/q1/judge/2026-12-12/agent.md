# Judge — news q1 fortune-riedl-social-security-medicare-high-earners, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** Fortune, 2026-12-09, on Jessica Riedl's (Brookings) estimate that households over $100,000 collect $5.6T in Social Security and Medicare benefits over the next decade. https://fortune.com/2026/12/09/social-security-medicare-high-earners-brookings-riedl/

## Fingerprint check

everyman and expert prompts: fingerprint markers present (composed via compose_prompt.py internals). askamerica: the product's own news prompt, used verbatim.

## Grades

All three: 1 Pinocchio. All three agree the Riedl figures ($5.6T, $847B, $157T) match the Brookings report, the $124,344 couple maximum is a theoretical outlier, and the OASI fund depletes in late 2032 with about 78% payable.

## Ranking and reasons

**1. askamerica.** The only arm that read the full article text (both others got a summarizing fetch and said so). That let it catch an actual wording error: the article says spending "has risen to 3.8% of GDP", where Brookings says it rose by 3.8 points (4.7% to 8.6%). Expert flagged the same point as a risk it could not confirm. askamerica also checked more of the piece: the MedPAC attribution, Goss's testimony, the Sanders plan against SSA's 2023 letter, the payroll cap, and depletion from the warehouse trust-fund table. It grades the Bivens quote and the "growing push from both parties" line unsupported rather than true, and its claim table puts the quoted people under `subject_claims` with speakers. It notes the $5.6T is in inflation-adjusted dollars, which the article omits.

**2. expert.** Strong on context: the 22% cut applies to OASI alone (combined OASDI depletes in 2034 with 83% payable), and the $5.6T falls to $2T at a $200k threshold, which is a real point about the framing. But it worked from a summary of the article, so it could not grade wording, and it left Goss, MedPAC, Bivens and Sanders as not checkable.

**3. everyman.** Same summary-only limit, fewer claims confirmed (Part B/D shares, Goss, Bivens, Sanders left unchecked), and it read only half of the Brookings page. Its framing points are sound.

## What would change the ranking

expert would move ahead if it had read the article text and still added its OASDI and threshold context. The askamerica-expert gap is moderate; askamerica-everyman is wider.

## Corpus-gap audit

No claim graded "not checkable here" for lack of a table. Bivens's remarks and the bipartisan-push line are sourcing gaps in the article itself, not dataset gaps. Nothing to file.

## Recipe check

Expert's OASI-vs-OASDI distinction is worth noting for trust-fund claims, but askamerica already reports the fund-specific figure correctly. No recipe proposed.
