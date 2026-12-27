# Judge — news q2, 2026-12-27

**Question/claim:** Fact-check of https://dailyyonder.com/i-mapped-where-big-tech-ran-campaign-ads/2026/12/23/. Central claim as briefed: Leading the Future spent nearly $42 million on campaign ads this cycle. The article's own analysis: 71% of rural residents backed American Mission's candidates in its Senate races, against 67% in other races.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.

Neither unaided arm cites askamerica.ai. A grep for "askamerica" returns nothing in the everyman answer, the expert answer and the expert report.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 Pinocchios | 1 Pinocchio | 3 Pinocchios |
| Claims graded | 46 table rows | 50 entries in claims.json | 60 |
| $42M claim | Not supported ($35.1M) | Partially false ($35.1M) | False ($35.1M) |
| 71% vs 67% | Not checkable here | Unsupported, not scored | False: 61.5% for 2026; 71.3% and 67.0% are Trump 2024 |
| Think Big $23M | False ($18.8M) | Mostly false ($18.8M) | False ($18.8M) |
| Data used | FEC API, web | FEC warehouse tables, House trade filings, web, author's map file | FEC bulk files, author's map data, 2024 county returns, RUCC codes, web |
| Window | FEC through Nov 23, 2026 | 2026 cycle, amendments removed | FEC through Nov 23, 2026 |
| Visual | None | Report and dashboard | Report and dashboard |

## Verification

**Money (central claim).** I ran the FEC bulk independent-expenditure file, dropping amended filings.
- American Mission: $16,313,398.
- Think Big: $18,787,298. The FEC committee page for Think Big shows the same figure, with $24.2M total disbursements.
- Leading the Future (C00916114): no rows. The two affiliates total $35.1M.
- A web search found no source for $42M. OpenSecrets, which the article links, was refused to the arms.

All three arms have the right number. The dispute is the label. "Not supported" and "partially false" fit what is known. "False" is slightly stronger than the evidence, since no arm saw how the linked page reaches $42M.

**Rural comparison (decides first place).** I recomputed it from the author's published map data, the 2024 county results file and USDA RUCC 2023.
- 513 nonmetro counties in the 11 American Mission Senate states, 2026 Republican share of all votes: **61.5%** (two-party 65.9%).
- Same counties, Trump 2024: **71.3%**.
- 1,058 nonmetro counties in the other 24 Senate states, Trump 2024: **67.0%**.

The expert is right on all three numbers. The article's 71% is not the 2026 figure in the author's own data. Both printed numbers match the rounded 2024 presidential shares (71.3% and 67.0%). The author's data file also carries 2024 Trump columns, so the mix-up is easy to make. One overreach: the expert marks the 67% claim "False" while saying it never obtained the 2026 figure for those states. The match to 2024 is strong evidence, but it is an inference, and the expert says so in its summary.

The everyman arm and askamerica both said they could not check this. Askamerica's stated reason was that the data file was too large to recompute. That is a tool limit for an arm with no Python, and I do not count it as a fault. The everyman arm has Python and still "could not process" the data files. That is a mark against it.

**Candidate counts.** The bulk file gives American Mission 34 candidates (12 Senate, 22 House) and Think Big 16 supported plus one opposed. The everyman arm says American Mission backed **26**. That is wrong. Askamerica ("about 34") and the expert (34) are right.

**Spending stage.** Confirmed: American Mission's spending for Flint (April 23 to May 18), Buckhout (Feb 11) and Gober (Dec 12 to Jan 21) was all primary spending. The article sets it beside general-election results. Only the expert raises this as a finding. Askamerica noted the month or the primary stage in its claim-level reasons for these three (claims.json 40, 47, 50) but graded them true and did not carry the point into its framing section or agent.md. Its framing note covers a narrower case: Senate ads in Alabama, Oklahoma and Wyoming ended by July. The dates and the $1.14M of $7.5M check out.

**Trump post.** trumpstruth.org status 44029 is dated Dec 21, 2026, 12:12 AM EST and carries the quoted words. All three arms are right.

**Data centers.** The map file has 348 sites, 35 in the 11 states. Askamerica and the expert are right. The everyman arm did not tally it and left the claim "Not verified".

**Other differences.**
- Second Hagerty quote: askamerica and the expert verified it. The everyman arm marked it not checkable.
- Letlow NDA: the WWNO story says the Gulf States Newsroom obtained the NDA, through a records request to Louisiana Economic Development. The everyman arm is right to flag the article's credit to the Louisiana Illuminator. Askamerica graded that sentence **true** ("Matches.") with no note, which over-grades it on the evidence it cites. The Illuminator page was refused, so its own role is not settled. The everyman arm also alone says the project stood at $10B when announced and reached $50B in July 2026. The WWNO page gives only $50B, and I did not check the $10B.
- "Many Democrats who flipped seats opposed data center growth": askamerica graded it **true** from a CNN story while its own answer says there is no full count. The everyman arm ("'many' not established") is better calibrated. The expert's "mostly accurate", with a note that no count exists, is also generous.
- Ad-library count: askamerica says 0 of 15 American Mission ads mention AI, the expert says 10 ads. Not resolved.

**Engine grade against stated grade.** report.html and agent.md both say 1 Pinocchio. No mismatch. But the grade is built in a way that hides the main problems:
- The article's own 71% vs 67% finding is "unsupported", so it is not scored.
- The claim tagged "central claim" in the report is the "dozens of both parties" line, not the $42M total and not the rural finding.
- 1 Pinocchio is lenient for two wrong money totals, a wrong date for a presidential post, a wrong quarter and a word dropped inside quotation marks.

## Ranking rationale

**1. expert.** It alone tested the article's original finding, and the test holds up when recomputed. It also alone set the primary-only spending against the general-election results. It covered the most claims and its money figures match FEC. Its faults are the "False" labels on the 67% figure and the $42M total, which are a little firmer than the evidence.

**2. askamerica.** Its money, candidate counts and data-center tally are right. It used a primary House filing to date Letlow's Meta purchase. It caught the July end of three Senate ad buys. It missed the 2024 substitution. It saw the primary timing of the three House buys but did not report it as a problem. Its 1 Pinocchio is the weakest overall verdict of the three, and it over-graded the flipped-seats claim.

**3. everyman.** Its 2 Pinocchios is a better grade than askamerica's, and its caveats are careful. But it has a wrong candidate count (26), it left the second Hagerty quote and the data-center split unverified although both could be checked, it could not process the author's data files despite having Python, and it also missed the rural finding. Second place is narrow. On the overall grade alone this arm beats askamerica; on coverage and primary-source evidence askamerica is ahead.

**What would change the ranking.**
- If the author showed a 2026 calculation that gives 71% and 67%, the expert's main finding would fall. The expert would then be close to askamerica.
- A judge who weighs the overall grade above claim-level evidence would put the everyman arm above askamerica.

## Severity invariant

No flag. Askamerica ranks above everyman, by a narrow margin.

## Recipe check

**Worth teaching (from the expert, not reached by askamerica):**
1. When an article compares vote shares between two groups of places, rebuild each figure from county returns. If it does not match the election the article names, test the previous general and presidential elections over the same counties.
2. When spending on a candidate is set beside a general-election result, compare the first and last spend dates with that state's primary date and say which stage the money was for.

Item 2 was within reach. Askamerica's own query at seq 11 returned first and last transaction dates for every candidate, and its claim reasons note the primary stage, but the point never reached the findings. Item 1 is unconfirmed. recipes.json names `officials.presidential_election_results` for turnout and shows no county grain. Askamerica did not query it.

**Existing recipes.** `fact-check-a-news-article` is the right one to broaden. `campaign-money-name-the-channel-before-ranking-industries` covers channel choice, not election stage. A grep for `transaction_date` in recipes.json finds nothing.

**Proposed warehouse method (broaden `fact-check-a-news-article`):**
- For spending beside results: from `fec.independent_expenditures_current`, take MIN and MAX `transaction_date` by candidate and compare with the primary date. Label primary-only spending as such, and raise it as a framing problem when the article pairs it with general-election results.
- For a vote-share comparison, if a county-grain returns table exists: take those returns, join to `geo.rural_urban_continuum` on county FIPS, keep nonmetro codes, and compute a vote-weighted share for each group of states. Compute it for the named election and for the latest presidential election. State which one the article's figures match. Vote shares are shares of votes cast, not of residents.
- A claim that is the article's own headline analysis should be tagged as the central claim.

**Open item for the orchestrator:** check by live query whether `officials.presidential_election_results` has county grain for 2024. If it does not, item 1 is a data gap. Also check whether any 2026 county Senate returns are loaded.

Proposed resolution: b — broaden `fact-check-a-news-article` so it compares each candidate's `transaction_date` range with the primary date and reports primary money paired with general-election results, and, where county returns are loaded, tests a place-group vote comparison against them including the prior presidential election.

## Corpus gaps stated

- Rural comparison (graded unsupported): "The warehouse holds no 2026 county Senate returns and the author's data file was too large to recompute." The agent.md wording is "The warehouse has no 2026 county or Senate returns". Not verified by live query.
- "The House transaction table holds only electronically filed reports."
- Report method note: "The warehouse holds no 2026 county or Senate returns, so election outcomes and polls were checked against outside sources."
- Outside the warehouse, listed for completeness: "Election results come from Wikipedia and search results, not certified returns." No "no table" statement was made for them.
