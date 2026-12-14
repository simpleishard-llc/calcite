# Judge — news q1, Bridge Michigan "Michigan sells nicotine to underage buyers at one of nation's highest rates", 2026-12-14

**Question/claim:** Fact-check the Bridge Michigan article (https://bridgemi.com/michigan-health-watch/michigan-sells-nicotine-to-underage-buyers-at-one-of-nations-highest-rates/). Central claim: in FDA decoy checks from Oct 1, 2025 to Sep 30, 2026, Michigan clerks sold in 857 of 2,974 checks (28.8%) against 12.8% nationally.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. Grep for "askamerica" in the everyman and expert answers found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web summary of article; Synar and 2018 MDHHS release | FDA CMP table, FDA contract list, HFA analysis of HB 5370, Michigan Legislature bill record, 18 linked pages | Web snippets, SB 462 Senate analysis, MDHHS Synar report |
| Window | Article's own window | Article's window; contract list 2011 to 2026 | Article's window; Dec 2025 Senate vote |
| Pinocchio grade | 1, provisional, low confidence | 1 (engine and agent.md agree) | 1, provisional |
| Claims graded | 13 rows | 10 claims in claims.json (5 unsupported, 3 true, 2 mostly true) | about 6 addressed, 8 listed not checkable |
| Verdict on central claim | Not checkable; arithmetic right | Unsupported (FDA database returned empty page); arithmetic right | Not checkable; arithmetic right |
| Headline findings | None verified | Fines $365 and $14,602 true; NTSO 5+ violations in 36 months true; no license true; MDHHS has held an FDA inspection contract since 2011, contradicting "no state agency works with FDA" | "Outlier" on licensing holds, "only state" would not; Senate passage consistent |
| Visual | None | report.html with board | agent-report.html, dashboard png |

## Verification

Central claim: I searched for an independent source. The only hits restate Bridge's own analysis (857 of 2,974, 28.8%, 12.8% national). The FDA Tobacco Compliance Outcomes database is script-rendered and could not be read by any arm or by me. So the central verdict is "unverified, arithmetic consistent." All three arms reached that same verdict. No arm graded the central claim true or false without evidence. 857/2,974 = 0.2882, and 28.8/12.8 = 2.25, so the arithmetic is right on all sides.

Legislature check (your disputed item). Both arms are right, about different bills. From the Michigan Legislature bill pages:
- SB 462 (Singh introduced; licensing to sell at retail): Senate passed 12/18/2025, roll call 352, 19 yeas, 16 nays. SB 465 passed the same day (roll call 353, 19-16 per Michigan Votes). Both went to House Regulatory Reform.
- SB 466 (Cavanagh introduced; tie-barred with 463, 464, 465; its text is a reference change in the Age of Majority Act): Senate passed 4/22/2026, roll call 62, 20 yeas, 15 nays; referred to House Regulatory Reform.
So askamerica's "SB 466 passed 20-15 on 2026-04-22" is accurate, and expert's "SB 462 and 465 on 2025-12-18" is accurate. The substantive licensing bills are 462 and 465, so expert named the better anchor; askamerica cited a companion bill. Both support the article's line that the Singh-led package passed the Senate and sits in House committee. Neither is wrong.

Other checks. The MDHHS-FDA contract finding (askamerica) rests on FDA's contract list; I did not re-fetch it, and it is the arm's own primary-source reading. The Synar 2018 figure (89.9% refusal) appears in everyman and expert and matches the MDHHS source they cite. Expert's "9 to 10 states without licensing" and askamerica's HFA reading were not independently re-checked. No stale-vintage or wrong-table issue found.

askamerica engine rating versus agent.md: report.html says "Overall rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio." No mismatch. The agent.md headline says "5 claims could not be confirmed," which matches the 5 "unsupported" entries in claims.json.

## Ranking rationale

1. askamerica. It graded 10 claims with primary sources: the FDA penalty table, the FDA NTSO rule, the Legislature record, and the HFA analysis for no licensing. It found something neither other arm found: the MDHHS contract with FDA since 2011, which undercuts the article's line that no state agency works with FDA on checks. Its "unsupported" use is calibrated: it marked the FDA-database claims unsupported rather than true or false and said so. It also flagged that the fine and order rules are federal, and that the ranking mixes a count rank with a rate rank.
2. expert. It verified the Senate action and the licensing "outlier" framing, and raised the non-random sample and Synar caveats. It covered fewer claims and checked no penalty figures, and its sourcing is thinner (search summaries).
3. everyman. It marked 11 of 13 claims "not checkable" and did not try the legislature site, the FDA penalty table, or the licensing record, all reachable. It said so ("legislature site not checked"), which is honest, but the coverage is weak. It did add the Synar comparison and the small-sample caveat.

What would change the ranking: if the FDA database were readable and showed a figure different from 857 of 2,974, the arm that calibrated best would still lead, but a live check by the orchestrator of the MDHHS contract line could change askamerica's standing if it proved wrong. A legislature-record error in askamerica would also lower it.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth noting: askamerica read all linked pages and the FDA contract list (strong). Expert named the substantive bills (SB 462 and 465) where askamerica named a technical companion (SB 466). No existing recipe covers news fact-checks of FDA compliance data; grep of recipes.json for "tobacco" and "fact-check" found no match for this topic. The FDA tobacco compliance database is a gap: askamerica stated "No warehouse table holds FDA compliance checks." A warehouse-native fix is a new FDA tobacco retailer compliance table (public inspection export) under the existing FDA schema, which would let the engine recompute the 28.8% and rankings directly. As a method note for the bill-vote claim: use the bill record for every bill in a tie-barred package, not only the first hit.

askamerica is #1, so no cause classification is needed beyond the corpus gap above.

Proposed resolution: a — add an FDA tobacco retailer compliance-check table (state and city grain, with outcome by retailer type) so the headline figures can be recomputed.

## Corpus gaps stated

- "The warehouse has no FDA tobacco compliance table (three catalog searches)." (central claim, Detroit rate, state ranking, retailer-type rates)
- "Needs the FDA city-level database; could not be read; the catalog query returned only unrelated EPA/FDA-drug tables." (Detroit 55.3% of 235)
- "State ranking needs the FDA database; catalog returned no matching table." (fifth-most violations, 17th in checks)
- "All depend on the FDA compliance database, which could not be read; no warehouse table." (Florida, Nevada, Ohio, Indiana, Wisconsin, North Carolina, cities, retailer types)
- "The FDA database is a script-rendered app, so the core figures were not recomputed." (Limits)
- "The CDC and National Academies pages returned 403." (licensing context sentence)
- Store counts "four in Michigan of 16 nationally" for no-tobacco-sale orders: "rest on the unreadable database and are unverified."
