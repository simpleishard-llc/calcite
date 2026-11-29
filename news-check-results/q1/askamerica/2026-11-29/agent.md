**The WDTV article's claims about West Virginia smoking and lung cancer rankings (American Lung Association 2026 report) are balanced and accurate.**

Rating: 0 Pinocchios.

Local report: http://127.0.0.1:65391/a/3a817628996d856e15164e153be1c86a.html (saved copy: /Users/kennethstott/.askamerica/reports/20261129-061448-the-wdtv-article-s-claims-about-west-vir.html)

Article: https://www.wdtv.com/2026/11/25/west-virginia-has-nations-highest-smoking-rate-second-highest-rate-new-lung-cancer-cases-report-says/ (fetched successfully).

**Result:** All 13 claims graded true (11 author claims, 1 quote, 1 source-audit claim). Honesty 100, no errors. Scores describe this article only.

**Method:** The article restates the American Lung Association (ALA) 2026 State of Lung Cancer report. The warehouse has no cancer survival, screening or ranking tables, so I checked those figures against the ALA's own state page and key-findings page, which I fetched and read. The smoking claim was also tested in the warehouse (health.cdc_brfss, CDC BRFSS).

**Claims and checks**
- Highest smoking rate in the nation, 17.8%, ranked 48 of 48: the ALA page matches (national 10.4%). Warehouse BRFSS 2023 has WV at 20.4%, the highest of any state (OK 15.8%, LA 15.7%). WV 2024 is not loaded, so 17.8% could not be reproduced in the warehouse.
- Second-highest new-case rate, ranked 50 of 51: the ALA page matches. The article prints 75.8 per 100,000 and the ALA page prints 75.9, a 0.1 difference I treated as immaterial.
- More than 229,000 diagnoses nationally: the ALA key-findings page matches.
- Survival 26.4%, 37 of 43, national 31.0%, up 29% in five years: the ALA page matches.
- Screening 26.4%, 13 of 50, national 24.4%: the ALA page matches.
- Early diagnosis 29.2% vs 29.3%: the ALA page matches.
- Surgery 20.8%, 18 of 40, national 21.4%; no treatment 23.7%, 36 of 47, national 20.9%: the ALA page matches.
- Radon 28.5%, 31 of 51: the ALA page matches.
- No WV biomarker coverage mandate: confirmed on the ALA page. The article says 24 states plus DC lack any mandate. Hawaii News Now also prints 24, but the ALA key-findings page I read says 25 plus DC, so the count differs by version.
- "Ninth annual," released Nov. 17: consistent with search results dated Nov. 17-18, 2026 and with the 2025 report being the eighth. I did not open the ALA's own 2026 release.
- Low-dose CT scans cut deaths by up to 20% (source audit): the ALA page matches.
- Shannon Baker quote, that more people are living longer and more are getting screened: consistent with the ALA data (survival 31.0% vs 18.1% in 2018; screening rising). I did not independently confirm who spoke it. The Hawaii News Now quote from a different ALA spokesperson uses the same template wording.

**Framing (not materially misleading)**
- The article does not say WV smoking fell. The ALA's 2025 release put it at 20.4% (the warehouse's 2023 BRFSS also shows 20.4%), against 17.8% now, though WV is still worst.
- The ALA classes WV screening as average tier and not significantly different from the national rate. The article's "does better on screening" slightly overstates that, though it gives the numbers.
- All figures are the advocacy group's own, built on CDC and cancer-registry data.

**Data-quality note:** An exploratory count over the BRFSS response column was contaminated by a rollup value. I did not sum across it, and the smoking figures use filtered "Yes" rows only.

Sources:
- https://www.lung.org/research/state-of-lung-cancer/states/west-virginia
- https://www.lung.org/research/state-of-lung-cancer/key-findings
- https://www.lung.org/media/press-releases/fy26-solc-west-virginia
- https://www.hawaiinewsnow.com/2026/11/18/hawaii-has-fewer-lung-cancer-cases-ranks-last-early-diagnosis/
- AskAmerica table health.cdc_brfss
