# Judge — news q1, 2026-12-27

**Question/claim:** Fact-check https://fortune.com/2026/12/26/adjustable-rate-mortgages-comeback-arm-payment-reset/. Central claim: the ARM share of mortgage applications reached 11.8%, highest since September 2025, and 2020 seven-year ARMs face a $1,066 median payment jump in 2027.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search for "askamerica" in the everyman and expert answers finds nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | One Pinocchio | One Pinocchio | Two Pinocchios |
| Claims graded | 28 rows | 39 rows | 32 rows |
| Central claim | True; $1,066 is narrow | True; headline "mostly true", $1,066 is the hardest-hit group | True; $1,066 needs context |
| Data used | MBA Newslink and trade press, HousingWire, NAR, BLS, ICE via secondary copies | ICE release, deck and Nov. PDF, MBA copies, Fed Z.1, NAR, warehouse earnings and existing sales | ICE deck including its cohort table, Fed Monetary Policy Report 2009, FRED, BLS API, 12 CFR 1026.43 |
| Newest MBA week (Dec. 18, 10.2%) | Yes | Yes | Yes |
| All-2027 median ($645) | Missed | Yes | Yes |
| $17.5T is mortgage holders only | Yes, compared with ICE Q2 | Yes, against $35.7T | Yes, against $35.7T |
| "Prime borrowers" lost its "recent" limit | Yes | Yes | Yes |
| Visual | None | 4-panel board and report | 6-panel board and report |

## Verification

**Central claim, checked against primary or near-primary sources:**

- ARM share: Mortgage News Daily's copy of the MBA release gives 11.8% for the week ending Dec. 4, "its highest level since September 2025". A web search summary said it could not confirm this figure. The fetched page states it, so the summary is wrong.
- Newer week: MBA Newslink gives 10.2% for the week ending Dec. 18, "its lowest level since September 2026", with the 5/1 ARM at 6.39% and purchase applications down 18%.
- $1,066: the ICE October release page gives about $1,066 (36%) for roughly 74,000 loans. Page 16 of the ICE deck, rendered as an image, has a table with 2020 (7yr) 74,000 and +$1,066; 2022 (5yr) 65,000 and +$430; overall 186,000 and +$645 (24%).

All three arms' central verdict is supported. No arm graded a central figure wrongly.

**Differences between arms:**

- everyman says "I could not read the ICE original for this figure". It never reports the $645 all-group median, which is the most useful context for the headline. Its note that "about half would see more than $1,066" is hedged, but see the caveat below.
- askamerica says ICE's deck says "a little over $1,000" and that the 65,000 / $430 figures were "read only in HousingWire". Both exact figures are in the deck's page-16 table. The table is a graphic that plain text extraction does not return (confirmed here with pypdf). The figures askamerica printed are correct.
- expert says of the medians that "half of each group would see more or less". ICE's note says the estimates are computed from each vintage's median balance, rate and term, so that reading does not follow. This is a small overstatement.
- Prime ARM delinquency: expert gives a matched Fed series that starts before the testimony (1.62% in Dec. 2006, 8.70% in Dec. 2008). askamerica quotes MBA 4.74% (Q4 2008) to 7.84% (Q4 2009), which starts after much of the rise. everyman quotes prime loans of all rate types, 0.71% to 1.86%. These are different measures and were not rechecked here.
- Real earnings: askamerica -0.73% and -0.44% from the warehouse; expert -0.7% and -0.4% from the BLS API; everyman the same from the BLS release. They agree.
- Underwriting: expert cites the current ability-to-repay rule. askamerica and everyman rest on a 2023 FDIC review relaying industry studies, and both say it is dated or second-hand.
- No stale vintage or wrong-table pick was found in any arm.

**askamerica engine rating versus stated grade:** `agent.md` states One Pinocchio. `report.html` states "One Pinocchio (of four)" in its summary prose. The engine-computed scores found in the report are honesty and bias (author: Honesty 95/100, Bias +17; Kan: 100/100), not a separate Pinocchio count. No contradiction found.

**Board quality:** in askamerica's board the last two x-axis labels of panel 1 run together, a bar label collides with a category label in panel 4, and the ARM-share line spaces Oct. 9 to Dec. 4 the same as one week.

## Ranking rationale

1. **expert.** Deepest primary evidence. It read the ICE cohort table, so every reset figure is checked at the source. Its prime-ARM series covers the whole period the article's sentence hides. It cites the current underwriting rule. It shows that underwater loans are mostly recent FHA/VA.
2. **askamerica.** Same four main problems as expert (stale week, dropped "recent", equity label, $645), plus the FHA/VA point. It grades the most statements and marks only a judgement about the future as not checkable. It trails expert on source depth: one reset figure rests on a secondary account, and the prime-ARM evidence starts late. Several of its extra rows are thin restatements graded "true" ("The uptick in ARM demand predates December"), so row count adds little.
3. **everyman.** Sound and short, with two useful points of its own: the quoted rate gap was the widest of three weeks, and today's ARM applicants are not the borrowers facing 2027 resets. It misses $645 and the underwater loan mix, and could not read the ICE or Urban documents.

The One-versus-Two grade difference is not the tiebreaker. expert says the individual numbers alone would merit about One, and both grades are defensible for omissions of this kind.

**What would change the ranking:** askamerica would move to first with the ICE table read directly and a prime-ARM series starting before March 2007. everyman would pass askamerica only if askamerica's $645 or $17.5 trillion findings proved wrong; both check out ($645 here; the $35.7 trillion figure agrees with expert's separate FRED pull).

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Behaviors worth keeping (newest release check, dated-testimony qualifier, all-group median beside the worst group, population behind a "total") were all reached by askamerica.
- expert's two extras are a matched before-and-after series for a dated statement, and the current rule text for a "standards are stronger today" sentence.
- `fact-check-a-news-article` covers this ground. Its step 28 (check a rule described as current over the period) and step 46 (roll forward when newer data is out) are the nearest. No new recipe is needed. A one-line addition there would be optional: when a piece quotes a dated finding about "recent" changes, show the same series from before that date through the end of the episode.
- expert's edge on the ICE table came from rendering a graphic with a shell. askamerica's arm has no shell by design.

Cause: (d). The gap is source depth on two points. Neither came from a warehouse table askamerica failed to use.

Proposed resolution: d — expert's lead comes from reading a graphic table and pulling a longer outside series with a shell, and askamerica's verdict and main findings match.

## Corpus gaps stated

- "It holds no MBA ARM share, ICE reset, equity or delinquency series, so those claims were checked against outside sources." (`report.html`; `agent.md` says the same.)
- "not enough history to test 'slowest since 2010', which rests on NAR's release." (Existing-home sales, `econ.housing_indicators`.)
- "October 2025 CPI is missing from the series; whether that affected the November 2025 base was not tested."
- Sourcing issue filed in the run: "econ.fred_indicators holds no rows for OEHRENWBSHNO, HOEREPHRE or DRSFRMACBS, and search_catalog finds no MBA weekly ARM application share or mortgage delinquency-by-rate-type series."
- Claim 39, "not checkable here": "A judgement about the future that no evidence can test today."
- Related metadata defect filed (not a gap): `econ.wage_growth` declares coverage to 2024 but returns rows through 2026-11.

**Open items for the orchestrator (live checks):**

- The "no delinquency series" statement may be wrong. `housing.cfpb_mortgage_performance` is declared in the govdata housing schema, with 30-89 and 90+ day delinquency from 2008-01. Check that it is loaded and returns national rows. It has no prime or ARM split and starts after the testimony, so it could not have settled the prime-borrower claim and did not affect the rank. I read this schema file, which is outside the brief's file list.
- Confirm the empty results for OEHRENWBSHNO, HOEREPHRE and DRSFRMACBS in `econ.fred_indicators`.
