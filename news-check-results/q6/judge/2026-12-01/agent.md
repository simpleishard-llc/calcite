# Judge — news q6, Native News Online "161,000 people speak Native languages at home, new data shows" (2026-11-25), 2026-12-01

**Question/claim:** Fact-check the Native News Online piece relaying USAFacts' 2025 ACS figures: 161,000 people speak Native languages (excluding Navajo) at home, down 18.1% since 2010; 139,000 Navajo speakers, more than half in Arizona, down 19% "from 2010-2015"; 44.4% of speakers in New Mexico, Alaska or Arizona; Alaska 3.6%, New Mexico 1.4%, South Dakota 1.1% of state population; top metros Albuquerque, Phoenix, Minneapolis. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 1 |
| 18.1% decline | wrong: 18.7% (197,480 to 160,585); 18.1% is NM's share | same | same |
| Navajo "2010-2015" | typo for 2010-2025, -19.4% | same (172,873 to 139,312) | same |
| Headline excludes Navajo | flagged (~300,000 total) | flagged | flagged (~299,900) |
| Metro ranking vintage | not noted | flagged: metros ranked on 2020-2024 5-year data, not 2025 | not noted |
| Warehouse | n/a | `census.acs_language` is 5-year, ends 2024, no Native-language rows | n/a |
| Source read | USAFacts via summarizing fetch and Yahoo copy | USAFacts pages read in full | USAFacts pages |
| Visual | none | report.html (no dashboard) | agent-report.html, agent-dashboard.png |

## Verification

All three arms checked the same figures against the same source (USAFacts, the article's own source) and reached the same two errors. None reached the Census tables: the unaided arms because the Census API needs a key, askamerica because the warehouse's ACS language table carries only collapsed language groups and stops at the 2024 5-year release. This is a case where the connector added no data; the only material difference is askamerica's note that the metro ranking uses older 5-year data, which the piece presents as 2025.

Claim shape: the piece quotes no one; all claims are `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Same findings as the unaided arms plus the metro-vintage catch, and an explicit statement of what the warehouse could and could not test. Narrow lead.
2. expert. Same core findings, adds that the article links neither USAFacts nor Census; built the required board.
3. everyman. Same core findings, read through a summarizing fetch, so its wording checks are secondhand.

What would change it: if the metro-vintage note is judged minor, all three are effectively tied; this is close to the emergent-control case where the warehouse holds nothing relevant.

## Severity invariant

No flag: askamerica ranks above everyman, narrowly. The tie risk is a data gap, filed below, not an agent failure.

## Recipe check

Nothing to teach. Gap filed: #1795 (ACS detailed language B16001 with Navajo and Native-language rows, 1-year and 5-year).
