# Judge — news story q8, 2026-12-29

**Question/claim:** Fact-check "Democrats target student debt as 9.8 million enter default" (The Primary, 27 Dec 2026, https://theprimary.com/government/2026-12-27/democrats-target-student-loan-default). Grade it on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

No mention of askamerica.ai was found in the everyman or expert answer files, so nothing is discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 41 table rows | 45 listed: 42 graded, 3 "not checkable here" | 42 |
| Verdict on the headline (central claim) | Misleading: 9.8M is a total | Partially false: 9.8M is a total | False / unsupported: 9.8M is a total |
| Collections pause "scheduled to lapse in 2027" | Unsupported | Partially false | False / unsupported |
| Main data | FSA 2 Dec announcement, read as text | Warehouse FSA tables, New York Fed table, FSA announcement | FSA workbooks, recomputed, plus the announcement |
| Vintage | 30 Sep 2026 | 30 Sep 2026; New York Fed 2026 Q3 | 30 Sep 2026; series from Dec 2019 |
| Net rise in default | nearly 500,000 in the quarter | 9.3M to 9.8M; also +4.6M over the year | 9.3M to 9.8M; also 7.7M in Dec 2019 and 5.2M in Sep 2025 |
| Visual | none | 3-panel board | dashboard with the default series from Dec 2019 |

## Verification

**Central claim, checked by me.** The FSA announcement of 2 Dec 2026 gives "a net increase of nearly 500,000 recipients in default" and a total of 9.8 million holding more than $250 billion. So 9.8 million is the number in default, not the number entering it. All three arms are right on this.

**Collections pause.** Search coverage of the 16 Jan 2026 announcement says the department gave no end date. The Business Insider story, read in its Yahoo copy, says borrowers "could once again face the consequences of default in 2027". That supports all three arms. I could not open the department's release or its archived copy. Only expert reports reading the archived copy.

**"White House" wording.** The Yahoo copy says "administration". It does not say "White House" or "federal bureaucracy". All three arms caught this.

**Hearings.** The same story describes no planned student-debt hearings. askamerica and expert graded the subheading unsupported. everyman did not grade it.

**Loan figures.** The arms agree on 3.5M late, 1.2M late-stage, 15.6% vs 12.7%, 7.4M and $414B in forbearance, and $250B in default. Portfolio totals differ slightly: askamerica has $1.745T vs $1.690T, expert has $1,747.7B vs $1,692.6B. Both give +3.3%, so the verdict is the same.

**Points where the arms differ**

- *Cause of the default rise.* FSA says many accounts reached 360 days late for the first time last fall, after the long payment pause. Expert states this and uses it against the article's closing line. askamerica graded that line unsupported, but neither its answer nor its report gives FSA's explanation. everyman does not give it either.
- *Level before the pandemic.* Only expert gives 7.7M in default in Dec 2019. askamerica's chart starts in Mar 2025.
- *Omitted delinquency history.* Only askamerica says the 31+ day rate was 29.1% in Sep 2025, and it adds FSA's warning on comparability.
- *"No option to appeal".* Newsweek says borrowers can request reconsideration. askamerica graded the senators' statement partially false and said what it had not confirmed. everyman noted the same route. Expert marked the quote true because the wording matches the letter, and did not test it.
- *"Administrative" forbearance.* Only askamerica noted that 7.4M covers all forbearance.
- *"Have begun demanding".* askamerica and everyman marked this down, since the demand dates from June. Expert graded it true, though it noted the June date.
- *End of SAVE.* A March 2026 federal judgment ended it by entering a settlement the department had agreed to. askamerica's "court order" is right but leaves out the settlement. Expert names the settlement but not the March judgment.
- *Lead image.* askamerica and expert flagged the 6 January 2021 photo. everyman did not.
- *FSA's note that defaults raised the income-driven share.* askamerica and expert graded it. everyman did not.

**Engine rating versus stated grade.** The report shows Honesty 75/100 (86 before the cap for the central claim) and Bias +81, "very biased". "Two Pinocchios" appears in the report's summary text and matches `agent.md`. I found no separate Pinocchio score computed by the engine, so there is no mismatch to flag. `agent.md` leads with "very biased" but does not give the 75/100.

**Open items for a live query.** I cannot query the warehouse. To check: 29.1% for Sep 2025 (`edu.fsa_loan_delinquency`); 16.2%, 7.7%, 10.9% and 11.1% (`econ.household_debt_credit`); the $1.745T and $1.690T totals; and whether `edu.fsa_loan_portfolio_status` holds the Dec 2019 default count.

Nothing looks fabricated. No arm used a stale vintage or a wrong table.

## Ranking rationale

1. **expert.** It got the central verdict right with the strongest primary evidence. It recomputed the FSA figures from the agency's workbooks, including plan enrollment and school nonpayment, which the other arms took from the announcement text. It gave the agency's reason for the default rise and the pre-pandemic level. A reader needs both to judge the headline and the closing line. Its weak spots are the untested "no option to appeal" quote and a lenient "true" on the demand to extend the pause.
2. **askamerica.** It reached the same grade and the same main faults, with the finest claim split. It was better than expert on the appeal quote, the forbearance label, the 29.1% omission and the separation of opinion from fact. It falls behind because it left out FSA's explanation, which was on a page it fetched, and the pre-pandemic default level. The plan and nonpayment figures rest on the announcement alone. This was a close call.
3. **everyman.** The core verdicts are correct, and it found Warren's post in a primary feed. It did not grade the hearings subheading, the image or the FSA note on income-driven share. It listed the "full accounting" plan as not checkable, where unsupported is the better grade. It used Wikipedia for the seat totals and weak secondary sites for the pause.

**What would change the ranking.** askamerica would be first if it had set the default total against its pre-pause level and quoted FSA's cause. Expert would drop if its workbook figures failed a recheck; I could not open the workbook.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Pattern to teach:** expert put the default total in its full history and used the agency's own stated cause to test the article's causal line.
- **Existing recipes:** `fact-check-a-news-article` covers claim splitting and framing. `loan-delinquency-stock-versus-flow` was served to askamerica. Its step 1 names the two FSA tables, but its step 2 check for an earlier peak covers only the three New York Fed measures.
- **Broaden `loan-delinquency-stock-versus-flow`** with these steps:
  1. For a student-loan default count, query `edu.fsa_loan_portfolio_status` with `portfolio = 'federally_managed'` and `status = 'cumulative_in_default'` for every `period_end_date` held.
  2. Report the net change over the quarter and the year, the earliest value, and the last value before the payment pause. Chart the whole series.
  3. Treat the count as a stock. "Enter default" needs a flow or a net change.
  4. Before grading a claim about why defaults rose, read the cause and the comparability note in the FSA release for that quarter. Set them beside the article's cause.
- **Data gaps are not the cause of the loss.** The missing plan and nonpayment tables changed no verdict, and askamerica filed a sourcing request for them.

Cause: (b), a reachable pattern not used.

Proposed resolution: b — broaden `loan-delinquency-stock-versus-flow` so a student-loan default count is set against its full history in `edu.fsa_loan_portfolio_status` and the FSA release's stated cause is read before a causal claim is graded.

## Corpus gaps stated

- Income-driven plan enrollment and balances (SAVE, IBR, RAP, $797B and 64%): "No warehouse table for plan enrollment."
- Institution nonpayment rates (about 2,200 schools): "Not in the warehouse; matches FSA".
- 2026 election results: "The 2026 results are not in the warehouse; the history is."
- Recipient counts of 42.8M and 41M: taken from the FSA announcement only.
- Claim 18, Warren's "ticket to success" line, "not checkable here": "a belief about what education should deliver, which no evidence can test".
- Claim 19, Pressley on homes, vehicles and families, "not checkable here": "a policy preference that no evidence can test".
- Claim 23, Sanders on "very high interest rates", "not checkable here": "an evaluative judgment paired with a forecast, which no evidence can test".
