# Judge — news q4 ihe-radcliffe-survey-research-grant-disruptions, 2026-12-11

**Question/claim:** Inside Higher Ed (2026-12-11) reports a Radcliffe faculty survey: 39% of federally funded research faculty had a grant canceled or frozen, 73% strongly disapprove of administration higher-ed policy, plus protest, ideology and response-rate figures.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). Grep of everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Radcliffe landing page only; PDF unreadable | Full 62-page PDF with page cites; one NSF warehouse query as context | Radcliffe page and full PDF; grant-witness.us |
| Pinocchio grade | 1 | 0 | 0 |
| Claims graded | 12 rows (7 supported or partly, 1 "possible discrepancy", 4 not checkable) | 15 in claims.json (13 true, 1 mostly true, 1 unsupported) | About 12 figures listed as matched, 1 not checkable (summary format, no per-claim table) |
| Central verdict | Supported (39% matches "just under 40%") | True, with self-report caveat | True, with caveats |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

I extracted the paper PDF text myself. It says "just under 40 percent reported having had one" grant cut, "Eight out of ten respondents whose grants had been cut", response rate "7.75 percent", and "82 percent—either strongly disapprove (73 percent) or" somewhat. This supports askamerica and expert on every point checked.

Everyman flagged a possible discrepancy: 73% in the article versus 82% on the landing page. The paper shows 73% strongly and 82% total, so the article is right and no discrepancy exists. Everyman also left the 7.75%, 30%/19%, 63%/46% and 47/28 figures "not checkable" because it could not read the PDF. Those are checkable and true. That is a calibrated disclosure, but it is coverage lost to a tooling limit and a 1-Pinocchio grade that is too harsh.

Askamerica: the engine rating in report.html is "0 Pinocchios", same as agent.md. No mismatch. Its one unsupported claim (Scott Delaney remark) is correctly not graded false. Its 24% vs 22% business-faculty item is graded mostly true with the 22% unverified, which is honest. The NSF query (11,687 to 9,249 awards, FY2024 to FY2025) is labeled context only; I cannot re-run it (open item for the orchestrator), and it does not test the survey.

Expert: same numbers as askamerica, same Delaney handling, but fewer itemized claims and a thinner write-up.

## Ranking rationale

1. expert: correct 0-Pinocchio verdict, full PDF read, all figures matched, Delaney marked not checkable, clear cautions (3,900 vs 4,432 base).
2. askamerica: same correct verdict and evidence, with the most complete per-claim coverage (15, with page cites) and an extra claim caught (business faculty 24%/22%). Its warehouse query adds little. It is close to expert; placed second because the expert answer is equally correct and the NSF context row is a weak link to a self-reported survey.
3. everyman: could not read the PDF, graded 1 Pinocchio, raised a false 73% vs 82% discrepancy and left many claims unchecked.

What would change the ranking: if the open NSF figures were wrong, askamerica drops no further than second. If the orchestrator weighs coverage and page cites over the thin expert write-up, askamerica moves to first. This is a near tie between the top two.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Nothing the unaided arms did exceeded askamerica. Expert's approach (read the full PDF) matched askamerica's. The relevant existing recipe is the news fact-check one near recipes.json line 1019 ("fact-check contested claim"), which covers central-claim handling; the warehouse has no faculty survey table, so the right path was the primary paper, which askamerica took. Askamerica is not #1 only by a narrow margin.

Proposed resolution: d — no actionable cause; expert and askamerica reached the same correct verdict from the same primary paper, and the gap is presentation depth.

## Corpus gaps stated

- "search_catalog found no warehouse table with faculty survey results, so I graded against the paper itself."
- Business faculty "22 percent liberal" figure and "eight other areas" count: "not found by text search" (paper text, not a warehouse gap).
- Scott Delaney remark: "unsupported. It is a private interview remark with no published source."
