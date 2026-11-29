**The Smart Cities Dive article's claims about the NLC City Fiscal Conditions 2026 report, city revenues and finance-officer optimism are accurate; 1 claim could not be confirmed.**

**Rating: 0 Pinocchios.** This is the engine's score from the graded claims. One framing issue is flagged below.

Article: https://www.smartcitiesdive.com/news/city-budgets-under-pressure-revenue-growth-slows-nlc/875469/ (fetched in full). Report page and press release: https://www.nlc.org/resource/city-fiscal-conditions-2026/ and https://www.nlc.org/post/2026/11/20/national-league-of-cities-releases-2026-city-fiscal-conditions

**Method.** I searched the warehouse first. It holds no NLC survey data and no municipal general-fund revenue series. Its only relevant table was econ.fred_indicators, for the labor-market attribution. The NLC landing page does not expose the report link in my fetch. I found the public 36-page PDF by URL pattern and read it: https://www.nlc.org/wp-content/uploads/2026/11/2026-City-Fiscal-Conditions-Report-web.pdf. I also read NLC's 2025 report PDF as an independent source for the prior-year figures.

**Claims checked against the report PDF (all true)**
- **Revenue decline.** Central claim: general fund revenue is expected to fall 2.8% in constant dollars for FY2026. Report p.7 and Appendix Fig. 1 give -2.8 for 2026 (Estimate).
- **Sales and property tax.** Sales tax is expected to fall 5.9% and property tax to stay flat. Report p.13 and Appendix Fig. 2 give -5.9 and +0.1 (Estimate).
- **Income tax.** Income tax receipts fell 8.8%. Report p.12 and Appendix Fig. 2 give -8.8 (Estimate). The article words it as a completed fact, but NLC labels 2026 an estimate.
- **Fiscal optimism.** 47% say they are better able to meet needs in FY2026, down five points from the previous year and from 64% in FY2024. The appendix shows 64, 52 and 47. NLC's 2025 PDF independently gives 64% and 52%.
- **FY2027 outlook.** 61% expect to be less able to meet needs. Report p.20 says "a 61-percent majority."
- **Aid declines.** "Nearly a third" of respondents reported lower state and federal aid. Report p.7 says this.
- **Report framing.** "Sustainable stabilization" and "top-line revenue growth has normalized" appear on p.4. The release was Friday, Nov. 20, 2026 in Nashville.
- **Own-source revenue options.** The list of user fees, segmented pricing for fines and fees, urban wealth funds and modernized licenses appears on p.24.
- **Mayor-elect.** Matt Orlando is Chandler's mayor-elect, with 58.46% in the July 21, 2026 primary (City of Chandler results).

**Quotes from speakers**
- **Kaab Omeyr on sales tax.** He said sales taxes are "marginally higher than before the 2020 COVID recession." Compounding NLC's real sales-tax changes from end-2019 gives an index of about 103.3, or +3%. True.
- **Kaab Omeyr on property tax.** He said property taxes "were so high during the 2022 to 2024 period." The report's real property revenue change was -2.9% in 2022, then +5.1% and +4.0%. Partially false for 2022, though it holds by 2024.

**Not confirmed**
- **Labor-market cause.** The article says the income tax drop was "driven largely by a cooling labor market and decelerating wage growth." That is NLC's own attribution (p.12). Warehouse BLS unemployment fell from 4.5% in Nov 2025 to 4.1% in Oct 2026, so the national rate does not show cooling. I did not test wage growth. Graded unsupported.

**Flag: public-safety share.** The article says public safety was "about half of general fund expenditures," repeating the report's p.5 narrative. The report's own Figure 3 and Appendix table show 43% (2024), 40% (2025) and 40% (2026). The 2025 report showed 54%, 57% and 60%. The article relays NLC accurately, but NLC's narrative overstates its own data, and the article does not note the drop. Graded mostly true.

**Other context.** All 2026 revenue figures are NLC estimates from budget documents, adjusted to 2017 dollars, and the article mostly says "expected." The report's survey sample is about 256 respondents. The warehouse could not independently confirm any of the municipal revenue figures.

Local report page (works only while the engine process runs): http://127.0.0.1:52375/a/79ebb1678ae0b8e602a6bccc335fcd1e.html. Saved copy: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q8/askamerica/2026-11-29/report.html

**Sources**
- [NLC City Fiscal Conditions 2026 PDF](https://www.nlc.org/wp-content/uploads/2026/11/2026-City-Fiscal-Conditions-Report-web.pdf)
- [NLC City Fiscal Conditions 2025 PDF](https://www.nlc.org/wp-content/uploads/2025/11/2025-City-Fiscal-Conditions-ReportwebA.pdf)
- [NLC press release, Nov. 20, 2026](https://www.nlc.org/post/2026/11/20/national-league-of-cities-releases-2026-city-fiscal-conditions)
- [NLC resource page](https://www.nlc.org/resource/city-fiscal-conditions-2026/)
- [City of Chandler election results](https://www.chandleraz.gov/news-center/city-chandler-final-primary-election-results)
- Warehouse table econ.fred_indicators (UNRATE)
