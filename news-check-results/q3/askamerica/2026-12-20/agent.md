The 74 article on racial segregation worsening in 20 states: claims about state segregation trends, desegregation orders and Kentucky, North Carolina, Delaware and Nevada are mostly accurate, with misleading framing; 5 claims could not be confirmed.

**Rating: 1 Pinocchio.**

Article: https://www.the74million.org/article/racial-segregation-has-worsened-in-20-states-over-30-years/ (Jessika Harkay, Dec 14, 2026). The fetch worked.

**Summary.** Every figure I could check held up. The warehouse has no school-segregation index (search_catalog returned no table for "segregation"). I read state levels from Brown's Promise's 2023-24 ranking, which uses the Segregation Tracking Project data the article cites.

**Checked and held up (true)**
- Kentucky's 33-point gap in 2023 matches Brown's Promise (0.333). The 1991 baseline of 20 was not checked.
- Delaware's 18-point racial gap in 2023 matches (0.175). The 11-point racial-economic figure was not confirmed.
- Nevada's 27-point gap matches (0.268).
- New York as the most segregated state matches (rank 1 of 51, 0.544).
- Jefferson County has "nearly 95,000" students and is "one in seven" Kentucky students. NCES CCD 2024 (edu.ccd_districts) gives 95,180 of 657,134, or 14.5%. The query returned the state total beside the district rows, which tripped a rollup warning. I read the two figures separately and never summed them, so the share is unaffected.
- "More than 200 districts released from orders, 1991-2009" matches the 2012 "Brown Fades" study (215 dismissed).
- The UCLA North Carolina figures match the primary release: 1 in 4 Black students, nearly 1 in 5 Hispanic students, and 13.5% of schools (the article rounds to 14%). The 1989 starting share of 4% was not checked.

**Mostly true**
- "57 orders have been dismissed." WBRZ reports DOJ "moved to dismiss" 57 cases, so the court outcome is not shown for all 57. The NYT original returned 403.

**Partially false (framing)**
- "Delaware, Kentucky, Nevada and North Carolina were among the worst states in both segregation measures." This is true only as change since 1991. By 2023-24 level, Delaware ranks 47th of 51 on racial segregation, Nevada 36th, North Carolina 33rd and Kentucky 27th. On economic segregation, Nevada ranks 3rd, North Carolina 7th, Delaware 30th and Kentucky 43rd. The article does say Delaware is "still lower than many states."

**Unsupported (not shown false)**
- The central claim that racial segregation increased in 20 states between 1991 and 2023. The Segregation Explorer page loaded empty and I found no reachable CSV. The related counts (17 states on racial-economic segregation; 38, 26 and 28 states for the subgroup breakdowns) rest on the same data and were not recomputed.
- "More than 750 school districts" under desegregation orders, attributed to the 2012 study. A full-text search of the study found no "750". Its table lists 602 districts of over 2,000 students ever under order.
- North Carolina white share "60% in 2000 to 45.5% in 2024." The 45.5% is consistent with UCLA's 45% for 2021, but I found no source for the 60%.
- Ayscue's "court order ended in 1991" for North Carolina. I found no source for that date.

**Not graded.** The expert quotes (Amerikaner, Frankenberg, Owens, Griffard, K'Meyer, Raffel, Ayscue) come from interviews with the reporter and have no published source. I graded Frankenberg's quote as opinion ("not checkable here"). The causal view matches the Reardon et al. 2012 finding that segregation rose gradually after districts were released from orders.

**Other notes**
- The 1974 Supreme Court link points to the 1977 Milliken II opinion (433 U.S. 267). The Justia page returned 403.
- Many linked sources returned 402/403/406 (TCF, NYT, Justia, Courier Journal, Rice Kinder). Those links were not read.

**Misleading framing: yes, minor.** "Worst states" blurs change with level, and "have been dismissed" is stronger than "moved to dismiss." The central 20-state claim is plausible and consistent with Brown's Promise's statement that segregation has risen since the 1980s. It is unverified here, not contradicted.

Report page (served locally by the engine while it runs): http://127.0.0.1:56148/a/d96339022fcfeb4427071dbc4344bf48.html
Saved copy: /Users/kennethstott/.askamerica/reports/20261220-090206-the-74-article-on-racial-segregation-wor.html (report_id `20261220-090206-the-74-article-on-racial-segregation-wor`)

Sources:
- [Brown's Promise States of Segregation](https://www.brownspromise.org/statesofsegregation)
- [Segregation Tracking Project downloads](https://edopportunity.org/segregation/data/downloads)
- [Brown Fades, Reardon et al. 2012](https://selc.wordpress.ncsu.edu/files/2013/03/Brown-Fades.pdf)
- [UCLA Civil Rights Project, North Carolina report](https://civilrightsproject.ucla.edu/press-releases/new-crp-report-shows-north-carolina-schools-losing-hard-earned-progress-on-integration/)
- [WBRZ on the DOJ dismissing 57 desegregation cases](https://www.wbrz.com/news/department-of-justice-dismisses-school-desegregation-cases)
- NCES CCD via the warehouse table edu.ccd_districts, 2024
