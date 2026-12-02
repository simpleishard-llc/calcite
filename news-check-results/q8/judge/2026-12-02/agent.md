# Judge — news q8, Live and Let's Fly "United Airlines Claims Thanksgiving Reliability Crown After Delta Air Lines Stumbles" (2026-12-01), 2026-12-02

**Question/claim:** Fact-check the piece relaying United's own figures for Nov 20-29 (led the seven largest US airlines on on-time departures 70.9%, arrivals 82.9%, seat cancellations 0.3%; record 5.5M passengers; 642,000 on Nov 29; 1.5M Starlink devices), Delta's Nov 22 weight-and-balance outage (about 2,000 delays, 274 cancellations, 70/30 system/weather), and the concession that Delta still leads US carriers in 2026 on-time performance. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Askamerica was resumed once to make agent.md's rating match the engine's computed result (no verdicts changed).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 | not rated (engine: too few to rate) | 1 |
| United Nov 20-29 figures | not checkable (company-supplied only) | unsupported (company-supplied; BTS loaded through September) | not checkable; United's Nov 12 forecast covers a different window |
| Delta Nov 22 outage | confirmed (several outlets, Delta to ABC News); delay counts 1,300-2,000; 274 not found | unsupported; suggests possible confusion with a United Nov 16 outage | confirmed via search summaries; ~70% attribution reported via AP/Delta |
| Delta leads 2026 on-time | not checked | true: BTS Jan-Sep 2026 Delta 80.73%, Alaska 80.06%, United 78.09%, Southwest 74.01% | not checked |
| Framing | crown on non-comparable company metrics (D:00 vs A:14, seats not flights); no independent data | 10-day custom window easy to cherry-pick; year-to-date lead is the sturdier comparison | United's chosen window and peer set; Delta's one-day failure helped; United's own Nov 16 outage |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

No persona could check United's holiday figures; all three say so, and that is correct: BTS on-time data in the warehouse (`transport.airline_ontime`) runs through September 2026, the normal publication lag, and United published no release.

Askamerica's BTS year-to-date figures are the only primary-data check in any answer, and they confirm the piece's own concession while showing Delta's lead over Alaska is narrow (0.7 points). The Delta outage on Nov 22 is reported by several outlets and by Delta itself (both unaided personas found it); askamerica's "unsupported" grade on that claim is a search miss, and its suggestion of a mix-up with United's Nov 16 outage is speculation the other answers' sources do not support.

Claim shape: United's own figures are `subject_claims` with speaker United Airlines; the article's assertions are `author_claims`. Compliant. Rating: the engine computed no rating; agent.md now states that, and `pinocchios` is recorded as null.

## Ranking rationale

1. **askamerica** — the only answer that tests a claim in the piece against primary government data, and the framing it draws from that test (the sturdier year-to-date comparison) is the most useful context; held back by missing the Delta outage.
2. **expert** — confirms the outage and adds United's own Nov 16 outage and forecast window; everything from secondary summaries.
3. **everyman** — confirms the outage with Delta's own statement and makes the metric-comparability point; no data checks.

What would change it: if the Delta outage is weighted as the piece's central checkable fact, expert would lead. The piece's headline claim (United's crown) was uncheckable for all three, which leaves askamerica's BTS check as the strongest independent evidence.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Askamerica's miss on a widely reported event is covered by `fact-check-a-news-article` item 5 (grade from web_search when the source is not linked); one run, no new pattern. No gap: BTS lag is normal.
