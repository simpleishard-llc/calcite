# Judge — news q4, CBS 58 "A very warm and dry November is in the record books" (2026-12-01), 2026-12-05

**Claim:** CBS 58 meteorologist Justin Thompson-Gee on Milwaukee's November 2026:
- average temperature 45.5F, over five degrees above average, fifth warmest November;
- 0.66 in of rain (average 2.24 in), 13th driest;
- no snow, only the third snowless November on record (after 1999 and 2001);
- November 2025 had 9 in of snow;
- December averages over 10 in of snow.

Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 0-1 | 0 | 0 |
| 45.5F, high 70 / low 23 | matched NWS summary | true from `weather.threadex_daily` / `threadex_monthly` (MKEthr, 1871-) | matched NWS summary, +5.1F vs 40.4F normal |
| Fifth warmest, 13th driest | not checkable | true: ranked from the full ThreadEx record (behind 2001, 2016, 1931, 2020) | not checkable |
| Third snowless November (1999, 2001) | TMJ4 only | true: only 1999, 2001 and 2026 have zero snow and no trace days | TMJ4 only |
| Nov 2025 9 in snow | not checked | true | not checked |
| "Just under 3 in" November normal | loose vs 2.5 in | loose vs computed 2.53 in, graded true | loose vs 2.5 in |
| "Last November slightly drier" | not checked | mostly true: 1.57 in, about 30% below | not checked |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. askamerica.** The warehouse's ThreadEx long-record tables let it test the claims the other two could not reach: both rank claims, the third-snowless-November claim with the other years named, and November 2025's snowfall. It found the one understated phrase ("slightly drier" for a month about 30% below normal). One small calibration point: it computed its own 1991-2020 means (39.6F, so +5.9F) instead of using NWS's official normal (40.4F, +5.1F). It said so, and the article's "over five degrees" is true either way.

**2. expert.** It confirmed every figure in the NWS monthly summary, using the official normals. It left the rank claims and the 1999/2001 history to a secondary outlet, because it never reached a historical table.

**3. everyman.** Essentially the same coverage as expert from the same NWS summary, minus the December normal. The two are close, and expert's official-normal citation is slightly more complete.

## Rating-shape check

All seven claims are `author_claims`, the meteorologist's own assertions with no quoted third party, and that is correct. report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

The only untested item was the December daily normal temperature ranges, which are background normals and not a data gap. Nothing filed.

## Recipe check

Nothing to teach. askamerica used a long-record table to test ranks, which is the warehouse's value on this kind of claim. askamerica ranks first.
