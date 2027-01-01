# Judge — news q9, 2026-12-31

**Question/claim:** Fact-check "Florida Is at War with Mosquitoes. Beekeepers Are Worried." (Inside Climate News, Lisa Spear, Dec. 26, 2026), https://insideclimatenews.org/news/26122026/florida-dengue-fever-control-efforts-affecting-honeybees/ . Grade every claim and quote, give a 0-4 Pinocchio rating, and flag anything misleading.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

No unaided arm cites askamerica.ai. A search for "askamerica" in the everyman and expert answers found nothing.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 32 table rows, plus the interview quotes listed by speaker | 31 | 55 |
| Central claim (spraying puts bees at risk) | Core holds; hazard is real, framing and omissions are the problem | Mostly true; hazard documented, no measured statewide harm from 2026 spraying | Hazard is real; the lead bee-kill anecdote is not tied to any identified product |
| Dengue | 1,379 = 761 local + 618 travel (week 50) | Same, plus CDC NNDSS 1,312 excluding severe dengue | Same, plus week 51 (768 local, 637 travel) |
| 342,000 acres, "almost 200 percent" | Unverified; did not open the state workbook | Unsupported; opened it, got 299,766 / 361,535 / about 474,000 | Wrong; 474,021, so about +111% |
| "A million acres" | Confirmed (Bay News 9) | Unsupported, "no published total" | Not checkable |
| Honey 2025 | 116M lb, -14%, confirmed | Same | Same |
| Ellis co-wrote both studies | Lead finding | Says Ellis co-wrote the field study; not flagged as undisclosed | Flagged |
| Visual | None | Four-panel dashboard, clear | Six-panel dashboard, clear |

## Verification

**Acreage (the main disputed figure).** I downloaded the FDACS 2024-25 workbook and read the Hillsborough rows.

- Ground: malathion 1,368.57; deltamethrin 9,279.25; permethrin 159,110.18; PBO 159,110.18; abamectin, fenpropathrin and C-8910 at 4,496.78 each.
- Aerial: naled 299,766.2.
- Adding every ground column gives 342,358.5. That is the article's 342,000.
- That sum counts the same acres two or three times where ingredients are mixed in one product. It also leaves out all aerial spraying.
- Counting each mix once and adding aerial gives 474,021. A million acres is then about +111%, not almost +200%. The file covers fiscal year 2024-25 and the million is a 2026 figure, so the rise is approximate.

This supports expert's verdict of "wrong" and its explanation. How the reporter got the number is still an inference, and expert labels it so. Askamerica wrote "none is 342,000" and "No total we could build from the state usage files equals 342,000". The plain column sum does equal it. Everyman never opened the file.

**Million acres.** Bay News 9 (Dec. 8) quotes Gabriela Henderson: "over a million with adulticide". Everyman is right. Askamerica's "no published total" and expert's "not checkable" both missed it. The quote also settles expert's open point on scope: the adulticide baseline is the right comparison.

**Dengue.** The Florida DOH week 50 report gives 761 local and 618 travel-associated cases. All three arms are right.

**Bee hazard (central claim).** EPA's naled page says spraying "can kill bees that are outside of their hives". It adds that EPA does not anticipate significant exposure because of spray timing. The field study record reports no significant difference in mortality or colony strength. All three arms read this correctly. "Hazard real, statewide harm not shown" is the supported verdict, and askamerica states it most directly.

**Authorship.** Europe PMC lists Barascou, Ellis and Jack on the lab study. Barascou, Ellis and Jack are also on the field study, with two Anastasia district authors. Both list a Florida Department of Agriculture grant. The article quotes Ellis with no mention of authorship. Everyman and expert are right to flag it.

**Lab study.** The record says naled and Dibrom were the most toxic products tested and that sublethal effects showed no consistent pattern. Everyman and expert report both points. Askamerica reports only the second, so its summary leaves out the finding that favours the beekeepers.

**Daytime helicopter.** Pasco's page describes daytime helicopters "spraying fine mist over residential areas", usually Bti. All three arms noted that daytime flights apply larvicide and that the product in the anecdote is unidentified. Expert went furthest: it cited the Pasco page, and it gave the evidence against the larvicide reading (Pasco also flies naled, and Bti fits an adult bee kill poorly).

**Honey timing.** All three arms say the 2025 honey drop predates the 2026 spraying.

**Engine rating.** `report.html` says 1 Pinocchio and `agent.md` says 1 Pinocchio. No mismatch. The engine scored author honesty at 75/100, capped by central claim #1 (91 before the cap).

**Fabrication.** None found. No stale vintage affects a verdict.

**Not checked here.** The Florida colony series (220,000 in 2015 to 113,000 in 2025, `ag.nass_livestock_inventory`) and the NNDSS yearly counts need a live query. The statement that the warehouse has no honey production table also needs a live query: the log shows HONEY rows in `ag.nass_livestock_inventory`, and the arm used only the COLONIES unit. I also did not check the varroa and pesticide shares against the USDA report.

## Ranking rationale

1. **expert.** It found the one figure in the article that is wrong, showed the right one, and reproduced the source of the mistake. It has the widest coverage. It tested the lead anecdote against the district's own practice and gave both sides. It also cited older Florida naled trials the article left out. Weak points: it called the million-acre statement not checkable, and it is long. Two Pinocchios is defensible given a wrong key statistic.
2. **everyman.** It gave the best list of omissions after expert: undisclosed co-authorship, study backers, neither study testing malathion, and naled being the most toxic. It confirmed the million acres. It listed nearly all quotes by speaker and marked them not checkable. Its main failure is the acreage: it said the arithmetic works and left the baseline open. It said plainly that it could not open the file and that the file could change its grade.
3. **askamerica.** This is a close call with everyman. Its evidence on acreage is better: it opened the workbook and printed the 474,000 total. It then graded the claim "unsupported", defined that as "not disproven", and left the conflict out of its misleading section. It knew Ellis co-wrote the field study but did not say the article hides it. It omitted that naled was the most toxic product. Its claim count is about the same as everyman's (31 against 32 rows), but it has no graded row for the study authors' credentials, human toxicity, the field study's length and sample, or wax build-up, and it lists the beekeepers' accounts only as not graded. Its colony, varroa and dengue series add useful context the others lack.

**What would change the ranking.** Askamerica would pass everyman if it had graded the acreage as contradicted by the state file, or had flagged the co-authorship. It would contend for first with both.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: it had the evidence and did not finish the reasoning. It held the right acreage total but did not try the raw column sum, and it graded a contradicted figure as merely unconfirmed. It had the author list open and did not compare it with the people quoted. It did use web search and the right tables, so this is not a wrong-table or skipped-search failure.

## Recipe check

Two patterns are worth teaching. Both were reachable with the tools askamerica has.

1. **Compare quoted experts with the author list (everyman and expert).** For each study a piece cites, read the author, affiliation and grant fields. Compare them with every person the piece quotes. If a quoted expert co-wrote the study and the piece does not say so, put it in `misleading_framing`.
2. **Rebuild the article's number from the cited file (expert).** When a cited spreadsheet does not show the printed figure, add the raw columns as a hurried reader would: one sheet only, all columns, with and without overlaps. If a flawed sum matches, name the flaw, give the correct total, and grade the claim on the correct total, not "unsupported".

Existing coverage: `fact-check-quotes-studies-and-cited-documents` is the right home. It covers reading the study and grading against the named source, but has neither step. The log shows it was already served to askamerica in this run (call 2), so broadening it would reach the point of use. `fact-check-claims-resting-on-a-named-public-series` step 5 already says to grade on the release's own row when it contradicts the article. It is limited to state, county or city figures from a federal release, so a state agency file falls outside its wording.

Method to add to `fact-check-quotes-studies-and-cited-documents` (no warehouse table was found for mosquito spraying or bee studies, so it uses the connector's `web_fetch`):

- `web_fetch` the study's Europe PMC record (`resultType=core`) for authors, affiliations, grants and abstract. Report the abstract's lead finding as well as its caveats.
- `web_fetch` the cited workbook with `sheet_names` for each sheet, and `find` on the place name.
- Known trap: usage files by active ingredient repeat the same acres for each ingredient in a mixed product. Equal acre values across ingredients in one row signal a mix; count them once. Ground and aerial use are on separate sheets.
- When the correct total contradicts the piece, grade "mostly false" or "false" with both figures in `inaccuracy`.

Cause class: (b), a reachable pattern not used.

Proposed resolution: b — broaden `fact-check-quotes-studies-and-cited-documents` with an author-list check on quoted experts and a step to rebuild a cited file's figure, then grade on the corrected total.

## Corpus gaps stated

- "It has no honey production, mosquito spraying or bee-study tables, so those claims rest on independent sources." The honey production part is unverified; see "Not checked here" before filing a gap.
- No claim was graded "not checkable here". Seven were graded "unsupported": 342,000 acres, budget gone in one month, gene expression, pollen residue, Sadler's sales, Sadler's worst year, and the million acres. The reasons given were missing public records, paywalled text or no published total.
- Catalog searches logged for these had no table used in the answer: "Florida mosquito control spraying acres insecticide usage", "Hillsborough County mosquito control budget spending", "Florida pesticide residue honeybee pollen", "Florida honey production value beekeeper sales".
