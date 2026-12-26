# Judge — news q10, 2026-12-26

**Question/claim:** Fact-check of Startup Fortune, "Deutsche Bank sees S&P 500 buybacks hitting $1.2 trillion as chipmakers buy" (https://startupfortune.com/deutsche-bank-sees-sp-500-buybacks-hitting-12-trillion-as-chipmakers-buy/).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A case-insensitive grep for "askamerica" in the everyman and expert answers finds nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 21, plus 3 page teasers | 27 (25 author, 2 subject) | 24 listed, one of them opinion and not graded |
| $1.2T forecast | Confirmed, secondary | True | Confirmed via relays |
| $26.4B cloud total | Disputed; filings about $13.7B | Mostly true; filings $13.6B, or about $9.6B without Microsoft withholding | Conflicts with filings; $13.6B |
| Data used | Filings and search extracts, Reuters/LSEG relay | SEC XBRL from the warehouse, 10-K/10-Q, web relays | SEC XBRL and 10-Qs, S&P DJI release, FRED, web relays |
| Window | Jan–Sep 2026 against 2025 | Same | Same, plus 2023 for Apple |
| Visual | none | 4-panel board and HTML report | 4-panel board with a 15-card scorecard, and HTML report |

For askamerica, `report.html` and `agent.md` both say 1 Pinocchio. The engine computes no Pinocchio figure. It shows Honesty 95/100 and Bias +40/100, "somewhat biased". The answer opens with that "somewhat biased" line and later says the piece is not materially misleading. A reader would see these as in tension.

## Verification

**Central claim ($1.2T forecast, with chip and hardware firms buying).** The Deutsche Bank note and the FT story are not public or were not read by any arm, or by me. The Seoul Economic Daily relay I fetched says "Deutsche Bank estimates that buybacks by S&P 500 companies will total $1.2 trillion this year". It gives $26.4B and $140.5B as well. This supports all three arms. The central verdict and the grade are the same in all three, so they do not separate the arms.

**$26.4B.** Microsoft's September-quarter 10-Q shows $4,379M of repurchases on the cash flow line, as all arms use. The FY2026 10-K table says it "excludes shares repurchased to settle employee tax withholding". Its April–June months multiply out to about $3.4B (my arithmetic), against $4.58B on the cash flow line. This supports askamerica's point that about $13.6B includes withholding and that the program-only total is lower. I did not check the March quarter, so $9.6B is plausible, not fully checked. It also explains the Microsoft gap that everyman said it could not confirm.

**The rebuild of $26.4B.** All three add Microsoft to Meta's withholding. All call it unproven. Only everyman tested the year-ago base: the same method gives about a 72% fall, not "nearly 75%". Expert charts the theory, and calls the FT figure an "error", without that test. askamerica notes that the sum leaves out Alphabet's withholding.

**Other headline numbers.**
- Nvidia $22.2B, Dell $9.8B (+135%), Sandisk $20B, Apple $100B: all arms agree.
- Nvidia nine months: askamerica $61.2B (board), everyman and expert $62.1B. The likely cause is cash paid against repurchase value, the same split askamerica notes for the quarter ($22.1B against $22.2B). Not a fabrication.
- Oracle 2026: everyman about $0.1B, the other two $0. Minor.
- $1.59T: FA Magazine says "US companies", as askamerica noted.
- IT sector $255.2B: confirmed in FA Magazine (everyman only).
- Banks and energy: FA Magazine does say they increased. Expert also tested named filers and found JPMorgan, Wells Fargo and Chevron down. A sample does not overturn a sector statement, and expert says so.
- The outlet's Nov 1 story carries $13.6B against $81.8B, an 83% fall. Only everyman found that the publisher had printed the conflicting figure. My fetch read the period as a quarter, which does not fit the size of $81.8B, so the period wording is unchecked.
- Expert says the "standfirst" lacks a qualifier on the supplier group. My fetch gives the standfirst as the "index fund" line, so the label may be wrong. The sentence giving $140.5B does read "Chip, hardware and engineering companies", with no qualifier. The relay limits the group to firms tied to data-center expansion.

**Stale vintage or wrong table.** None found.

## Ranking rationale

**1. expert.** It checked company figures against filings and states the $26.4B conflict plainly at the top. It added tests the others did not run:
- Apple's 2023 buybacks are larger than the whole group could have been in 2023, so Apple cannot be in the $140.5B set (this assumes the set is the same in both years).
- S&P DJI's 2025 total shows that the Birinyi level and growth rate cannot be mixed with S&P figures.
- Company-level checks on the banks and energy sentence.

It calls the closing causal line overstated because no source traces the cash. Faults: `agent.md` carries a run-together copy of the claim table before the real one, which is unreadable. The $26.4B theory is shown with less testing than everyman gave it. It did not separate Microsoft's program buying across the nine months.

**2. askamerica.** It has the widest claim coverage and the strongest primary evidence on the five cloud firms, with both years pulled from XBRL. It alone computed a program-only total for all five. It also caught "recent years" against "past years" and that the announced total covers all US companies. Faults:
- It grades $26.4B "mostly true" although $26.4B is about double what its own filings check shows. The report summary gives the lower total only in its second paragraph, under "The faults are small". `agent.md` says "I found no false figure" and lists this second.
- It grades two causal claims "true" on Nvidia alone while saying it found no measure for the group.
- It grades banks and energy "true" from one relay, without testing filers, though it had the table.
- It did not find the Reuters/LSEG $13.6B cross-check that both other arms found.
- The SQL shown for the five-company claim names three accessions, so it does not reproduce the five-firm total.

**3. everyman.** It is well calibrated. It marks primary against secondary, calls $26.4B "Disputed", tests its own rebuild, finds the publisher's earlier 83% story, and gives the best omitted context (buybacks low against earnings, IT sector share of growth). It ranks below askamerica on the addendum's criteria: fewer claims, and Amazon, Oracle and Sandisk rest on search extracts or secondary reports. It has no visual. The gap to askamerica is small. A reader who weights calibration on the causal claims above filing depth could swap them.

**What would change the ranking.** askamerica would move to first if it had graded the two causal claims no higher than the group evidence allows, put the $26.4B conflict at the head of its answer, and tested the banks, energy and group-membership statements in filings. everyman would pass askamerica if the program-only $9.6B proved wrong.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth teaching, from expert first:
1. **Bound the membership of an unpublished company group.** When a relay says a group grew by a multiple, the earlier total is capped. Compare large candidate members' filed values with that cap.
2. **Test a sector statement on its largest filers** ("banks and energy stepped up"), and report the result as a sample.
3. **Do not set one provider's level beside another's growth rate.** Get a second provider's prior-year total.
4. From everyman: **test any rebuilt total against both years** before offering it as the explanation.

I grepped `recipes.json` for repurchase, buyback and withholding and found no recipe on company repurchases. `sec-filing-contexts-mixed-instant-duration-sort` covers context sorting only. `fact-check-a-news-article` covers grading against the named source (item 41), comparing the article's wording with the source (item 31) and group definitions (item 38, written for money moved between groups). A broadened item there, or a new recipe, is warranted.

Warehouse method (process only):
- Get CIKs from `ref.sec_company_tickers` and accessions from `sec.filing_metadata`.
- Join `sec.financial_line_items` to `sec.filing_contexts` on cik, accession_number and context, with `segment IS NULL`.
- Pull `PaymentsForRepurchaseOfCommonStock` and `PaymentsRelatedToTaxWithholdingForShareBasedCompensation` separately, for both years.
- Difference year-to-date values to align fiscal quarters with calendar months.
- Trap: some filers include withholding shares in the repurchase line and others report it apart.
- For a named group or sector, pull the largest members and check the statement against them. When the group list is unpublished, use the stated multiple to bound which members can be in it.

Operational note: in `calls.jsonl`, `data_coverage` on `sec.financial_line_items` took about 120s and one query on it about 192s.

Proposed resolution: b — broaden fact-check-a-news-article (or add a company-repurchase recipe) so group and sector statements are tested against member filings in `sec.financial_line_items`, and causal or group verdicts are not graded above what the member evidence covers.

## Corpus gaps stated

No "no table" or "not in the warehouse" statement, and no claim graded "not checkable here" (the report header says "0 not gradable" for the author claims; both subject claims are graded "true"). The limits askamerica did state, none of them a warehouse table gap:
- "I found no measurement of how much of the whole supplier group's buybacks comes from cloud spending." / "I found no estimate covering all suppliers." (supplier group undisclosed)
- "No S&P Dow Jones Indices dollar total for 2026 was found, so the nine-month record rests on Birinyi alone." (web search)
- "The Deutsche Bank note and the Financial Times story were not read directly." (access)
- "Quartz refused both fetch tools." (access)

Open item for the orchestrator (optional): confirm by live query that the five-firm figures of $13.6B and $81.4B reproduce, since the displayed SQL lists only three accessions.
