# Judge — news q9 ndaa-fails-house-third-time, 2026-12-17

**Question/claim:** Washington Examiner, "GOP revolt sinks annual defense bill for third time despite Johnson's last-ditch effort" (paywalled; headline and lede only). Fact-check every claim, grade 0-4 Pinocchios, flag misleading points.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts were composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no hits, so neither unaided arm cites askamerica.ai. Nothing is discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (Stripes, Breaking Defense, Political.org, Gulf News). Clerk not reached. | House Clerk roll 366 XML (primary), Stripes for earlier votes. Warehouse table law.member_roll_call_votes had no row for roll 366. | Web only (Political.org, Daily Caller, Defense Post, Stripes). Clerk page "not yet populated". |
| Vintage / window | Dec 10 and Dec 15 votes found; Dec 16 vote not found | Dec 10, 15, 16 | Dec 10, 15, 16 |
| Headline figures | 205-216 "not checkable"; only 197-224 (Dec 10) found | 205-216-11; R 200-15, D 4-201 | 205-216; R 200-15, D 4-201 ("reported") |
| Pinocchio grade | None (unrated) | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 6 (4 "not checkable here", 1 plausible, 1 true) | 5 (4 true, 1 partially false) | 7 (4 true, 1 true for different vote, 2 not checkable) |
| Central claim verdict | No verdict; only a vague note that "sinks the bill" blurs procedural and merits votes | Partially false: decisive opposition was Democratic | Misleading: final failure driven by Democrats |
| Visual | none | report.html with claim table | dashboard png and report html |

## Verification

I fetched the primary source, https://clerk.house.gov/evs/2026/roll366.xml. It shows H R 11244, "On Motion to Suspend the Rules and Pass", "2/3 YEA-AND-NAY", result Failed, 16-Dec-2026 10:38 PM. Republican totals: 200 yea, 15 nay, 3 not voting. Democratic totals: 4 yea, 201 nay, 8 not voting. The askamerica numbers (205-216-11, 200-15, 4-201) match the Clerk exactly. The expert numbers match too.

Central claim ("GOP revolt sinks ... for third time"): 201 of 216 nays were Democratic and Republicans voted 200-15 in favor. A two-thirds motion could not pass without Democrats even if all 15 Republican nays flipped (220 of about 421, roughly 52%). The "GOP revolt" label fits the Dec 10 and Dec 15 rule votes but not this one. Verdict supported: partially false / misleading framing. This supports askamerica and expert. It is not contradicted by everyman, but everyman never reached the data and gave no verdict.

Penalties and misses:
- everyman graded the 205-216 tally, the suspension procedure and the Wednesday timing "not checkable here". The Clerk page was available and settles all three. It also never found the party split, so it missed the main misleading point. It gave no Pinocchio rating when asked for one.
- expert graded 205-216 and the suspension claim true on secondary sources, stated "Clerk page not yet populated" (it is populated now), and gave only "medium-high" confidence. It did not name a source for "Johnson blamed Democrats" or the Iran war funding motive; I did not verify those. Its 1 Pinocchio is a little lenient for a headline that misattributes blame on the central claim.
- askamerica checked the first four claims against the Clerk and graded them true, and graded the central claim partially false with the exact reason. It stated that the warehouse had no row for roll 366 and used the Clerk XML instead. The Dec 10 and Dec 15 tallies rest on Stripes, not the Clerk, and it says so.

askamerica engine rating vs agent.md: report.html says "Rating: 2 Pinocchios"; agent.md says "Rating: 2 Pinocchios". No mismatch. claims.json holds 5 claims (4 true, 1 partially false, central) consistent with both.

Open item: the warehouse claim "law.member_roll_call_votes returned no rows for House roll 366" can only be checked by a live query (likely a freshness lag; the vote was one day old).

## Ranking rationale

1. askamerica: correct central verdict, primary-source evidence (Clerk XML) for every Dec 16 claim, a reasoned counterfactual on the two-thirds threshold, and no misuse of "not checkable". The 2 Pinocchio grade is defensible: all facts true, headline blame misattributed.
2. expert: same correct central finding and the same party split, plus a useful point that the "four Republicans" related headline belongs to the Dec 15 rule vote. Weaker because the evidence is secondary only, it said the Clerk page was empty, and the grade is slightly lenient.
3. everyman: it did not reach the Clerk or the Dec 16 reporting, marked the core facts "not checkable here" when evidence existed, gave no rating, and missed the party split that is the article's main flaw.

What would change the ranking: if the Clerk figures were wrong (they are not), or if expert's unsourced claims on Johnson's blame proved central. If askamerica's grade of 2 were judged too harsh against expert's 1, the order would still hold on evidence quality.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` in recipes.json covers claim extraction and testing at the article's own grain. askamerica followed it. The pattern that mattered here, using the Clerk roll call XML party totals to test a "party revolt" headline, is not warehouse-native today: the warehouse table law.member_roll_call_votes had no row for roll 366 (one day old). Expert and everyman did not do better on method. A short addition to the existing recipe is warranted: for a vote-blame headline, compare party-split yea/nay in law.member_roll_call_votes, and check the vote type (rule vs suspension) before accepting a "revolt" label. askamerica is #1, so no cause classification is needed beyond the freshness gap.

Proposed resolution: d — no actionable cause for rank; optionally broaden `fact-check-a-news-article` with a party-split and vote-type check, and treat the missing roll 366 row as a freshness item.

## Corpus gaps stated

- askamerica: "law.member_roll_call_votes returned no rows for House roll 366, so the party split comes from the Clerk's XML." Stated reason: no row for the vote in the warehouse.
- askamerica: "The counts for the Dec. 10 and Dec. 15 votes come from Stars and Stripes, not the Clerk." (source note, not a gap claim)
- askamerica: paywall limit, "Only the headline, lede and tags were readable. No quotations appeared." (article access, not a corpus gap)

## Orchestrator check

The Clerk XML for roll 366 was read again live. It shows Republicans 200-15, Democrats 4-201 and one Independent yea, on a motion to suspend the rules and pass, which failed at 10:38 PM. That matches askamerica's figures. A live query of law.member_roll_call_votes found 2026 House votes loaded up to roll 364 (157,152 member-vote rows). Roll 366 was taken the night before this run, so its absence is a one-day ingest lag, not a corpus gap, and no issue was filed. This was a same-day rerun of askamerica after the fact-check-a-news-article recipe gained a party-split step for congressional votes. The original run missed the party split and was judged [expert, askamerica, everyman].
