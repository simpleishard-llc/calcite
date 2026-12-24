# Judge — news q2 Newsweek, National Park Service repair backlog, 2026-12-24

**Question/claim:** Fact-check https://www.yahoo.com/news/us/articles/national-parks-biggest-repair-backlog-160225480.html

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A search for "askamerica" in the everyman and expert answers (including expert's HTML report) finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 24 table rows, plus 2 not checkable | 21 (14 author, 7 fidelity) | 20 listed (3 not checkable) |
| Central claim | Numbers accurate; the parks get only part of the $3.6B | Marked central: "four National Parks" above $1B, mostly true | Numbers accurate; inflation, unit naming and parks' share missing |
| Data and window | CRS R48136, CRS IF12888, NPS page, enrolled bill; FY2016-FY2025 | lands.nps_deferred_maintenance (FY2025), CRS R48136 and IN12729, NPS, Senate amendment text, law tables | CRS R48136, CRS IF12888, NPS fact sheets, DOI unit file, enrolled bill, bill status |
| Inflation (+114% / +43%) | yes | yes | yes, plus 18% below FY2021 |
| Parks' share (at most $2.52B) | yes, leading point | one line under "other omissions" | yes, with chart |
| National Mall is not a National Park | noted as a group, graded True | caught, mostly true | caught |
| "safe and accessible" vs "safe and usable" | missed | had the source wording, graded True | caught |
| Visual | none | report and dashboard | report and dashboard |

## Verification

Checked today against primary sources:

- NPS page: FY2025 total "$24,237M". All three arms agree.
- CRS R48136 (updated October 15, 2026): +$12.906B (+114%) nominal and +$7.263B (+43%) real. Table 4 gives Mall about 1.300, Yellowstone 1.161, Yosemite 1.125, Grand Canyon 1.101, Gateway 0.885, GW Parkway 0.729, SF Maritime 0.639. All arms match.
- Enrolled H.R. 6703: adds FY2027 and FY2028 and lowers the cap from $1.9B to $1.8B. All arms match.
- 54 U.S.C. 200402(e): Park Service 70%, Forest Service 15%, three others 5% each. The $2.52B ceiling holds in all three.
- Article text: it reads "on the repairs needed to keep public lands safe and accessible". The Pew release wording, as quoted by the arms, is "safe and usable". Expert is right. askamerica's claim 21 records "safe and usable" as its evidence and still grades the sentence True with no note. That sentence attributes the description to Pew, so the change should have been stated.
- Pew date: a web search returns Pew's own page under a 2026/12/22 address. askamerica and expert are right to accept December 22. everyman's "Not confirmed" comes from seeing only the December 23 wire copy. It stated the limit openly.

The central claim (backlog figures and the $3.6B approval) is supported. All three verdicts agree with the sources.

Other points:

- askamerica's claims.json cites the Senate amendment text (BILLS-119hr6703eas) for the fund terms. The House amended the bill after that version. The arm also fetched and listed House floor text (docs.house.gov, week of December 14), but no arm-level citation in askamerica points to the enrolled bill, which the other two used. The figures do not differ. This is a minor citation point.
- askamerica's $46.2B check cites CRS IN12729 alone, which its own reason says predates the final version. The figure agrees with IF12888 as cited by the other arms.
- askamerica's warehouse total is $24.186B against $24.237B published, a $51M gap. It labels this a sum of rounded park sheets. Open item for the orchestrator: check whether rounding explains $51M or whether units are missing. Query: `SELECT COUNT(*), SUM(dmr_total_usd) FROM lands.nps_deferred_maintenance`, compared with the DOI unit list. Expert reports 393 fact sheets.
- askamerica report against agent.md: the report shows "Rating: 1 Pinocchio", which matches agent.md. The report also shows Honesty 96/100 for the author claims. No mismatch.
- Expert's check of the $46.2B through the DOI file plus Forest Service was not re-run here.

No fabricated number was found in any arm.

## Ranking rationale

1. **expert.** It has the widest set of checks and reaches every material point: inflation, the parks' share, the unit naming and the changed Pew wording. It used the enrolled bill and bill status, and marked the captions and the request-for-comment line as not checkable. It also states how far the method change limits the trend. Its visuals carry the share-of-money comparison.
2. **askamerica.** Claim coverage is near expert's. It caught the National Park designation, settled the Pew date, confirmed the park and category figures from its own table, and checked the vote dates. It is weaker on two main points. It passed the "accessible" wording with the contrary text in hand. It treats inflation as the only misleading framing and gives the parks' share of the money one line, although the headline ties $3.6B to national parks. A minor point: it did not cite the enrolled bill.
3. **everyman.** It leads with the shared-fund point, the clearest account of it among the three. All three arms note that no presidential signature was found. It graded "four National Parks exceed $1 billion" as True, missed the Pew wording, left the Pew date open and produced no visual.

**What would change the ranking:** everyman would pass askamerica if the parks' share is weighted as the main issue and the designation and wording misses are treated as minor. The gap between them is small. askamerica would match or pass expert if it had flagged the Pew wording, and put the parks' share in the framing judgement.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth teaching, weighted to what askamerica did not reach. All three fall in the recipe `fact-check-a-news-article`.

1. **Words around a quote fragment** (expert). Step 29 already requires reading the sentences around a fragment of six words or fewer, to check the subject of the quote. It does not say to compare the article's own words that complete the sentence. Extend step 29: compare them word by word with the source sentence and name any changed term in the claim's inaccuracy.
2. **Shared fund under one recipient's headline** (everyman and expert). Step 2 already counts an omission that changes the conclusion in `misleading_framing`. askamerica had the share figure and did not put it there, so the rule existed and was applied only to inflation. Extend step 2 with a method: when a funding total appears in a story about one agency or group, read the statute's allocation subsection, compute that recipient's ceiling share and its ratio to that recipient's own need, and state it in `misleading_framing`.
3. **Cite the enrolled text** (everyman and expert). Step 25 asks to compare versions of a document in one narrower case. Add: for a bill that has cleared both chambers, grade terms against and cite the enrolled version (govinfo `BILLS-<congress><type><number>enr`).

`deflate-multi-year-dollar-comparisons` covers the inflation point, and askamerica applied it.

Proposed resolution: b — extend `fact-check-a-news-article` so that step 29 compares the unquoted completion of an attributed sentence, step 2 computes the named recipient's statutory share of a shared fund, and enacted or presented bills are cited from the enrolled text.

## Corpus gaps stated

askamerica used no "no table", "coverage gap", "not in the warehouse" or "not checkable here" wording about warehouse data. Related statements:

- Implied gap: `lands.nps_deferred_maintenance` returned a single fiscal year (calls seq 14, one row) and `describe_table` raised `history_floor:caution`, so the FY2016-FY2025 trend could not be checked in the warehouse. askamerica did not say this itself; it wrote only "CRS only".
- "True | CRS only" for the aging-infrastructure, 1930s-1960s, more-than-doubled and method-change claims. No reason is given.
- "The two embedded Flourish charts returned no data and are untested." (web source, not the warehouse)
- "Photo captions and the request-for-comment line were not graded." The report labels the two photo caption dates "not checkable".

A separate warehouse defect was filed by the arm (report_issue): `lands.nps_deferred_maintenance.states` holds truncated values with a stray leading quote for multi-state units. It did not affect a verdict.
