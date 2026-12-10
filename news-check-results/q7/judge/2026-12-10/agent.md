# Judge — news q7 bridgemi-michigan-senate-race-spending-record, 2026-12-10

**Question/claim:** The 2026 Michigan US Senate race was the state's most expensive ever: about $488M in FEC-disclosed spending ($342M outside groups, $121M campaigns, $23M party-coordinated), more than twice the 2024 record.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; article summary, AP, Fox 2, michigan.gov. No FEC/OpenSecrets/AdImpact | Warehouse FEC tables (IE, 24C coordinated, candidate summaries) plus SCOTUSblog, AP, X post | Web only; Ballotpedia, AP/NPR, FEC SCOTUS page. No FEC data pulled |
| Vintage | Nov 2026 news; certified results not retrieved | FEC loaded through early Dec 2026 | Nov 2026 news |
| Headline figures | Sums breakdown to $486M; prior record $218M "verified secondhand" | IE $342.67M, 24C $23.49M, candidates ~$119.8M = ~$486M vs ~$207M in 2024 on same components (2.2x); pro-Rogers $206.3M vs ~$102M | Parts sum to $486M; ratio 2.2x; basis differs from OpenSecrets |
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 12 rows | 17 author claims plus subject claims | about 11 bullets |
| Central verdict | Plausible, not independently verified; "most expensive ever" holds | True (recomputed from FEC components, ~2.2x) | Internally consistent, not checked against FEC; arithmetic fine |
| Visual | none | dashboard.png, article vs warehouse bars | agent-dashboard.png |

## Verification

Article text (fetched myself) confirms the claims each arm worked from: "AdImpact ... reported a total of $390 million", "about 7 percentage points, more than 340,000 votes", "less than 20,000 votes" (primary), "likely surpassed half a billion dollars when including dark money", and "Nearly a fifth of the overall spending in the race happened during the primary, which saw $74 million in outside spending".

- Central claim. askamerica's recomputation is the only arm that tested the $342M/$121M/$23M breakdown against FEC data. Its figures ($342.67M, $23.49M, $9.01M and $14.48M split, $206.3M vs ~$102M) match the article after rounding. Candidate disbursements are $119.8M against $121M, a gap it explains (only four candidates summed). The 2024 side (~$207M, same components) supports "more than twice". I did not reach OpenSecrets (askamerica got a 403 too); the $218M is taken from the article. The warehouse ratio is the strongest evidence in the set and supports askamerica's "true". Everyman and expert could only say the total is internally consistent.
- Open item for the orchestrator: the warehouse totals (pro-El-Sayed $100.67M + $1.8M other = ~$102.5M; America PAC $9.18M counts attack ads as support) need a live query to confirm. The ~$207M 2024 figure also needs a live check.
- Margin claim (7 points, 340,000 votes). No arm confirmed it. askamerica said the warehouse has no 2026 Senate returns and graded it unsupported. Expert said "Not confirmed" (AP 51.9-46.1 at 85% counted). Everyman said "Partly verified" from early returns of 52-46 and 52.5-45.5. That is a slightly generous grade for a claim no arm could confirm.
- Primary margin under 20,000. Everyman found AP's 14,893 votes and graded it Verified. Expert graded it Consistent (about 12k). askamerica left it unsupported even though a search summary in its own log cited 14,893. This is a missed catch by askamerica.
- Supreme Court decision. All three confirm NRSC v. FEC, June 30, 2026, 6-3. askamerica read SCOTUSblog directly.
- AdImpact $390M. All three could not read AdImpact. everyman and askamerica said so plainly. Expert called it "search-reported", medium confidence. Calibrated in all three.
- "Nearly a fifth." askamerica caught that $74M is 15.2% of $488M (21.6% of the $342M outside total) and graded it partially false. The others did not test it. This is a real catch from the article's own numbers, though "overall spending" could be read loosely, so "partially false" is a strict call.
- Fundraising and donor-share figures. askamerica found Rogers at $25.5M receipts against the article's $30M, and individual-donor shares of 89.5% and 66.5% against 95% and 68%. Others graded these "not checkable". These are warehouse-checked differences; the receipts window (through Nov 23 for Rogers) may explain part of the gap.
- El-Sayed's $45M post. askamerica read the X post: it refers to AIPAC's total spend, and warehouse UDP spending reproduces only about $31.5M. Expert noticed two differing renderings of the post and left the referent unclear. Everyman did not mention it.
- Democrats for Rogers over $15M. Only askamerica tested it (no matching spender in the warehouse) and graded it unsupported. Everyman graded it "not checkable"; expert listed UDP but not this group.
- Any arm that graded true/false with no evidence: none. Everyman's "Verified secondhand" for the $218M prior record rests on an earlier Bridge piece citing OpenSecrets; this is thin.

askamerica report versus agent.md: report.html states "Overall rating 1 Pinocchio"; agent.md states 1 Pinocchio. No mismatch. claims.json holds 7 true, 2 mostly true, 1 partially false, 7 unsupported in author claims (17), matching the "7 claims could not be confirmed" line in agent.md and the report count. The three AdImpact figures and the Supreme Court decision sit under author_claims as the resume asked.

## Ranking rationale

1. askamerica. It tested the central claim and its components against FEC data and got a numeric answer on each. It caught three discrepancies (Rogers receipts, donor shares, "nearly a fifth") that the others could not reach. It stated plainly what it could not read (AdImpact, OpenSecrets). Weak spots: left the primary margin unsupported despite a 14,893 figure in search results, and the "partially false" call on "nearly a fifth" is strict.
2. expert. Calibrated and careful: no overclaims, flagged the two differing renderings of the $45M quote, and noted the methodology difference between OpenSecrets and a Bridge FEC tally. It pulled no primary spending data, so its central verdict is arithmetic only.
3. everyman. Reasonable and caught some points (primary margin 14,893, dark-money not like for like, primary-in-total comparison). It leaned on "the prior-record comparison is solid" and "Partly verified" for the margin with only secondhand or early-return evidence. Fewer calibrated limits than expert.

What would change the ranking: a live query showing the warehouse's 2026 or 2024 totals are wrong would drop askamerica below expert. If OpenSecrets shows a 2024 total that makes the ratio under 2x, all three would need a revised central verdict. If "nearly a fifth" is read loosely, askamerica's one partially false grade becomes an overreach, but it still ranks first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica did what the existing `fact-check-a-news-article` recipe teaches (extract every claim, test at the article's grain) and added warehouse-native checks on `fec.independent_expenditures_current`, `fec.committee_contributions` (24C) and `fec.candidate_summaries`. The recipe `campaign-money-name-the-channel-before-ranking-industries` covers channel separation and applies.
- Pattern from everyman worth keeping: it used an AP margin figure (14,893) to settle the primary claim. askamerica had the same figure in a search summary but graded the claim unsupported. A small broadening of `fact-check-a-news-article` is warranted: when a search summary cites a figure for a claim, fetch the primary page (AP/state results) before leaving the claim unsupported. For the warehouse-native method, the officials election-results table askamerica named (`officials.senate_election_results`) should be checked for a 2026 Michigan row before declaring no returns.
- askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica ranked first; no action beyond an optional note in `fact-check-a-news-article` to settle a claim from a cited AP figure before grading it unsupported.

## Corpus gaps stated

- Margin about 7 points and 340,000 votes: "the warehouse has no 2026 Senate returns" (graded unsupported).
- Democrats for Rogers over $15M: "no such spender appears in the warehouse" (spender_name ILIKE '%DEMOCRATS FOR%' returned nothing); graded unsupported.
- Primary margin under 20,000: "the vote count was not on the page" (NPR); graded unsupported. Not a warehouse gap.
- Dark money pushing the total past half a billion: "no FEC table records" undisclosed spending; graded unsupported.
- AdImpact $390M, $217M vs $173M, MI-07 $67M: PDF over the 25MB fetch cap and host returned 403; graded unsupported. Not a warehouse gap.
- Primary/general split: "The warehouse's transaction_date could not reproduce the primary/general split" (the $74M primary figure could not be reproduced).
- El-Sayed's $45M post: warehouse UDP "reproduce only about $31.5M".
