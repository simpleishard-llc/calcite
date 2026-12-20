# Judge — news q8 npr-super-micro-lobbying-1-9m-vs-10k-190-fold (NPR via WUNC, 2026-12-15), 2026-12-20

**Question/claim:** Fact-check the NPR/WUNC article "Nvidia partner Super Micro steps up lobbying amid chip smuggling scrutiny". Central claim: Super Micro spent about $1.9M lobbying in the first nine months of 2026 versus about $10K in all of 2025 (a "190-fold" rise).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). I grepped the everyman and expert answers (agent.md, agent-report.html) for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search snippets; no filing opened | law.lobbying_filings and law.lobbying_activities (LDA), FY2026 10-K, DOJ March release, press | DOJ release, lda.gov registration page, SEC release, press |
| Window | 2026 YTD vs 2025 | Q1-Q3 2026 vs Q4 2025 (only 2025 filing) | Same, from article only |
| Headline figures | $1.9M/$10K "partly verified"; $820K = $600K + $220K "partly verified" | $20K+$930K+$940K = $1.89M; 2025 = $10K; 189x; $820K = 43% of total | Totals "could not be matched"; 600+220=820 internally consistent |
| Overall grade | 1 Pinocchio | 0 Pinocchios | 0 Pinocchios |
| Claims graded | 16 (3 "not checkable", 2 "not checked") | 14 in claims.json (13 true or mostly true, 1 not checkable) | About 8 distinct items |
| Central-claim verdict | Partly verified, not confirmed from filings | True, from warehouse rows | Not checkable; rests on the article |
| Visual | None | dashboard.png + report.html | agent-dashboard.png + report |

## Verification

- **Central claim.** I searched for the primary figures. Web results repeat the article's numbers ($820K to Ballard and Invariant; Ballard $600K, Invariant $220K) but none show the $1.9M total or the LDA quarterly rows. I could not confirm it from the web. askamerica's query read the LDA rows directly: $20,000 + $930,000 + $940,000 = 1,890,000, and $10,000 for 2025. 1,890,000 / 10,000 = 189, which matches "about 190-fold". Substring check on both sides: article "$1.9 million", "$10,000" vs warehouse "1.89M", "10,000". They match. This supports askamerica's verdict (true) over everyman (unconfirmed) and expert (not checkable).
- **"Around half = $820K".** askamerica computed 820/1,890 = 43%. Check: 0.434. The article's wording is loose. A web result noted the same oddity (820K as half implies about 1.6M). askamerica is the only arm that caught it and said so ("mostly true").
- **Ballard $600K / Invariant $220K.** Confirmed by askamerica from filings (300+300; 100+120). everyman and expert only matched the sum.
- **Indictment, Iran plea, SEC $17.5M.** All three agree. expert read the DOJ release and SEC release. askamerica read the March DOJ release in full but could not read the December DOJ page, and said so.
- **Nvidia board probe and Brown lawsuit.** askamerica verified both (Fortune, press). everyman marked both "not checkable here". expert did not check the board probe. This is a miss by everyman.
- **Warren "incoming chair".** All three flagged it as expected, not formal. askamerica also found the op-ed and checked the quote verbatim.
- **Registration timing conflict (open item).** expert says Ballard registered effective Apr 21, 2026 (lda.gov). askamerica says "Invariant registered in May and Ballard in June". These cannot both be right. It does not change the central verdict (Ballard's Q2 and Q3 payments are the same either way), but the orchestrator should check the registration dates with a live query.
- **Open item for the orchestrator:** re-run the Super Micro rows in law.lobbying_filings (13 rows returned) to confirm the $20K/$930K/$940K/$10K values. calls.jsonl logs the query and row count but not the returned values.
- **claims.json vs report.html.** The engine rating in report.html is "0 Pinocchios (minor imprecision only)". agent.md states 0 Pinocchios. No mismatch. Minor note: the claim that lobbying was "focused on Congress" was graded true although the run says it was not separately tested.

## Ranking rationale

1. **askamerica.** It is the only arm that confirmed the central numbers against the filings, and it caught the 43% versus "around half" imprecision. It covered the most claims, used primary sources (10-K, DOJ release, LDA data), stated which pages it could not read, and used "not checkable here" once, on a true opinion. Its 0 Pinocchios fits the evidence. Weak points: the Congress-focus claim graded true untested, and the registration dates conflict with expert's lda.gov read.
2. **expert.** Good primary-source work on the indictment and the lda.gov registration. It said plainly that the dollar totals were unverified. But it graded 0 Pinocchios while leaving the central figures unchecked, and it covered fewer claims. Its context flags (SEC penalty was accounting, not export) are useful.
3. **everyman.** It listed the most claims but verified few against primary documents ("I opened no primary documents"). It marked the board probe and lawsuit "not checkable" when askamerica found them. Its 1 Pinocchio rests on unverified items rather than a found error, so it is poorly calibrated. Its remark that "190-fold" looks large from a small base is a fair framing note.

What would change the ranking: if the live query shows the Super Micro rows do not total $1.89M, askamerica falls below expert. If expert's Apr 21 registration date is right and the engine's May/June statement was stated as fact, askamerica loses some credit but should still rank first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica did the right thing: it went straight to law.lobbying_filings and law.lobbying_activities. Existing news recipe `surface-known-dissent-on-contested-claims` (which also covers central-claim estimates) does not apply here, because the claim is a filing total, not a study estimate. No new recipe is needed for the lobbying lookup itself.
- One pattern worth teaching: expert opened the lda.gov filing page for the registration effective date. askamerica relied on its own recollection of registration months ("Invariant in May, Ballard in June") that conflicts with that. A recipe note for lobbying claims should say: take registration dates from the LD-1 rows or the filing's effective date field, not from the first quarter with payments.
- askamerica ranks #1, so no cause classification is required.

Proposed resolution: d — askamerica ranked first; add only a note to the lobbying fact-check recipe that registration dates come from LD-1 effective dates, not first payment quarter.

## Corpus gaps stated

- "I did not separately test 'focused on Congress'." (claim still graded true)
- Khawaja quote: "not checkable here" — "Analyst judgment from a private interview with no published source; an opinion no evidence can test."
- December DOJ indictment page: "returned empty to the connector" (graded on Axios and other reports).
- SEC press page returned 403 and WSJ returned 401 (confirmed through search results instead).
- "Not verified: Huang's Computex banter and Connors's 2007 remark (video sources)."
