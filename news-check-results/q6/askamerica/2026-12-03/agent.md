# The Chalkbeat New York article's claims about NYC special education services, autism classifications and evaluation delays are somewhat biased and accurate.

Article: https://www.chalkbeat.org/newyork/2026/12/02/nyc-students-with-disabilities-missing-mandated-services/ (fetched successfully)

**Rating: 0 Pinocchios.** Local report: http://127.0.0.1:49985/a/7b0c1e54aaf2a0e5d8ba86020bf6adab.html (saved: /Users/kennethstott/.askamerica/reports/20261203-070523-the-chalkbeat-new-york-article-s-claims.html; report_id 20261203-070523-the-chalkbeat-new-york-article-s-claims).

## Method
The warehouse (edu.district_special_ed_counts, IDEA Part B through 2024; edu.ccd_districts) cannot reach 2025-26, so the decisive checks used the NYC DOE Annual Special Education Data Reports for SY2024-25 and SY2025-26 (xlsx, parsed directly), the SY2015-16 report, and the CDC MMWR (SS 74(2)). Warehouse cross-checks: NYC school-age autism 34,575 (2023) to 39,306 (2024), +13.7%; CCD enrollment 837,777 (2024).

## Results (22 claims)
- Central claim (more students going without mandated services): TRUE. No-encounter related-service recommendations 22,436 vs 19,095; programs not received 2,061 vs 1,822.
- Autism 43,873 from 15,000 (+192%): TRUE (15,000 in SY2015-16). +14% year over year: TRUE (38,478 to 43,873). Kindergarten 41%: TRUE (5,848 of 14,427 = 40.5%).
- CDC 1 in 31 and demographic shift: TRUE (32.2 per 1,000; A/PI 38.2, Black 36.6, Hispanic 33.0 vs White 27.7; lower income associated at five sites and overall).
- Related services not delivered +17% to over 22,400: TRUE (+17.5%). Just over 6%: TRUE (6.2% vs 5.6%). Bilingual counseling 1 in 7: TRUE (14.8%).
- 13,000 / 7% missing some or all instruction: TRUE (12,942 of 178,996 = 7.2%). Bilingual instruction fewer than half fully received: TRUE (Spanish 48%, Chinese 33%, other 15%).
- Initial evaluations over 60 days 32% vs 28%: TRUE (31.8% vs 28.1%). Referrals down slightly: TRUE (20,609 vs 21,037).
- District 75 +5% to nearly 29,000, special population +3%: TRUE (28,636 vs 27,152; register +2.8%).
- Mamdani pledge and $67.5 million: TRUE (Chalkbeat Oct 2025 and Jul 2026; The 74).
- MOSTLY TRUE: OT "nearly 1 in 10" (9.6%) and speech "nearly 7,900 students ... 1,600 more" (7,863; +1,565) are service recommendations, not distinct students; reevaluations over 60 days "about 28%" computes to 26.8% (24.7% prior year); "about 1 in 4" is about 23% of enrollment (decade-ago 1 in 5 not independently recomputed).
- UNSUPPORTED (not false): Ladd-Acosta quote (all JHU pages returned 403); Agni's 20% voucher increase and "22 percent increase in related service mandates" (no independent page found).
- NOT CHECKABLE (opinion): Odom's "Compliance rates are trending in the wrong direction" (the direction itself is confirmed). Her claim that one session counts as service was not located in the report text.

## Misleading-framing flags
- "Students" is used where the data count service recommendations with no recorded encounter.
- "Autism diagnoses" are DOE IEP classifications, not clinical diagnoses.
- Context: about 93-94% of related-service and program recommendations were fully delivered; the not-delivered share rose from about 5.6% to 6.2%. The article does call it a slight increase.

Scores as returned by the engine (describe this article only): author honesty 94 (honest), bias 25 (somewhat biased); 14 true, 4 mostly true, 0 false.
