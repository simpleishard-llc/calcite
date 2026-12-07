# Judge — news q1 chalkbeat-colorado-straight-to-college-51-vs-62, 2026-12-07

**Question/claim:** Colorado sent only 51% of its 2022 high school graduates straight to college vs a 62% national average; 35% vs 52% for low-income students (2021); Colorado spends less per student than 36 other states (Keystone Policy Center reports, via Chalkbeat).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). Grep of the everyman and expert answers for "askamerica" found no match, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search snippets; article via summary | Warehouse (edu.f33_district_finance, census.education_attainment, census.acs_earnings_by_education) plus web (NCES, Colorado Sun, Chalkbeat 2024) | Web: CDHE 2026 Postsecondary Report, BLS via CDHE releases, Census release, legislative summary |
| Vintage | CDHE class of 2021 | Census F-33 FY2023/FY2024; ACS 2024; CDHE class of 2021 | CDHE class of 2022 (and 2020, 2021) |
| Overall grade | 1 Pinocchio (provisional) | 1 Pinocchio | 2 Pinocchios (provisional) |
| Claims graded | 10 listed; most "not checked" | 8 in claims.json (3 true/mostly true, 1 partially false, 4 unsupported) | 10 listed; 4 resolved, rest "not checked here" |
| Central claim verdict | "Unverified as stated"; 2022 label questioned | "unsupported" (51% not found for 2022; 62% confirmed via NCES) | "Verified" 51% for 2022; 62% plausible from 2020/2021 BLS rates |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked by me: a search of CDHE material returns the CDHE postsecondary report stating 51% of 2022 Colorado public high school graduates enrolled the fall after graduation (class of 61,657), up from 49.9% (2021) and 50.5% (2020). CDHE cites national rates of 61.8% (2021) and 62.7% (2020). I found no national figure for 2022 itself. So the 51% is supported and the 62% is close. This supports expert's verdict. everyman and askamerica both stopped at the 2021 figure (49.9%) and did not find the 2022 report. askamerica graded the central claim "unsupported" even though a public CDHE source exists. everyman called it "unverified as stated", which is also a miss, but it correctly named CDHE as the right source.

Spending claim: askamerica computed Census F-33 K-12 current spending per pupil, Colorado 25th lowest of 51 in FY2023 and FY2024 ($14,854; $15,889). Substring check: claims.json "$15,889 FY2024, 25th lowest of 51" matches agent.md "FY2024 $15,889". Expert reported "rank 37" for the article and "near 17th" from a search summary of preliminary Census data. These two disagree in detail, but both dispute 36. Rank 17th and 25th lowest differ by measure and unit set. Askamerica's number is the only one with a stated query. Open item: the orchestrator may live-check the F-33 ranking and whether the article's measure (higher-ed or cost-adjusted) was used.

Earnings: askamerica computed ($73,999 - $45,140) x 40 = $1.154M vs article $1.2M. The arithmetic is right ($28,859 x 40 = $1,154,360). Open item: live check that the ACS values are Colorado 2024.

askamerica claims.json vs report.html vs agent.md: report.html states 1 Pinocchio, "somewhat biased and mostly accurate; 4 claims could not be confirmed". agent.md states 1 Pinocchio. claims.json has four "unsupported" verdicts. No mismatch.

Coverage: everyman and expert each missed the $1.2M and Colorado Promise claims, which askamerica caught. askamerica and expert missed the Schoales quote and the FAFSA rank (both listed only by expert as not checked, absent from askamerica). everyman listed more claims but checked almost none.

Calibration: everyman's "Not checkable here" use is honest but heavy. askamerica marked 73% by 2031 "unsupported" because of an HTTP 403; expert found a legislative summary matching it. That is a missed reachable source for askamerica.

## Ranking rationale

1. expert: right on the central verdict (51% for 2022 confirmed from CDHE, 62% sourced to BLS rates), flagged the stock vs flow framing, found the 73% source, and was calibrated about what it did not check. Weakness: its Census "17th" figure came from a search summary, and it did not check the $1.2M claim.
2. askamerica: best use of primary data on two claims (per-pupil spending rank, earnings gap) with queries logged, and a good method-mix flag (state-tracked 51% vs NCES 62%). It missed the CDHE 2022 report, so the central claim was graded "unsupported" instead of supported, and the 73% claim was left unsupported after a 403.
3. everyman: several claims left unchecked, no data, and a provisional 1 Pinocchio on thin evidence. It did name CDHE and the dual-enrollment definition issue, which is useful.

What would change the ranking: if the live check shows askamerica's spending rank is wrong or the Census "17th" is right, expert's lead grows. If the article's spending measure turns out to be K-12 current spending, askamerica's partial-false verdict would be the strongest finding and could move it to first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe: fact-check-a-news-article (served to askamerica at calls seq 1-2). Expert's winning move was a web search for the state agency's own report (CDHE postsecondary report) naming the class year, not a warehouse method. The warehouse has no state immediate-college-enrollment table (askamerica said so), so no warehouse-native method reaches the central claim. Askamerica's search queries targeted the Keystone report and not the underlying state agency series. The recipe could say: when a claim cites a state figure from a named advocacy report, search the state agency's own annual report for the same class year before grading "unsupported". Also, a 403 on a primary page should trigger one alternate-source search before leaving a claim unsupported.

Cause class: (b) reachable pattern not used.

Proposed resolution: b — broaden fact-check-a-news-article to try the underlying state agency report for the same year and an alternate source after a fetch failure before grading a claim unsupported.

## Corpus gaps stated

- "The warehouse has no state immediate-enrollment table." (central 51% vs 62% claim)
- "No source for the low-income college-going rate was found; warehouse has no such table." (35% vs 52% claim)
- "Warehouse BA+ 43.1% excludes associate and certificates; not contradictory but not confirmable." (64% credential claim)
- "Governor's page returned HTTP 403; no warehouse table carries workforce credential projections." (73% by 2031 claim)
- "Confirmed; warehouse governor results stop at 2024." (Weiser governor-elect claim, graded true via web)
