The Inside Higher Ed article's claims about the fall 2020 college completion rate, sector gains and completion gaps are accurate.

**Rating: 0 Pinocchios.**

Article: https://www.insidehighered.com/news/student-success/academic-life/2026/12/09/college-completion-rate-increases-pandemic-era (read in full; fetch succeeded).

Local report page: http://127.0.0.1:57581/a/fd9754663f1f0c4043e4a9714193d4cf.html (report_id 20261210-071953-the-inside-higher-ed-article-s-claims-ab).

## How it was checked
- The warehouse has no table of National Student Clearinghouse (NSC) cohort completion. The edu schema holds only IPEDS and College Scorecard, so that source was used for the cohort figures.
- One claim, the fall 2020 enrollment drop, could be tested in the warehouse (edu.ipeds_fall_enrollment). First-time degree-seeking undergraduates fell from 3,015,364 in 2019 to 2,753,192 in 2020, a drop of 8.7%.
- I fetched and read the NSC report page, its Methodological Notes (8 pages) and the Data Appendix (tables NT1, NT2, NT4, NT13). I recomputed the shares from the appendix counts.
- I fetched all linked pages. The advertising link returned 404. The other links were unrelated Inside Higher Ed stories.

## Claim results
- **Central claim, 64.3% six-year completion for fall 2020, the highest of 12 cohorts.** True. NT1 gives 53.4 + 10.8 = 64.2 from the rounded shares, and every earlier cohort is lower (2019 is 61.4%).
- **Cohort of more than 2.1 million, with enrollment down about 10%.** Mostly true. NSC's own counts give 2.342M falling to 2.102M, or -10.2%. IPEDS, which covers a broader universe, shows -8.7%. "Enrollment" here means first-time entrants, not total enrollment.
- **Jump of about 3 points over the 2016-2019 cohorts (61.2% to 61.5%).** True. The rise is 2.8 to 3.1 points.
- **Eight-year rate of 65.3% for the fall 2018 cohort, 6.3 points above 2009.** True. NT1 gives 45.3 + 13.7 = 59.0 for 2009.
- **Public two-year gain of 5.0 points and public primarily-associate (PAB) gain of 4.8 points.** True. NT4 gives 44.3% to 49.3% for public two-year and 45.7% to 50.6% for PAB, which is +4.9 on the rounded shares. NSC states +4.8.
- **Dual enrollment, 73.2% vs 60.2% completing and 19.3% vs 30.3% stopped out.** True, as stated in the NSC report.
- **Full-time vs part-time, 70.2% / 22.4% / 7.4% and 38.4% / 47.1%.** True. The NT2 shares sum correctly.
- **Lowest vs highest neighborhood-income quintile, 52.8% vs 77.7%.** True within rounding (NT13 gives 52.9 and 77.8).
- **Age groups, 66.7% / 40.1% / 38.7%, with rates up in all three.** True as stated in the NSC report. I did not recompute the 2019 rates by age.
- **Holsapple: the income gap narrowed from "nearly 30" points 12 years ago to about 25.** Mostly true. The 2020 gap is 24.9 points. In 2010, the earliest cohort with quintile data, it was 28.1.
- **Holsapple: community colleges are "driving all of the improvement."** Mostly true, but "all" overstates it. From NT4 weights, within-sector gains at public two-year and PAB colleges account for about 1.7 of the 2.8-point national rise. Public four-year colleges (+1.0 point) add about 0.4. About 0.7 comes from a shift in the mix of entrants.
- **Holsapple's speculation about academic preparation and neighborhood income.** Not checkable. It is explicit conjecture from an interview, and I could not check the interview wording against a transcript.

## Misleading-framing check
Nothing material.
- The article states the key caveat itself, that the smaller pandemic cohort may have been more likely to finish anyway. NSC also says later cohorts will show whether the gain lasts.
- It omits that private nonprofit four-year completion was flat (75.0% to 74.8%), though it says gains came "across most types of institutions".
- The "all of the improvement" quote is the only overstatement, and it is attributed to the source rather than asserted by the author.

## Caveat on the warehouse query
edu.ipeds_fall_enrollment mixes rollup rows with their component rows in one label column. I used only the all-students first-time row (efalevel 4), so nothing is double counted. The table is loaded through 2023.

The report's scoring panel gives the author's claims 97 honesty. The Holsapple claims were scored on only two checkable items, so their score is not meaningful. Neither score covers anything beyond this article.

You can ask me to publish the report for a permanent shareable link.