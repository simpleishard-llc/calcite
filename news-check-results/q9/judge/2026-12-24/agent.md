# Judge — news q9 Mass Daily News, Harvard federal research money, 2026-12-24

**Question/claim:** Fact-check https://www.massdailynews.com/2026/12/21/white-house-defunding-harvard-federal-research-money

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.

A case-insensitive search for "askamerica" finds no hit in the everyman answer, the expert answer or the expert report page. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 21 rows, plus items listed as not checkable | 17, one of them opinion and not checkable | 20 |
| Central claim (research money down nearly 20%) | True, missing context | True | True, needs context |
| Comparable-basis fall | about 32%, own calculation | 32.1%, from Harvard | 32.1%, from Harvard |
| White House redistribution claim | Unverified | Partially false | Not confirmed or refuted |
| Data used | Search excerpts of the FY26 report, news, the post and image | FY26 report and news; NIH, USAspending, HERD, IPEDS tables | FY26 report (archive copy), opinion and judgment, image, NIH RePORTER |
| Vintage | FY2025 and FY2026 | Report FY2026; awards FY2024 and FY2026; endowment in warehouse ends FY2024 | FY2024 to FY2026 |
| Visual | none | 4-panel board and report page | board and report page |

askamerica rating check: `report.html` shows "Rating: 1 Pinocchio". This matches `agent.md`. The page also scores the author's claims 97/100 and the White House 50/100 on one claim.

## Verification

**Central claim, checked against the primary source.** I read the Wayback copy of Harvard's FY26 Financial Report. It says federal sponsored revenue "declined to $506 million, compared with $629 million in fiscal year 2025, a decrease of $123 million or 19.5%." It says the FY2025 figure "does not reflect $116 million of revenue tied to federal awards that had been terminated", that the money was booked as non-operating revenue in FY2026, and that spending on federal awards fell 32.1%. All three central verdicts are supported.

**Other figures, same report.** Endowment 67,962,004 thousand against 56,930,430 thousand, a change of 11,031,574 thousand. Operating result: restricted +179,095, unrestricted -78,738, net +100,357. Every arm that quotes these matches. The article's $11.1B is the gap between rounded totals.

**$116M treatment.** Everyman was unsure between two press accounts and followed the Crimson. The report shows that was correct.

**White House claim.** The quote is that money supports institutions nationwide "rather than disproportionately benefitting a handful of elite coastal universities."
- askamerica graded it "partially false" and marked it a central claim on its page. Its test is the top-10 and top-50 university share. That measures concentration. It does not identify elite coastal universities, and several large recipients are not coastal.
- askamerica ran a coastal-state share and an MA plus CA share for NIH (call 30). Neither value appears in `agent.md`.
- The NIH share is flat (27.7% to 28.2%). The visible rise is in the four-agency figure, where total dollars fell from $12.3B to $8.6B and universities funded fell from 1,272 to 1,044. The latest year may be incomplete. The report itself says late reporting may still arrive.
- Outside evidence is mixed. A New York Times analysis of NIH awards, carried by GV Wire on Dec. 15, 2026, reports about 50 schools up by at least $10M and 37 down by at least $10M, with Harvard and UCLA sharply down. It gives no coastal split. No arm cites that analysis. Everyman wrote "I found no 2026 data that confirms or refutes a shift away from coastal universities", and this article does not change that.
- The evidence supports expert's "cannot confirm or refute" and everyman's "unverified". It does not support a firm "partially false".

**askamerica contradicts itself.** The title of `agent.md` and of the report page says the article's claims about the money, the endowment "and the White House's reallocation statement are accurate". The body of both says that statement "is not borne out". A reader who sees only the headline gets the opposite of the finding. The title askamerica passed to `preview_report` (calls 41, 43, 55) stops at "reallocation statement"; the words "are accurate, with misleading framing" appear to be added by the engine. It is still a fault in the product's output.

**Image claim.** askamerica graded the graphic (sign, wording, Townhall credit) "Unsupported" because its tools could not read the picture. The report page defines that label as "Stated as fact; no evidence offered and none found". The engine's "Not checkable here" is defined as an opinion or personal attack, so it has no verdict that fits a file it cannot read. The label still misleads. Everyman and expert viewed the image and confirmed it.

**Coverage.** askamerica did not grade the photo credits or the courthouse photo date and listed them as not graded. Expert confirmed the courthouse photo file and date. Everyman alone checked the Walz teaser, which is a link to another story and carries little weight.

**134 times.** askamerica's "about 109x" adds the $116M to FY2026 intake. That money reimbursed FY2025 work. The figure is defensible but is a weak reason to lower the grade.

**Everyman's surplus point.** It calls the sentence "Partly wrong wording" while agreeing the surplus came only from restricted money. The article's wording is a fair short form of a net surplus. This is an overstatement.

**Harvard NIH figures.** askamerica has $463M (FY24) to $348M (FY26); expert has $416.7M to $319.0M. Scopes differ and both show a fall of similar size. I do not count this as an error.

**Open items for the orchestrator (need a live query)**
1. NIH coastal-state share and MA plus CA share by fiscal year (call 30), and whether they support or weaken "partially false".
2. Last `action_date` by agency for FY2024 and FY2026 in `fiscal.usaspending_assistance` (call 52), and the same comparison cut to the same months in both years.
3. Harvard at DOD, DOE, NSF and NASA rising from $100M to $132M during a freeze. Check the name match and whether reinstatement actions drive it.
4. From `research.nih_award_projects`, the number of universities up or down by at least $10M, FY2025-26 against FY2023-24.

## Ranking rationale

**1. expert.** Correct grade and central verdict. Read the audited report and the final judgment, viewed the image, and checked the courthouse photo. It added a fair annual-flow comparison (payout $2.6B, 5.1 times federal revenue). Its redistribution test is small and hand-picked, and it says so and draws no verdict from it.

**2. everyman.** Correct grade and central verdict, wide claim coverage, image viewed, and the redistribution claim left as unverified. Weaker than expert: the report figures come from search excerpts, there is no visual, and the surplus point is overstated.

**3. askamerica.** Correct grade and central verdict, Harvard's own 32.1% figure, and the only national award test. On primary sourcing it beats everyman: it fetched Harvard's FY26 documents, while everyman relied on search excerpts. It still ranks last, mainly because it gave a firm verdict on the White House claim from a measure that does not test the named group. The title that calls the same claim accurate is the second fault. The image label is minor. Calibration on that claim outweighed the better sourcing.

**What would change the ranking.** askamerica would pass everyman if its title matched its verdicts and the White House claim were marked unconfirmed, or if the open items showed a direct coastal test on comparable periods that refutes the claim (the title would still need fixing).

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: a proxy measure (top-N share) was used to grade a claim about "elite coastal universities", with no outside analysis of the award data cited and without reporting the coastal share it had computed. The report title then contradicted that grade.

## Recipe check

- `fact-check-a-news-article` was served. It covers quotes, headlines and "what was the quote about". Item 26 (composition of a share trend), item 34 (a group's share across two periods) and item 35 (a breadth test for spread claims) come close. None says to define a named recipient group and test its share when a speaker says money moved away from it.
- `concentrated-or-spread-out-over-time-needs-breadth-and-severity` was served twice. It asks for every year in the window and a breadth measure. The four-agency comparison used only FY2024 and FY2026.
- `known-official-source-403-try-wayback-before-giving-up` exists. askamerica reports reading the FY26 documents, so it was not a failure here.

Proposed broadening of `fact-check-a-news-article`, next to items 34 and 35 (process only):
1. When a claim says money moved away from a named kind of recipient, state which recipients are in the group and compute that group's share directly. Do not grade it from a top-N or HHI figure.
2. NIH: `research.nih_award_projects` with `fiscal_year`, `org_name`, `org_state`, `award_amount`. Other agencies: `fiscal.usaspending_assistance` with `year`, `awarding_agency_name`, `recipient_name` and the recipient state column shown by `describe_table`.
3. Report every year in the window, and the number of institutions gaining and losing more than a stated amount across multi-year windows.
4. Before using the latest year, check the last `action_date` and compare the same months in both years.
5. Run `web_search` for a published analysis of the same award data.
6. If the speaker did not define the group, or the tests disagree, grade "unsupported" and say what would settle it.

Secondary notes for `preview_report`, outside the recipe: the title should not call a claim accurate when its row is graded below "mostly true"; and there is no verdict for a file the tools cannot read.

Proposed resolution: b — broaden `fact-check-a-news-article` so a claim that money moved away from a named group is tested on that group's share over complete periods, not on top-N share.

## Corpus gaps stated

- "Harvard's financial statements are not in the warehouse, so those claims rest on P."
- Endowment: "W holds only through FY2024 ($53.2B)"; in `claims.json`, "$53.2B at end of FY2024, the latest year loaded" (`edu.ipeds_financials`).
- Image (a tool limit, not a table gap): "The image could not be read; nothing contradicts it".
- "Harvard isn't exactly passing the hat": "Opinion, not checkable" (not a data gap).

## Orchestrator check of open items (after ranking; rank unchanged)

- NIH coastal-state share by fiscal year (call 30, replayed): 61.2% (2022), 60.7% (2023), 59.2% (2024), 59.5% (2025), 59.0% (2026). Massachusetts plus California: 21.1%, 20.6%, 20.5%, 20.7%, 20.2%. The group's share was nearly flat, so askamerica's doubt about the White House claim is reasonable. It had this result and graded from the top-10 share instead.
- Last `action_date` in `fiscal.usaspending_assistance`: September 30, 2024 for all four agencies in fiscal 2024; September 15 to 26, 2026 in fiscal 2026. The fiscal 2026 rows stop a few days to two weeks short.
- NIH organizations, fiscal 2025-26 against 2023-24: 99 gained and 100 lost at least $10 million.
- Not checked: why Harvard's four-agency total rises during the freeze.
