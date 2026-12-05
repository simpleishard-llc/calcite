# Judge — news q2, Fortune "jobs report: new zero, breakeven payrolls, unemployment, labor force" (2026-12-04), 2026-12-05

**Claim:** Fortune's November 2026 jobs piece makes these claims:
- payrolls -6,000, revisions -78,000, unemployment 4.0%;
- participation 61.8%, labor force -178,000;
- long-term unemployed 1.9M (28%), described as the highest share outside a recession since 1950;
- hourly earnings +3.0%, against inflation "near 4%";
- breakeven job growth near zero (Dallas Fed, Oxford, BofA);
- Wall Street expects a Fed hike.

Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| Core BLS figures (6) | confirmed | confirmed, plus the 178,000 labor-force drop | confirmed, 178,000 not checked |
| "Highest since 1950" | not checked | mostly true. The source's "immediate aftermath" qualifier was dropped. Warehouse peaks: 36-45% in 2010-14, 43% in 2021 | not checked |
| Inflation "near 4%" | loose: September 3.7%, no October y/y | mostly true: warehouse CPI-U +3.7% for September, October 2025 missing | no October figure |
| Breakeven estimates | "match Fortune's report" | Dallas Fed matches its paper; Oxford traced only to Fortune's own Aug 1 piece; BofA 20,000 and Capital Economics 90,000 unsupported | Dallas Fed supported via the paper and Axios |
| Fed hike expectation | not checked | about 77% pre-report FedWatch odds, mostly true | not checked |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. askamerica.** It covered the most claims, and it settled two that the others left open:
- **"Since 1950" framing:** checked against the warehouse's long-term-unemployment history. Several post-recession peaks were well above 28%, so the unqualified phrasing overstates the point.
- **178,000 labor-force drop:** confirmed against the release.

It also traced each breakeven estimate to its origin. It separated what it could confirm (Dallas Fed) from what is sourced only to Fortune itself (Oxford) or to nothing it could find (BofA, Capital Economics). Its 0 grade is defensible, since every core figure holds. Expert and everyman chose 1, and that difference is a matter of judgement, not evidence.

**2. expert.** It confirmed the core BLS figures and checked the Dallas Fed breakeven against the paper and Axios. It left many claims "not checkable": 178,000, "since 1950", "slowest since May 2021" and the Fed odds. Its own note says it read BLS through a summarizing fetch, which is why. The "shed jobs" vs "essentially unchanged" flag is fair.

**3. everyman.** Same core confirmation, and a sharper inflation note than expert. It accepted the breakeven figures as Fortune reported them and left "since 1950" and the Fed claim unchecked. It is close to expert. Expert wins on checking the Dallas Fed paper rather than Fortune's account of it.

## Rating-shape check

claims.json is correct as delivered:
- The BLS-attributed figures relayed as fact are `author_claims`.
- Ullrich, Boushey and Adams are `subject_claims`, each with a speaker.
- The breakeven estimates are an extra `fidelity` audit.

report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

The unsupported items are private forecaster figures (Capital Economics consensus, BofA breakeven) with no public dataset to source. The November CES release postdates the warehouse (ends October 2026), which is ordinary lag. Nothing filed.

## Recipe check

Nothing to teach. askamerica used the warehouse history to test a superlative, which is the behaviour the existing fact-check recipe asks for. askamerica ranks first.
