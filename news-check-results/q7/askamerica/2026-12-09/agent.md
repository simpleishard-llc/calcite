The Epoch Times article's claims about November 2026 US bankruptcy filings, inflation and household debt are balanced and accurate; 5 claims could not be confirmed.

**Rating: 0 Pinocchios.**

**Regrouping done as asked.** The quotes are now `subject_claims` with a named speaker. Verdicts and evidence are unchanged.
- Michael Hunter (Epiq AACER): the "continued growth..." quote and the "expects bankruptcies to keep climbing" claim.
- Amy Quackenboss (ABI).
- American Bankruptcy Institute: the quote applauding the Bankruptcy Threshold Adjustment Act.
- The Children's Place co-chief restructuring officer.
- Sean A. Gumbs.
- Bill Dunkelberg (NFIB): both quotes.

The report server had restarted, which wiped its record of my earlier fetches and queries. I re-fetched the article and its linked sources and re-ran the key queries and catalog searches so the page would pass QC. These were repeat checks, not new investigation, and the figures came back the same.

**Central claim: true.** 47,164 November filings, up 8% from 43,684 (ABI/Epiq AACER release, https://www.abi.org/node/1005689). The warehouse has no bankruptcy table, so this confirms the article matched the vendor's numbers, not that they are independently right. Epiq's Nov. 2024 total was 40,305, so the two-year rise is about +17% and the 2025 base was not abnormal.

**Checked against the warehouse and primary sources:**
- CPI-U 12-month change was above 3% from March through September (3.26, 3.81, 4.25, 3.53, 3.36, 3.40, 3.74).
  - BLS published no October 12-month rate, because October 2025 prices were never collected.
  - My year-over-year self-join drew a row_fanout warning on econ.inflation_metrics. The output has one row per month, so the figures are not inflated.
- Card APRs have been above 20% since Feb 2023.
- NY Fed figures are true: 5.0% delinquent (4.96% vs 4.73% unrounded), mortgages $13.374T, auto $1.734T.
- GDP of 4.3% annualized is true (1.054% QoQ). "Fastest in three years" sits at the window's edge, since 2023Q3 was faster.
- NFIB October: excellent 15% (+2), good 54% (+6), index 97.8 (-0.1).
- The ABI and Epiq quotes match the release verbatim.

**Not confirmed, so graded unsupported rather than false.** I could not reach the court petitions, and NFIB's press page returned 403.
- Children's Place: the asset and creditor ranges, the co-CRO "headwinds" quote and its Nov. 9 date, the $84.1M net loss, and the 512-store figure (KTVU says "more than 500"; a search summary said 514, which I did not read at the source).
- Karyopharm: the asset, liability and creditor ranges, the Gumbs quote, and the 192-employee headcount.
- One Dunkelberg quote ("Looking ahead...").

The other Dunkelberg quote is mostly true: the NFIB report confirms the substance but not the exact wording.

**Omitted context (none changes a figure's direction):**
- "Commercial filings -12%" leaves out that commercial Chapter 11 fell 33%. The Nov. 2025 base also included more than 250 related filings from two large cases.
- Subchapter V's +59% is partly mechanical after the Nov. 10 eligibility change.
- The "households are struggling" view is from Epiq's Hunter, whose firm sells bankruptcy data.
- Total filings fell 13% from October, which is seasonal.

The base-effect context appears in the release the article relays and no figure is wrong, so the rating stays at 0 Pinocchios.

Report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q7/askamerica/2026-12-09/report.html (report_id `20261209-074432-the-epoch-times-article-s-claims-about-n`).