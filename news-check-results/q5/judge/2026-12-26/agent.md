# Judge — news q5, 2026-12-26

**Question/claim:** Fact-check Inside Climate News, "'Sleep With One Eye Open': The Hidden Dangers of Alabama Dams" (Dec. 21, 2026). Article: https://insideclimatenews.org/news/21122026/alabama-dam-safety-issues/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search for "askamerica" finds no hit in the everyman or expert answers. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | NID public map layer, search excerpts, secondary sources | NID map layer and API (national CSV also requested); statutes; 1978 federal report; state hazard plan; ACIS; warehouse for Hamilton population only | NID national CSV (17 Dec 2026); three acts (2023, 2024, 2026); federal report; OCR of the 2020 Lake Purdy risk study |
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | about 50 table rows, many "Unverified" | 41 in claims.json (25 true, 4 mostly true, 1 partially false, 10 unsupported, 1 not checkable) | 49 (27 confirmed, 12 with caveat, 1 disputed, 9 not checkable) |
| Central verdict | Federal numbers hold; problems are context | "Greater than previously estimated" is mostly true: more dams, not shown for more high-hazard dams | Same split: supported for the pilot counties, not shown statewide |
| Bouldin cause | Disputed | Partially false | Disputed |
| Visual | none in the folder | report.html and dashboard.png | agent-report.html and dashboard.png |

Engine rating against stated grade: report.html gives no Pinocchio number. It shows "Honesty 75/100, mostly honest" for the author's claims, capped by the central claim (89 before the cap). agent.md states 1 Pinocchio. The two do not conflict. The headline says "6 claims could not be confirmed", but claims.json has 10 "unsupported". The 6 counts only the author's own claims; the four study figures graded in the other group are left out.

## Verification

Checked by the judge against primary sources.

**NID, national CSV dated 17 Dec 2026.** 2,265 Alabama dams; 228 high hazard; 190 "Not Rated" and 13 "Not Available"; 172 high-hazard dams with no inspection date; 479 entries dated, median year 1989; 37 high-hazard dams with EAP "Yes", 178 "No", 13 "Not Required".

- expert matches all of these exactly. Its split also holds: 39 federally regulated high-hazard dams (all dated, 36 with a plan) against 189 others (17 dated, 1 with a plan). So do its 127 dates from 1975 to 1981 and median 2025 for the 56 dated high-hazard dams.
- askamerica matches on 2,265, 228, 190 and 37. It gives "171 of 227" for missing dates and "477" for dated entries. Both come from the older public map layer. The arm also requested the national CSV but did not use these values from it. The headline tile in its report uses 171 of 227.
- everyman is wrong on the action plans. It wrote: "Only **3** are flagged 'EAP prepared = Yes'; the rest of that field is blank." The current file shows 37 "Yes" and 178 "No". The arm read the public map layer, which leaves many of these fields blank. It graded the article's correct figure "Mostly true, field-dependent" on incomplete data.

**Central claim.** The ASDSO 2026 Awards page reads "over 5,000 dams in Alabama", "200 of which would be considered high hazard potential dams". The NID has 228 high-hazard dams. This supports the askamerica and expert verdict: more dams, but no higher statewide high-hazard count. everyman did not grade this claim at all. Its flag 4 compares the dam counts only.

**Inspection frequency.** The 2024 act SB39 strikes "two" and inserts "four" years. SB378 (2026) already carries "four" and moves administration to AEMA.

- expert is right: the cut was made in 2024.
- askamerica wrote: "The 2023 law required inspection of participating dams at least every two years; the 2026 law requires every four." This credits the change to the wrong act. It is a factual error in its "Missing context" section and in the report.
- everyman implies the same, with a hedge ("If so, the current rule is weaker").

**Bouldin 1975.** The linked federal report says the evidence "does not provide a basis for conclusive determination of the precise cause". The board of inquiry appointed by the owner (the report calls the company "Alabama") found no evidence of piping or seepage. The staff's basic position was upstream slides; one staff witness offered piping as a second theory. All three arms are right that the article states a disputed cause as fact. askamerica's "Federal Power Commission staff argued piping" overstates the staff position.

**State hazard plan.** It says "Two hundred and seventy residents were evacuated", not homes. Only askamerica caught this. everyman marked it "Unverified"; expert marked the East Lake item "not checkable" and said the newspaper archive was not accessed. The "all hazards will see a rise" sentence does repeat across hazard sections, as askamerica and expert say.

**Calibration.**

- askamerica marked 10 claims "Unsupported" ("no evidence offered and none found"). That follows its grading rules, which keep "not checkable here" for opinions. expert got further on two of them: it read the image-only 2020 risk study by OCR and confirmed the Moderate/High ratings and the internal-erosion finding. The judge did not re-check the scan. The label set has no entry for a document that exists but cannot be read.
- askamerica also missed that the Lake Purdy NID record looks wrong (earth, 55 ft, 1964). It mentions the 1964 year only as a reason not to confirm the dam's age. everyman and expert both raised the bad record.
- askamerica gave one Newton opinion a row and put the other quotes in one ungraded line. The floor and committee quotes (Chambliss, Singleton, Butler) are not rows in claims.json. Its own recipe (step 43) says a single line does not cover them.
- askamerica's report prints "Warehouse searched for Alabama dam inventory hazard potential engineering study" under unrelated claims (East Lake repairs, Lake Purdy capacity, a Newton opinion).
- everyman left the state plan quotes "Unverified" although the plan is public and both other arms read it.
- expert confirmed the "tens of thousands" claim from the same newsrooms' earlier story, which is not independent. It passed "up to 9 inches" as confirmed against a 9.75 inch reading with no caveat.

## Ranking rationale

**1. expert.** Widest coverage. Its NID figures match the current file exactly. It is the only arm that traced the two-to-four year change to the 2024 act. It read the Lake Purdy engineering study. It split federal from non-federal dams, which changes how a reader takes the inspection and action plan numbers. Faults: it did not notice that the state plan says residents where the article says homes, and one claim rests on the series itself.

**2. askamerica.** Correct on the main NID figures and on the 37 action plans. It read the federal report and the state plan directly, verified the Ivan rainfall from station data, caught "residents, not homes", and tested the central claim against the 200 high-hazard figure. Faults: wrong act for the inspection change, the bad Lake Purdy record not flagged, quotes mostly left out of the claim table, mixed 227/228 denominators.

**3. everyman.** Good flags on SB378, the Bouldin dispute and the Lake Purdy record. It loses on a wrong data finding about action plans, many "Unverified" rows that were checkable, reliance on search excerpts, and no verdict on the article's risk-scope claim.

**What would change the ranking.** everyman would pass askamerica if the action plan finding were right, since it caught the Lake Purdy record that askamerica missed. askamerica would close much of the gap with expert by dating the frequency cut to 2024, flagging the Lake Purdy record and reading the scanned study.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth teaching, from arms that reached further:

1. **Amendment chain (expert).** Before saying which act changed a statutory rule, open every act that amended the section since it passed, and compare struck and inserted text. `fact-check-a-news-article` step 28 asks for every dated change to a rule, but only for one the article calls current beside a period total. `legal-claims-need-the-stage-and-the-effective-date-clause` step 7 covers parallel measures, not later amendments. Broaden step 7: find bills by code section and session year, fetch each enrolled text, and credit the change to the act that struck the old words. This applies to facts the answer adds, not only to claims in the article.
2. **Check the record itself (everyman, expert).** When a piece cites one record in a federal database, read all of its fields (type, height, length, year, date last updated) against the piece and its linked earlier coverage, and report contradictions. Neither recipe has this. Add to `fact-check-a-news-article`.
3. **Split by regulator (expert).** For blank-field statistics in an inventory that mixes federally regulated and other structures, report the blank rate for each group and the record's update date. Step 26 covers composition for trends in a share, not blank fields. Add to the same recipe.
4. **Quotes (askamerica's own miss).** Step 43 of `fact-check-a-news-article` already requires an entry for every quoted sentence. No new recipe is needed; it was not followed.

A tool note: web_fetch returned no text for the scanned study. OCR in web_fetch would have let the arm check two claims (the 2020 ratings and internal erosion).

The National Inventory of Dams is not in the warehouse. The arm read it live, so this did not decide the rank, but the map layer it leaned on produced the 227 and 477 figures. A warehouse copy should load from the national CSV.

Proposed resolution: b — broaden step 7 of the legal-claims recipe to trace every amending act, and add a record-field and regulator-split step to `fact-check-a-news-article`.

## Corpus gaps stated

- "The National Inventory of Dams is **not in the AskAmerica warehouse**. A data request was sent; a new series typically takes 24-48 hours, so check back then." (agent.md; report.html also says "not in the AskAmerica warehouse"; a `report_issue` sourcing call is logged).
- Claims graded "unsupported" or not checkable were put down to unreleased or unreadable documents, not to missing warehouse tables. A search of report.html and claims.json for gap wording found no other stated gap.
- Unstated: `describe_table` on weather.ghcnd_daily raised `history_floor:caution`, and the arm took the full Birmingham rain record from ACIS, as its recipe directs. The report does not call this a gap.

Open item: the Hamilton population of 6,907 (geo.gazetteer_places, 2023) was not re-queried. It does not affect any verdict.
