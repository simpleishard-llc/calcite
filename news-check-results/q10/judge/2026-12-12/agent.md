# Judge — news q10 commondreams-oracle-va-ehr-contract-ellison, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** Common Dreams, December 2026, on Larry Ellison's House testimony about Oracle's VA electronic health record contract, which grew from $10B to about $27B; quotes from Reps. Van Orden, Mace and Takano. https://www.commondreams.org/news/oracle-va-contract

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 2, askamerica 1, expert 2 Pinocchios. All three confirm the 2018 $10B contract and the roughly $17B ceiling increase to about $27B (through May 2031), and all three leave the "six patient deaths" figure unconfirmed (askamerica and expert note NPR says at least four).

## Ranking and reasons

**1. askamerica.** Read the article and, unlike the other two, the NPR and Politico (Yahoo copy) stories it links, plus CREW and Oracle's December 2 letter, so it could check most of the hearing quotes (Mace, Takano, Ellison, Sicilia, Goodlander, the Moskowitz email, Glueck). Its two sharpest findings: the piece treats a contract ceiling raise as a "cost overrun" and a floor ("at least $27 billion"), and an embedded tweet's "$28 BILLION from taxpayers" is Oracle's Cerner purchase price, not the contract (graded mostly false). It lists the omissions that matter (Ellison's denial of discussing the ceiling with Trump or VA; Oracle saying he was never invited before the subpoena). Weak spot: on Van Orden it confirms "I consider this fraud" but not "lied under oath", while expert found the reverse in Military Times; neither arm settled both phrases.

**2. expert.** Adds two useful facts askamerica lacks: an internal VA estimate of about $48B with sustainment (FedScoop), and that the "$100M" Ellison-to-Trump figure in the More Perfect Union material does not match WSJ's reported $45M. It makes the ceiling-vs-spending point too. But it read none of the linked NPR/Politico pages, so most quotes are "not checkable" or rest on secondary coverage.

**3. everyman.** Summary-only fetch, NPR and Politico not reached; it could not place Van Orden's or Mace's quotes and left the donation figure unchecked. It did note the 2018 award predates Oracle's ownership of Cerner, a fair framing point.

## What would change the ranking

expert would close the gap with the linked primary stories; its $45M check is the best single finding on the donation claim. askamerica leads on breadth of quote checks and the $28B conflation.

## Corpus-gap audit

askamerica: "no Oracle/Cerner measure; one USAspending query timed out." calls.jsonl shows the query hit the engine's 30-second bound with the instruction to narrow it, and the agent did not retry. That is an agent query-shape miss, not missing data. Nothing filed.

## Recipe check

Nothing new; the ceiling-vs-spending distinction was reached by both askamerica and expert unaided.
