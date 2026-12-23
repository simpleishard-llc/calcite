# Judge — news q4 KFF Health News, employer-sponsored coverage share and affordability, 2026-12-22

**Question/claim:** Fact-check https://kffhealthnews.org/insurance/employed-sponsored-job-based-health-insurance-costs-affordability-priced-out/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A case-insensitive grep for "askamerica" returns 0 hits in the everyman answer, the expert answer and the expert report. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | KFF 2026 survey and release, KFF 101, EBRI testimony, CBO via excerpts, trade press | MEPS-IC (warehouse), BLS earnings, CPI, NHE, Census ACS, House roll calls, KFF, web pages | KFF 2026, CDC NHIS, CBO PDF, CMS NHE 2025, EBRI chart, IRS, Hawaii DLIR, Cato |
| Vintage/window | Trend to 2018; EBRI to 2023; wages 2021-26 | MEPS 2008-2020; NHE to 2024; ACS 5-year to 2024; wages to 2026 | NHIS to 2025; NHE 2025; EBRI to 2025; KFF 2026 |
| Grade | 1 Pinocchio | 1 Pinocchio (agent.md); report.html shows Honesty 93/100 | 1 Pinocchio |
| Claims graded | 42 claim rows plus 7 speaker rows | 70 (38 true, 14 mostly true, 10 not checkable here, 8 unsupported) | 60 (27 accurate, 13 needs context, 8 imprecise, 2 misleading, 1 not verified, 9 not checkable) |
| Central claim | Holds: job-based coverage faces high and rising costs | True (premiums, deductibles up; copays not separately confirmed) | Holds; "nearly 10%" is the worker share only |
| Visual | None | dashboard and report | dashboard and report |

Engine rating check: report.html has an Honesty score and no Pinocchio line. The grade is in agent.md. This is the known behaviour and is not counted as a mismatch.

## Verification

**Central claim.** KFF's 2026 release (fetched by the judge) gives total family premium $28,303, up 5%; worker contribution $7,471, up 9%; wages up 3.7%; inflation 2.7%. Since 2021: premiums 28%, worker contributions 26%, wages 27%, inflation 24%. This supports all three verdicts. The main point holds, "nearly 10%" describes only the worker share, and the five-year wage comparison is close to even. The central verdict does not separate the arms.

**Disney.** The article says coverage ends for partners "if they have insurance through their own employer". Search results on the 2027 policy say the test is whether the partner can get medical coverage at their own job. The article's wording is wrong in a way that matters to readers.
- everyman: "Mostly true", "the test is whether the partner *can get* medical coverage". Correct.
- askamerica: "True". Missed. Its evidence line repeats the article's condition ("with their own employer coverage") rather than the eligibility test.
- expert: "Accurate". Missed.

**Endoscopic ultrasound.** The article calls it a check for colon cancer and "the screening". everyman and expert both say it is not a routine screening test. askamerica does not address it. Its unclaimed list holds only the two ages.

**EBRI.** Text extracted from the linked PDF: under 10 employees 34.2% to 23.8%, 10-24 64.9% to 53.4%, 1,000+ 96.7% to 96.6%. The chart is titled "by Establishment Size", source MEPS-IC, 1996-2025.
- expert's figures and its unit point (the article says "companies") match.
- askamerica's claims.json also carries the matching EBRI under-25 values (34.2% to 23.8%, 64.9% to 53.4%).
- askamerica quotes warehouse firm-size rates (98.9% in 2008 and 2020) beside the EBRI 96.7%. claims.json notes the chart "reports establishments by size", but agent.md does not say the two bases differ.
- everyman used an older testimony ending 2023 (22.5%, 51.8%). The direction is the same.

**Coverage trend.** All three call the 2018 endpoint old. expert tests it on the article's population (under 65) with NHIS 56.5% in 2025 and CPS 60.0%. askamerica uses ACS all-ages shares (54.7% to 54.5%), and says they are not comparable in level. Population aging can also move an all-ages trend, so this is the weaker test. The NHIS values were not re-checked by the judge.

**Health spending.** CMS highlights (PDF text): 2025 spending $5.7 trillion, up 7.6% after 8.1%, with 2023-25 growth driven by nonprice factors. expert has this. askamerica gives "$5.31T (2024)" as its latest, a stale vintage, and grades the price-driver claim true without the CMS nonprice finding.

**MEPS-IC vintage.** askamerica's MEPS series stops at 2020. AHRQ's 2025 tables are published (search: AHRQ table series; SHADAC reports a 2025 family premium of $26,281). agent.md discloses the 2020 end. It is still a six-year-old endpoint on claims about 2026.

**AI billing.** The judge fetched the STAT piece: it is opinion by the chief medical officer of Machinify. askamerica's flag is confirmed.

**CBO 4.2 million.** expert reports 166.5M to 170.7M, a difference of 4.2M, and explains the "about 5 million" figure as under-65. everyman saw the same numbers without year labels. askamerica left it unconfirmed against "about 5 million". The judge did not re-fetch CBO.

**Other askamerica points.**
- "Costs rose faster than incomes" compares MEPS 2008-2020 with earnings 2009-2020. The windows differ.
- The report title says "1 claim could not be confirmed". claims.json has 8 unsupported: 6 personal-account claims, "some Democrats" and the insurer-opposition claim. agent.md partly explains this.
- Private personal facts are graded "unsupported" ("Stated as fact; no evidence offered and none found"). "Not checkable" fits better. everyman and expert used that.

**Open items for the orchestrator (live query needed).**
1. Max `survey_year` in `health.meps_ic_employer_coverage`.
2. Whether `health.nhe_national` holds 2025. askamerica's query listed years only up to 2024.
3. BLS average hourly earnings +22.9% (2021 to 2026) and +3.2% year on year, against KFF's 27% and 3.7%.
4. ACS all-ages shares 54.7% (2018) and 54.5% (2024).
5. `describe_table` failed twice on `census.acs_health_insurance_by_type` with missing column metadata (calls 53 and 140).

## Ranking rationale

**1. expert.** Newest primary data on the points that decide the framing: NHIS 2025, NHE 2025, EBRI to 2025, the CBO PDF. It caught the EBRI unit, the screening description, the "lump sum" wording and the CMS nonprice finding. Not-checkable use is mostly sound. Faults: it missed the Disney condition; it marked the task-force points not checkable although the other two arms graded them from the report or issue brief; calling the "tax break that employers get" wording "Misleading" is strict, though the point is right.

**2. askamerica.** Widest claim coverage (70). It tested the price drivers, AI billing, arbitration and higher earners. It alone disclosed the Machinify interest and used House roll calls on CHOICE. It is below expert because of the old MEPS and NHE endpoints, the all-ages trend test, the missed screening point, the missed Disney condition and the unconfirmed CBO figure.

**3. everyman.** Short, accurate and well calibrated, with the best Disney reading and a sound five-year wage point. But it left the cost-driver sentences unrated ("prices are rising for various reasons"), so AI billing, the arbitration loophole and the spending-growth claim were never tested. It also skipped the higher-earner claim.

**What would change the ranking.** everyman would pass askamerica if coverage gaps were weighed below the two text errors askamerica missed. askamerica would challenge expert if it had current MEPS-IC and NHE data and had caught the Disney condition and the screening description.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns found by the unaided arms that askamerica did not reach:
- Compare the operative condition of a company policy with the article's wording ("has" coverage against "can get" coverage). Found by everyman.
- Test checkable medical or factual descriptions inside an anecdote, separately from the private facts. Found by everyman and expert.

A grep of recipes.json shows `fact-check-a-news-article` covers quoted wording, ranks, drivers and unfetchable pages, and has no rule for either pattern. Both are text checks with no warehouse table: record each as its own claim, use the connector's `web_fetch` on the policy announcement or the screening guideline, and quote the condition. A Wayback rule already exists, and askamerica did try Wayback on the CBO PDF (calls 65 and 77), so no new retrieval recipe is needed.

The largest gap against expert is data: `health.meps_ic_employer_coverage` stops at 2020, so the offer-rate and premium claims could not be tested from the warehouse at the article's period; askamerica relied on EBRI and KFF for current values. If the live check shows later years are loaded, reclassify as (b). The two recipe additions above are a secondary action.

Proposed resolution: a — Load or confirm MEPS-IC 2021-2025 in `health.meps_ic_employer_coverage`, which ends at 2020 in this run although AHRQ has published 2025.

## Corpus gaps stated

- "No data on copay trends was found, so that part was not separately confirmed." / "No copay series."
- "The warehouse covers only 2008 onward" (MEPS), and "MEPS data in the warehouse end in 2020."
- agent.md section "Checked against outside sources (no matching warehouse table, or used alongside it)". It covers the remaining claims and gives no per-claim reason.
- "Not checkable here", all 10:
  1. Collins, "insecurity and anxiety": "A researcher's characterization of how people feel, a belief no dataset can confirm word for word."
  2. Collins, voices louder: "A hedged personal impression ('I think'), a belief no evidence can test."
  3. Corlette, unhappy and scared: "An opinion about what people can feel, which no evidence can test."
  4. Winkler, "existential reckoning": "A statement of what ought to happen, which no evidence can test."
  5. Bond, "backbone" and "risky": "A trade group's judgment and prediction, which no evidence can test."
  6. Collins, "national reform effort": "A policy judgment, which no evidence can test."
  7. McArdle, "paycheck to paycheck": "A personal account of her own financial feeling, which no public evidence can test."
  8. Winkler, lower costs may unsettle employees: "A hedged forecast of how employees might react, which no present evidence can test."
  9. Medicare for All proponents, central payer lowers costs: "An argument about what a policy not yet in place would do, a belief no evidence here can settle."
  10. Nunez, "tough it out": "A statement of her own attitude, which no evidence can test."
