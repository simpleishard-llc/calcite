# Judge — news q6, 2026-12-30

**Question/claim:** Fact-check "Farmland Values at Record Highs" (Ozarks Farm & Neighbor, Dec. 23, 2026), https://ozarksfn.com/2026/12/23/farmland-values-at-record-highs/. Central claim: U.S. farmland values reached another record high in 2026.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A search of the everyman and expert files for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | Two Pinocchios | One Pinocchio | One Pinocchio |
| Claims graded | 24 table rows, plus 5 advice items left unrated | 28 in `claims.json` (2 of them not checkable) | 38 rows (4 of them opinion, not graded) |
| Central claim | True, nominal only | True, nominal only | Holds with caveat: nominal record, about flat in real terms |
| Data used | NASS 2026 and 2022 releases, KC Fed Q2 and Q3 releases, ERS, Farm Bureau, bank blog | NASS 2026 and 2022 releases, KC Fed Q2 and Q3 plus rate spreadsheets, warehouse ERS income and state land values, SBA rulebook, bank blog | NASS release and Quick Stats bulk file, KC Fed Q2 and Q3 plus rate spreadsheets, ERS, BLS CPI, bank original |
| Real 2026 change | +0.4% (ERS) | About zero (CPI-U) | +0.4% (ERS), -0.1% (CPI-U June) |
| Loan rates after Q2 | Up to about 7%; year-over-year change not found | 6.90% to 7.11%; about 0.2 point below a year earlier; panel change noted | Same figures and same panel change |
| "Double digits a year" | Loosely stated | Partially false; tested 2019-2026 | Overstated; tested 2013-2026 and the older record |
| Lender authorship | Original found, author's employer named | Suspected; original not read; "not clear" | Original read and compared with the reprint; author's employer missed |
| Visual | None | Two-panel chart | Six-panel board with figure tiles |

## Verification

**Central claim.** I read the NASS Land Values 2026 Summary (July 31, 2026). It gives farm real estate at $4,500 (+3.4%), cropland $6,020 (+3.3%) and pasture $2,000 (+4.2%). Corn Belt is $8,540, Northern Plains $3,320, Mountain $1,710 and Iowa $10,100. Southeast (+4.3%) and Southern Plains (+4.2%) lead the ten regions. The article is right, and all three arms say so. Only expert says it checked "record" against the full NASS series.

**Inflation.** The ERS page gives real 2026 changes of +0.4% for farm real estate, +0.3% for cropland and +1.1% for pasture. This matches everyman and expert. The askamerica figure of about zero is a CPI-U result and agrees with expert's -0.1%.

**Loan rates.** The KC Fed Q3 release (Nov. 12, 2026) says rates edged up from Q2, to about 7% for real estate, and stayed "substantially above" 20-year averages. All three arms caught this. The KC Fed spreadsheets state that Farm Credit System lenders were added in Q3 2025. That supports the like-for-like point made by askamerica and expert. I also checked the rates in those files: the fixed and variable District averages give 7.32% (Q3 2025), 6.90% (Q2 2026) and 7.11% (Q3 2026), as both arms report. Everyman missed the panel change and said it could not find the year-over-year direction.

**Authorship.** The Dec. 23 page has no sponsor label and never spells out "First Financial Bank". The bank's blog carries the original, with a closing section on its own loans. The May 11 column on the same newspaper site says: "Kallie Chenoweth is a Marketing Specialist with the Agri Division of First Financial Bank."
- Everyman quotes that line.
- Expert cites the same May 11 page but writes "I found no statement of who employs her." That is a miss.
- askamerica says "The author's interest is not clear" and "I did not read the full original."

**2027 rents.** The bank original ties "steady" to Illinois managers expecting declines of $3 to $5. Everyman and expert both report that this support was cut from the reprint. askamerica graded the line "mostly true". Its agent.md mentions only an Illinois forecast; the $3 to $5 decline appears only in the claim details.

**SBA rule in the Chandler quote.** askamerica read SBA SOP 50 10 8.1 itself. I checked the document text: the 10% applies to start-ups, it cannot be reduced for initial acquisitions, and it has conditions for reducing or eliminating it in other cases. This broadly supports askamerica. Expert and everyman relied on a law-firm page and said so.

**Engine rating.** The report states "One Pinocchio". `agent.md` states 1 Pinocchio. No mismatch. The report shows author honesty 88/100 and 4 author claims that fell short.

**Calibration.** askamerica marked two opinions "not checkable here", which is right. Its "true" for "land often gets priced for houses" rests on one general Farm Bureau remark and is generous. Everyman and expert left that line ungraded.

**Vintage and table choice.** No stale figure was used as current by any arm. The askamerica land table stops at 2025, and the arm said so and went to the release. I found no invented numbers.

**Open item for a live query.** Utah farm real estate $2,680 (2021) to $3,500 (2025), and net farm income $162.8B to $143.6B, come from the warehouse. The second matches expert's ERS figure of $143.6B, -11.8%. The Utah pair was not checked here. Also check whether `ag.nass_land_values` has national rows, 2026 rows or a cash rent per acre series. The arm says it has none, but its own query for names containing RENT (call 18) returned 30 rows, which was its row cap. The log does not show what those rows are.

## Ranking rationale

1. **expert.** It has the widest claim coverage. It read the bank original and listed what the reprint removed. It tested the record and the double-digit line on the longest series. It has the rate panel change, two deflators and a reason for One rather than Two. Its faults are the missed employer line and secondary sources for the SBA rule.
2. **askamerica.** It matches expert on the rate analysis, including the panel change and the 0.2 point like-for-like fall. It is the only arm to read the SBA rulebook. It grades "double digits" plainly and has a clear chart. It falls behind expert because it stopped short on authorship, tested the double-digit line only from 2019, and passed the 2027 rent line lightly.
3. **everyman.** It is the best on who wrote the piece and gives a good account of the Illinois rent evidence. It missed the panel change and the year-over-year direction of Q3 rates. It took the income figure from search excerpts, left the SBA rule unconfirmed and has no visual. Its Two Pinocchios is arguable given the lender omission, but no checkable figure is wrong, so One fits better.

The gap between second and third is small.

**What would change the ranking.** If undisclosed lender authorship were treated as the main finding, everyman would pass askamerica. If askamerica had read the bank original and the author's earlier column, it would be level with expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Everyman and expert both did something askamerica did not finish: they opened the original post and used it to show what the reprint left out. Everyman also looked up the author's other column on the same site and found her employer. askamerica fetched the bank's blog index, saw the matching title and opening, and went no further.

The existing recipe `fact-check-a-news-article` covers this task. I searched it for author, employer and disclosure wording and found no step on who wrote the piece or on comparing a reprint with its original. It should be broadened, not replaced. No warehouse table covers authorship, so the route is the connector's own `web_fetch` plus the report call. Suggested process:

1. When the piece quotes a company's own staff or customers, or uses an unexplained company abbreviation, `web_search` the headline and one distinctive sentence.
2. If a company page carries the same text, `web_fetch` that full page, not only the blog index. List any source, limit or sales section that the outlet's copy leaves out.
3. `web_search` the byline with the outlet's name and `web_fetch` one earlier column. Read its author note for an employer.
4. Put an undisclosed employer or seller in the report call's `misleading_framing`. Grade any claim whose support was cut on the original's evidence and its area.

A second, separate limit is in the warehouse. The arm reports that `ag.nass_land_values` has no national rows, no 2026 values and no cash rent series. I could not confirm this. The arm already filed this through `report_issue`. It did not decide the ranking, because the arm read the NASS release directly.

Cause: (b), a reachable pattern not used.

Proposed resolution: b — broaden `fact-check-a-news-article` with a step to open the original of a reprinted company post, compare the two texts, and look up the author's employer in an earlier column.

## Corpus gaps stated

- "`ag.nass_land_values` holds state values through 2025 only, with no national rows, no 2026 and no cash rents."
- "This data is not currently in AskAmerica, and a request for it has been sent."
- "NASS's rent table was not read" (cash rents checked through the Farm Bureau account).
- Not checkable: "Rates and financing are increasingly important." Reason given: "Opinion".
- Not checkable: "Land is among the strongest ag collateral." Reason given: "Lender's judgment with no stated measure".
