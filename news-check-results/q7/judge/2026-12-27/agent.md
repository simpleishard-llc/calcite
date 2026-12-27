# Judge — news q7, 2026-12-27

**Question/claim:** Fact-check https://montanafreepress.org/2026/12/22/malmstrom-sentinel-cost-increase/. Central claim: the Sentinel missile program is now estimated at $155 billion to $185 billion, more than double the original $77 billion.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.

Neither unaided arm cites askamerica.ai. A search for "askamerica" finds nothing in everyman's `agent.md`, expert's `agent.md` or expert's `agent-report.html`.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | One Pinocchio | Two Pinocchios | One Pinocchio (says Two is defensible) |
| Claims graded | 39 table rows, including quotes and not-checkable items | 33 in `claims.json`: 19 true, 8 mostly true, 1 partially false, 2 unsupported, 3 not checkable | 35: 16 true, 8 mostly true, 4 imprecise or misleading, 2 false or unsupported, 5 not checkable |
| Central claim | Range true (2020 dollars); "more than double" mostly true | Mostly true; $155B is 1.99 times $77.7B | Mostly true; $155B is a target, $185B the baseline |
| $1.39B bill | True but incomplete; $138.5M is the FY2027 line | True; $138.5M already appropriated (P.L. 119-163), still tied to authorization | Imprecise; $138.5M already appropriated |
| "150 to 230" silos | Doubtful; guesses the arithmetic | Unsupported; no source for 230 | Unsupported; guesses the arithmetic |
| "As many as 15" alert facilities | Outdated or unsupported | Mostly true | Imprecise; 2023 plan |
| Data used | Web | Web, plus law and officials tables | Web, govinfo, appropriations statement, roll call |
| Visual | None referenced | Chart, board, report | Board and report |

## Verification

**Central claim.** The Air Force release, read through the Mirage News copy, gives total acquisition cost "ranging from $155 billion to $185 billion". It calls $155 billion the "target achievable cost" and $185 billion the "baseline resourcing estimate". Search results from trade and wire coverage give the 2020 estimate as $77.7 billion and the dollar year as 2020. This supports all three arms. 185 / 77.7 = 2.38 and 155 / 77.7 = 1.99, so "more than double" is a hair short at the low end. All three catch the missing dollar year and the target/baseline difference in some form.

**Construction money.** The FY2027 military construction explanatory statement (p. 71 of the PDF) lists Malmstrom Sentinel land acquisition at $43,500 thousand and the operations and maintenance complex at $95,000 thousand, total $138,500 thousand. The enrolled H.R. 1520 funds Air Force construction "as currently authorized by law".

- Expert and askamerica found that the money was enacted on 12 December. This is a major omission in the article.
- Everyman did not. It correctly gives $138.5M as the FY2027 amount in the bill, but misses that the same amount was separately appropriated. Everyman also relied on a third-party mirror (ndaa.ai) for the bill figures.
- Askamerica says the money still depends on authorization. The enrolled wording supports that. Expert left the point open.
- Both lines are marked "(INC)" in the statement. Askamerica calls both "new authorization requests". I did not check that against the Air Force budget book.

**Alert facilities.** Air & Space Forces gives 24 launch centers across three wings after the restructure. The article's "as many as 15" for Montana does not fit that total. Everyman and expert tested it this way. Askamerica graded it "mostly true", noted only that the federal notice gives no count, and never mentions the 24.

**Silos.** The Air Force SEIS page gives up to 30 new sites on acquired land, up to 60 at the former 564th sites, and a 150-silo operational configuration per field. No arm found a source stating 230. The outlet's own 12 November story, which askamerica requested (the log shows no content), gives 150 active silos, 50 in the 564th squadron and up to 30 new sites. Those sum to 230. Expert proposed that sum as a guess. Everyman guessed "about 80 candidate sites on top of 150". Askamerica stopped at "no source was found". "Unsupported" is fair as a source finding, but the likely origin of the figure matters for the reader.

**Minuteman III since the 1960s.** All three give 1970 for Minuteman III. Askamerica (partially false) and expert (false) grade it accordingly. Everyman calls it "mostly true", which is lenient.

**$77B to $140B before the review.** Expert says the review was triggered by a unit-cost breach and that $140.9B came out of it. Askamerica notes the same but still grades the sentence "true". Everyman grades it true without the point.

**GAO 2050.** Askamerica and expert note that GAO says "may need to", not "expected". Everyman grades it plainly true.

**Smith on operating-capability criteria.** Askamerica alone grades the substance apart from the quote's wording (unsupported: no source read states the old and new criteria). Everyman and expert check only that he said it.

**Askamerica rating check.** The engine-computed scores in `report.html` for the author's claims are "Honesty 91/100 — honest" and "Bias +20/100" (21 graded, 7 fell short). The report shows no separately computed Pinocchio value. "Two Pinocchios" appears in its summary text and in `agent.md`. A 91/100 "honest" score sits in tension with that grade; the arm's stated reason for concern is its misleading-framing finding.

**Askamerica wording defect.** The headline says "1 claim could not be confirmed" while the table has two unsupported rows. `agent.md` discloses this and blames the report engine.

**Stale vintages or wrong tables.** None found in any arm. Askamerica's warehouse queries covered bill status, a committee seat, the delegation and one U.S. Code section. None of its cost figures came from the warehouse.

**Open items for a live query.** None affect the ranking.

## Ranking rationale

**1. expert.** Widest use of primary documents: bill texts, Senate roll call, enacted appropriation, explanatory statement, SEIS page. It gets the four points that matter most beyond the central claim: the enacted $138.5M, the 1970 date, the superseded alert-facility count and the weak silo range. It alone grades the reversed order of the $140B figure. Its weak spots are leaving open whether the money needs authorization and resting several small points on search excerpts.

**2. askamerica.** It finds the enacted $138.5M and adds the authorization condition, which is the best treatment of that point among the three. It also catches the GAO wording and the Smith criteria claim. It ranks below expert because it passes the alert-facility count as "mostly true", does not try to rebuild the 230 figure from the site categories it quotes, and marks the $1.39B sentence "true" with the omission only in the note. Two Pinocchios is harsh for a piece whose central claim it grades mostly true, but the arm explains its framing finding.

**3. everyman.** Sound central verdict, clear writing and a good explanation of the silo range. It misses that $138.5M was already enacted, which matters to a Montana reader even though the money is still tied to authorization. It is lenient on the Minuteman III date and misses the GAO hedge. Its alert-facility finding is better than askamerica's, but that does not offset the funding miss.

**What would change the ranking.**
- If the $138.5M could be spent without the stalled bill, askamerica's authorization condition would be wrong, and the gap to expert would widen.
- If an Air Force document confirmed about 15 alert facilities rebuilt at Malmstrom under the restructured plan, askamerica would gain on both other arms.
- If everyman had found the enacted appropriation, it would likely pass askamerica on the alert-facility point.

## Severity invariant

No severity flag. Askamerica ranks above everyman.

## Recipe check

- **Superseded local counts.** Everyman and expert tested the local alert-facility count against the restructured program-wide total. Askamerica did not. The recipe `fact-check-a-news-article` covers part of this in step 44(a), which says to re-test "plans to" and "expected" lines against the newest dated update. The arm was served the recipe and did not apply that step to the count. Broaden step 44(a): "When a program or project has been re-baselined or restructured, find the current program-wide count of each physical item the piece counts locally and the number of sites sharing it. Test the local figure against that total and share. Do not grade a local count as holding from an earlier plan's document, or from a newer notice that gives no count."
- **Unsourced range.** Expert and everyman tried to rebuild the range from its parts. Add to the same step: "When no source states a figure or range the piece prints, add up the published site or item categories, including those in the outlet's own earlier coverage. Say which sum reproduces it, marked as inference, and what that sum counts (options or planned builds)."
- **Method.** These rest on agency project pages, environmental filings and the outlet's earlier stories, read with `web_search` and `web_fetch`. No warehouse table was found for this measure.
- **Cause.** (b). The deciding evidence was reachable with the connector arm's tools; the SEIS site counts were already in its answer. The missing Sentinel tables did not cause the loss.

Proposed resolution: b — broaden step 44 of `fact-check-a-news-article` so local counts from an earlier plan are tested against restructured program totals, and unsourced ranges are rebuilt from published categories.

## Corpus gaps stated

- `agent.md`: "**Not in the warehouse:** no table found holds Sentinel cost estimates, silo plans or missile history."
- `report.html`: "No table holds Sentinel cost estimates, silo plans or missile history, so those rest on government documents and news sources listed with each claim."
- Downing quotation, not checkable: "An opinion about what matters and what should be done, which no evidence can test."
- Alme quotation, not checkable: "A statement of political belief and future intention, which no evidence can test."
- Forstag quotation, not checkable: "A personal reaction and policy preference, which no evidence can test."
- Sheehy's non-response, not checked: "because it is a private exchange."

The last four are limits of the claim type, not warehouse gaps.
