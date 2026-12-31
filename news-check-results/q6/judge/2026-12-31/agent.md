# Judge — news q6, 2026-12-31

**Question/claim:** Fact-check "America's National Debt Grew $8 Billion a Day in Q4. It Could Hit $45 Trillion Before Trump Leaves Office" (24/7 Wall St. on Yahoo Finance, Dec. 28, 2026): https://finance.yahoo.com/economy/policy/articles/america-national-debt-grew-8-170949423.html

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim. Neither everyman nor expert mentions askamerica or cites askamerica.ai.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims listed | 25 | 30 (27 author claims, 3 quotes or citations) | 36, of which 5 marked opinion or prediction |
| Central claim ($8B a day) | True, $8.1B a day to Dec. 29 | True, $7.9B to $8.35B a day | True, $8.35B to Dec. 22, $8.08B to Dec. 29 |
| $270B of room, 34 days | False: $441B to $471B, about 55 days; $409B on Dec. 29 | False: $471B, about 55 to 60 days | False: $471B, about 60 days; $409B and 51 days on Dec. 29 |
| Fed hikes pushed 10-year above 5% | Unsupported | Partially false | Unsupported, evidence given both ways |
| "Real cost hits every maturing bill and note" | Not graded | Mostly false | False |
| "Borrowing speeds up" | Not graded | Mostly true, slower in Q4 | Mixed, slower than 2025 and 2023 in Q4 |
| Interest above defense is not new | FY2025 only, in a table cell | Yes, since FY2024 | Yes, since FY2024, with FY2023 as the contrast |
| $45T projection | Arithmetic right; CBO path is later, from search excerpts | True, hedged; its report gives CBO's path: $43.4T at end of FY2028, $45.3T at end of FY2029 (debt subject to limit) | Arithmetic holds; no CBO path found |
| Latest debt data used | Dec. 29 | Dec. 24 | Dec. 29 |
| Data used | Fiscal Data, DTS, Treasury yields, Fed, BLS, BEA | Warehouse tables, plus DTS, Fed, BEA on the web | Fiscal Data, DTS, MTS, FRED, Fed, BLS, BEA |
| Visual | None | Four-panel board | Tiles plus four panels, daily yield chart with hike dates |

## Verification

**Central claim, checked by me.** Treasury's Debt to the Penny API gives $40,171.8B on Sept. 30, $40,865.1B on Dec. 22, $40,833.9B on Dec. 23 and $40,899.0B on Dec. 29. That is $8.35B, $7.88B and $8.08B a day. All three "true" verdicts are right.

**Debt-ceiling room, checked by me.** Daily Treasury Statement, Dec. 23, $ millions: 33,053,727 public + 7,780,208 intragovernmental - 474 - 196,955 - 3,591 = 40,632,915. The limit is 41,103,996, so room is $471.1B. The same sum gives $409.3B on Dec. 29. All three arms are right and the article is wrong.

**Q4 pace.** The API gives $8.64B a day for Sept. 30 to Dec. 23, 2024 and $8.78B for 2025, which match askamerica. For Sept. 30 to Dec. 29, 2025 it gives $748.8B; expert says $749B.

**10-year yield.** Treasury's daily file has 5.00% on Sept. 15, 5.01% on Sept. 16, 5.31% on Oct. 5, 4.92% on Dec. 9, 4.84% on Dec. 15 and 5.04% on Dec. 24. Every yield quoted by the arms matches.
- Expert alone states that the climb to the peak came after the September hike, as well as the evidence against the claim.
- Askamerica's chart and `claims.json` hold the 5.29% reading for Sept. 30. Its prose uses it only to show a later fall, not as evidence for the claim.
- Everyman leaves out the climb after the September hike.

**Schiff.** Askamerica says Schiff's documented post dates from March. Expert found a second post, from Nov. 5, 2026. The TFTC page confirms that post and a $50 trillion figure at the end of Trump's term, tied to a recession. Askamerica's call log shows it fetched a gokhshtein.com page whose address carries that date and topic, but its answer does not mention it. The quoted wording is still unconfirmed in all three arms.

**Vintage.** Askamerica quoted debt and room only to Dec. 24. Dec. 29 figures were published, and the other two arms used them. Its debt query asked for every date from Dec. 14 on and returned 18 rows. That fits a table ending Dec. 24, which is my inference. Its Treasury API calls for debt room and cash were limited to dates through Dec. 24 by its own filter. This does not change a verdict.

**Engine rating against stated grade.** The report headline says the claims are "partly false, with misleading framing". That ending was not in the title the arm submitted, so I take it as the engine's computed verdict. The page also shows Honesty 82/100 and Bias +16/100. The "two Pinocchios" line is in the arm's summary text, and `agent.md` also says 2. The two are consistent, so there is no mismatch. The verdicts in `claims.json` are 18 true, 8 mostly true, 1 partially false, 1 mostly false and 2 false.

**Fabrication check.** None found. I did not rerun warehouse queries. The debt and yield figures I checked match Treasury's own files.

**Open items for a live query.**
- Askamerica's report puts CBO's February 2026 baseline for debt subject to limit at $43.4T (end of FY2028) and $45.3T (end of FY2029). Confirm both in `fiscal.cbo_budget_projections`. They sit close to everyman's gross-debt figures of $43.3T and $45.2T, which came from search excerpts.
- Confirm the last loaded date in `econ.federal_debt`.

## Ranking rationale

1. **expert.** It has the widest coverage and catches every material error. It uses the latest data and gives both sides of the Fed-hike claim. It adds the Nov. 5 Schiff post. It also notes that the article uses two paces: $8B a day is about $2.9T a year, not $2.3T to $2.4T. Weak points: no CBO debt path, and no outside forecast of when the limit binds.
2. **askamerica.** It reaches the same verdicts on almost every claim, and it catches the bill-and-note error, the slower Q4 pace and the interest history. It adds outside forecasts for February or March 2027, and its report gives the CBO path that expert could not get. It ranks below expert for older data, a thinner Fed-hike test and the Nov. 5 Schiff post it left out. The gap is small.
3. **everyman.** Its ceiling analysis is very good, and it offers a correction text. But it never grades the "every maturing bill and note" sentence or the "Borrowing Speeds Up" subhead. It does not flag as misleading the line that interest above defense is new.

**What would change the ranking:** askamerica would be first if it had used the Dec. 29 figures, weighed the yield path on both sides of each hike, and reported the Nov. 5 Schiff post.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Pattern askamerica did not fully reach:** a claim that a policy move pushed a market price past a level. Expert read the full daily series, marked each decision date, and gave evidence for and against.
- **Existing recipe:** `fact-check-events-under-way-and-causal-claims` covers causal credit, but it has no step for a market price and a dated decision. Add these triggers: "causal claims", "events under way", "pushed yields", "Fed hikes", "rate hike".
- **Lookup miss:** askamerica called `find_recipe` with "events under way and causal claims", which is close to that recipe's id. It got five prediction-market recipes and not this one. The lookup should be checked too.
- **Step to add:** query `econ.fred_indicators` for the daily series (DGS10, DGS30) from a month before the first decision to the latest date, with no sampled dates. Take decision dates from the Federal Reserve statements. Report the level the day before each decision, the first close past the threshold, the later peak and low, and the latest value. State what supports the claim and what goes against it. Grade "unsupported" when timing alone cannot settle the cause.
- **Second step to add, for daily series:** report the article's date and the latest loaded date. If the table ends before the agency's latest published date, `web_fetch` the agency series, with no upper date filter.
- **Data gap, not the cause of the rank:** the Daily Treasury Statement tables for debt subject to limit and operating cash are missing. Askamerica got both from the Treasury API and filed a sourcing request.

Proposed resolution: b — broaden `fact-check-events-under-way-and-causal-claims` with a daily before-and-after test for claims that a dated policy decision moved a market price, and add triggers so the lookup returns it.

## Corpus gaps stated

- Debt subject to limit: "The warehouse has no table for this, so these figures come from Treasury's Daily Treasury Statement API."
- Daily Treasury Statement, debt subject to limit and operating cash balance: "A request for the missing Daily Treasury Statement tables was sent to AskAmerica." The logged request says `search_catalog` found no table for either.
- From the report's limits section: "It has no debt-subject-to-limit or cash-balance table, so those figures come from Treasury's Fiscal Data API."
- No claim was graded "not checkable here". Five opinion or prediction lines were listed as not graded.
