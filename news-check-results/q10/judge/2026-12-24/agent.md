# Judge — news q10 Juneau Empire column, Alaska Senate race money and spending limits, 2026-12-24

**Question/claim:** Fact-check https://juneauempire.com/2026/12/23/my-turn-alaska-may-be-ready-to-get-big-money-out-of-politics

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers for "askamerica" returned nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | Two Pinocchios | Two Pinocchios | Two Pinocchios |
| Claims graded | 24 rows | 34 assertions (19 true, 7 mostly true, 4 partially false, 3 unsupported, 1 not checkable) | 38 (16 true, 7 mostly true, 5 misleading, 6 false, 1 unsupported, 1 not checkable, 2 opinion) |
| Central money claim ($138M) | Outdated and understated | Mostly true, later data above $160M | Misleading |
| Data used | VoteLog, FEC API, news, search excerpts | VoteLog, warehouse FEC/BEA/CPI/bills, session law, court opinions | FEC bulk files, VoteLog, Census, BLS, session laws, court opinions, election report |
| Money window | Candidates to Nov. 23 (about $58.9M) | Candidates to Nov. 23 ($57.6M), outside about $105.6M | Candidates to Nov. 23 ($57.6M), totals $152M to $166M |
| Vote share | 72.2% from a search excerpt | 71.98%, unofficial | 72.20%, official report |
| Visual | None | One chart and two figure cards, plus an interactive report | Multi-panel board |

askamerica's `report.html` states "two Pinocchios", which matches `agent.md`. The engine's own scores are Honesty 75/100 (capped by the central claim, 88 before the cap) and Bias +38. The claim counts in `agent.md` match. No mismatch.

## Verification

**Central claim.** I treat the $138M Senate total, with its $43.5M candidate part, as the central checkable figure. The primary source is the FEC bulk all-candidates file (`weball26.zip`), downloaded for this review:

- Peltola disbursements $43,546,305, through 11/23/2026.
- Sullivan disbursements $14,019,636, through 11/23/2026.
- Total $57.57M.

So $43.5M is not the two campaigns' final figure. It equals both campaigns at Oct. 14 ($43,544,805 on the VoteLog page, which I fetched), and the page shows $138,146,280 as of Nov. 3. This supports expert ("Misleading") best. askamerica has the same corrected numbers but grades $138M "mostly true", $43.5M "mostly true" and $187 "true". A total short by at least $14M deserves a harder grade. everyman's verdict is right. Its $58.9M comes from an FEC API call that I could not re-run (demo key rate limit), and the bulk file does not reproduce it. I did not recompute outside spending.

**1999 court reasoning on non-Alaskan money.** A full-text copy of State v. Alaska Civil Liberties Union (hallapproved.com) speaks of preventing non-resident contributors "from drowning out the voices of Alaska residents", and says nonresident contributions "can cumulatively overwhelm Alaskans' political contributions". The column's sentence is supported.
- expert: "True", correct.
- askamerica: "unsupported", wrong. Its note says the text that loaded may be partial. A claim it could not read should not have been graded as lacking support.
- everyman: "Mostly true" with the wording unconfirmed.

**"Undue influence" of large donors.** The 2018 Ninth Circuit opinion says it "no longer suffices to show that the limitation targets 'undue influence' in politics", cites McCutcheon on a person "who spends large sums", and concludes that preventing "undue influence" "is no longer a legitimate basis for restricting contributions". The out-of-state wording is the application to the nonresident cap.
- askamerica: "Mostly true". This fits the text best.
- everyman: "Misstated context". Too harsh.
- expert: "False". Too harsh, and it counts this among the outright errors behind its rating.

**1974 cap.** The session law (ch. 76) sets 40 cents per resident for governor and lieutenant governor only, and $1 per constituent divided by seats for legislators. askamerica and expert are right. everyman left it "plausible, figure unconfirmed" and missed a real error.

**Ballot measure.** The state summary report shows 117,962 yes, 72.20%. expert and everyman match. askamerica's 71.98% is an unofficial figure. The verdict is unaffected.

**Utah.** The enrolled S.J.R. 7 is from the 2025 General Session. All three arms are right.

**25 states.** The Wikipedia list includes Alaska. Only everyman says so.

**Other points.**
- The certiorari date (Feb. 22, not Feb. 23): I did not re-check it. expert and askamerica cite the Court's Journal.
- expert labels the 1975 "guidelines" claim "Not checkable". It is a factual claim, so the right label is unsupported or unconfirmed. askamerica and everyman label it better.
- expert calls DGA $1.25M "Misleading" because the recipient group later spent $4.4M. Spending and gifts are different measures, so this is weak.
- askamerica grades "It didn't have to be this way" as its central claim, "partially false", and caps its honesty score on it. The line is a rhetorical transition, close to opinion, and this is a doubtful thing to grade.
- everyman did not grade the 2018 "campaign spending was the equivalent of free speech" rationale, which both others find wrong. It also has no verdict on "voters have consistently demanded", the pending bills in Congress, the war-chest claim or the $3,000 nonresident cap. It says its page reader did not give the full column.

## Ranking rationale

1. **expert.** Widest coverage, sharpest grading of the stale money figures, correct on the 40-cent cap, the 1999 reasoning, the official vote share and Utah. It adds the 2003 and 2006 changes in the limits, the 2019 remand, lapsing bills and an Alaska poll. Faults: "False" on the large-donor sentence, "False" on $43.5M where "stale" is the fairer word, and two weak labels (1975, DGA).
2. **askamerica.** Good primary-source work and the best single framing point: state limits never governed the U.S. Senate race, which is most of the money, and contribution limits do not cap independent spending. Neither other arm says this. Its large-donor grade is the best of the three. It falls behind expert on the wrong "unsupported" for the 1999 reasoning, lenient grades on the central money figures, the unofficial vote share and the doubtful central-claim choice.
3. **everyman.** Honest about its limits and caught that Alaska is already among the 25. It has the thinnest coverage, missed the 40-cent error and the speech rationale, leans on search excerpts and has no visual.

**What would change the ranking.** If the central claim is taken to be the column's argument about state limits, and not the $138M figure, askamerica's Senate-race point weighs more and it could pass expert. A fix to its 1999 grade and harder money grades would also put it first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth teaching:

- expert found a second full-text copy of the 1999 opinion and confirmed the court's reasoning. askamerica searched a partial copy and graded the claim "unsupported".
- askamerica's test of whether the cited state limits could reach the money described is a good pattern, and it already did it.

`fact-check-a-news-article` covers this area. It says a document that cannot be read must be reported as not read, and it gives ways to find other copies of articles and reports. askamerica did not apply that to a court opinion that loaded only in part. The recipe should be broadened for court opinions:

1. When a claim paraphrases a court's reasoning, check that the fetched copy is complete (the disposition and any signature or separate opinion are present).
2. If not, run `web_search` on the case name plus reporter citation and `web_fetch` another full-text copy.
3. Use `find` on content words and synonyms of the paraphrase, not only its wording (for example the parties affected and the harm named).
4. If no complete copy loads, say the opinion was not read in full. Do not grade the claim "unsupported".

Cause: (b) reachable pattern not used.

Open item for the orchestrator (does not affect the rank): askamerica reports that `fec.independent_expenditures_current` has 334 Alaska Senate rows with null `transaction_date`, worth $41.9M, and it set its warehouse sum of $109.7M aside as possibly duplicated. expert's de-duplicated bulk-file sum ($96.6M plus $11.8M) is close to $109.7M, which suggests the undated rows are mostly real. A live check should confirm this and see whether another date column is populated.

Proposed resolution: b — broaden `fact-check-a-news-article` so a partly loaded court opinion leads to a search for a complete copy before any "unsupported" grade on its reasoning.

## Corpus gaps stated

- "The warehouse was used for FEC money, population, CPI and federal bills. State law, court rulings, governor-race money and ballot results were checked against outside sources."
- "A warehouse sum of independent expenditure rows runs about $109.7M and may include duplicates. A duplicate check filtering on a non-null transaction date excluded 334 undated rows worth $41.9M ($67.9M without them). Neither sum is used for grading."
- Catalog searches recorded in `claims.json`: "Alaska state campaign contributions governor race APOC independent expenditures" and "Alaska ballot measure election results 2026".
- "Unsupported" grades: the 1975 guidelines ("Its full text could not be retrieved"), the 1999 reasoning ("The wording was not found in the opinion text that loaded, which may be partial"), and "voters have consistently demanded" ("no statewide vote adopting overall spending caps or nonresident limits was found").
- "Not checkable here", delegation support: "A forecast about future intentions that no present evidence can test."
