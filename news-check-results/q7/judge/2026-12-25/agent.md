# Judge — news q7, 2026-12-25

**Question/claim:** Fact-check of Government Executive, "The new IGs have oversight experience, but concerns about independence persist" (Dec. 22, 2026).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search of the everyman and expert answers for "askamerica" finds nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Senate roll call, committee documents, Public Citizen, outlets, unofficial transcript | Same kind of documents plus warehouse roll call and nomination records | Same kind of documents plus Senate confirmed list, GovExec earlier stories, Raw Story, a former IG's column |
| Vintage/window | Checked Dec. 25 | Checked Dec. 25 | Checked Dec. 25 |
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 31 | 24 | 37 |
| Verdict on central claim (experience, independence concerns) | Holds | True | Holds |
| 50-47 vote, 4 IGs | Confirmed | Confirmed (warehouse and senate.gov) | Confirmed |
| 13 IGs this term | "Consistent", not counted | True, counted in warehouse | True, counted on Senate list |
| "Several" in subheading | Overstated (2 of 4) | Partially false (2 of 4) | Not graded as a separate claim |
| "Largely criticized" | Confirmed (missed) | Mostly true, overreaches | Overstated |
| Visual | None | Report with 2 charts | Report and dashboard |

## Verification

Checked against primary or near-primary pages today.

- Senate roll call 331 (senate.gov): Dec. 20, 2026, 12:46 a.m., 50 yea, 47 nay, 3 not voting, 103 nominations, with Ledbetter, D'Avanzo, Priebe and Steinau listed. All three arms are right.
- Central claim: the roll call proves the confirmations. "Concerns about independence persist" is supported by the July 23 Warren release and Blumenthal's Nov. 19 questions ("this question is a test of independence"). This supports the verdict all three arms gave.
- Priebe, unofficial transcript and GovExec's Nov. 19 story: "Joe Biden won the popular vote and was certified to be the President." All three report the omission correctly.
- D'Avanzo: the transcript has "I do know that Joe Biden was certified as president". All three report it.
- Steinau: the raw transcript text has "I would say Joe Biden. Like I said, I don't know the numbers". everyman says he said he did not know the numbers "before naming Biden"; the transcript shows the reverse order. This is minor.
- Steinau, "elected president": GovExec's Nov. 19 story says he said Biden "was elected president in 2020". The unofficial transcript gives the words "elected president" to D'Avanzo, and Raw Story quotes only "I would say Joe Biden" from Steinau on the vote. askamerica's "mostly true" is supportable. Its agent.md does not say that GovExec's earlier story words it differently; expert does.
- Warren quote: the Banking minority release (July 23, 2026) carries "failed to demonstrate that he understands" in its own narrative, not inside a Warren quotation. everyman caught this nuance. The article says "contending in a statement", so no grade changes.
- 13 IGs: expert (Senate list) and askamerica (warehouse, 13 names) reach the same count by separate routes. No live query is needed.
- No headline number was found fabricated.

askamerica rating check: report.html shows "Rating: 1 Pinocchio" and agent.md states 1 Pinocchio. No mismatch.

Two problems in the askamerica report:

1. The published headline reads "very biased and mostly accurate". The label comes from the engine (`ClaimScoring.verdictClause`): bias +80 on three errors, two of them "mostly true", with `MIN_FOR_LABEL` = 3. agent.md itself says the words overstate the case. A reader of the report does not get that caution. The headline also contradicts a 1 Pinocchio grade in tone.
2. The page prints engine plumbing to the reader: "Overrode Jev's score because Positional mismatch: the score_claim call paired here by order scored a different claim". This appears on several claims. It comes from the call-order fallback in `McpServer.enforceScoreClaimAgreement`, which paired unscored claims with unrelated score_claim calls and forced override text.

Calibration on "not checkable": none of the arms graded a claim true or false where no evidence was possible. askamerica graded Ledbetter's $100 million "unsupported" while saying the quote is accurate. That is correct in substance. expert and everyman treat it as quote-verified with the amount unaudited.

## Ranking rationale

1. **expert.** Catches the "largely criticized" overreach. Its extras over the others: a former IG's favorable view of Steinau, the truncated statute quote and the point that "despite" implies a breach no source shows, the disclosed transcript conflict, and the 13 counted on the Senate's own list. The Priebe omission, the GAO Vacancies Act finding and D'Avanzo's certification remark are found by all three arms. It has one real miss: it does not grade the subheading's "several", which the other two caught and which is the piece's clearest overstatement. Its higher claim count is mostly finer splitting and is not counted in its favor.
2. **askamerica.** Grades both the subheading and the "largely criticized" sentence correctly, so on claim coverage it matches or beats expert. It verifies the count and the vote from records. It is second because its published top-line verdict calls the article "very biased", which the evidence does not support and its own agent.md disowns. That is a fault in the central verdict. The internal scoring notes on the page are a smaller fault.
3. **everyman.** Clear and readable. It also finds the Priebe omission, the GAO finding and the certification remark, and adds the Warren attribution nuance. It marks "Democrats and experts criticized" as Confirmed and misses the "largely" overreach. It does not count the 13. It discloses that it did not have the article's full verbatim text.

**What would change the ranking:** askamerica would rank at or above expert with a headline that carries no bias label. everyman would pass askamerica only if the "very biased" headline were judged worse than missing the "largely" overreach.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Counting a quantifier over a named group ("several", "largely criticized them") member by member found the main fault. askamerica and expert did it; everyman did it only for the subheading. A keyword search of `fact-check-a-news-article` finds no explicit step for this. A short addition would be: when a claim says "several", "most" or "largely" about a named set, list every member with the evidence for or against each.
- expert searched for an outside counter-view on a nominee the piece's critics did not address. `surface-known-dissent-on-contested-claims` covers this and was served to askamerica. No new recipe.
- expert disclosed that the outlet's earlier story and the transcript attribute a phrase to different speakers. Worth one sentence in `fact-check-a-news-article`: when two sources differ on who said a phrase, say so.
- askamerica did not rank first. The cause is what the engine put on the page, not data. The warehouse tables used (law.member_roll_call_votes, officials.nominations) answered what they cover.

The main fix belongs in the engine (the brief names McpServer.java; the label is built in `ClaimScoring.verdictClause`): do not attach "biased" or "very biased" when the errors are few or mild, for example by requiring a minimum amount of lost credit as well as a count.

A second, smaller fix: `McpServer.enforceScoreClaimAgreement` should not pair score_claim results with claims by call order, and override text should stay off the published page.

Proposed resolution: c — require a minimum amount of lost credit before the engine headline says "biased" or "very biased".

## Corpus gaps stated

none. askamerica states a scope limit ("AskAmerica data covered the vote, the confirmation count and the Kirk and Ueland nomination status") and says no independent record of the $100 million was found, but it claims no missing table and grades nothing "not checkable here".
