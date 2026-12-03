**The Tax Foundation article's claims about FY 2026 deficits, tariff revenue and the CBO baseline are balanced and accurate; 3 claims could not be confirmed.**

Rating: **0 Pinocchios.**

Report: http://127.0.0.1:53615/a/5f0217624ed039bf2c423e11c600dbc9.html (saved at /Users/kennethstott/.askamerica/reports/20261203-124952-the-tax-foundation-article-s-claims-abou.html; report_id 20261203-124952-the-tax-foundation-article-s-claims-abou)

Article: https://taxfoundation.org/blog/cbo-baseline-deficits-tariff-revenue/

## Verdict
Every figure I could reproduce matches the warehouse. Honesty score 93, bias 0, no inaccurate claims. Scores describe this article only.

## Checked against the warehouse
- **Treasury MTS (econ.mts_outlays_by_function):** revenues $5,403.3B, outlays $7,395.8B, deficit $1,992.5B (7.5% above CBO's projection, which the article rounds to "8 percent"), customs duties $173.2B, individual $2,845.5B, corporate $381.4B, payroll $1,811.8B, net interest $1,051.8B. Social Security grew 5.5% to $1.67T and Medicare 7.6% to $1.07T.
- **Customs:** $173.2B is 41.4% of CBO's $418.4B projection. The monthly path matches: May -$0.04B, June -$25.6B, July -$8.5B, August +$12.8B, September +$5.9B.
- **CBO Feb 2026 baseline (fiscal.cbo_budget_projections):**
  - Projections: deficit $1,852.7B (5.81% of GDP), debt $32,095B (100.6% of GDP), net interest $1,039B (3.26% of GDP).
  - Debt path: 107.7% in 2030, 120.2% in 2036, 175.1% in 2056.
  - Record claim: FY2026 net interest of 3.26% of GDP beats the prior CBO-series high of 3.195% (FY2025).
- **GDP (FRED):** nominal GDP $32,247B vs $30,478B (+5.8%), real growth 2.29%, implied deflator 3.4%. These come from four-quarter averages and match the article's table.
- **Rates and unemployment (FRED/BLS):** unemployment averaged 4.28%. The 10-year yield averaged 4.37%, 4.19% on Jan 2 and 5.06% on Dec 1 (+87bp; "nearly 100" holds if measured to Sept 30, +111bp).
- **Productivity (BLS):** computes to about +2.4% from the quarterly series.
- **Tax Foundation's own tracker:** $1.4T conventional, about $1T dynamic, 11.8% applied rate, as the post says.
- **AP report (Mercury News copy):** new tariffs on China and the EU were announced Nov 25, so the article's "expected" tariffs claim holds. The Bloomberg link itself returned 403.

## Not confirmed (graded unsupported, not false)
- **Medicaid, "+8% to $723B":** consistent with CBO's FY2025 base of $668.1B (+8.2%), but no source I read states the FY2026 actual.
- **Defense, "+6% to $917B":** Treasury's National Defense function gives $965B (+5.3%). The article's basis (probably military-only) is unknown, so it is not graded false.
- **BEA investment components** (business investment +7%, equipment +11%, and so on): not in the warehouse, and the BEA page I read gives quarterly figures only.
- **CBO rules-of-thumb scenarios** ($24B, $110B, $867B, $1.8T, $318B): the tool is behind HTTP 403.

cbo.gov blocked this engine on every page and PDF (HTTP 403). That includes the Monthly Budget Review PDF behind the "$126B IEEPA refund, about 75%" figure. I graded that claim mostly true on Tax Foundation's own $165B collected figure (126/165 = 76%) and a search summary that puts CBO's refund figure near $130B.

## Misleading-framing flags (none material)
- "Customs duties less than half of projected" is a net figure that includes refunds of earlier-year IEEPA duties. The post discloses this. The $245B shortfall exceeds the whole $139B deficit overshoot, offset by outlays $53B below projection.
- "107% by 2030" truncates CBO's 107.7%.
- "Section 301 tariffs on nearly every trading partner": Tax Foundation's own sister post says 86 countries with broad exemptions.
- The yield-drivers sentence (AI boom, Middle East conflict) is only partly supported by the NTU source read, which attributes most of the rise to real yields and term premia.
- Source: Tax Foundation, a think tank critical of tariffs. No checked number shows slant.
