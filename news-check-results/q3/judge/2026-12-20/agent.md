# Judge — news q3 the74-school-segregation-20-states (The 74, 2026-12-14), 2026-12-20

**Question/claim:** Fact-check The 74 article "Racial segregation has worsened in 20 states over 30+ years" (Brown's Promise / Segregation Tracking Project data, 1991-2023).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). A grep for "askamerica" in the everyman and expert answers (and expert's report html) found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search snippets only; article summary | Brown's Promise 2023-24 table, NCES CCD via warehouse (edu.ccd_districts), Brown Fades 2012, UCLA CRP, WBRZ | Brown's Promise 2023-24 table, K-12 Dive, UCLA CRP |
| Vintage | 1991-2023 claims, no primary data reached | 2023-24 levels; CCD 2024 | 2023-24 levels |
| Headline figures | None confirmed; KY 20→33, NV 14→27 "partly corroborated" from search text | KY 0.333, DE 0.175, NV 0.268, NY 0.544 rank 1; Jefferson Co. 95,180 of 657,134 (14.5%); 215 districts released; 57 "moved to dismiss" | DE 0.175, NV 0.268, KY 0.333, NY 0.544; 57 dismissals via K-12 Dive |
| Pinocchio grade | 1 (provisional) | 1 | 1 (provisional) |
| Claims graded | 14 rows | 15 in claims.json | about 25 extracted, few graded (3 steps) |
| Central claim (20 states worse) | Not independently verified | Unsupported (not shown false), data unreachable | Not checkable here (data email-gated) |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

Central claim check (20 states rose, 1991-2023). I searched for the primary source. The Segregation Tracking Project / Brown's Promise count is not published as a table I could fetch. Coverage that repeats "20 states" traces to The 74's own analysis. One result notes a June 2026 Brown's Promise release saying Tennessee is one of 21 states with an increase since 1991, so the count depends on method. No arm could confirm or refute it. All three said so: everyman "not independently verified", askamerica "unsupported", expert "not checkable here". This is the calibrated answer. No arm graded it true or false without evidence.

Level figures. Strip formatting and compare: Kentucky 0.333 vs article "33" points; Delaware 0.175 vs "18"; Nevada 0.268 vs "27". Askamerica and expert both read these from Brown's Promise and agree. Everyman reached none of them directly and left them "partly corroborated".

57 dismissals. Everyman: "Unconfirmed", found only "more than 50". Askamerica: WBRZ says DOJ "moved to dismiss 57"; graded mostly true and flagged that "have been dismissed" overstates. Expert: K-12 Dive, "nearly 60", 57 analysed, Sept 24. Two arms found a source; everyman missed it.

Level versus change. Askamerica and expert both found that "worst states in both measures" holds only as change since 1991. Askamerica gave the ranks (racial: DE 47th, NV 36th, NC 33rd, KY 27th of 51; economic: NV 3rd, NC 7th, DE 30th, KY 43rd) and graded it partially false. Expert gave Delaware 47th of 51 as a misleading flag. Everyman instead flagged that the article's own data says the typical state improved about 2 points, and that the dismissals post-date most of the measured change. Both framings are useful.

Warehouse number. Jefferson County 95,180 of 657,134 = 14.5%, "nearly one in seven". The arithmetic holds (95,180/657,134 = 0.1448). This is a live-query figure I cannot re-run; open item for the orchestrator: confirm edu.ccd_districts year=2024, state_abbr='KY' returns 95,180 for Jefferson County and 657,134 total. Askamerica disclosed a rollup warning on its query and explained it was not summed.

Claims only askamerica caught: "more than 750 districts" not found in Brown Fades (table lists 602 of over 2,000 students); "court order ended in 1991" unsourced; 215 districts released 1991-2009 matches "more than 200". Verified by its own full-text search; I did not re-fetch the PDF.

Claims only everyman raised: the mixed-measure point (20 vs 17 states) and fixed-endpoint caveat. Askamerica also noted endpoint comparison in its framing line.

Askamerica claims.json vs report: the engine rating in report.html is "1 Pinocchio", the same as agent.md. No mismatch. Minor point: the Delaware racial-economic 11-point figure was not confirmed, yet claim row "18 and 11 points" is graded true; the reason text says the 11 is unconfirmed. This is slightly generous. It does not move the grade.

Weakness for askamerica: the central 20-state claim stayed unverified, though the Segregation Explorer data is the same data all three failed to reach.

## Ranking rationale

1. askamerica. It covered the most claims with primary evidence: four index values, a warehouse recomputation, the 215-district study match, the UCLA North Carolina match, the 57 count with the "moved to dismiss" wording catch, and the level-versus-change rank test. It used "unsupported" and "not checkable here" only where evidence was unreachable (20-state count, 750, NC 60%, Ayscue date, expert quotes). Rating of 1 Pinocchio is defensible.
2. expert. Same primary table for levels, a second source for 57, and the level-versus-change flag. Fewer claims graded, and several left as "not checked" (200 districts, Jefferson County, Delaware 1995, quotes). No evidence-free verdicts.
3. everyman. Honest about method limits, but reached no primary data. Left most claims at "not verified" and missed the 57 source. Its framing notes are good but rest on the article's own text.

What would change the ranking: if the Segregation Tracking Project state file were reachable and one arm recomputed the 20-state count, that arm would take first. If the live query for Jefferson County does not return 95,180 / 657,134, askamerica falls below expert.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Patterns worth teaching: (1) change versus level. Two arms tested article wording against the 2023-24 rank table; this is a general "worst" wording test. (2) "Moved to dismiss" versus "dismissed" wording check, done only by askamerica. Neither needs a new recipe; both fit a fact-check recipe on ambiguous superlatives, if one exists. I grepped recipes.json for segregat/dissimilar and found no segregation recipe (hits were only unrelated "exposure" recipes).

Extra question: can a segregation index (dissimilarity or exposure by state) be computed from school-level race enrollment in the edu tables? No, as the schema stands.
- edu.ccd_schools (edu-schema.yaml line 249) has per-school enrollment, free_lunch, reduced_price_lunch, free_or_reduced_price_lunch and direct_certification. It has no race or ethnicity enrollment columns.
- edu.ccd_districts has total enrollment only, no race split.
- edu.crdc_schools (line 806) has a `race` column (HI, BL, WH, MF=all), but only on the chronic-absenteeism topic, where the measure is `students_chronically_absent`, a count of absent students, not enrollment. It cannot give each school's racial mix.
- edu.district_el_enrollment carries EL counts by race (el_hispanic and others) plus total_enrollment, at district grain, and only for English learners.
- edu.school_equity_profile joins ccd_schools with CRDC staffing and offenses; no race.
- A poverty-based index IS possible: ccd_schools.free_or_reduced_price_lunch / enrollment per school, state dissimilarity of FRPL versus non-FRPL students. Caveats: frpl is null in Community Eligibility states (AZ, DE, DC, MA, TN, WV in 2022-24 per the schema comment) and negative sentinel codes must be excluded. It measures economic segregation, not racial.
So askamerica's statement "the warehouse has no school-segregation index" is correct for racial segregation. A racial index needs school-level race enrollment (CRDC Enrollment file or CCD membership by race), which is not loaded. That is a data gap for a new sourcing issue, not a recipe. Note the crdc enrollment CSV is already read by range request for district_el_enrollment, so the source is known to the ETL.

Askamerica is #1, so no cause classification is required. Askamerica's use of web sources for index levels was right given the gap.

Proposed resolution: a — the warehouse lacks school-level enrollment by race (CCD membership or CRDC enrollment), so no racial segregation index can be computed; file a sourcing issue, no recipe change.

## Corpus gaps stated

- "The warehouse has no school-segregation index (search_catalog returned no table for 'segregation')." (agent.md)
- Claim 1 (20 states) "unsupported": "The Segregation Explorer page returned empty and the downloads page gave no reachable CSV link." (claims.json)
- Claim 2 (17 states) "unsupported": "Same data gap as claim 1: no reachable state-by-year values."
- "More than 750 districts" unsupported: "A full-text search of the study found no '750'."
- North Carolina white share 60% to 45.5%: "unsupported", "the 60% for 2000 was not found" (Carolina Demography page failed to load).
- NC court order "ended in 1991": "No source was found for the 1991 date."
- Frankenberg quote: "not checkable here": "An interview remark with no published source."
- Expert quotes (Amerikaner, Owens, Griffard, K'Meyer, Raffel, Ayscue) "Not graded"; no published source.
- Linked sources that returned 402/403/406 and were not read (TCF, NYT, Justia, Courier Journal, Rice Kinder).
