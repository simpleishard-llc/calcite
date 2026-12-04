# Judge — news q1, KFF Health News "Gavin Newsom Took On Homelessness. As He Exits, California's Crisis Remains" (2026-12-02), 2026-12-04

**Question/claim:** Fact-check KFF Health News's claims that California homelessness rose 20.3% from 2019 to 2025 to about 182,000, 64% unsheltered ("highest rate in the nation"), nearly a quarter of the national total, and that the state spent about $40 billion since 2019 per the LAO. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (low confidence) | 0 | 1 |
| 2019 to 2025 rise of 20.3% | consistent, 2019 base from memory | true: 151,278 to 181,934 from `housing.hud_pit_counts_by_state` | true: same counts from search summaries |
| 64% unsheltered, "highest in nation" | share checked, ranking not | 63.5%, highest of 50 states, below three territories | share checked, ranking not |
| Peer states (AZ, NY, OR, WA rose more) | not checked | checked from the same table | not checked |
| $40B LAO attribution | not found, $20B 2023 figure | unsupported, LAO $20.6B / $24B found | not found, $24B to $37B range |
| 2024 to 2025 change | -2.8% | -2.8% overall, unsheltered +6.6% since 2019 vs +26% nationally | -2.8%, 14 of 44 CoCs not counted |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

The three arms reached the 2019 and 2025 counts (151,278 and 181,934) independently, and 181,934 / 151,278 = 1.203. The 63.5% unsheltered share (115,583 / 181,934) also agrees across all three. Askamerica alone tested the peer-state comparison and the "highest in the nation" ranking, and the territory caveat it raises (Guam, USVI, Puerto Rico higher) is a fair reading of a 50-state claim.

Claim shape: the article's own figures are `author_claims`; Newsom and "state officials" are `subject_claims` with speakers. Compliant. The engine rating (0) matches the summary text.

Gap audit: the unconfirmed claims are state self-reported program outcomes (HHAP, Homekey), a Politico poll, and a state budget total. None is a federal public dataset missing from the warehouse. Nothing filed.

## Ranking rationale

1. **askamerica** — tested every numeric claim the warehouse could reach, including the peer-state ranking and the territory nuance, and put the 2019-2025 rise in context with the unsheltered and national trends. Its 0 grade is defensible given the one unsupported figure is an attribution problem, not a false number.
2. **expert** — same core counts and the same CoC-coverage caveat, but read most 2025 figures from search summaries and checked fewer claims (8 tool calls).
3. **everyman** — took the 2019 base from memory and left the ranking and peer claims unchecked.

What would change it: expert and askamerica differ mainly in breadth; if expert had read HUD's workbook directly and tested the peer states, the two would be close to level.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing new. Askamerica already reached the state PIT table and the national comparison on its own.
