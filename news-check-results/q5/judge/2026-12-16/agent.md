# Judge — news q5 reason-rebny-cpc-nyc-rent-stabilized-costs-25pct-vs-rents-15pct, 2026-12-16

**Question/claim:** Reason (2026-12-16) says two new reports (REBNY/HR&A and CPC) show rent regulation is "destroying" New York's housing market. Key figures: CPC 55% of ~14,500 units with expenses outrunning revenue; REBNY costs +25% vs allowed rents +15% (2014-24); $30k borrowable vs $85k per unit; 35% vs 8% violations.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. Grep of the everyman and expert directories for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article summary, REBNY page; CPC map unreadable | Article, CPC brief, REBNY page, CRE Daily, Commercial Observer, CBS/Bisnow/amNY, RGB 2026 study, one ACS rent query (proxy only) | CPC brief, REBNY page, Commercial Observer, NYC.gov RGB, TheGrio, IBO |
| Vintage | 2026 | 2026 | 2026 |
| Pinocchio grade | 2 (provisional) | 2 | 2 (confidence medium) |
| Claims graded | 8 rows (5 not checkable) | 14 (4 true, 6 mostly true, 3 partially false, 2 unsupported, in claims.json) | 8 rows |
| Central claim verdict | Causal claim one-sided, rests on interested parties | Partially false: documents a gap, not causation; omits RGB NOI +6.2% and disputed ghost-unit count | Advocacy; omits RGB owner income near 2014 peak and IBO counterevidence; 25%/15% not traceable |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim: the headline attributes market destruction to rent regulation. The reports (owner-side) show cost growth above allowed increases. They do not isolate causation. All three arms land on 2 Pinocchios and the same reasoning. I did not find a primary source that contradicts this.
- CPC 55%: askamerica says 55% is the sampled share of CPC's portfolio (324 loans, 14,552 units), not the share with expenses above revenue. Expert's table independently gives "324 loans, ~55% of portfolio, 14,552 units" but grades the article's claim "True", which misses the misreading. Everyman could not read the CPC source. My own fetch of the CPC PDF returned unreadable binary, so I cannot confirm the wording myself. Open item: confirm the 55% definition in the CPC brief. Two arms (askamerica, expert) found the same sample figures, which supports askamerica's reading.
- 25% vs 15%: everyman does not find it on the REBNY page; expert marks it unverified and likely conflated (Commercial Observer ties 25% to real estate taxes; CPC gives 27% vs 11% since 2020); askamerica grades it "mostly true" with the same caveat and states the REBNY PDF was unread. Expert and everyman are better calibrated here; askamerica's "mostly true" is slightly generous.
- $30k vs $85k: all three confirm on the REBNY page.
- 35% vs 8%: askamerica and expert both note the unit is properties/buildings, not units. Everyman could not find it.
- RGB 0% freeze and Nov 25 court ruling: askamerica and expert both name Justice Lantry and the date; everyman did not check.
- Claims only askamerica graded: Nostrand Houses $528,700 per unit comparison, ghost apartments (58,200 registered vacant vs mayor's ~6,000), failed Emerald Equities auction, "NY is unique" claim (unsupported), federal suit (unsupported). Everyman and expert did not cover the NYCHA or ghost-unit claims.
- askamerica engine rating vs stated grade: report.html summary says "2 Pinocchios"; agent.md says "2 Pinocchios". No mismatch.
- Warehouse use: one ACS query (census.acs_housing_tenure), labelled a proxy. It adds little to the verdict. No stale-vintage or wrong-table issue; the claim is not warehouse-checkable.

## Ranking rationale

1. askamerica. Widest claim coverage (14), caught the CPC 55% misreading, the ghost-apartment definition issue, the NYCHA comparison mismatch, and the RGB NOI counterevidence. Claims with no evidence are marked unsupported or unverified rather than graded. Weak point: 25%/15% graded "mostly true" while the REBNY PDF was unread.
2. expert. Fewer claims, but well calibrated on 25%/15% and good counterevidence (RGB owner income, IBO). Missed that the 55% was misstated and left out the ghost-apartment and NYCHA claims.
3. everyman. Honest about its limits, but five of eight claims "not checkable", and it relied on a summary of the article. Fewest primary sources.

What would change the ranking: if the REBNY PDF confirms 25%/15% as total costs, askamerica's "mostly true" is right and expert's "unverified" is too harsh. If the CPC brief shows 55% is the share with expenses above revenue, askamerica's headline finding is wrong and expert would lead.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. Expert's habit of tracing a headline ratio to its denominator and checking whether two sources define it differently (25% as taxes only vs all costs) is already within that recipe and `surface-known-dissent-on-contested-claims`. No new recipe warranted. askamerica should state, in its grade, that an unread primary PDF caps a claim at "unverified" rather than "mostly true".

Proposed resolution: d — askamerica ranks first; the only gap is a mildly generous grade on an unread source, with no actionable cause.

## Corpus gaps stated

- "search_catalog has no table on NYC rent-stabilized finances, DHCR registrations or RGB data."
- "The warehouse has n..." (summary line in report.html, truncated in my read; same reason as above).
- ACS median gross rent "supports 'market rents at record heights' only as a proxy, since ACS covers all renters."
- Not checkable: CPC policy paper, story map, REBNY PDF did not load; courthousenews.com returned 403; court PDF has no extractable text; federal suit status "not checked".
