# Judge — news q1 MS NOW, DHS detention center purchases and CoreCivic insider sales, 2026-12-23

**Question/claim:** Fact-check https://www.ms.now/news/trump-dhs-buying-immigration-detention-centers

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers (and expert's HTML report) for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | about 30 rows plus quote lists | 74 in claims.json (47 true, 10 mostly true, 6 partially false, 1 unsupported, 10 not checkable) | 72 |
| Central claim ($3.6B buying spree, private windfall) | holds | true | mostly true; core sound |
| Data used | SEC filings, transcripts, third-party Form 4 tally, news | sec.insider_transactions, sec.stock_prices, filings, GAO, news | SEC filings, parsed Form 4s, CPI, Yahoo closes, news |
| Vintage | Q3 2026 filings, Nov. 2026 | same, plus AP Dec. 15 | same, plus AP Dec. 15 |
| Headline figures | $3,608.8M; $16.59M; 496,787 shares | $3,608.8M; $16,589,459; 496,787 | $3,608.8M; $16.59M; 496,787 |
| Visual | none | dashboard and report page | dashboard and report |

## Verification

**Central claim.** CoreCivic's Q3 release (SEC exhibit) confirms four sales closed July 2 and Aug. 4, $2.2B gross, about $1.6B net, and contracts not yet modified but expected to be. It gives no per-facility prices, and I did not re-fetch the GEO filings. All three arms report the same six prices and the same $3,608.8M sum. The central claim holds. This supports all three arms on the thesis.

**Nine facilities.** AP reporting (Fox 4 copy, Dec. 2026) says nine facilities, more than $3.9B, about 1,600 added beds. askamerica and expert both report it and say they could not identify the ninth. everyman does not mention it at all. This is its largest miss: "six facilities, $3.6 billion so far" may be incomplete. The state count is not in the copy I fetched.

**Revenue line.** The article says "Mayberry said" the cash came "without sacrificing a dollar in revenue". The Nov. 5 transcript (Motley Fool, machine transcript) has Mayberry: "we continue to reflect the expectation of modified terms in our FY 2026 guidance", and the CFO on "the anticipated reduction in the per diems". I saw no revenue statement of the kind the article attributes. expert grades it False and askamerica Partially false. everyman misses it and marks the neighbouring items Confirmed. expert's False and askamerica's Partially false are both defensible; the market-value half of the sentence holds.

**Second buyback.** everyman says the board added another $500M on Nov. 3. Confirmed in the Q3 release: "On November 3, 2026, the BOD authorized an increase to its existing share repurchase program", up to an additional $500.0M, total $1.2B to $1.7B. The transcript says the same. The article mentions only $500M. askamerica and expert both missed this. askamerica states CoreCivic's "$500 million authorization" with no mention of the increase.

**Stock gains by late February.** All three find the claim wrong for CoreCivic and right for GEO. Baselines differ: CoreCivic pre-election close $13.50 (everyman), $13.63 (expert), $13.19 (askamerica); GEO $15 (everyman), $15.13 (expert), $14.18 (askamerica). The verdict is the same on every baseline. askamerica may be using the Nov. 4 close where expert uses Nov. 5. I could not confirm either from a primary price source. Open item for the orchestrator: query sec.stock_prices for CXW.US and GEO.US on 2024-11-04 and 2024-11-05.

**Insider sales.** $16.59M and 496,787 shares match across arms. The officer/director split ($11.05M and $5.54M) matches between everyman and askamerica. askamerica's Q3 2013 officer total of $11.48M is warehouse-only (open item). The next-largest quarter, $15.8M in Q1 2013, matches between askamerica and expert. expert alone adjusts for inflation (rank 8 in 2026 dollars).

**Market value share.** 50-57% (everyman), 52-65% (askamerica), about 61% (expert). All exceed half.

**Two attributed quotes.** The article credits the "sanctuary politicians" quote to a DHS spokesperson. everyman and expert both report that CalMatters credits ICE spokesman Jason Sweeney. askamerica's claims.json gives the reason "The quote is attributed to an ICE spokesman" but grades it `true`, and agent.md lists "the DHS quotes" under Checked out. ICE is part of DHS, so the error is small, but askamerica saw it and did not report it. The Vargas quote: everyman and expert confirm the wording against Times of San Diego; askamerica cites the same page but files the claim as not checkable (opinion), so the wording check does not show in its verdict.

**Grading calibration.** askamerica grades "six facilities" and "$600 million per facility" Partially false on the site-versus-facility count. That is harsh: six sites and about $601M per site are correct. everyman and expert treat it as a counting note. askamerica also marks `true` the anonymous former official's "They're not actually increasing their operational role", grading the underlying fact rather than the quote.

**Report versus agent.md.** The engine scores in report.html are: author's claims Honesty 81/100 "mostly honest", Bias +71/100 "biased"; claims by CoreCivic Honesty 85/100; claims by DHS 100/100 (too few to characterize). The "1 Pinocchio" line in the report is the agent's own summary text. An honesty score of 81, "mostly honest", is consistent with 1 Pinocchio, so there is no mismatch. The headline says the claims "are biased and mostly accurate". A +71 bias label on a mostly accurate news story, resting on a few small errors, reads as a much stronger charge than the text supports. agent.md also carries an internal broken_field warning note that means little to a reader.

## Ranking rationale

1. **expert.** Widest sourced coverage, with a numbered source list. Catches the revenue line, the AP nine-facility figure, the assessed values of the California sites, the per diem cuts from the CFO, and the nominal-dollar basis of the "record". It alone of the three ran the inflation-adjusted test of the record, and it reports the ICE attribution. It missed the second buyback. Its 2 Pinocchios is at the strict end but argued, with a stated condition for moving to 1.
2. **askamerica.** Correct central verdict, 74 claims, its own queries for insider sales and prices, and it read KARE 11 where the others could not. It catches the revenue line, the nine-facility figure and the officers-only record test. It ranks below expert for the harsh site-count grades, fewer visible source links in agent.md, the odd "biased" headline, the `true` grade on the DHS-attributed quote and the record tested only in nominal dollars.
3. **everyman.** Clear, honest about its limits, and the only arm with the second buyback. But it misses the unsupported revenue attribution and the nine-facility report, two points that bear on the article's main argument.

**What would change the ranking.** askamerica would pass expert if it had tested the record in real dollars, reported the ICE attribution and dropped the site-count penalties. everyman would pass askamerica if the revenue line and the AP figure turned out to be wrong.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Dollar records in real terms (expert found, askamerica did not).** "Biggest cash-out in two decades" is a record in dollars. Ranked in 2026 dollars, expert puts Q3 2026 eighth. The `fact-check-a-news-article` rule 20 requires both bases for "a growth rate or change in dollars"; it does not name level records ("biggest", "largest in N years"). Extend it to them. Method: sum `sec.insider_transactions` sales by quarter for the cik, deflate each quarter with the warehouse CPI-U series (find it with `search_catalog`), rank both ways, and report both ranks.
- **Later additions to a company figure (everyman found; neither other arm did).** A second $500M authorization is absent from askamerica's claims.json and report.html and from expert's report. The recipe has no mention of buybacks. Secondary broadening: for a company program or total, locate the newest 10-Q and earnings release through `sec.filing_metadata` and read for later authorizations; grade an omission in the framing.
- **Attributed quotes.** The recipe already requires naming who issued a statement and says the claim is then not `true`. askamerica recorded the ICE attribution and graded `true` anyway. No new recipe; this is a rule not followed.

Cause: a reachable pattern was not used.

Proposed resolution: b — extend rule 20 of `fact-check-a-news-article` so that dollar-level records are ranked in both nominal and CPI-deflated terms from `sec.insider_transactions` (or the relevant series).

## Corpus gaps stated

- "No warehouse table holds facility sale prices. Those were checked against SEC filings, company releases and news reports."
- "The data starts in 2010, so the "20 years" and "23-year career" records are only partly tested."
- claims.json and report.html: "Holds for 2010 onward; 2003-2009 not tested."
- claims.json and report.html: "Holds for 2010-2026; 2006-2009 not tested."
- Related, not a gap: share-count columns in `sec.insider_transactions` "flagged ... as out of domain. I judge this a false positive" (filed with report_issue; worth an orchestrator check).
- "Not checkable (opinion)": named officials' and experts' statements; the reason given is that they are opinion.

## Open items for the orchestrator

- CXW.US and GEO.US closes on 2024-11-04 and 2024-11-05.
- CoreCivic Q3 2013 officer-only sales total ($11.48M).
- The broken_field diagnostic on share columns.
