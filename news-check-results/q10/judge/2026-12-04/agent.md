# Judge — news q10, Breitbart "Analysis: Immigrant Households Receive Over $260 Billion in Welfare Annually" (2026-12-02), 2026-12-04

**Question/claim:** Fact-check Breitbart's relay of a Center for Immigration Studies analysis. The claims: immigrant-headed households received over $260B in welfare in 2024; they averaged about $13,500 against $7,649 for native households (76% more); legal-immigrant households got $13,779 and illegal-immigrant households $12,076; 53% of immigrant households use welfare against 37% of native households, and 61% of illegal-immigrant households do; the foreign-born population is above 50 million; the illegal population is "11 to 22 million"; and over a million green cards are issued a year. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

**Delivery failure, askamerica.** The engine refused `deliver_report`: `preview_report` QC kept counting three linked chart-image URLs as unfetched, because their filenames contain a literal space and `web_fetch` rejects them ("Illegal character in path"). There is no report.html, claims.json or dashboard.png. The askamerica `agent.md` was recovered from the subagent's final message, and is marked as recovered at the top of the file. A Desktop user would still have seen this verdict as the chat reply but would not have gotten the report. Filed as govdata-ops #1937 (type:defect, kind:core). It is judged on content below, with the failure noted rather than folded into the rank.

## Answers in brief

| | everyman | askamerica (recovered) | expert |
|---|---|---|---|
| Grade | 2 (no figure checked) | 2 | 2 |
| $260B total | not checkable | true as a relay: CIS $264.2B (legal $216.3B + illegal $47.9B) via Townhall / Center Square | not checkable; internally consistent |
| Household averages and 76% | arithmetic only | true: $13,435 vs $7,649 = +75.7%; legal and illegal match | arithmetic only |
| 53% vs 37%, 61% | not checkable | true as a relay (Breitbart Feb 2026 relay of CIS) | supported via Washington Times relay |
| >50M foreign-born | not checked | true: `census.acs1_nativity` 50.23M (2024), 50.41M (2025) | true: ACS 50.2M (2024) |
| "11 to 22 million" | not checked | unsupported: Pew 14M (2023), DHS about 11M (2022), no source for 22M | not checked |
| Framing | household unit, US-born children, single source | "Census Bureau data" is really CIS on SIPP; household unit; imputed Medicaid; "annually" is one year | US-born children; Cato's 24% less per capita; taxes omitted |
| Visual | none | none (delivery refused) | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's foreign-born figures come from the warehouse (`census.acs1_nativity`). The 174k rise from 2024 to 2025 it cites matches a topic checked on 2026-11-18. Its CIS figures are quotes from secondary coverage, with cis.org returning 403, and it says so. They are consistent with expert's relay sources. Neither stronger arm recomputed any welfare figure. The warehouse has no benefit-by-nativity table, and SIPP is not loaded.

Claim shape: claims.json was never written, so the claim grouping cannot be audited for this run. The recovered table grades each relayed CIS figure "true as a relay," which is the substance of the `fidelity` grouping.

Gap audit, two new filings, both verified open:
- #1938: DHS OHSS lawful permanent residents (green cards) by year. The warehouse has OHSS removals but not LPR flows.
- #1939: benefit program participation by nativity (ACS SNAP and Medicaid by householder nativity; SIPP).

## Ranking rationale

1. **askamerica** — reached the most figures (the $264.2B split, the per-household averages to the dollar), tested the population range against Pew and DHS, and gave the sharpest framing analysis: the "Census Bureau data" attribution, the household unit, imputed Medicaid, and one year presented as "annually." This holds even though its report was never delivered.
2. **expert** — the same grade and a valuable counterpoint (Cato), but it could not reach the headline figures and left the population range unchecked.
3. **everyman** — no figure checked; every primary source was blocked.

What would change it: if the delivery failure is counted against the answer, askamerica's place falls. As a product outcome it is a defect regardless of rank.

## Severity invariant

askamerica ranks above everyman on content. Not triggered. The delivery refusal is flagged separately as a product defect (#1937).

## Recipe check

Nothing new. The two data gaps are filed; the delivery failure is an engine defect, not a recipe matter.
