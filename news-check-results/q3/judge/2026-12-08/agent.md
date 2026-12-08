# Judge — news q3 texastribune-texas-2026-ad-spending-1-billion, 2026-12-08

**Question/claim:** Fact-check the Texas Tribune article (2026-12-08) that says campaigns and outside groups spent more than $1 billion on Texas ads in 2026, with about $600M in the Senate race.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. A grep of the everyman and expert answers for "askamerica" finds no hit, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search summaries only; article seen only as a fetch summary | FEC tables in the warehouse (candidate_summaries, independent_expenditures_current), census.pep_population, EIA price table, AdImpact page read directly, 15 linked pages | Web search summaries only; no FEC or AdImpact access |
| Vintage | Pre-election projections ($440M) | FEC through Dec 7, 2026; AdImpact Oct 30 | Search snippets, AdImpact $573.2M |
| Headline figures | $690M "CONFLICT" with $440M projection; $1B not checkable | Senate total $720.2M vs "more than $690M"; outside $488.8M vs "more than $470M"; Texas PAC $181.85M; Talarico $169.3M | $573.2M vs "nearly $600M" consistent; $32 vs $31.5 reproduces |
| Pinocchio grade | 1 (provisional) | 1 | 1 (provisional) |
| Claims graded | 16 listed, 4 confirmed or partly, rest unverified or not checkable | 23 in claims.json (report says 19 graded) | about 6 addressed; rest lumped as "not checkable" |
| Central claim ($1B ads) | Not checkable | Unsupported (proprietary data), not called false | Not addressed as central; folded into not checkable |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim check: I fetched AdImpact's own page. It gives $573M for the Texas Senate race ($165.7M primary plus $407.5M general), calls it the most expensive non-presidential race on record (passing 2024 Ohio at $542.7M), and gives a Republican general-election edge of $140.7M (about 2.05x). No public source gives the $1B all-races total. So "not checkable, unsupported rather than false" is the right verdict. askamerica and everyman both land there for the $1B; expert does not separate it.

- askamerica's "$573M includes reservations, article says spent" and "2.05:1, not 3:1 in the Senate" both match the AdImpact page.
- everyman called the $690M Senate total a "CONFLICT" using pre-election projections ($440M). That compares the wrong scope: the $690M figure is campaign plus outside spending (FEC), and askamerica reproduced it at $720.2M ($231.4M plus $488.8M). The everyman conflict flag is a false alarm that came from lacking FEC data.
- askamerica's strings were checked against its calls: Texas PAC "181.85" and Talarico "169.3" come from fec tables in calls.jsonl. I did not re-run them. Per-vote claims rest on 2026 vote totals; the orchestrator notes officials.senate_race_results holds 2022 and 2024 only, so askamerica correctly left those unsupported (noted on govdata-ops #1736).
- askamerica's finding that "466,000 Texans" equals $2,146, a household bill (EIA $2,051 per account), is arithmetic I confirm: 1e9/466000 = 2146. Neither other arm caught it.
- expert says Republican Yarbrough flipped TX-32 and so "lost every major seat" is overbroad. I did not verify this. askamerica read the claim as "major seats up statewide and Senate" and called that half supported. This is an open point, not a ranking driver.
- Engine-computed rating (report.html) versus agent.md: both say 1 Pinocchio. No mismatch. report.html counts 19 claims graded and 12 fell short; claims.json has 23 entries (8 unsupported, 2 partially false). The count difference (19 vs 23) is minor; likely duplicates or ungradable entries removed. Worth a look, not a mismatch in grade.
- Penalties: expert graded the redistricting and winners from search snippets, which is thin. everyman marked claim 14 "NOT CONFIRMED" and several "NOT CHECKABLE HERE" even where FEC data existed (claims 6, 9, 10, 12); those were checkable.

## Ranking rationale

1. askamerica: used primary FEC data to confirm or correct most dollar claims, read AdImpact directly, caught the household/person error, the garbled sentence, the 3:1 vs 2:1 gap, and the reservations wording. Left only proprietary or unloaded-data claims as unsupported. Correct central verdict.
2. everyman: sensible claim list and honest limits, but could not check FEC items and raised a false conflict on the $690M figure. Missed the household error and the 3:1 problem.
3. expert: shortest, fewest claims examined, relied on search summaries, lumped most claims into not checkable. Its Yarbrough point is the only unique catch.

What would change the ranking: if the FEC figures askamerica quoted do not match a live query, or if the TX-32 flip shows the "every major seat" claim is false and askamerica passed it.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method askamerica followed. `campaign-money-name-the-channel-before-ranking-industries` also applies to the FEC scope split. askamerica was #1. One possible improvement: a check that "per person" claims about household-based data (EIA per account) are flagged, which askamerica did on its own. Expert's race-by-race seat check (statewide and House outcomes) is a pattern askamerica did not run for the "every major seat" claim; there is no 2026 results table to do it warehouse-natively.

Proposed resolution: d — askamerica ranked first; no actionable cause beyond the known gap that officials.senate_race_results lacks 2026 rows (govdata-ops #1736).

## Corpus gaps stated

- "2026 vote totals are not loaded in the warehouse" (reason given for the per-vote claims: $29 Talarico, more than $5 Paxton, $100 De La Cruz, $49 Flores).
- "AdImpact's data is proprietary and only the Senate figure is published" (reason the $1B total is unsupported).
- $47M TX-34 ad total and the "quarter of congressional ad spending" share: "No source was found that gives either."
- Paxton "more than $5 spent per vote" graded unsupported for the same missing vote-total reason.
