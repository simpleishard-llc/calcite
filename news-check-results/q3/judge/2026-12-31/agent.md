# Judge — news q3, 2026-12-31

**Question/claim:** Fact-check CEI's "The week in regulations: High-speed trains and Irish peace" (Ryan Young, Dec. 28, 2026), https://cei.org/blog/the-week-in-regulations-high-speed-trains-and-irish-peace/ . Central claim: agencies have issued 2,895 final regulations so far in 2026, 52 of them last week.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A search for "askamerica" in the everyman and expert answers (and the expert HTML page) found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | askamerica | expert | everyman |
|---|---|---|---|
| Data used | Warehouse `fedregister.fr_documents` and `fr_significance`, Federal Register API, govinfo text, CEI annual report, AAF | Federal Register API, rule text, CEI year-end and earlier posts, FactCheck.org, AAF, reginfo.gov | Federal Register API, CEI earlier posts, GAO, EPA, GWU |
| Window | Issues through Dec. 23, 2026; full years 2023-2025 | Through Dec. 24, 2026; same prior years | Through Dec. 23, 2026; same prior years |
| Pinocchios | 2 | 2 | 2 (3 if CEI cannot show $943B is annual) |
| Claims graded | 48 | 72 rows | No total stated; about 45 rows and bullets |
| Central claim (2,895 / 52) | True | Accurate | True |
| Weekly pages 1,819 | False, 2,048 | Wrong, 2,048 | False, 2,048 |
| 2025 notices 19,820 | False, 19,280 | Wrong, 19,280 | Wrong, 19,280 |
| $943B "annual" savings | Unsupported; $54B a year for the EPA repeal | Misleading; same evidence | Unsupported, probably mislabeled; GAO range |
| 155 significant rules in 2025 | Partially false: 189 for the year, 155 counts from Jan. 21 | Minor; 189 live, blamed on later tagging | "Roughly consistent"; "method difference" |
| 106 significant small-business rules in 2023 | Partially false, 80 | Wrong, 79 or 80 | Not independently verified |
| Organic standards label | Mostly false, renews 50 substances | Wrong, same reason | Called accurate |
| Visual | One clear bar chart, article against source, plus two tiles | Large board; uneven spacing, some text overflows its tiles | None |

## Verification

I queried the Federal Register API directly.

- **Central claim holds.** Final rules: 52 for Dec. 21-25 and 2,895 through Dec. 23. All three arms are right.
- **Weekly pages.** Dec. 18 ends on 83,962. Dec. 21 starts on 83,963 and Dec. 23 ends on 86,010. That is 2,048 pages. All three are right.
- **Notices.** 19,280 in 2025 and 22,902 in 2023. All three are right. CEI's own year-end post prints both correct figures.
- **Significant rules.** 292 (2023), 345 (2024), 189 (2025), 211 (2026 to Dec. 23). askamerica and expert match. For 2025 from Jan. 21 the count is exactly 155. The small-business significant count is 34 for the year and exactly 30 from Jan. 21. askamerica's explanation is confirmed on both figures. Expert's explanation ("probably because tagging changed") is not the best fit. Everyman called it a method difference and stopped there.
- **Limit on that finding.** The 597 small-business total does not follow the same window: the count from Jan. 21 is 566, against 609 for the full year. askamerica applied the window only to the significant count, so its text is right.
- **Small business.** 600 and 27 for 2026; 609, 770 and 783 for 2025, 2024 and 2023; significant 34, 79 and 80. askamerica and expert match. Everyman marked the 2026 figures "Not checkable here" because its filter failed. They are checkable.
- **2025 pages.** Last page is 61,584. CEI's year-end post also says 61,584. Expert grades 61,461 wrong, askamerica grades it mostly true, and everyman says it is "CEI's figure adjusted for blanks and skips", while quoting a different net figure (60,917). Everyman's reading is weak.
- **$943 billion.** The EPA repeal (91 FR, 2026-03157) states "$769 billion and $54 billion, respectively" for present value and annualized value at 7 percent. askamerica and expert quote this correctly. It supports doubt about "annual", but no arm rebuilt CEI's sum, and all three say so. Everyman's GAO range ($180 billion net cost to $920 billion net savings at 3 percent) is quoted correctly.
- **Rule descriptions.** Abstracts confirm that 2026-26196 concerns U.S. nationals returned from abroad, 2026-26015 to 26018 are further delays of effective dates, 2026-25937 renews 50 substances, and 2026-26064 changes an SSI definition. Everyman missed the organic item and listed it as "Accurate by title".
- **17 / 20 / 28 high-cost rules.** Everyman alone set these beside George Washington University's counts: 129 in 2024 and 44 in 2025. The page does carry those numbers. It does not define the category, so the gap is a real warning and not proof of error. askamerica called the CEI counts unsupported. Expert called them "Minor / imprecise" while saying it had not re-tallied them, which is a loose grade.

**Engine rating against stated grade (askamerica):** `report.html` shows 2 Pinocchios (honesty 80/100, 48 claims: 26 true, 7 mostly true, 5 partially false, 2 mostly false, 3 false, 5 unsupported). `agent.md` says 2. No mismatch.

**Open items for the orchestrator:**
- `claims.json` gives warehouse 2025 counts of 2,442 final and 1,497 proposed rules. The API gives 2,441 and 1,498. One document may carry an old type. The final answer does not mention this.
- askamerica reported that the page columns `describe_table` lists for `fedregister.fr_significance` cannot be queried. `calls.jsonl` shows two failed page queries on that pattern and a filed issue. A live query is needed to confirm.

No fabricated number was found in any arm.

## Ranking rationale

1. **askamerica.** It has the right central verdict and catches every false or misdescribed item that expert caught. It also found why the 2025 significant count is low: 155 and 30 both equal counts that start Jan. 21, set beside full-year figures. That changes the reader's conclusion, since 2026 is about 12 percent above 2025, not 36 percent. Neither other arm found it. Its "unsupported" grades on CEI's private tallies are well judged. Weak points: the $943 billion problem sits low in the answer under "Could not be confirmed", and the headline sentence is clumsy.
2. **expert.** It is very close. It has the most detailed claim list, puts the $943 billion problem first, and used CEI's own year-end post to show the correct figures. It also gave the new effective date (June 21, 2027) for the Energy rules. It loses first place because it saw the 155 against 189 gap, called it minor, and gave the wrong cause. Its "minor" grade on the 17 / 20 / 28 counts has no independent check behind it.
3. **everyman.** It has the right central verdict and strong links. The GWU comparison and the series of past CEI estimates are useful and unique. But it called the organic label accurate, missed the 2023 small-business error, waved through the 2025 significant count, and marked checkable small-business figures as not checkable. It checked most rule descriptions by title only, and it has no visual.

**What would change the ranking:** If the Jan. 21 match were shown to be chance, expert would move level with askamerica or ahead, on its better ordering of the $943 billion problem. If GWU's counts were shown to use CEI's exact definition, everyman would close part of the gap.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Pattern from everyman worth teaching:** compare a think tank's private count of "economically significant" rules with a second independent count. askamerica searched AAF and CEI's annual report but did not find the GWU series. `fact-check-a-news-article` step 8 already asks for an independent series when an interested party relays its own figures. Its examples are trade, energy and economic data; rule counts are not named.
- **Pattern from expert worth teaching:** check a repeated weekly column against the same publisher's year-end edition. It showed that CEI had already printed 19,280, 61,584 and 79. The prior-edition check in step 8 covers this in part, but it applies only to record claims. It could be widened to any prior-year comparison figure in a recurring column.
- **Pattern from askamerica worth keeping:** when a prior-year count falls short of the full-year count, test whether it matches a partial window. `fact-check-record-rank-and-trend-claims` step 1 covers partial periods in general, but not an undisclosed start date. Method: count `fedregister.fr_significance` by `year` with `type` = 'Rule' and `significant` = TRUE, then repeat with `publication_date` limited to natural start points such as a change of administration. State the window if one matches.
- These are optional changes to existing recipes. No new recipe is needed. askamerica is #1, so there is no loss to classify; (d) is used below as the "no action" value.

Proposed resolution: d — askamerica ranked first, so no fix is required; widening the prior-edition check in `fact-check-a-news-article` is optional.

## Corpus gaps stated

- 36 high-cost rules in 2026, and 17 / 20 / 28 in 2025 / 2024 / 2023: graded "unsupported". Reason: "CEI is the only source found. The Federal Register API filters only the broader 'significant' category".
- $943 billion savings to $101 billion costs (2026): "unsupported". Reason: "No method or rule list is given."
- 2025 costs of $219 million to $1.64 billion, and 2024 savings of $16.42 billion to $26.45 billion: "unsupported". Reason: "No independent tally of this subset was found."
- "Warehouse page-number columns could not be queried (reported as a tool defect)."
- No claim was graded "not checkable here", and the answer never says "no table" or "not in the warehouse".
