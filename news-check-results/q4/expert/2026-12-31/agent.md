# Verdict: Two Pinocchios. The first chart's "first ever" is false: gas beat renewables in March 2026

Piece: https://www.canarymedia.com/articles/clean-energy/10-charts-us-energy-transition (Canary Media, 30 Dec 2026). Checked 31 Dec 2026.
Board: `agent-dashboard.png`. Full 43-claim table and all sources: `agent-report.html`.

## Summary of findings
Most chart figures hold up, but both opening milestones are wrong on current data. **Renewables did not beat natural gas in March 2026** (34.2% vs 35.7% of generation). **Solar first passed coal in April, not May** (12.0% vs 11.7%).

- Both charts used early estimates that EIA and Ember later revised. They were defensible when first published; repeating them uncorrected on 30 December is not.
- **Overstated:** ">90% of additions in recent years" (true from 2024 only); "solar is cheapest" (roughly tied with onshore wind); federal heat pump incentives "died" (the tax credit did; rebates remain).
- **Materially misleading:** rooftop solar fared "much the same" as EVs; the battery 97% and shark comparison; capacity labelled "production"; a heat pump record that looks unlikely in units.
- **Quotes:** the roundup has no direct quotes. Quotes in the ten linked chart articles were outside this check.
- **Rating sensitivity:** about One Pinocchio if each chart is judged on what was known when it first ran; Three if judged on the lead milestone alone.
- **Limits:** the BNEF report is paywalled. EIA blocked direct download of the 860M workbooks, so the Catalyst PUDL copy was used. Some figures come from secondary reports or search excerpts (marked below). 2026 data are preliminary.

## Step 1: Renewables versus gas
**Answer:**
- "Renewables generated more than gas plants in March": **FALSE**.
- "First time ever over a month": **FALSE**. It did not happen in Jan-Sep 2026, and it had happened before (141 months in 1973-1999, latest Feb 1999; pre-1989 data are utilities only).
- "Gas is typically the largest source": TRUE (40.1% in 2025).
- "March demand is below winter highs and renewables do well": TRUE.

**Key Values:** March 2026: renewables 122.7 TWh (34.2%), gas 128.0 TWh (35.7%). Utility-scale only: 113.8 vs 128.0. Ember current file: 34.0% vs 35.6%. Canary chart: 35.0% vs 34.4%. Feb 1999: 12.6% vs 10.7%.
**Sources:** [EIA Electric Power Monthly T1.1](https://www.eia.gov/electricity/monthly/epm_table_grapher.php?t=epmt_1_01); [EIA Monthly Energy Review T7.2a](https://www.eia.gov/totalenergy/data/browser/csv.php?tbl=T07.02A); [small-scale solar T10.6](https://www.eia.gov/totalenergy/data/browser/csv.php?tbl=T10.06); [Ember monthly file](https://files.ember-energy.org/public-downloads/generation/outputs/release_us_subnational_generation_monthly.csv); [chart article](https://www.canarymedia.com/articles/clean-energy/renewables-beat-natural-gas-us-grid-march-2026)
**Confidence:** High. Two EIA tables and Ember agree.

## Step 2: Solar versus coal
**Answer:**
- "In May solar panels alone beat coal": TRUE, only with estimated rooftop output.
- "May was the first month": **FALSE**, April was first. This was publicly reported on 26 June.
- "Solar is the cheapest": OVERSTATED.
- "Fastest to build": MOSTLY TRUE (industry-group figure).
- "Coal is dying": SUPPORTED as forecast/opinion, but it omits the 2025 rise.

**Key Values:** April 2026: solar 40.7 TWh (31.0 utility + 9.8 small), coal 39.7. May: 47.0 vs 45.0 (utility solar only 36.4). Lazard 2026: solar $40-98/MWh, onshore wind $37-99. Development time: solar 1.4 years, batteries 1.7, wind 1.75. Coal share 49.6% (2005), 14.7% (Jan-Sep 2026); 652 TWh (2024) to 737 (2025, Ember).
**Sources:** EIA EPM and Ember (above); [CleanTechnica](https://cleantechnica.com/2026/06/26/solar-wind-each-produced-more-electricity-than-coal-in-usa-in-april/); [Ember, 10 Jun 2026](https://ember-energy.org/latest-updates/solar-overtakes-coal-in-us-electricity-for-the-first-month-on-record/); [Lazard LCOE+](https://www.lazard.com/media/kcfconhf/lazards-lcoeplus_vf.pdf); [SEIA Speed to Deploy](https://seia.org/research-resources/speed-to-deploy/) (search excerpt)
**Confidence:** High on April/May; medium on cost and build speed.

## Step 3: Battery fires
**Answer:**
- "Grid battery fires are extremely rare": MOSTLY TRUE.
- "Getting less common": TRUE per GWh, not in raw count. The credit to standards is not tested.
- "Less frequent than shark attacks": TRUE as a count, but not a comparison of risk.
- "Batteries are surging": TRUE.

**Key Values:** rate 1.59 to 0.044 failures per GWh, 2016-2025 (-97%; EPRI's US figure is also -97%). Incidents: 1 (2016), 3 (2019), 8, 7, 9, 7 (2022-2025), back-calculated from chart rates. Cumulative 0.63 to 158 GWh. 25 unprovoked US shark bites in 2025.
**Sources:** [EPRI 3002034920](https://restservice.epri.com/publicdownload/000000003002034920/0/Product); [ISAF 2025](https://www.floridamuseum.ufl.edu/shark-attacks/yearly-worldwide-summary/); [chart article](https://www.canarymedia.com/articles/batteries/us-grid-batteries-fire-risk)
**Confidence:** Medium. One database, a lower bound.

## Step 4: New power plants
**Answer:**
- "Wind, solar, batteries are the vast majority": TRUE.
- "More than 90% in recent years": **OVERSTATED**.
- "2026 is set to be the same": TRUE for H1.
- State chart, SunZia and June start: MOSTLY TRUE.

**Key Values:** H1 2026: 29.9 GW gross; 90.2% from the three; solar + batteries 68.7%. Full years: 2020 77.7%, 2021 80.5%, 2022 77.3%, 2023 75.0%, 2024 92.8%, 2025 90.6%. Texas 6.9, New Mexico 4.2, Arizona 3.4 GW. New Mexico wind 3,650.2 MW. EIA expected June; 860M records May. Texas batteries: chart 3,115 MW, current 3,415.
**Sources:** [EIA-860M via PUDL](https://s3.us-west-2.amazonaws.com/pudl.catalyst.coop/nightly/core_eia860m__changelog_generators.parquet); [EIA on SunZia](https://www.eia.gov/todayinenergy/detail.php?id=67766); [chart article](https://www.canarymedia.com/articles/clean-energy/solar-storage-dominate-us-power-construction)
**Confidence:** High. Unit-level data.

## Step 5: Transmission
**Answer:**
- "Struggled to build over the past decade": TRUE.
- "Much more line needed to reach remote wind and solar": SUPPORTED (general judgement).
- "Permitting law signed in December": TRUE.
- "Could cut build time by years": SUPPORTED as a projection (NRDC). The roundup omits that the law also eases fossil projects.

**Key Values:** 345+ kV miles: 3,999.5 (2013), 435 (2025). Five-year averages about 1,900, 800, 400 miles a year. Signed 3 Dec 2026.
**Sources:** [Grid Strategies](https://gridstrategiesllc.com/wp-content/uploads/GS_US-Trails-the-World-in-High-Capacity-Transmission-Construction-1.pdf); [S&P Global](https://www.spglobal.com/energy/en/news-research/latest-news/metals/120326-trump-signs-bipartisan-permitting-reform-bill-into-law); [chart article](https://www.canarymedia.com/articles/transmission/us-bad-building-power-lines-permitting-reforms-baaja)
**Confidence:** High on mileage and signing; the law's effect is unknown.

## Step 6: Gas boom
**Answer:**
- "Clean energy dominates the pipeline": TRUE for near-term additions.
- "Huge jump in proposed gas": TRUE.
- "Not all will be built": TRUE.

**Key Values:** 252 to 378 GW in development in six months (+50%); chart sums to 379 by rounding; 52 GW under construction; 189 GW tied to data centres.
**Sources:** [Global Energy Monitor, Aug 2026](https://globalenergymonitor.org/sites/default/files/2026-08/GEM%20U.S.%20gas%20plants%20and%20data%20centers%20Aug%202026.pdf)
**Confidence:** High that GEM reports it; the pipeline is speculative.

## Step 7: Solar supply chain
**Answer:**
- "Enough panel capacity to match 2025 deployment": TRUE for capacity, not output. The chart legend's "current operational production" is capacity.
- "Long way to go on polysilicon and wafers": TRUE.
- "Solar is the go-to new source": TRUE.

**Key Values:** GWdc: modules 65, cells 20 (41% of deployment), polysilicon 10 (22%), wafers 3 (5%); 2025 installs about 48. Solar 29.7 of 57.8 GW added in 2025 (860M).
**Sources:** [Clean Investment Monitor supply chains](https://www.cleaninvestmentmonitor.org/reports/us-clean-energy-supply-chains-2026)
**Confidence:** High.

## Step 8: Rooftop solar
**Answer:**
- "30% credit expired at year-end under the 2025 budget law": TRUE. Omits the separate business credit for leased systems.
- "Worst year since 2020": MOSTLY TRUE (forecast).
- "Analysts expect a rebound": TRUE.
- BNEF underlying series: **NOT CHECKABLE HERE** (paywalled).

**Key Values:** GWdc: 3.23 (2020), 4.51 (2021), 4.85 (2025), 4.1 forecast (2026). SEIA/Wood Mackenzie: -21% in 2026, about +6% a year 2027-2031.
**Sources:** [Bloomberg on BNEF](https://bloomberg.com/news/articles/2026-06-15/us-residential-solar-installations-set-to-stall-for-years) and Wood Mackenzie's opinion piece on why 2026 looks flat (search excerpts; link in `agent-report.html`); [chart article](https://www.canarymedia.com/articles/solar/rooftop-solar-tough-few-years-us)
**Confidence:** Medium.

## Step 9: Electric vehicles
**Answer:**
- "Federal EV incentives ended in autumn 2025": TRUE.
- "Results much the same as rooftop solar": **MISLEADING**. Canary's own chart article says rooftop and battery investment did not drop as dramatically.
- "Consumer EV spending tanked": TRUE.
- "Sales slowly recovering": TRUE for units.
- "Iran war sent gasoline prices soaring": TRUE for prices; the effect on EVs is plausible, not isolated.

**Key Values:** Year on year, Q1 2026: EVs -23%, distributed solar + storage -6%. Q3: -42% vs +12%. Spending $31.2bn (Q3 2025), $18.0bn (Q1 2026), about $17bn (Q3 2026, down 3% on Q2; vintages differ). Units 247,226 (Q2), 262,649 (Q3, -39.5% year on year). Gasoline $2.91 (Feb), $4.48 (May), $3.37 (Dec). Rooftop solar installations alone are forecast down 15-21%.
**Sources:** [CIM Q3 2026](https://www.cleaninvestmentmonitor.org/reports/us-q3-2026-update); [chart article](https://www.canarymedia.com/articles/electric-vehicles/the-tax-credit-cliff-has-hit-ev-sales-hard); [Cox Q3](https://www.coxautoinc.com/insights/q3-2026-ev-sales-report-commentary/); [Cox Q2](https://www.coxautoinc.com/insights/q2-2026-ev-sales-report-commentary/) (search excerpt); [FRED GASREGW](https://fred.stlouisfed.org/graph/fredgraph.csv?id=GASREGW)
**Confidence:** High on spending and sales; low on causal attribution.

## Step 10: Heat pumps
**Answer:**
- "Federal incentives died at end of 2025": **OVERSTATED**. Home Energy Rebates remain (up to $8,000, income-limited, uneven by state).
- "Shipments stayed strong in H1": TRUE.
- "BDC predicted matching or exceeding the best year": ACCURATELY ATTRIBUTED, but unlikely in units.
- Why heat pumps held up: HEDGED OPINION, not tested.

**Key Values:** H1: 2.16m vs 2.08m (+3.8%); Jan-Oct 3.45m (+6.9%). Annual: 2022 4.33m, 2023 3.62m, 2024 4.12m, 2025 3.64m. **2026 ESTIMATE 3.87-3.99m** (Jan-Oct plus Nov-Dec at 1.0-1.3 times 2025). Matching 2022 needs 0.88m in two months. BDC may mean market share (58% in H1, tying its best). Shipments are not installations.
**Sources:** [BDC Momentum Q3](https://buildingdecarb.org/momentum-q3-2026); [AHRI via Refindustry](https://refindustry.com/news/us-air-conditioner-and-heat-pump-shipments-rise-18-1-in-october-2026/); [AHRI Dec 2022](https://www.ahrinet.org/system/files/2023-06/December2022StatisticalRelease.pdf) (search excerpt); [DOE rebates](https://www.energy.gov/home-energy-rebates); [S&P Global on rebate delays](https://www.spglobal.com/market-intelligence/en/news-insights/articles/2026/10/doe-energy-efficiency-rebates-delayed-as-winter-heating-season-begins-106906796) (search excerpt); [chart article](https://www.canarymedia.com/articles/heat-pumps/federal-tax-credits-shipment-data-2026)
**Confidence:** Medium. Partly secondary data; 2026 total is estimated.

## Step 11: Framing
**Answer:** "Utility-scale renewables are soaring", "EVs faceplanted after Republicans killed incentives" (timing; pulled-forward purchases and a weak car market also contributed) and "10 charts from the past year": all TRUE.
**Key Values:** H1 2026 additions: solar 11.5 GW, wind 6.4 GW.
**Sources:** EIA-860M, Cox and the chart articles above.
**Confidence:** High.

## Also worth noting
Several charts were months old at publication (heat pumps through July, EV spending through Q1) although newer data existed.
