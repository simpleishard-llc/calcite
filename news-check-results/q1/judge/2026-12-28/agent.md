# Judge — news q1, 2026-12-28

**Question/claim:** Fact-check of Roll Call, "Here are five House freshmen you should watch in the 120th Congress" (Dec. 28, 2026). Central claim: the incoming House freshman class (115 members) is the largest since 1949.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A case-insensitive grep for "askamerica" finds nothing in the everyman or expert answers, or in expert's HTML report. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | One Pinocchio | One Pinocchio (says a strict reading gives Two) |
| Claims graded | 47 table rows | 30 assertions: 19 true, 7 mostly true, 3 partially false, 1 not checkable | 42 items: 34 true or mostly true, 4 misleading, 2 false, 1 unsupported, 1 not checkable |
| Central claim | Mostly true, "depends on the counting method" | True | Mostly true, holds on the article's stated basis |
| Class composition | 113 (BGov/Cook) plus 3 delegates; could not reconcile 115 | 113 plus 2 delegates | 112 (106 first-time, 6 returning) plus 3 delegates |
| Data used | Cook, BGov, House Historian, news, Wikipedia | CRS, House Historian, news, warehouse (margins, Montana winners, H.R. 20 cosponsors, member ages) | Wikipedia roster, congress-legislators dataset, Clerk, Maine SoS, news |
| Vintage | Current to Dec. 28 | Current to Dec. 28; warehouse 2024 and earlier | Current to Dec. 28 |
| Visual | None | Report with charts, dashboard | Report, dashboard |

askamerica's engine rating in `report.html` (One Pinocchio) matches `agent.md`. No mismatch.

## Verification

**Central claim.** The article says: "115 moderates, progressives and a few conservatives will make up the largest House freshman class since 1949. The roster includes delegates and members who previously served."

- CRS RS20723 (fetched by me) shows 118 House freshmen in 1949, 22 of them former members, and 110 in 1993. CRS counts returning members as freshmen. So 115 is below 1949 and above 1993. The claim holds on the article's basis. This supports askamerica's "True". It also supports the other two "Mostly true" verdicts, since all three say it holds on that basis.
- House Historian (fetched by me) first-time members at convening: 93 in 1949, 108 in 1993, 89 in 2011. On a first-time-only basis the 2027 class (106 or 107) does not pass 1993.
- everyman says the piece "does not say which basis it uses". That is wrong. The sentence quoted above states it. everyman also gave no 1949 figure that includes returners, so it rested the article's basis on BGov alone.
- expert gives "125 representatives in 1949". That does not match the CRS 118. expert's method line says it counts state representatives seated at each opening. The gap does not change the verdict, but the figure should not have gone out without noting CRS.

**Delegate count.** askamerica says "113 voting members incl. returnees plus 2 new delegates", and repeats "With the 2 new delegates the 2027 class is 115" as a chart footnote. This is wrong. There are three new delegates. The Wikipedia new-member list states "three new delegates, all Democrats". A search shows Guam's seat also changed (Limtiaco defeated Moylan, unofficial count). `calls.jsonl` shows askamerica fetched pages for the Virgin Islands and DC only, not Guam. 113 plus the correct three delegates would give 116, so askamerica's match to 115 depends on the wrong delegate count. expert's 112 plus 3 reconciles. Its explanation for 112 versus 113 (Tedford already sworn in) is labelled as its own inference.

**Lacore "35 years".** All three caught it.

**Mace as "former".** Her term runs to Jan. 3. askamerica (mostly true) and expert (false) caught it. everyman rated the Mace sentence True and missed it.

**H.R. 20 and $15 wage.** everyman says "Not checkable here". askamerica cites Forstag's own policies page for both, and expert cites an aggregator. everyman missed an available source.

**Forstag rules amendment.** First Branch Forecast (fetched by me) says the amendment directs Steering and Policy to account for first- to third-term members in proportion to their share of the caucus. It does not mention exclusive committees. everyman reported this narrower mechanism and graded it Mostly true. askamerica and expert graded the article's "allowing ... to serve on exclusive committees" True, citing Montana Free Press. I did not see the rule text. The two True grades look generous.

**Casar "nearly unwinnable".** askamerica graded it partially false, resting on Rep. Doggett calling the new 35th "probably the most winnable Trump-created new district". The page it cites says Doggett made the remark while urging Casar to run there and stay out of Doggett's own district. askamerica does not say this. The quote also ranks the seat only against other Trump-created seats. This grade is too hard. expert graded it Mostly true and gave the under-10% constituent overlap.

**LePage "2016" sentence.** askamerica graded it True, while its own reason says the religious-school and child-labor items date from 2011 to 2014. That grade contradicts the reason. expert graded it misleading. everyman graded it True with a "muddled timing" note.

**LePage MLK Day.** expert states he attended a Waterville King Day breakfast and treats the omission as misleading. everyman also says the piece leaves out that he attended. askamerica's `claims.json` mentions "a different King Day event", but `agent.md` does not.

**Lawrence and DSA.** All three found the lapsed membership. askamerica calls it "the main flag" but grades the sentence Mostly true.

**Headline framing.** askamerica's title calls the article "somewhat biased" (Bias +46/100), on a feature with no partisan argument. The answer says the label is generated from claim scores. One of the three items driving it is the Casar grade above. The label is likely to mislead a reader.

**Warehouse numbers.** The SC-01, TX-35 and MI-07 vote shares agree with what the other arms found elsewhere. Open items for a live query, none disputed: H.R. 20 cosponsors (216 D, 2 R) and the `officials.member_ideology` query behind the Bowler verdict.

No fabricated numbers found in any arm.

## Ranking rationale

**1. expert.** Its roster reconciles to 115 with the correct three delegates. Its LePage dating grade and its Casar grade are better judged than askamerica's. It also caught Mace, the Garcia poll claim and the King Day omission. askamerica noted "a few conservatives" too, and everyman covered both captions with more rows than expert, so coverage alone does not set expert apart. Weak points: heavy use of Wikipedia, the unexplained 125 for 1949, an aggregator for the wage platform, and a generous True on the rules amendment.

**2. askamerica.** Best primary source on the central claim (the CRS table) and a correct verdict. It caught Mace and found the campaign page for the wage and H.R. 20. Against it: the wrong delegate count, printed on a chart; an over-hard Casar grade without the speaker's interest; a True that its own reason contradicts; and a "biased" label in the title.

**3. everyman.** Right overall grade and a sound DSA catch, and the best reading of the rules amendment. It missed Mace, left the $15 and H.R. 20 claim unchecked, misstated that the article gives no counting basis, and could not reconcile 115.

**What would change the ranking.** askamerica would pass expert with the correct three delegates, a LePage grade that matches its reason, and the Casar quote either disclosed or graded softer. everyman would pass askamerica only if the delegate and grading errors were judged worse than missing Mace and leaving a checkable claim unchecked.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Worth teaching:

- Count an incoming class by part: first-time, returning, delegates. expert did this; askamerica took a voting-member total from one list and added two delegates.
- everyman read a second account of a rules change and found it was narrower than the article said.
- askamerica's own catch worth keeping: a "former" title for a member whose term has not ended. expert reached it too.

`fact-check-a-news-article` covers the task and already lists "largest since" as a trigger. A grep of `recipes.json` finds no mention of delegates, freshmen or incoming classes. Broaden that recipe rather than add a new one:

1. For a "largest class since" or head-count record, read what the article says it includes. Compute each basis separately (first-time, plus returning, plus delegates) and compare like with like across years.
2. For delegates, check each of the six non-voting seats by name (DC, Puerto Rico, Guam, Virgin Islands, American Samoa, Northern Mariana Islands). Do not infer the number by subtracting from the article's total.
3. Past classes, warehouse method: `query` `officials.member_ideology` with `chamber='House'`, filtered to the Congresses being compared (for example 81, 103 and the current one, plus each prior Congress for the lookback). Count the people in Congress N who are not in N-1, then split them into never served before and returning. Traps: match on name plus birth year, not `icpsr` (a party switcher gets a new one); the table has no start-date filter here, so members who joined mid-Congress are counted and totals will not match CRS or the House Historian exactly; the incoming class is not in the table and must come from a roster; an unfiltered all-Congress query can hit the row limit.
4. If a downgrade rests on one person's quote, say what interest that person had.
5. A claim whose own reason finds a wrong or misplaced date cannot be graded `true`.

The cause is not a warehouse gap: the missing 2026 results were available on the web, and the errors came from how askamerica counted and graded.

Proposed resolution: b — broaden `fact-check-a-news-article` with part-by-part class counting (including all six delegate seats) and two grading checks (disclose a quoted party's interest; a grade must agree with its own reason).

## Corpus gaps stated

- "2026 results (the warehouse does not hold them)" (`agent.md`).
- "The warehouse does not hold 2026 House results, so 2026 outcomes and biography were checked against outside sources." (`report.html`)
- Lacore budget quote, "not checkable here": "A statement of policy preference, which no evidence can test. The wording was found only in Roll Call." This is not a warehouse gap.

Seen in `calls.jsonl` but not stated in the answer: `describe_table` on `officials.presidential_results_by_district` returned "column metadata is missing".

## Open items for a live query

- H.R. 20 cosponsor counts by party (`law.bill_cosponsors`).
- The Bowler age check (`officials.member_ideology`).
- The class counts for the 81st and 103rd Congresses from askamerica's second class-size query (seq 76 in `calls.jsonl`), which it ran and did not report.
