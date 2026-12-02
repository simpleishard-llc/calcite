**The WBNG article's claims about New York health insurance premiums, employee contributions and marketplace costs are somewhat biased and mostly accurate; 2 claims could not be confirmed.**

**Rating: 1 Pinocchio.** Honesty 85 (mostly honest), bias 33 (somewhat biased). These scores describe this article only.

Article: https://www.wbng.com/2026/12/01/new-york-health-insurance-premiums-highest-nation-single-coverage-comptroller-report-finds/
Local report: http://127.0.0.1:64465/a/f7b810f99c824a4f6e5c5298cba339f5.html (report_id 20261202-070152-the-wbng-article-s-claims-about-new-york)

## Data sources
The warehouse table health.meps_ic_employer_coverage covers survey years 2008-2020 only, so the 2025 figures were checked against AHRQ's own 2025 MEPS-IC state tables (Tables X.C and X.D). The warehouse had no Northeast CPI series.

## Central claim (true)
New York's 2025 single-coverage premium is the highest in the nation: $10,913, against Alaska $10,630, Massachusetts $10,436 and a US average of $9,025. Family premium of $29,752 is second, behind Alaska ($30,132). Check: $7,075 employee + $22,677 employer = $29,752.

## Main error (false): "the third-highest amount in the nation"
New York's family employee contribution of $7,075 is correct, but the rank is not. Ranking all 50 states plus DC on AHRQ Table X.D.1, 22 jurisdictions are higher (Oregon $9,374, Virginia $8,692, Arizona $8,493, South Carolina $8,269, Kansas and Washington $8,222, Maine $7,079, and others). NY is 23rd of 51. It is also below the US average of $7,314, which the Comptroller's own chart shows. The article repeats the Comptroller's error.

## Other claims
- True: premium levels and national averages ($10,913 / $29,752 vs $9,025 / $26,281).
- True: 2016-25 premium growth. NY single +65.0% ($6,614 to $10,913), NY family +53.6% ($19,375 to $29,752); US +47.9% single, +48.4% family.
- True: employee contribution growth. NY +64.4% single, +51.2% family; US +37.1% single, +47.6% family.
- Mostly true: "17% above national". Single is 20.9% above and family 13.2% above; the article does not say 17% is a blend.
- True: KFF lowest-cost Bronze premium. KFF's state table gives $610 a month, or $7,320 a year, for 2026 and $403, or $4,836, for 2018. That is +51.4%.
- Mostly true: "41% higher than the national average" for Bronze, Silver and Gold. The Comptroller says "on average", and the article drops that. KFF 2026 gaps are Bronze +34%, Silver +29%, Gold +72%.
- True: QHP enrollment fell 5%, from 221,534 to 210,704 (Comptroller report p.10 table, state DOH data).
- True: $1,248 and 19.5% rise to an estimated $7,632. The arithmetic checks, and the figure is a published estimate.
- Unsupported: median earnings +39% and Northeast inflation +26%. Only the Comptroller states them, and the warehouse lacks the BLS series.
- Unsupported: the net Essential Plan decline of "nearly 259,000". WAMC (June 30, 2026) reports about 450,000 losing eligibility on July 1, which is a gross figure, not the net decline. Only the Comptroller states the net number.
- Not graded: $9,744, 63% and 43%. These are state figures consistent with the report's tables, relayed accurately.

## Misleading framing
- The "third-highest" line implies New York workers pay among the highest family contributions. Employers carry the high family cost: employer family cost is $22,677 in NY against $18,967 in the US. Workers' share is below the national average.
- Single-coverage contributions are above the US ($2,231 vs $1,817) but family contributions are below, so a blended reading overstates the worker burden.
- MEPS-IC covers private-sector establishments only; the lead says "average health insurance premiums" generally.
- The article adds no independent checking of the Comptroller's figures; it relays them, including the false rank.
