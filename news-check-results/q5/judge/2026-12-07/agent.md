# Judge — news q5 legistorm-revolving-door-staffers-to-lobbying-14-6-to-1, 2026-12-07

**Question/claim:** 556 congressional staffers entered lobbying in 2026 vs 38 lobbyists who joined Congress, a 14.6-to-1 ratio, highest since 2002 (prior record 10.2-to-1 in 2022); 2025 set a record with 882 staffers (LegiStorm, own database).

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). Grep of the everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article via WebFetch summary, one web search | Article, 5+ LegiStorm pages, Bloomberg Gov, one LDA warehouse query (not comparable) | Article, one web search of LegiStorm site |
| Vintage | Nov 30, 2026 article; earlier 2025 review (755) | Same plus Feb 2026 post (866), Aug 31 2026 YTD (388) | Article only |
| Claims graded | 5 | 7 | 5 (plus a context list) |
| Pinocchio grade | 1 (mostly accurate, unverified) | 0 (engine-computed) | 1 |
| Central claim verdict | Arithmetic ok; counts not checkable | UNSUPPORTED (single proprietary source); consistent with LegiStorm's own trajectory | Arithmetic ok; counts not checkable |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim, checked by WebFetch of the article: it states 556 staffers, 38 lobbyists, 14.6 to 1, prior record 10.2 to 1 (2022), prior midterm low 65, record 882 in 2025, all "LegiStorm data". No government series counts these moves, so no primary agency table exists. All three arms reached the same verdict: arithmetic right, counts only from the publisher. That is the correct verdict. Arithmetic: 556/38 = 14.63; 14.63/10.2 = 1.434; 1 - 38/65 = 41.5%; 433/76 = 5.70; 606/157 = 3.86. All arms match.
- Expert wrote "+43.1%" (14.6/10.2); the other arms used 14.63 and got 43.4%. Trivial.
- 2025 count: everyman found 755 (earlier LegiStorm review) vs 882. askamerica found 755, 866 (Feb 2026 post) and 882, and noted the prior high of 777 in 2007. Expert did not look. askamerica's claim 5 is graded "true" for the record, which is reasonable for 866 but 882 itself is a revision not independently checked; slightly generous.
- askamerica's claims.json holds 7 claims: 3 true, 4 unsupported (central, record status, "widened every midterm since 2010", "surpassed every prior midterm but 2022"). The agent.md says 0 Pinocchios, "engine-computed", honesty 100, bias 0. report.html carries the same headline and rating, so no mismatch between engine and agent.md. Calibration concern: 0 Pinocchios with the central claim unsupported and 4 of 7 unconfirmed is lenient next to the other two arms' 1. The summary sentence is also garbled ("...rest solely on LegiStorm's own data are balanced and accurate; 4 claims could not be confirmed").
- askamerica's warehouse number (4,683 lobbyists with a covered_position in 2026 LDA) is labelled not comparable and used only as context. It was not checked live; open item only if it is cited elsewhere.
- Everyman and expert both missed "disparity widened every midterm since 2010" as a gradable claim (expert mentioned it as context; everyman did not). Expert mentions it in the context list but not as a graded claim.
- Possible numerator caveat raised only by askamerica: the LegiStorm series may include members of Congress as well as staffers. Plausible, not verified.

## Ranking rationale

1. askamerica: widest claim coverage (7), best primary-source work (read LegiStorm's own earlier posts and traced the 755 to 866 to 882 drift; Bloomberg check), correct central verdict "unsupported", clear "not checkable" reasons, and the connector was used honestly (query labelled not comparable). Weaknesses: 0 Pinocchios is lenient, garbled headline, claim 5 slightly generous.
2. everyman: same correct central verdict, found the 755 vs 882 gap, good caveats (partial year, collapsing denominator). Fewer claims, and its one explicit rating is better calibrated than askamerica's. Single search only.
3. expert: correct arithmetic and caveats, calibrated grade, but least evidence work: no search beyond the site, missed the 2025 revisions, and lumped several claims into "not checkable" without trying. Its extra tooling added nothing here.

What would change the ranking: if the orchestrator judges the 0 Pinocchio rating a serious calibration failure, everyman could move above askamerica. A live check showing the 866/882 figures wrong would also lower askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` exists and covers this method. Gaps worth a note: when the central claim is "unsupported" the overall rating should not land at 0 Pinocchios; and the engine's summary sentence template produced a garbled headline when combining "rest solely on" with the "balanced and accurate" verdict text. No warehouse-native method exists for this claim (no staff-to-lobbyist move table; `law.lobbying_activity_lobbyists.covered_position` is free text only).

askamerica is #1, so no cause classification needed beyond the note above.

Proposed resolution: c — add a guardrail in the report rating logic so an unsupported central claim cannot yield 0 Pinocchios, and fix the headline sentence template.

## Corpus gaps stated

- "search_catalog found only LDA lobbying tables ... They hold covered_position free text, not staff-to-lobbyist move counts, so they cannot reproduce LegiStorm's figures."
- "No government series counts these moves, so the central figures rest on LegiStorm."
- Central claim: "Warehouse law.lobbying_activity_lobbyists (LDA) holds covered_position free text only, not a count of new moves, and cannot confirm 556 or 38."
- Claims 2, 6, 7 UNSUPPORTED: "no independent series found"; "Needs 2010, 2014, 2018 ratios ... no public page lists earlier ratios"; "Prior midterm counts not published."
