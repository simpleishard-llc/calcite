# Judge — news q1, Fortune "housing, data centers, skilled-worker shortage" (2026-12-05), 2026-12-05

**Claim:** Fortune says homebuilding is losing skilled trades to data centers. Its figures: residential specialty trade contractors lost 27,800 jobs in the year to November while nonresidential trades gained 80,600 (BLS). KPMG found faster pay growth in data-center trades. NAHB says 47% of builders report labor shortages, higher than in 2004-06. Plus Realtor.com, NAR and HBI figures. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (shallow, says so) | 1 | 1 |
| BLS -27.8k / +80.6k | direction only, exact figures not found | true: levels 2,365.7k to 2,337.9k and 2,868.8k to 2,949.4k from the BLS table. The warehouse's Nov 2025 bases matched, and it ends at Oct 2026 | true |
| KPMG pay figures and quote | substance only, figures and quote not found | true, Maleyev quote verbatim. Also found that KPMG's own estimate falls to 0.7 pt and loses significance without five chip and clean-energy states | true. Found the ~7% (top-12 states, trades) vs 4% (national, all industry) comparison is not like for like |
| NAHB 47% vs 2004-06 | "unverified", raised a possibly conflicting 52% (2024) reading | true | true |
| Housing starts 1.36M vs 1.8M+ boom | not checked | true from warehouse starts: 2004-06 averages 1.95M / 2.07M / 1.81M, 2025 1.356M | not re-pulled |
| Context | Simonson's dissent noted | residential jobs already -49k the prior year; nonresidential up three years running | $10.8B HBI figure is about $8.1B lost construction, not delay cost |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. askamerica.** It checked every figure, the boom-era starts comparison from warehouse data among them, and confirmed the KPMG quote verbatim. It added the two pieces of context that most weaken the causal headline: KPMG's own estimate is loses significance when five states are dropped, and the residential decline predates the period. Its subject claim for Simonson was graded on the merits after a regroup (see below).

**2. expert.** It reached the same grade, with the figures verified. It caught a real flaw askamerica missed: the KPMG 7%-vs-4% comparison mixes a regional trades rate with a national all-industry rate. It also broke down the $10.8B figure. It did not re-pull starts. It could not confirm the quotes because its fetch returned a paraphrase.

Close call. Expert's comparability catch is as material as askamerica's finding that KPMG's estimate does not hold without five states. askamerica is ahead on coverage (starts, verbatim quote, prior-year trend).

**3. everyman.** It did one fetch and three searches. It could not find the exact BLS or KPMG figures, and it raised a possible conflict with a 2024 NAHB reading that it did not resolve. It is honest about how thin the check is.

## Rating-shape check

The first delivery used all `author_claims`. The Simonson attribution ("high mortgage rates and prices are the main cause") was graded as a relayed claim, not as his own assertion. I resumed the same subagent. It moved that claim to `subject_claims` with speaker "Ken Simonson (AGC)", graded mostly true on starts and rate data, and republished. I re-checked claims.json and report.html afterwards: 1 Pinocchio in both report.html and agent.md.

## Corpus-gap audit

The only "not checkable" items are the Brooks and Osika interview quotes, which have no dataset to file against. The Nov 2026 CES figure is newer than the warehouse (ends Oct 2026, release was the day before), which is ordinary lag, not a gap. Nothing filed.

## Recipe check

Expert's comparability check (is the comparison rate the same population and geography as the headline rate?) is a general fact-checking practice. `fact-check-a-news-article` already exists. This is the first instance today, so I added nothing. askamerica ranks first, so no resolution needed.
