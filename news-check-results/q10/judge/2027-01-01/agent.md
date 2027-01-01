# Judge — news q10, 2027-01-01

**Question/claim:** Fact-check the Wisconsin Watch article of Dec. 31, 2026 on the closure of the Hustisford school district. Central claim: Hustisford is the first Wisconsin district to shut down in more than 35 years, after falling enrollment and failed referendums. Article: https://wisconsinwatch.org/2026/12/wisconsin-school-district-closure-hustisford-village-enrollment-decline-financial-pressures/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither unaided arm mentions AskAmerica or cites askamerica.ai. Nothing was discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | About 33 table rows, plus quotes | 40 | 48 groups, 12 of them not checkable |
| Central claim | True for dissolutions | True for dissolutions | True for dissolutions |
| Article text read | Extracts only, and it says so | Full text | Full text |
| Enrollment fall of 42% | 408 to 236, two different sources | 408 to 238 (CCD, then state data published by Wisconsin Watch) | 408 to 238, one DPI series |
| 3 of 10 referendums passed | Disputed, not settled | Mostly true; sources conflict | True, from the DPI report plus 2024-2026 local records |
| Payment by open enrollment | Incomplete | Mostly false | False |
| "Not a bedroom community" | Not covered | Partially false (ACS 2020-2024) | Misleading (LODES 2023) |
| Winter's Nov. 3 vote | Caught: passed | Missed: claim graded true with no note | Caught: passed with 68% |
| Hansen / Hanson | Caught | Caught | Caught |
| Visual | None | Board with enrollment and state revenue | Dashboard and HTML report |

## Verification

- **Central claim.** The DPI dissolution page gives a July 20, 2026 board order and a July 1, 2027 effective date, subject to appeal board approval. The WisPolitics copy of the DPI release gives the 7-0 approval on Nov. 5, 2026. DPI's order history page lists dissolutions denied in 2006, 2009 and 2020, and consolidations in 2009, 2010, 2016 and 2018. It does not list Ondossagon. A WPR story carried by Urban Milwaukee (Nov. 6, 2026) says Ondossagon dissolved in 1990. I found that date in news reports only, not on a DPI page. All three arms have the central claim right. All three also say that districts have ended by consolidation since 1990.
- **Winter.** The article lists Winter, Siren and Gillett as discussing closure. A web search confirms that Winter passed a four-year, $6 million referendum in November with 68% of the vote. That was eight weeks before publication. Expert and everyman are right to flag it. Askamerica graded the sentence true. Its WPR source is dated Oct. 27, 2026, before the vote, so the evidence was stale. It then wrote "None found that would change the rating" under misleading framing and did not mention the result.
- **Payment route.** The district page describes a one-year tuition agreement and, separately, open enrollment. It does not state who pays. This supports expert and askamerica. Everyman reached the same facts with a softer label.
- **Referendums.** Expert reports that the DPI report shows 7 questions from 2014 to April 2023, 3 passed, including 2018. It used district and local records after that. If so, the article's count is right, and a conflict the other two left open is resolved. Askamerica tried the DPI site and said it could not be read. My own fetch of the report page returned no rows, so I could not confirm expert's reading. The district FAQ, as the other two arms cite it, also shows a 2018 passage.
- **Commuting.** Census Reporter shows 485 (plus or minus 101) of 554 workers employed outside the village, as askamerica states. Expert's 20 of 477 jobs in the village comes from a different survey and points the same way. I did not re-run the LODES count.
- **Dodgeland vote.** Askamerica and expert give 798-736. Everyman gives 797-735 from a search excerpt. The difference does not matter to the verdict.
- **Loose grades in askamerica.** "Still sits vacant" is graded true on a 2024 article. "Hired some of the teachers" is graded true although the Hustisford share rests on the same outlet's companion story. Expert marked the first mostly true and said no 2026 source was found.
- **Engine rating.** `report.html` says 1 Pinocchio and `agent.md` says 1 Pinocchio. No mismatch. The verdict counts in `claims.json` (25 true, 10 mostly true, 1 partially false, 1 mostly false, 3 unsupported) match `agent.md`.
- **Open item for a live query.** The warehouse figures (408 students in 2015-16, 277 in 2024-25, and state revenue per pupil up 16% in real terms from 2013 to 2024) were not re-run. The 408 and 277 match expert's DPI series.

No figure was found to be made up in any arm.

## Ranking rationale

1. **expert.** It read the full text and covered the most claims. It is the only arm that caught all four main problems: the payment route, the Winter omission, the bedroom community line and the misspelled name. It also took the referendum count from the state's own report, by its account. Its "not checkable" label was used for private interviews and scenes, which is right.
2. **askamerica.** It read the full text and graded 40 claims with a source for each. It caught the payment route, the commuting problem and the name. It also found that the Kitchens remarks were made at a committee hearing, and it tested "lagged behind inflation" against federal finance data. Neither other arm did those two checks. It lost first place by missing Winter and by leaving the referendum count unsettled.
3. **everyman.** It caught Winter and the missing state vote, and it was open about its limits. But it worked from extracts. It did not test the bedroom community claim, the funding and inflation claim, or the birth rate claim. It could not find the 2021 Ashland quotation or the opposition website, which both other arms matched. Several rows rest on search excerpts.

**What would change the ranking.** If askamerica had reported Winter's result, the gap to expert would be small and would rest on the DPI referendum record. If the Winter omission were weighted as the article's most serious flaw, everyman could be argued into second. I do not weight it that way, because the article's account of Hustisford does not depend on it.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Expert and everyman both did one thing askamerica did not. They checked whether a place described as "considering" closure had already had its deciding vote before the article ran. Askamerica held the right lead: its own WPR source said the November vote would decide the matter. It did not look for the outcome.

Askamerica was served both relevant recipes: `fact-check-a-news-article` at the start and `fact-check-events-under-way-and-causal-claims` later (call 87). Neither states this rule plainly:

- The events recipe, step 1(a), asks for the newest dated update on a local event. Its examples are shortages, projects, strikes and emergencies, not pending votes.
- The core recipe's omissions step covers facts on pages already fetched. It does not say to look for an outcome that came after the fetched page. Its step 2 already says that an omission that changes the conclusion sets `misleading_framing`.

Broadening the events recipe is warranted, with one line in the core recipe's omissions step that points to it:

- Triggers to add: "discussing closure", "considering dissolution", "could close", "at risk of", "pending referendum".
- Step to add: when a piece names several places as considering an action, make one claim per place. For each, find the vote or decision that settles it and its date. If the source found predates that decision, `web_search` the place, the measure and "results", then `web_fetch` the result.
- If the outcome came before the article's date and the piece leaves it out, set `misleading_framing` to applies.
- Warehouse part: use `edu.ccd_districts` (by `leaid` and `year`) for each named district's enrollment trend. The table does not carry referendum results, so the outcome must come from the web.

A second, smaller gap is the referendum count. Askamerica found no warehouse table for it, and the DPI site did not load for it. A table of Wisconsin school referendum results would be a sourcing idea. It is not the main cause of the loss.

Proposed resolution: b — broaden `fact-check-events-under-way-and-causal-claims` so that each place named as "considering" an action is checked for a deciding vote that took place before the article's date, and point to that step from the omissions step of `fact-check-a-news-article`.

## Corpus gaps stated

- "It has no table for referendums, tuition agreements, dissolutions or local news events, so those rest on district, DPI, Legislature and news sources." (`agent.md`; `report.html` says the same.)
- "Village-level commuting is not in the warehouse; the figure is the ACS 5-year estimate." (`claims.json`, bedroom community claim. Whether the catalog holds place-level commuting needs a live check.)
- "DPI's database could not be read." (An outside source that failed to load, not a warehouse gap.)
- No claim was graded "not checkable here". Three were graded unsupported: Bugnacki's retirement, the 12 other districts, and Kitchens on repeat referendums.
