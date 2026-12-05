# Judge — news q10, Medical Economics "The 10 best states for health care affordability 2026", 2026-12-05

**Claim:** Medical Economics relays the West Health-Gallup state ranking:
- all 50 states and DC ranked on 21 cost-experience measures;
- 21,772 adults surveyed May 18-July 5, 2026;
- nationally, 29% skipped a doctor-recommended test, procedure or evaluation because of cost;
- a top-10 list;
- top-10 median household income averaging $90,060 vs $74,968 for the bottom 10.

Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica. The per-state slides did not load for any arm.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| Sample, dates, 21 measures | confirmed (Gallup page) | confirmed (Gallup methodology) | confirmed |
| 29% national | not verified (fetched page had only state figures) | true: Gallup's national release, 29% / about 77 million | sourced but wording not found in a primary release |
| Top 10 list | top seven from Gallup | matches the sibling article and Gallup | from the sibling article, plus state figures (MA 12% medical debt, 18% skipped) |
| Income $90,060 vs $74,968 | not checked | true: recomputed from `census.acs1_income` 2024 as $90,059 vs $74,967 | relayed; adds health spending per person $11,200 vs $9,636 |
| Caveats | MOE ±4.9-7.5, self-report, DC | same three, plus income is descriptive not causal | same, plus income/spending confound "best" |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. askamerica.** It confirmed every readable claim at its primary source. It found Gallup's national release for the 29% figure, which the other two arms could not pin down. It independently recomputed the income comparison from warehouse ACS data, matching to the dollar (rounding). It said plainly that the survey itself is not in the warehouse, so the ranking can be confirmed only as faithfully relayed, not replicated.

**2. expert.** It confirmed the methodology and added useful state-level context and the health-spending comparison. It relayed the income figure rather than recomputing it, and it left the 29% wording unresolved.

**3. everyman.** It confirmed the methodology and partial top list, could not find the 29% figure, and did not check income. Its caveats are good.

## Rating-shape check

There are five `author_claims`, the article's relay of the survey, with no quoted person graded. That is correct. report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

The ranking comes from a private West Health-Gallup survey, which is not a public government dataset. Not filed. The per-state slides not loading is a page problem, not a gap.

## Recipe check

Nothing to teach. askamerica recomputing a relayed income comparison from ACS is the behaviour the fact-check recipe asks for. askamerica ranks first.
