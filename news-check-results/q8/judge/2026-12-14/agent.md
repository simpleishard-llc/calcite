# Judge — news q8 — Washington Examiner op-ed by Rep. Michael Cloud on national-debt interest and CBO scoring, 2026-12-14

**Question/claim:** Fact-check the op-ed (https://www.washingtonexaminer.com/op-eds/4827014/national-debt-interest-congress-cbo-scores/): extract claims, verify against primary sources, grade on the 0-4 Pinocchio scale, flag misleading framing.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. A grep of the everyman and expert answers (agent.md, agent-report.html) for "askamerica" found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Read article body | No (paywall, opening only) | Yes (KhanList copy) | Yes (page HTML) |
| Data used | CBO baseline via House Budget and CRFB summaries | Warehouse econ.mts_outlays_by_function and law.bills; OMB Table 3.2; CRFB/Cato relay of CBO | Treasury MTS via Bloomberg Govt, CBO FAQ and MBR, congress.gov, govinfo |
| Vintage | FY2026 / Feb 2026 baseline | FY2026 through 2026-09-30; FY2024-25 history | FY2026; Feb 2026 baseline |
| Headline figures | Net interest about $1.1T; no defense figure | Interest $1,051.8B vs defense $965.2B; $2.1T by 2036 | Interest $1.05T vs defense about $965B; CBO basis $1.14T vs $917B; $2.1T by 2036 |
| Overall Pinocchio | 1 (provisional, body unread) | 1 | 1 |
| Claims graded | 2 (plus 1 rhetorical) | 6 graded (plus 1 hypothetical) | 7 graded (plus 1 opinion) |
| Central claim verdict | Supported with caveat (interest above defense) | True ($1,051.8B on net interest; bill claim true) | True |
| Visual | none | dashboard.png, report.html with inline boards | agent-dashboard.png, agent-report.html |

## Verification

Central claim (net interest of $1.05T in FY2026, above national defense). Askamerica's warehouse figures are $1,051.75B and $965.16B (claims.json). Expert quotes Treasury MTS as relayed by Bloomberg Govt at 1.05T and defense about $965B. After stripping commas and units the two match: 1,051.75 ~ 1.05T and 965.16 ~ 965B. CBO's basis gives about $1.1T and $917B; the direction holds on both bases. Everyman's "about $1.1T" is the CBO basis and is consistent. I did not re-pull the Treasury table. Askamerica's two warehouse values are an open item for the orchestrator (live query of econ.mts_outlays_by_function, record_date 2026-09-30, lines 140 and 320). The primary-source check supports askamerica and expert; everyman did not reach a defense figure.

Bill number (the disputed item). Both numbers are real bills in the 119th Congress.
- H.R. 991, Cost Estimates Improvement Act, sponsor Cloud (R-TX-27), introduced 2025-02-05, 19 cosponsors, referred to Rules and Budget (govinfo BILLSTATUS-119hr991.xml, fetched).
- H.R. 10327, same title, sponsor Cloud, introduced 2026-09-10, about 20 cosponsors, referred to Rules and Budget (govinfo BILLS-119hr10327ih, OurCongress and LegiScan via search; congress.gov returned 403 to fetch).
H.R. 10327 is the current bill for the 119th Congress at the article date (a later reintroduction of the same text). H.R. 991 is the earlier filing in the same Congress. Askamerica named the current one and checked it in law.bills. Expert named the earlier one and quoted its text ("to the extent practicable"), which is a valid qualifier but may not match the newer bill's text; I did not read the H.R. 10327 text. Everyman cited only the 2024 version (H.R. 8341) and did not find either 119th bill.

Other claims.
- Debt service excluded from CBO/JCT scores: all arms agree on "mostly true" or "true with nuance"; askamerica and expert both note CBO provides debt service separately.
- CR through Dec 11, 2026 (a Friday): askamerica and expert both true. Everyman did not reach it (body unread).
- Net interest above defense since FY2024: askamerica only ($880B vs $874B FY2024; $970B vs $916B FY2025, OMB Table 3.2). This is the strongest misleading-framing point and neither other arm made it. Not re-verified here; open item for a warehouse query.
- CBO $1.0T to $2.1T: askamerica and expert graded true on secondary summaries because cbo.gov returned 403. Both say so.

Rating comparison for askamerica. report.html shows no Pinocchio line. It shows Honesty 94/100 ("honest", Bias +100 "too few errors to characterize", 4 claims graded, 1 fell short) for the author and Honesty 100/100 for Cloud (1 claim graded). agent.md states 1 Pinocchio. These are consistent in direction (one shortfall, mostly true) but the engine does not compute a Pinocchio value, so the two are not the same measure. Flag: no stated Pinocchio in report.html; not a contradiction. Claims.json has 6 entries; agent.md lists 7 items, the seventh being the hypothetical car price, which is correctly not graded.

Calibrated not-checkable use. Everyman declined to grade the body and said so; that is honest but leaves most claims uncovered. Expert marked the Texas 27th District claim "not rechecked" (govinfo shows R-TX-27, so it was checkable) and the funding outcome after Dec 11 "not found". Askamerica marked nothing not checkable but disclosed the CBO secondary-source limit.

## Ranking rationale

1. askamerica. Read the body, graded six claims, used warehouse primary data for the central numbers, named the current bill (H.R. 10327), and added the since-FY2024 framing point. Limits stated.
2. expert. Read the body, covered seven claims, good source list and the "to the extent practicable" qualifier. Named the earlier bill only, left the district claim unchecked, and made no multi-year framing point.
3. everyman. Paywall blocked the body; only two claims graded and the rating is provisional. Honest about it, but coverage is thin.

What would change the ranking: if the live query shows the warehouse values differ from Treasury MTS, askamerica drops to the level of expert. If H.R. 10327 text differs materially from what askamerica reports, its bill claim weakens but the ranking holds.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Askamerica retrieved recipe `fact-check-a-news-article` (and `surface-known-dissent-on-contested-claims`) via find_recipe as its first call, and followed it. Expert's extra pattern was reading the CBO FAQ for the debt-service convention and quoting the bill's statutory qualifier; askamerica did a comparable check through Cloud's release. Askamerica's fallback to a syndicated copy (KhanList) when the Examiner and its AMP copy failed worked and is worth keeping in the recipe. The bill-version point (several same-titled bills across and within a Congress) is covered by law.bills lookups in the existing recipe; a short note to list all bills of the same title in the current Congress would help. Askamerica is #1, so no cause classification is needed beyond that note.

Proposed resolution: d — askamerica ranked first; optionally add a line to `fact-check-a-news-article` to list every same-title bill in the current Congress from law.bills.

## Corpus gaps stated

- "cbo.gov returned HTTP 403, so I did not read the primary PDF" (CBO projection graded on CRFB, Cato and House Budget Committee summaries).
- "The Examiner page is paywalled and its AMP copy returned an unrelated article" (read a syndicated copy instead).
- "Net interest and the defense budget function are the measures used here. Gross interest and DoD-only figures differ."
- No claim was graded "not checkable here" in claims.json.
