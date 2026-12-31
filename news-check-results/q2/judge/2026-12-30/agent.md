# Judge — news q2, 2026-12-30

**Question/claim:** Fact-check "Brightline Went Bankrupt In Rail's Best Year" (Live and Let's Fly, 27 Dec 2026), https://liveandletsfly.com/brightline-went-bankrupt-in-rails-best-year/. Central claim, from the deck: "17 Brightline companies are in Chapter 11 anyway, and demand is not why."

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither everyman nor expert mentions askamerica or cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchios | 2 | 2 | 2 |
| Claims graded | about 50 table rows | 42 | 48 |
| Central claim ("demand is not why") | Not graded | Partly false, from the disclosure statement | Called an overstatement in the summary and Step 3; not one of the 48 graded rows |
| Main data | 2025 audit PDF, July 2026 company report, Amtrak, California plan, press | FRA table to Sept 2026, disclosure statement (Doc 321), S-1, Amtrak, California plan, press | First-day declaration (Doc 23), company reports for Dec 2025 and Oct 2026, S-1, Amtrak, California plan, press |
| Brightline 2025 riders | 3,116,323 | 3,116,053 (FRA) | 3,116,323 |
| "Serves 9.3MM" | False | Mostly false | False |
| Group debt, article $5.5bn | Contested, $5.5bn or $7.1bn | Partly false, $7.099bn | $7.101bn group, $2.492bn filers |
| California 21.6MM | Not supported, plan 23.8-30.6M | Partly false, plan 23.8-30.3M | Unsupported, plan 23.8-30.3M |
| Amtrak "in 2025" | Wrong year | Partly false, wrong year | Wrong year |
| Capital spending "already absorbed" | Contradicted | Mostly false | Missed |
| Two cases dismissed 20 Nov | Reported, from an aggregator | Missed | Reported, from an aggregator |
| Lent against the 6.6MM projections | Not graded | Unsupported (wrong) | True, from the declaration |
| Visual | None | Four-panel board | Ten tiles and six panels |

## Verification

**Central claim, checked by me.** I extracted the text of the disclosure statement (Case 26-20876, Doc 321, filed 4 Dec 2026). It says the challenges were "driven primarily by its substantial funded debt obligations", "as well as lower than projected revenue and ridership growth". It adds that "both total ridership and average fare levels have underperformed" original projections. So "demand is not why" goes too far. This supports askamerica's "partly false" and expert's "overstates". Everyman never tested the line. It lists only the softer sentence about US rail demand, as opinion.

**Debt.** The same document gives $1.603bn for the debtors, $2.413bn for the operator, $3.083bn for other non-debtors and $7.099bn in total. askamerica's figures match exactly. Expert's $2.492bn for the filers is the petition-date figure from the earlier declaration. It includes about $888M at the two companies since dismissed, so the two sets agree.

**Dismissals.** The disclosure statement says the court dismissed the BLH Investment and BL Florida cases on 20 November (Docket No. 252). Everyman and expert both reported this from an aggregator. askamerica had the primary document open and did not report it. The deck's present-tense "17 are in Chapter 11" is therefore stale, and askamerica did not say so. Its "17 companies filed" verdict is still right.

**Borrowing on the projections.** The article says creditors lent against the missed projections. askamerica graded this unsupported, because the 6.6M forecast came from a 2018 stock prospectus. Expert graded the matching claim true, citing the first-day declaration. I extracted that declaration (Doc 23). It says "the Company borrowed based on these original projections". Expert is right. askamerica's verdict is a miss: it did not read that filing.

**The $485M ticket forecast.** askamerica grades this true and cites the 2018 S-1 for both 6.6M riders and $485M. I read the S-1 through WebFetch in three parts, covering the 261,905 characters it serves. The 6.6M figure is there. No part returned $485M. The figure is in ClickOrlando, which askamerica also read. The S-1 citation for $485M is unconfirmed, not shown to be invented: the fetch tool summarizes, and may drop tables.

**The $700M comparison.** Expert says the S-1 forecast was about $700M, so the true shortfall may be larger and 36% becomes about 25%. This is a scope error. The S-1's $700M covers the full Miami-Orlando-Tampa system with about 9.5M riders. The 6.6M figure is Miami-Orlando only. Per rider, $700M / 9.5M is about $74 and $485M / 6.6M is about $73, so the two forecasts are consistent. This rests on two WebFetch extracts that both say the $700M includes Tampa, plus that arithmetic. One secondary source points the other way: Commercial Observer, cited by everyman, pairs 6.6M riders with $697M. The error is in expert's summary, rows 25 and 26, and a chart panel. Its verdicts there ("needs context", "mostly true") are still defensible, because $485M has only press support.

**Brightline riders.** FRA and company totals for 2025 differ by 270 riders, which is immaterial. Everyman's guess about 9.3MM is good: the July 2026 company report gives average daily ridership of 9,335.

**California.** The 2026 plan text gives 23.8M to 30.3M, with 30.2M and 30.6M also printed in other passages. All three arms are within the source. The string 21.6 does not appear in the plan text.

**Departures.** Expert's 9,689 against 10,224 departures for January-October matches the October company report. The July report shows 7,603 against 7,126 for January-July. So departures fell sharply in August and September, to about 979 for the two months together. No arm noted that.

**Cash.** The audit supports everyman: unrestricted cash was $1.378M, and the total falls from $288.5M to $138.3M only when restricted cash is included. askamerica and expert both passed "cash fell 52% to $139MM" as true without that caveat.

**Vintage.** askamerica's FRA table runs to September 2026 and it said so. It used the October release for October. Expert had October from the company report. Everyman used July for year-to-date figures and press for October. No wrong-table pick found.

**Engine rating versus stated grade.** `report.html` shows no Pinocchio number. It shows Honesty 75/100 (mostly honest) and Bias +61/100 (biased) for the author, and a headline of "biased and mostly accurate, with misleading framing". `agent.md` states 2 Pinocchios. The two are compatible in tone, but the number cannot be traced to the report. This is a presentation gap, not a contradiction.

**Uncheckable claims.** askamerica used "not checkable here" once, for an opinion. Expert used it once, for adjusted EBITDA. Both are fair. Everyman used none.

## Ranking rationale

1. **expert.** Its row verdicts hold up. It read the first-day declaration and used it well: whose debt is whose, the investor counts, and the fact that the company borrowed on its projections. It reported that two of the 17 cases were dismissed, which bears on the deck itself. It reached the right view of "demand is not why", though only in the summary and Step 3. Its limits section is candid. Its faults are the $700M scope error, which sits in its summary and on its board, and the missed capital-spending claim.
2. **askamerica.** It graded the central claim directly and correctly, from the debtors' own disclosure statement, which no other arm read. It gives the exact debt table, caught the capital-spending claim, raised the flooding interruptions, and checked ridership against an independent federal series. It falls behind for three reasons. Its verdict on lending against the projections is wrong. It missed the dismissals although the filing it had open states them. It cites the S-1 for $485M, which I could not confirm.
3. **everyman.** It has the best cash finding, the best explanation of 9.3MM, and a useful point on tax-exempt bonds and public money. It did not test the central claim. It did not read any court filing, and several verdicts rest on search extracts, which it disclosed. It has no visual.

The gap between first and second is small. The gap to third is larger.

**What would change the ranking:** askamerica would be first if it had found the declaration's sentence on borrowing, or reported the dismissals. Someone who weights a formal grade on the central claim and the capital-spending catch above those two misses could also put it first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Cause of the loss: (b). The needed facts were in public court filings that `web_fetch` can read. One was already open. The warehouse was not at fault.

- **Read the first-day declaration.** Expert read it; askamerica did not. For a bankruptcy story, open both the first-day declaration and the disclosure statement from the claims agent's site, and use `find` on "original projections", "borrowed" and "dismiss" before grading any cause or lender claim unsupported.
- **Status of a court case.** Everyman and expert found that two of the 17 cases had been dismissed; askamerica did not. `fact-check-a-news-article` covers the general method but has no step for this. `legal-claims-need-the-stage-and-the-effective-date-clause` covers the stage of legal actions but not bankruptcy cases. Broaden one of them: when a piece says companies "are in" bankruptcy, grade the filing count and the current count as two claims, and search the latest disclosure statement or docket for "dismiss" with `web_fetch` and `find`.
- **Restricted cash.** Everyman read the balance sheet. Process to teach: when a piece quotes a company's cash, look in the audited statements for restricted cash before grading it true.
- **Scope of a forecast.** Expert's error is worth guarding against: before comparing two forecasts, confirm both cover the same system and year.
- **Citation per figure.** When one claim carries two figures, each figure needs a source where it was seen.
- These are filing-reading steps for `web_fetch`. For ridership, askamerica's use of `transport.rail_operations_monthly`, filtered by `railroad_code` and grouped by calendar or fiscal year, was right.

Open items for the orchestrator:
- Confirm by live query the FRA values: BLF 2,763,383 (2024) and 3,116,053 (2025); ATK 36.90M for FY2026.
- Check the reported defect: BLF `passenger_train_miles` roughly halves from March 2026 while riders rise. The company report shows departures up 7% for January-July 2026, so a halving in March-July does not match service. August and September departures did fall sharply, so those months may be real.
- Check whether $485M appears in the S-1.

Proposed resolution: b — broaden `fact-check-a-news-article` with a bankruptcy step: read the first-day declaration and the disclosure statement with `web_fetch` and `find`, and check current case status and stated causes before grading.

## Corpus gaps stated

askamerica never said "no table" or "not in the warehouse". Nearest statements:

- "October 2026 is not yet in the FRA table (latest month September 2026)."
- "FRA's Brightline train-mile figures roughly halve from March 2026 while ridership rises. They were not used."
- "Not checkable (judgement)": that the $1.1bn holders' vote is "the most important". Reason: "A judgement about importance that no evidence settles".
- Graded unsupported: "fuller than ever" ("no current load factor was found"); rail's share of Christmas growth ("AAA does not break out rail"); that current lenders lent against the 6.6MM projections ("that forecast is from a 2018 stock prospectus").
