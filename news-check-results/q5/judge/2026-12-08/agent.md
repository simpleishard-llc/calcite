# Judge — news q5 foxnews-memphis-task-force-crime-25-year-low, 2026-12-08

**Question/claim:** Fox News (Dec 7, 2026): Memphis is on track for its lowest crime rate in 25 years, overall crime is down 36% under the Memphis Safe Task Force, with 15,000+ arrests and 2,400+ firearms seized (White House figures).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. A grep of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search summaries (MPD, Marshals, Daily Memphian, CCJ) | Warehouse crime.cde_reta (FBI Return A, ori TNMPD00, 1985-2026) plus WH release, Marshals releases, Fox companion pieces | TBI rates via PSI/Crime Commission release, MPD, Marshals, Action News 5 |
| Window | 2026 YTD, 2025 vs 2024 | 1985-2025 series; Jan-Oct 2026 vs 2025; Sept-Oct split | Jan-Sep 2026 vs 2025; baseline 2011 |
| Central claim ("lowest in 25 years") | Unverified, no primary source | Mostly true: 2025 Part I count 41,352, lowest since 1985 (prior low 51,033 in 1999); count not rate | Not supported as stated: violent rate 6.4% below 2011, a 15-year low; pre-2011 not checked |
| Other figures | Murder 2025 -26.4%, under 200 murders confirmed; rest plausible or unchecked | Overall -28.4% match; Jan-Oct 2026 -31.2% vs claimed 36%; category drops smaller than WH figures; arrests/firearms and homicide/drug/gang counts unsupported with Marshals and WH dated figures | Category drops within about 2 points of TBI rates; overall -36% vs TBI Group A -21.4%; under 200 murders confirmed |
| Pinocchio grade | 2 | 1 (engine; own judgment closer to 2) | 2 |
| Claims graded | 9 rows (several lumped) | 9 claims in claims.json | 8 rows |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim. A web search (MPD release, Memphis Flyer, Crime Commission, Yahoo) shows: MPD and Fox say "25-year low" (Sept 2025 MPD release, on-pace statements in 2026). The Crime Commission, using TBI data, says lowest in about eight to ten years, because its baseline starts in 2011 or later. I did not open MPD's long series myself. The two framings differ in series length, not in direction.

Which evidence answers the claim as worded: the claim reaches back 25 years. A series that starts in 1985 (askamerica) tests it directly. The expert's TBI series starts in 2011, so it cannot confirm or refute a 25-year claim. The expert said "not supported" and "pre-2011 data not checked." That is a statement about its own gap, not evidence against the claim. "6.4% below 2011" also does not mean 2011 was the prior low. Askamerica's Return A counts support the claim as a count, and it says so (count not rate). The remaining caveats: counts not rates, and a partial-year projection. Askamerica's verdict is better supported, but "mostly true" with the count/rate caveat is the right strength, not "true."

Numbers cross-checked across arms:
- Murders 2025: askamerica 189 (196 in 2019); expert cites MPD "under 200", a secondary 184; everyman "fewer than 200 confirmed". All agree on the claim.
- 2025 vs 2024 overall: askamerica -28.4% (57,744 to 41,352; 41,352/57,744 = 0.716, correct). MPD year-end Part I -27%, press -28%. Consistent.
- 36% overall: askamerica Return A Jan-Oct -31.2%; expert TBI Group A -21.4%, property -36.9%, MPD Part I near -40% in June. The three differ by measure. Askamerica's Sept-Oct split (-9%, 5,124 vs 5,628) is a useful finding no other arm has.
- Arrests and firearms: askamerica cites Marshals 12,105 / 2,066 (Aug 26) and WH 12,747 / 2,160 (Sept 15); expert cites 10,000 / 1,708 and 12,000 / 2,100; everyman cites 10,000 / 1,708. Everyman called 15,000 "plausible" and 2,400 "plausible"; expert "unverified". Askamerica graded "unsupported" with the trajectory stated. That is the calibrated grade.

Askamerica engine rating versus stated grade: claims.json/report.html compute 1 Pinocchio, and agent.md states "Rating: 1 Pinocchio." No mismatch. Agent.md adds that its own judgment on framing would be nearer 2. The central claim in claims.json is graded "mostly true", with two unsupported claims left outside the central one. A 1 looks a little lenient given the unsupported totals and the 9% Sept-Oct finding, but it is disclosed.

Penalties and misses: everyman graded "Plausible" on figures with no evidence (36%, 15,000, 2,400) and did not check the categories line by line. Expert marked the quotes "Not checkable here", which is a fair call for quotes taken from the Fox text, but it also used that label for the 162/1,500/1,600/201 totals where Marshals releases exist (askamerica found dated Aug 26 and Sept 15 figures to compare). Askamerica left shootings and shoplifting untested (not in Return A), and said so. Expert caught the Airways homicide +87% and drug offense +16.6% omissions; askamerica did not.

## Ranking rationale

1. askamerica. It tested the central claim against a series long enough to answer it, recomputed the 2025 and 2026 percentages, found the Sept-Oct step-change point, separated relay fidelity from accuracy, and graded unverifiable totals "unsupported" with dated source figures beside them. Coverage is the widest (all article claims, including the D.C. figures and causal attribution).
2. expert. Good use of an agency rate series and a clear confidence label per claim, and a useful omission note. Its central verdict leans on a series too short for the claim, so the verdict is off. Several "not checkable" labels where sources existed.
3. everyman. Reached the right direction and the 2025 murder facts but left the central claim and most figures as "plausible/unverified", with search summaries only and no recomputation.

What would change the ranking: if the live check shows Return A for TNMPD00 has coverage gaps in recent years (NIBRS transition), askamerica's central verdict loses its base and expert would move to first. If MPD's own long series shows 2025 above some year since 2001, the central verdict becomes false.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe fact-check-a-news-article items 6 and 12 (crime.cde_reta for a city claim; central claim graded on evidence) cover what askamerica did right here.
- The recipe crime-series-reporting-coverage-instability tells it to check coverage before trusting a long agency series. Askamerica did not state it checked reporting completeness for TNMPD00 across 1985-2025 and the NIBRS change. That is the one gap.
- Expert's TBI/PSI rate release gave a per-population measure that the Return A count lacks. A rate check for "crime rate" claims is worth adding: pair cde_reta counts with population (census.pep_population or the agency's population field) before grading a "rate" claim.
- Askamerica did not reach the omissions the expert flagged (Airways homicides up 87%, drug offenses up 16.6%), which come from the TBI release, a web source.

Askamerica is #1, so this is a refinement, not a loss.
Proposed resolution: b — broaden recipe 12 / the coverage recipe so a long Return A series claim states months reported per year for the ori and converts counts to a rate with a population series before grading a "rate" claim.

## Corpus gaps stated

- "Shootings and shoplifting are not Return A categories and were not tested." (crime.cde_reta has no such categories)
- "Not found: any source stating the December totals." (arrests and firearms, searched web; not a warehouse gap)
- "Not verified: AG Blanche's quote ... I did not read a transcript."
- "Return A may differ from MPD's own counts."
- claims.json: "Shootings and shoplifting are not in Return A."
- No claim was graded "not checkable here."

Open items for a live warehouse query:
1. crime.cde_reta, ori TNMPD00: months reported per year 1985-2026 and any year with fewer than 12 months or a reporting drop (confirms 41,352 as a like-for-like lowest).
2. Reproduce 2024 57,744; 2025 41,352; Jan-Oct 2025 36,441 and 2026 25,082; Sept-Oct 5,124 vs 5,628; Jan-Aug 2025 30,813 vs 39,637; murders 189 (2025), 196 (2019), 251 (2024), with the stated Part I definition (aggravated assault = total minus simple).
3. Rate check: the 1985-2025 Part I rate per 100k with a population series, to answer "rate" as worded.

## Orchestrator follow-up (live check, 2026-12-08)

Open items 1-3, queried through the eval stack on `crime.cde_reta`, ori TNMPD00: every year 1985-2025 has 12 months reported. Part I counts reproduce askamerica's figures (2024 57,744; 2025 41,352; murders 2019 196, 2024 251, 2025 189). Using the table's `population_1`, the 2025 Part I rate is about 6,817 per 100,000, the lowest of 1985-2025 (next lowest 7,384 in 2015). The central verdict holds on both a count and a rate basis; the ranking stands.
