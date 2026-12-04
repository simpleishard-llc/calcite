> **Recovered, not delivered.** The engine refused `deliver_report` because `preview_report` QC could not pass: three chart-image URLs linked from the article contain a literal space, and `web_fetch` rejects them ("Illegal character in path"). Filed as govdata-ops #1937. No report.html, claims.json or dashboard.png exists for this run. The text below is the subagent's final message (agent a5311d401d13b9b7d), copied by the orchestrator without edits to its findings.

# Fact-check: Breitbart, "Analysis: Immigrant Households Receive Over $260 Billion in Welfare Annually" (2026-12-02)

**Rating: 2 Pinocchios.** The numbers are relayed faithfully from the Center for Immigration Studies (CIS). The framing is the problem.

| Claim | Grade | Basis |
|---|---|---|
| Central: immigrant-headed households got more than $260B in welfare in 2024 | True as a relay, not independently confirmed | CIS reports $264.2B (legal $216.3B plus illegal $47.9B), per the Townhall and Center Square quotes. cis.org returned 403, and the warehouse has no table of welfare by nativity from the Survey of Income and Program Participation (SIPP). |
| About $13,500 vs $7,649 per household, 76% more | True | CIS gives $13,435 vs $7,649, which is +75.7%. |
| Legal households $13,779 vs illegal $12,076 | True | Matches the CIS quote. |
| Bulk goes to legal-immigrant-headed households | True | $216.3B of $264.2B is 82%. That group includes naturalized citizens. |
| 53% of immigrant households vs 37% of native households on welfare | True | Matches the CIS figures as Breitbart relayed them in February 2026. |
| 61% of illegal-alien-headed households on welfare, with the program breakdown | True as a relay | Identical to Breitbart's February 5 2026 relay of CIS. Illegal status in survey data is imputed. |
| Foreign-born population exceeds 50 million | True | Warehouse `census.acs1_nativity`: 50.23M (2024) and 50.41M (2025). |
| Crackdown "nearly two years" | True | About 23 months since January 2025. The foreign-born count rose only 174k from 2024 to 2025. |
| Illegal population "11 to 22 million" | Unsupported | Pew says 14M for 2023, and a DHS estimate was about 11M for 2022. I found nothing giving 22M. |
| Over a million green cards a year | Unsupported (plausible) | I read no source for this, and the warehouse has no table for it. |

**Materially misleading even though the figures check:**
- It is a CIS advocacy analysis of SIPP, not a Census Bureau finding. The article says "a new analysis of Census Bureau data."
- The unit is households headed by immigrants, not immigrants. That includes naturalized citizens, at about $12,087 per household in CIS's own split. It also includes benefits collected for US-born children, which CIS says drive the illegal-household cost.
- "Welfare" includes Medicaid with an imputed cost. CIS says Medicaid explains most of the gap with natives.
- There is no per-person or household-size comparison, no taxes paid, and no counter-evidence such as Cato's work.
- The headline says "annually," but the figure is one survey year, 2024.

Sources: warehouse `census.acs1_nativity`; [Townhall](https://townhall.com/news/amy-curtis/2026/12/04/immigrant-households-get-billions-in-benefits-n2687493); [Center Square via Yahoo](https://www.yahoo.com/news/us/articles/study-immigrant-households-average-13k-212400786.html?bcmt=1); [Breitbart, Feb 5 2026](https://www.breitbart.com/politics/2026/02/05/analysis-more-than-half-of-immigrant-households-on-welfare-far-surpassing-american-households/); [Pew](https://www.pewresearch.org/race-and-ethnicity/2025/08/21/u-s-unauthorized-immigrant-population-reached-a-record-14-million-in-2023/). The CIS report page and the CIS foreign-born page both returned HTTP 403.
