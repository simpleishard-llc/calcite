# Judge — news q2, Education Week "Trump decimated federal education research without a strategy, new report shows" (GAO-27-109041 on IES), 2026-12-06

**Question/claim:** Fact-check the EdWeek article: IES lost 90% of a 190-person workforce and "terminated $136 million in contracts" in Trump's first year, plus related claims on rehires, severance, late reports, lapsed funds, $687M carryover, Senate rescission, and a spokesperson quote.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. A grep of the everyman and expert answers (agent.md and expert's agent-report.html) finds no mention of askamerica or askamerica.ai. Nothing to discount.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search, GovExec and other secondary coverage; GAO PDF unreadable | GAO full text, D. Md. opinion (Nov 18), OpenOMB apportionment, Senate statement, EdWeek earlier pieces, warehouse fiscal.usaspending_account_balances | Web search, GovExec, HigherEdDive, EdWeek Sept pieces; GAO PDF not opened |
| Vintage | Dec 2026 | Dec 2026; warehouse FY2024-FY2026 year-end | Dec 2026 |
| Overall grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio |
| Claims graded | 14 table rows (8 supported, 6 not checkable) | 14 claims (11 true or mostly true, 1 unsupported, 1 not checkable; 1 subject claim with speaker) | about 9 rows (staff, contracts, reinstated, rehires, $19M, GAO quote, 11 months late; 2 groups not checkable) |
| Central claim verdict | Supported (core GAO numbers hold) | "mostly true": gross $136M vs net about $52M, 190 vs 192 | Verified, with 190/192 and one-third hedge noted |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

Central claim checked against GovExec's account of GAO-27-109041 (WebFetch): 170 IES staff cut (about 90%), at least $19M cost, about $300K severance to rehired staff, at least 9 rehired (7 previously laid off), about $33M annual savings, more than $136M de-obligated from over 100 contracts, more than $83M re-obligated to 32, reasons not public (reinstatement or settlement). All three arms match this. The article's "terminated $136 million" is the gross figure; the net is about $52M. Only askamerica graded that nuance explicitly as a flag in its central claim. Expert and everyman noted the 83M/32 figures but not as a net-versus-gross issue.

Other checks:
- 190 vs 192 base: askamerica and expert flagged it; everyman did not.
- $33M annual savings omitted by article: expert and everyman flagged it; askamerica did not.
- $687M carryover: nobody confirmed it. askamerica said "unsupported" and cited a warehouse $740M year-end unobligated balance (a different measure) and OpenOMB $591M brought forward. Expert gave "not checkable" and cited EdWeek's OMB withholding of $465M-$584M. everyman "not checkable". All three handled this fairly. Open item for the orchestrator: a live SF-133 or account-balances query for IES 091-1100 FY2026 to see whether $687M is right.
- Judge "paper-thin" quote, 166 FTE, Nov 18 date: askamerica read the court opinion and graded true with page cites. Everyman and expert said "not checkable"; those were checkable, so they missed a claim askamerica caught.
- Senate level funding and $20M rescission: askamerica read the Senate explanatory statement ($789,606K both columns; Sec. 311 -20,000K). The others said not checkable. Same finding: reachable.
- $450M "unallocated": askamerica matched OpenOMB $451,496,171. Others did not address it.
- Newhouse quote: all three said not checkable. askamerica's reason (opinion) is sound; the others' reason (name or exact quote not verified) is weaker.
- askamerica "$10M lapsed" graded true from EdWeek's own earlier analysis plus a court declaration; the SF-133 rows were not opened, and its own table shows year-end unobligated balance, not the lapse measure. That grade rests on secondary sourcing. Mild over-grade.

askamerica claims.json versus report.html versus agent.md: report.html says "Overall: 0 Pinocchios"; agent.md says "Rating: 0 Pinocchios". No mismatch. claims.json central claim is "mostly true" with a stated inaccuracy and one claim "unsupported". A 0 sits slightly lenient against a mostly-true central claim and an unsupported figure; 1 would be defensible, as the two unaided arms chose. This is a calibration note, not a correctness defect in the claims.

## Ranking rationale

1. askamerica: read primary documents (GAO text, court opinion, Senate statement, OpenOMB), graded 14 claims, caught claims the others called uncheckable, cited pages, and made calibrated unsupported and not-checkable calls. Used the warehouse as corroboration only, and said its measure differs from the article's. Weaknesses: 0 Pinocchios is lenient; the $10M lapse grade leans on secondary sources; missed the $33M savings omission.
2. expert: correct central verdict and a 1-Pinocchio grade that fits; caught 190/192 and the omitted $33M savings; honest about not opening the GAO PDF. Fewer claims covered, and called several checkable items (judge quote, Senate rescission) not checkable.
3. everyman: correct central verdict and a fair grade, good context notes (savings, headline framing, the $19M is a floor). Six items left "not checkable", several of which were reachable, and no primary document read.

What would change the ranking: if a live query shows the $687M figure matches a warehouse measure, askamerica's "unsupported" would be a miss and its lead narrows. If the court opinion or Senate statement quotes were misread, askamerica loses its coverage edge.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe fact-check-a-news-article covers the method (extract claims, primary sources first). The behavior askamerica showed (full GAO and court text, OpenOMB) is covered. Patterns the unaided arms found that askamerica missed: the $33M annual savings omission as an omitted-context flag. That fits fact-check-a-news-article if it asks for "omitted offsetting figures in the same primary report." For the lapse and carryover claims, the warehouse-native method is fiscal.usaspending_account_balances (federal_account_symbol 091-1100, fiscal_period 12); the recipe could say to compare unobligated balance by prior-year versus current-year funds, not total balance. askamerica is #1, so no cause classification is required.

Proposed resolution: d — askamerica ranks first; optionally extend fact-check-a-news-article to flag omitted offsets in the primary report and to separate lapsed versus carryover balances.

## Corpus gaps stated

- "Unsupported: the $687M FY2026 carryover. The SF-133 IES row was not opened. The warehouse shows a $740M unobligated balance at FY2026 year-end, which is a broader measure and does not match." (claims.json: "SF-133 IES row not opened; related figures differ by measure.")
- "Not checkable: the Education Department spokesperson's characterization ("disciplined, agile management") is an opinion." (claims.json reason: "A characterization of management quality, a judgment no evidence can settle.")
- Roughly $10M lapsed: graded true but noted "The SF-133 rows themselves were not opened."
- Senate rescission purpose (staff salaries) "was not separately confirmed."
