# Judge — news q5, Deseret News "Utah population growth slows; Utah County added most new residents", 2026-12-14

**Question/claim:** Fact-check the Deseret News article (2026-12-10) on Utah's slowing growth and Utah County's share. Grade it on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. I grepped the everyman and expert answers (agent.md and the expert report) for "askamerica". No hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Gardner release via utahbusiness.com, KSL; did not open UPC tables | UPC Dec 2026 brief (read in full), Gardner release, Nov 2025 Deseret article, census.pep_components_of_change | Gardner release, KSL, Gardner projections page |
| Vintage | July 2026 | July 2026 (UPC); PEP only to July 2025 | July 2026 |
| Headline figures | 3,586,360; +35,260; Utah Co +13,311 (38%); SLC +4,183 | Same, plus year-by-year rate series, Utah Co 76/24 split, Washington 4,691 | Same; Washington 4,691; SLC net migration -2,188 |
| Pinocchio grade | 1 | 1 | 2 |
| Claims graded | 12 rows | 16 in claims.json (14 author/fidelity, 2 quotes) | about 8 items, prose |
| Central claim verdict | Verified for endpoints; "fifth straight" not confirmed | True (fifth straight slowdown, Utah Co ~38%) | Core figures verified |
| Salt Lake "lost residents" | "Misleading as summarized"; could not see exact wording | Partially false, flagged twice-stated error | False |
| Wasatch listed as shrinking | Missed | False; fifth shrinking county is Wayne (-11) | Caught |
| Visual | none | report.html plus dashboard.png | agent-report.html plus dashboard.png |

## Verification

Central claim (growth slowed a fifth straight year; Utah County added the most, 13,311, about 38%). I fetched the Gardner release on utahbusiness.com. It gives 3,586,360 residents, +35,260, 1.0% growth versus 1.3% in 2025, Utah County +13,311 (nearly 38%), Salt Lake County +4,183, net migration 9,533, and five counties that lost population: Daggett, Emery, Garfield, Uintah, Wayne. This supports all three arms on the central figures.

Key disputed items:
- Salt Lake County "lost more residents than it gained": release shows +4,183. Net migration alone was negative. askamerica and expert call it false or partially false. everyman hedged because it could not see the article text. Primary source supports askamerica and expert.
- Wasatch listed among shrinking counties: the release lists Wayne, not Wasatch. askamerica and expert caught it. everyman missed it and stated "The five that lost are Daggett, Emery, Garfield, Uintah and Wayne" without comparing to the article's list.
- "Fifth straight year": askamerica found the UPC series (1.76, 1.73, 1.65, 1.46, 1.26, 0.99). everyman could not confirm it. expert did not address it.
- "Net migration drove most growth over the previous four years": askamerica used UPC natural-change shares 41/40/43/48% for 2021-2024 (so migration was the majority) and cross-checked Census PEP. everyman cited 2024 and 2025 shares and called the claim doubtful, using 2025, which is outside the four-year span.
- Number match checks: 25,727 and 9,533 (73%/27%) agree across all three; Wasatch 2.77% and Iron 2.76% agree across all three.

askamerica claims.json versus report.html: report.html states "Rating: 1 Pinocchio" and agent.md states 1 Pinocchio. No mismatch. The claims.json verdict mix (two false or partially false claims, one of them marked toward thesis, two mostly true, rest true) fits a 1 Pinocchio grade. A 2 Pinocchio grade (expert) is also defensible given one misleading framing of the largest county. This is a calibration difference, not an error.

Not checkable: Dean and Bateman interview quotes. askamerica and expert both say this; everyman marks the same quotes not checkable or partly verified. Calibrated use in all three arms. Open item for the orchestrator: askamerica's claim that the 2025 Census PEP net migration for Utah is 10,844 versus the UPC 19,329 needs a live query to confirm; it does not change the ranking.

## Ranking rationale

1. askamerica. Read the primary UPC brief in full. Caught both factual errors (Salt Lake, Wasatch) with exact figures. Confirmed the "fifth straight" claim with a year-by-year series. Added a warehouse cross-check (Census PEP) and disclosed that the warehouse ends at July 2025. Graded the most claims and kept "not checkable" to interview quotes. Report and dashboard delivered.
2. expert. Caught both errors, graded 2 Pinocchios, sound sourcing from the release and KSL. Did not read the UPC tables, graded fewer claims, and did not test the "fifth straight" or "four years" claims.
3. everyman. Verified the headline numbers, but missed the Wasatch error and could not resolve the Salt Lake wording. It did not open the primary tables, and it graded the "prior four years" claim doubtful on a year outside the span.

What would change the ranking: if the Census PEP 2025 net migration figure cited by askamerica proves wrong on a live query, its cross-check would be tarnished but the ranking would hold, since its main findings rest on the UPC brief. If expert had verified the series claims it would close the gap.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method askamerica used (read the primary release, grade claim by claim, cross-check with the warehouse). Nothing extra from everyman or expert that askamerica did not reach. askamerica went further than either: it read the UPC PDF and ran the Census PEP series. One note: the warehouse census.pep_components_of_change ends at July 2025, so the 2026 figures rest on the UPC brief. That is a vintage lag, not a defect.

Proposed resolution: d — askamerica ranked first; no actionable cause.

## Corpus gaps stated

- "The warehouse (census.pep_components_of_change) ends at July 2025, so I could not recompute the 2026 figures there. Those rest on the UPC brief."
- "The remarks from Dean and Bateman come from interviews and could not be checked against any published text."
- Census PEP only allowed a one-year check for "Utah County has accounted for the most statewide growth for the past seven years" (graded true from the UPC brief).
