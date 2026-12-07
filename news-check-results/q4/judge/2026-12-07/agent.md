# Judge — news q4 texastribune-data-centers-70-percent-local-revenue-abated, 2026-12-07

**Question/claim:** Data centers will generate $2.1B in local property tax in 2027 and $5.1B in 2028, but cities and counties are abating about 70% of the revenue they could receive ($2.75B abated in 2028); data centers would be almost 22% of the commercial and industrial tax base in 2028 (TXP Inc. study for Texans for Economic Liberty).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). A grep of the everyman and expert answers for "askamerica" found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search, secondary outlets (Route Fifty, KBTX, HPPR, Newsweek). Primary study not opened. | Mangum Economics 2025 PDF read in full, Tribune Nov 17 / Apr 8 / Nov 4 stories, TX Tax Code 312, Comptroller page. One warehouse table for context. TXP study not loaded. | Tribune Nov 17 and Apr 8, Newsweek, Route Fifty, Planetizen, HPPR, Public Citizen Senate Finance filing. TXP study not retrieved. |
| Vintage | Current | Current; 2024 baseline checked against the 2025 report | Current |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 10 | 13 | 6 (some grouped) |
| Central claim verdict | Study figures "confirmed as reported"; 70% called "consistent" | $2.1B/$5.1B unsupported (study unreadable, internally consistent); 70% mostly true, holds only for the city/county share, a ceiling | Matches coverage; 2027 figure disputed ($2.1B vs $2.3B Newsweek); 70% denominator unclear, not checkable |
| Visual | none | report.html with board | agent-report.html and dashboard png |

## Verification

Central claim, checked by WebSearch. Coverage (Houston Public Media, TPR, KSAT, Wisevoter) confirms $5.1B for 2028 and $2.1B for 2027 as the study's figures. The Directory News reports $2.3B for 2027 and says the report assumes 70% of the city, county and special-district share is abated, and prints no separate "taxes abated" line. That outlet ties the 22% share to January 2027, while Wisevoter says 2028. I could not open the TXP report itself. So the best reading is: the $2.75B and 70% are an assumption in the study, not an observed abatement rate, and the Tribune line "found cities and counties are abating 70%" overstates that. The 22% year is unsettled.

Which arm this supports:
- askamerica came closest. It computed 2.75/(2.75+1.2) = 69.6% and said the 70% holds for the non-school share and is a ceiling ("as much as"). That matches the assumption finding. It did not say the 70% is a modeled input.
- expert said 2.75 is about 70% of the $3.9B school share. That is the wrong base, since schools cannot abate. It did flag that the denominator is unclear and left it ungraded, which is calibrated.
- everyman said the 70% "is consistent with $2.75B against $3.9B+$1.2B". 2.75/5.1 is 54%, so this is wrong arithmetic, and it graded the claim as matching.

Other checks:
- 2027 figure: everyman and expert both noted the Newsweek $2.3B variance. askamerica did not.
- 2025 study "$1.6B in local property taxes": askamerica read the Mangum report and found $1,597.5M is total local revenue, with property tax lines of $784.9M + $240.7M = about $1.03B. This is a real error catch backed by a primary document. everyman said "not verified" and found a different coalition figure ($2.3B). expert said "about $1.6B, medium" and accepted it, which misses the error.
- 53 agreements and $1B: askamerica and expert verified against the Tribune Nov 17 story. everyman only called it consistent.
- $3.2B sales tax exemption: all three confirmed through the Tribune Apr 8 or Comptroller.
- Claims askamerica graded that the others skipped: schools cannot abate (Tax Code 312.002(f)), Abbott permit pause, Hinojosa moratorium, "bipartisan coalition" wording.
- No arm caught the 22% date conflict.
- "Unsupported" for the study figures is a fair grade given the PDF did not load. No arm graded a claim true or false where no evidence existed, except everyman's "Confirmed" labels, which rest on outlets repeating the same study text.

askamerica report vs claims.json: report.html computes 1 Pinocchio and agent.md states 1 Pinocchio. No mismatch. claims.json has 13 claims: 3 unsupported (central $2.1B/$5.1B, the $3.9B/$1.2B split, the 22% share), 1 partially false, 4 true, 4 mostly true, 1 not checkable. The headline text says "3 claims could not be confirmed", which matches the three unsupported entries.

Open item for the orchestrator: the Mangum Table 2 figures ($784.9M, $240.7M) can be spot-checked in the PDF cited in claims.json. I did not open it.

## Ranking rationale

1. askamerica: the only arm that read a primary document and found a concrete error in the article ($1.6B mislabeled as property tax). It gave the closest reading of the 70% claim, covered the most claims, and used "unsupported" and "not checkable" with stated reasons. Its warehouse use was light and correct (context only).
2. expert: honest about limits, flagged the 2027 variance and the unclear 70% base, and used the Tribune's own earlier stories. It missed the $1.6B error, used the wrong base for the 70% in its working, and graded fewer claims.
3. everyman: widest reliance on secondary coverage, "confirmed" labels that only show outlets repeat the study, a wrong arithmetic check on the 70%, and no catch of the $1.6B issue. It did state its limits up front and noted the $2.3B variance.

What would change the ranking: if the Mangum Table 2 figures do not support askamerica's $1.03B reading, askamerica would drop to level with expert. If the TXP report shows the 70% as a stated finding and not an assumption, the gap on the central claim narrows.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the flow. The winning pattern (read the prior study's primary table and compare its labels to the article's wording) fits that recipe. A small addition is worth considering: when a claim is a ratio from a commissioned projection, test the denominator and say whether the percentage is a modeled input. Another small addition: run a web search for outlet write-ups that note what the report leaves out (the Directory News piece named the 70% assumption and the 22% date conflict, which askamerica did not reach). askamerica is #1, so no cause class applies; the line below uses (d).

Proposed resolution: d — no action needed for rank; optionally add the "ratio from a projection: find the base and whether it is an assumption" step to `fact-check-a-news-article`.

## Corpus gaps stated

- "The warehouse has no table for data center tax revenue or abatements, so claims were graded from primary documents."
- 22% claim: "Study projection; PDF unavailable and no table carries commercial/industrial appraised value by use."
- Central claim: "The study PDF returned 'Loading...'" and "no table carrying it" (catalog search); Baker Institute page HTTP 403.
- Hockenyos quote: graded "not checkable here" ("A policy value judgment").
