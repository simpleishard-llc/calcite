# Judge — news q7 commondreams-farm-bill-eqip-csp-cuts-1-36b, 2026-12-11

**Question/claim:** Common Dreams (2026-12-08): the farm bill text would cut EQIP and CSP by a combined $1.36 billion over three years (UCS) and delay the SNAP state cost shift two years (CBPP).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). Grep of the everyman and expert answers for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; article via summarizing fetch | Web sources; warehouse checked via search_catalog and found no 2026 data | Web sources, shell; article via summarizing fetch |
| Vintage | Dec 2026 | Dec 2026 | Dec 2026 |
| Claims graded | 10 | 18 (claims.json) | about 11 |
| Overall grade | 1 Pinocchio | 2 Pinocchios | 2 Pinocchios |
| Central claim verdict | $1.36B "supported as a UCS figure"; net effect "less clear" | "Partially false" headline: near-term cuts real, but net conservation funding rises about $750M and $2.3B of $2.4B in proposed cuts restored | UCS figure verified as UCS claim; headline "contested"; restoration noted, windows not reconciled |
| Not-checkable use | Page count, quotes, COOL "not checked" | Lists 403 sources (The Hill, CBPP, Mailchimp) and unread quotes | REAP, CBPP quote not checkable |
| Visual | none | report.html | dashboard png and report |

## Verification

Central claim, checked by web search today. The New Lede reports UCS director Kate Anderson criticizing the compromise for cutting EQIP and CSP by $1.36 billion over three years. The same coverage notes the bill restored some conservation funding versus the Senate draft. An SDPB segment dated Dec 7 says the text restores roughly $2.3 billion of $2.4 billion proposed to be cut across EQIP and CSP. So the $1.36B figure is real as a UCS statement, and the net headline "would cut conservation funding" is baseline-dependent. This supports askamerica and expert (2 Pinocchios, framing problem) over everyman (1 Pinocchio, "mostly accurate"). I did not find the bill text or a UCS statement itself in search; the UCS statement is verified by the arms only through ucs.org as they report. Open item for the orchestrator: none that needs a warehouse query.

Cross-arm checks:
- 1,370 pages: askamerica "Roll Call: '1,370-page package of compromises'"; expert verified (Roll Call, MPR); everyman "Not checkable here". Everyman missed an easy claim.
- SNAP delay two years: all three verified (FY2028 to FY2030 in everyman and expert).
- Save Our Bacon Act left out: all three verified.
- Thune package: all three verified; askamerica adds that later reports suggest the megabill was dropped.
- Shutdown date: askamerica and expert reconcile funding through Dec 11, lapse Dec 12. Everyman left it "partly supported" and needing a check.
- COOL for beef: expert verified (Roll Call); askamerica graded true; everyman "Not checked".
- Glyphosate review delay: expert verified (EPA deadline 2026 to 2031); askamerica graded true; everyman "Not checkable".
- Askamerica also graded Bayer/Monsanto, midterm results, 2018 last farm bill and the backlog claim. Expert covered 2018. Everyman covered none of these.

Askamerica claims.json versus report.html: 18 claims, three central. report.html states "Rating: 2 Pinocchios", matching agent.md ("Rating: 2 Pinocchios"). No mismatch.

Calibration: askamerica graded the midterm claim "true" from early counts (228-139 House, 54-44 Senate with two races open) and flagged them preliminary. It graded Thune "mostly true" after The Hill returned 403. These are mild stretches but disclosed. Askamerica graded the Jones Cox quote true on corroborating reports while saying the CBPP source was not read; expert called the same quote not checkable. Expert was better calibrated there. Neither arm graded a claim where no evidence existed without saying so.

## Ranking rationale

1. askamerica: widest coverage (18 claims), correct central verdict with both windows laid out (3-year EQIP/CSP minus $1.36B versus 10-year overall plus $750M), explicit list of unread sources, and its engine rating matches its stated grade. It checked the warehouse and honestly reported no coverage. Weakness: a few claims graded true on secondary reports.
2. expert: correct central verdict and 2 Pinocchios, better "not checkable" calibration on the CBPP quote, verified COOL and the glyphosate date. Fewer claims, and it did not reconcile the windows.
3. everyman: missed or skipped four checkable claims, and its 1 Pinocchio "mostly accurate" verdict under-weights the restoration evidence that the arm itself half noticed ("some EQIP funding was restored").

What would change the ranking: if the bill text showed net conservation cuts in the three-year window as the dominant reading, everyman's grade would move closer; if expert had reconciled the baselines it could tie askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. `surface-known-dissent-on-contested-claims` and `check-gross-vs-net-before-treating-as-disagreement` cover the main lesson here: the UCS cut and the restored-funding figure measure different windows and baselines, and askamerica handled that correctly. Expert's habit of cross-checking the EPA review deadline and COOL scope from Roll Call is a web method, not a warehouse pattern. The warehouse has no 2026 farm bill or conservation data, so this is a coverage question rather than a missed pattern. Askamerica is #1, so no cause classification is required beyond (d).

Proposed resolution: d — askamerica ranked first; no change needed, though a pending-legislation or USDA conservation-spending table would let such claims be checked from the warehouse.

## Corpus gaps stated

- "search_catalog found no 2026 data for any claim. officials.house_election_results and senate_election_results stop at 2024. EQIP, glyphosate and the SNAP cost-share delay are unmatched. Every claim was therefore graded from web sources read this session."
- "The warehouse carries no 2026 election, farm bill or conservation data (house_election_results and senate_election_results stop at 2024; EQIP is unmatched in the catalog)."
- Not read at source: The Hill, the CBPP statement and blog, and the Mailchimp link returned HTTP 403; ASPCA, Humane World, FOE and Environment America quotes not read at source.
