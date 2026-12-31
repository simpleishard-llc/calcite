# Fact check: Texas drought report (Spectrum News, Dec. 29, 2026)

![board](agent-dashboard.png)

## Two Pinocchios: the drought figures mostly hold, but the burn-ban statement is false

Rating: **Two Pinocchios** (on the 0-4 scale). The article's main drought and rainfall figures are close to official data. Its statement that there are no burn bans in the exceptional-drought areas is **false**: as of Dec. 30, 2026, Franklin, Delta and Hopkins counties, all partly or wholly in exceptional (D4) drought, have burn bans.

- **Burn bans (false, and a safety matter):** Franklin County is 100% D4 and has had a ban since Nov. 17. Delta (11% D4, 100% D3 or worse) since Dec. 9. Hopkins (59% D4) since Aug. 26. The other 16 of 19 counties with any D4 show no ban.
- **"Roughly half of the state" (overstated):** 37.25% of Texas was in drought (D1-D4) on Dec. 22. It is 60.8% only if "abnormally dry" (D0) is counted, which is not drought.
- **Houston rain (correct for one gauge):** IAH had 44.26 in from Jan. 1 to Dec. 29, 7.35 in below the 51.61 in normal. Hobby airport was 13.43 in below, and the Harris County average was 10.4 in below (Jan-Nov). "7 inches" understates the shortfall at those other measures.
- **Northeast Texas (largely supported):** the 19 counties with any D4 had a median 2026 deficit of 14.0 in (Jan-Nov; range 9.2 to 18.6), against the quoted 12-16 in. Their 2025 full-year median was -0.4 in, so "just a few inches last year" makes last year sound drier than it was.
- **Trend (true):** drought area fell from 53.5% to 37.25% in a year while exceptional drought rose from 0.36% to 1.89%.
- **Water (mixed):** statewide reservoirs were 71.4% full (73.7% a year earlier), but Jim Chapman (Cooper) Lake in the D4 area fell from 73.2% to 52.7%. The article both says reservoirs are faring well and that drought is "depleting water systems", without saying where.
- **What would change the rating:** evidence that the three bans were lifted before publication on Dec. 29 would remove the main error and bring it to about One Pinocchio. The state layer I queried on Dec. 30 still shows all three.
- **Not checkable here:** the exact wording of Edwards's quotes (I did not review a recording), and the cause of the dry leaves and cracked soil seen in "some Houston metro areas".

## Claim-by-claim verdicts

| Claim or quote | Verdict | Evidence | Source |
|---|---|---|---|
| Drought is across Texas, from moderate to "exceptionally dry" | Mostly true; wrong term | D0-D4 all present on Dec 22. The categories are "abnormally dry" (D0) and "exceptional drought" (D4). "Exceptionally dry" blends them. | [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/) |
| Two days left in the year (published Dec 29) | True | Dec 30 and 31. | [Article checked: Spectrum News, Valencia Jones, Dec 29, 2026](https://spectrumlocalnews.com/nys/hudson-valley/news/2026/12/29/extreme-drought-conditions-grip-areas-across-texas) |
| IAH has just over 44 in of rain, about 7 in below normal | True | 44.26 in; departure -7.23 in through Dec 28 and -7.35 in through Dec 29. | [NWS Houston daily climate report for IAH, Dec 29, 2026](https://forecast.weather.gov/product.php?site=HGX&product=CLI&issuedby=IAH) |
| Dry leaves and cracked soil in Houston areas are not just from cold | Not checkable here | An observation about unnamed yards, with no measurement. | [Article checked: Spectrum News, Valencia Jones, Dec 29, 2026](https://spectrumlocalnews.com/nys/hudson-valley/news/2026/12/29/extreme-drought-conditions-grip-areas-across-texas) |
| "Houston itself is within a moderate drought" | True | Downtown and IAH fall in D1 on the Dec 22 map. | [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json) |
| "Eastern half of Harris County" in severe drought | Partly true; overstated | D2 covers 22.07% of the county and 43.5% of its eastern half (my split at the county centroid longitude). The rest of the east is mostly D1. | [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json) |
| Rainfall in Texas and Houston about 7.5 in below average | True for IAH only | Full-year normal 51.84 in minus 44.26 in = 7.58 in. It is not a statewide figure. Statewide Jan-Nov 2026 total was 24.4 in; I did not compute a statewide departure. | [NOAA Regional Climate Centers ACIS station data](https://data.rcc-acis.org/StnData) |
| No major impacts; watersheds and reservoirs faring pretty well | Mostly fair, too broad | 71.4% statewide storage. Cooper Lake 52.7%. Upshur County is under a state drought disaster declaration (secondary source). | [Texas Water Development Board, Water Data for Texas reservoirs](https://www.waterdatafortexas.org/reservoirs/statewide) |
| West and West-Central Texas faring well | True (approximate) | My boxes: far West 98% with no dryness; West-Central 33% none, 48% D0, 19% D1, no D2+. | [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json) |
| Moderate-to-severe drought in East Texas | True | My East box (east of 95.5 W, 30-32.5 N): 41% D1, 46% D2, 7% D3+. | [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json) |
| Extreme and exceptional drought east of Dallas, Red River to I-30/I-20 | True | About 85% of my northeast box is D3 or D4. | [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json) |
| Exceptional is the most severe category | True | D4 is the top of the scale. | [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/) |
| 12-16 in deficit in Northeast Texas, up from a few inches last year | Mostly true; prior year overstated | 2026 median -14.0 in; 2025 median -0.4 in (range -2.3 to +2.1). | [NCEI Climate at a Glance, county precipitation (example: Franklin County)](https://www.ncei.noaa.gov/access/monitoring/climate-at-a-glance/county/time-series) |
| Drought decreased since last year, yet exceptional areas expanded | True | D1+ 53.49% to 37.25%; D4 0.36% to 1.89% (Dec 30, 2025 to Dec 22, 2026). | [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/) |
| Drought affects roughly half of the state | Overstated | 37.25% in D1+. | [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/) |
| Depleting water systems | Partly supported | Some Northeast reservoirs are well down; statewide storage is only 2.3 points lower than a year ago. No water-system failure or restriction in the area turned up in my search, which was not exhaustive. | [Texas Water Development Board, Water Data for Texas reservoirs](https://www.waterdatafortexas.org/reservoirs/statewide) |
| Drier vegetation raises wildfire concern | Reasonable | 80 of 254 counties had burn bans on Dec 30. | [Texas A&M Forest Service county burn-ban layer](https://gis.tfs.tamu.edu/arcgis/rest/services/EOC/BurnBan/FeatureServer/0) |
| Droughts hit agriculture, and households may be asked to conserve | General statement; reasonable | No figure or specific event to test. | [Article checked: Spectrum News, Valencia Jones, Dec 29, 2026](https://spectrumlocalnews.com/nys/hudson-valley/news/2026/12/29/extreme-drought-conditions-grip-areas-across-texas) |
| Burn bans are in effect in some counties | True | 80 of 254. | [Texas A&M Forest Service county burn-ban layer](https://gis.tfs.tamu.edu/arcgis/rest/services/EOC/BurnBan/FeatureServer/0) |
| ...but not in the exceptional areas right now | False | Franklin, Delta and Hopkins have bans. | [Texas A&M Forest Service county burn-ban layer](https://gis.tfs.tamu.edu/arcgis/rest/services/EOC/BurnBan/FeatureServer/0) |
| Odds lean toward better rain chances for the rest of winter | True | CPC favors above-normal Jan-Mar precipitation: 33% probability class for Northeast Texas, 40% for Houston. This is a modest tilt, not a forecast of recovery. | [CPC seasonal precipitation outlook map service (JFM 2027)](https://mapservices.weather.noaa.gov/vector/rest/services/outlooks/cpc_sea_precip_outlk/MapServer) |

## 1. Statewide drought status and trend

**Answer:** The year-on-year claim is true. The "half the state" claim is too high.

**Key values:** D0+ 60.75%, D1+ 37.25%, D2+ 11.99%, D3+ 4.68%, D4 1.89% of land area (Dec 22, 2026). A year earlier (Dec 30, 2025): 79.96, 53.49, 23.11, 9.33, 0.36. The Dec 22 map was the latest available at publication.

**Sources:** [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/)

**Confidence:** High: official weekly statistics.

## 2. Houston rainfall and drought category

**Answer:** The IAH figures are accurate. They describe one gauge, and the "eastern half of Harris County" severe-drought description is generous.

**Key values:** IAH 44.26 in, normal 51.61 in, departure -7.35 in (Jan 1-Dec 29, 2026); 38.99 in in the same period of 2025. Hobby 41.92 in against 55.35 in. Harris County average -10.44 in (Jan-Nov 2026, n=1 county series) and -10.82 in (Jan-Nov 2025). Harris D2 area 22.07%.

**Sources:** [NWS Houston daily climate report for IAH, Dec 29, 2026](https://forecast.weather.gov/product.php?site=HGX&product=CLI&issuedby=IAH); [NOAA Regional Climate Centers ACIS station data](https://data.rcc-acis.org/StnData); [NCEI Climate at a Glance, county precipitation (example: Franklin County)](https://www.ncei.noaa.gov/access/monitoring/climate-at-a-glance/county/time-series); [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json)

**Confidence:** High for gauges; medium for the east/west split, which depends on where the county is divided.

## 3. Regional pattern and Northeast Texas deficit

**Answer:** The geography is right. The 12-16 in range covers the middle of the distribution: of 19 counties, 3 were below 12 in of deficit, 9 were between 12 and 16 in, and 7 above 16 in.

**Key values:** County departures, Jan-Nov 2026: median -14.0 in, mean -14.7 in, n=19. 2025 full year: median -0.4 in, n=19. December 2026 is not in the county series yet. Selecting only counties with D4 favours large deficits. A different window (for example, the last 12 months) could give a different "last year" figure; the article does not define it.

**Sources:** [NCEI Climate at a Glance, county precipitation (example: Franklin County)](https://www.ncei.noaa.gov/access/monitoring/climate-at-a-glance/county/time-series); [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/)

**Confidence:** Medium: county estimates are modeled from station data, and the broadcast may have used another product.

## 4. Water supply

**Answer:** Reservoirs are generally in fair shape, with clear local declines.

**Key values:** Statewide 71.4% (Dec 30, 2026) against 73.7% a year earlier. Cooper 52.7 (73.2), Lake Fork 76.1 (87.9), Tawakoni 83.7 (92.9), Bob Sandlin 84.8 (94.1), Lake O' the Pines 87.2 (100), Conroe 91.3 (95.0), Lake Houston 100 (98.1), all percent full.

**Sources:** [Texas Water Development Board, Water Data for Texas reservoirs](https://www.waterdatafortexas.org/reservoirs/statewide); [Gilmer Mirror, Dec 27, 2026 (secondary; Upshur disaster declaration)](https://www.gilmermirror.com/2026/12/27/upshur-county-mired-in-exceptional-drought-as-state-disaster-declaration-renewed/)

**Confidence:** High for levels; medium on impacts, since my search for local restrictions was limited.

## 5. Burn bans

**Answer:** The statement that there are none in the exceptional areas is false.

**Key values:** 19 counties have some D4; 3 of them have bans (Franklin since Nov 17, Delta since Dec 9, Hopkins since Aug 26). All three also appear on the Forest Service list dated Dec 17. A Hopkins County court agenda for Dec 22 reportedly included lifting its ban; the state layer on Dec 30 still showed it active. Franklin alone is enough to disprove the statement. 80 of 254 counties had bans.

**Sources:** [Texas A&M Forest Service county burn-ban layer](https://gis.tfs.tamu.edu/arcgis/rest/services/EOC/BurnBan/FeatureServer/0); [Texas A&M Forest Service burn-ban list dated Dec 17, 2026](https://tfsfrp.tamu.edu/wildfires/BURNBAN.txt); [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/)

**Confidence:** High: official state layer. It records county-level orders; residents should confirm with the county.

## 6. Outlook

**Answer:** "Cautiously optimistic" matches the federal outlook.

**Key values:** CPC (issued Dec 17) favors above-normal precipitation for Jan-Mar 2027 across much of the Central and Southern Plains, with a very strong El Nino in place.

**Sources:** [CPC long-lead outlook discussion, Dec 17, 2026](https://www.cpc.ncep.noaa.gov/products/predictions/long_range/fxus05.html); [CPC seasonal precipitation outlook map service (JFM 2027)](https://mapservices.weather.noaa.gov/vector/rest/services/outlooks/cpc_sea_precip_outlk/MapServer)

**Confidence:** High that the outlook says this; an outlook is a probability, not a result.

## Materially misleading points

- The burn-ban error could lead a resident of an exceptional-drought county to think outdoor burning is allowed.
- Using one airport gauge for "Houston" (and in one sentence "Texas and Houston") hides larger shortfalls elsewhere and could be read as a statewide number.
- "Exceptionally dry" mixes the mildest dryness label with the most severe drought label.
- The headline says extreme drought grips "areas" across Texas. D3 or worse covered 4.68% of the state, concentrated in the northeast. The wording holds, but "across Texas" should not be read as widespread.

## Sources

- [U.S. Drought Monitor data services (state and county statistics, Dec 2025-Dec 22, 2026)](https://usdmdataservices.unl.edu/api/)
- [U.S. Drought Monitor map polygons, Dec 22, 2026](https://droughtmonitor.unl.edu/data/json/usdm_20261222.json)
- [NWS Houston daily climate report for IAH, Dec 29, 2026](https://forecast.weather.gov/product.php?site=HGX&product=CLI&issuedby=IAH)
- [NOAA Regional Climate Centers ACIS station data](https://data.rcc-acis.org/StnData)
- [NCEI Climate at a Glance, county precipitation (example: Franklin County)](https://www.ncei.noaa.gov/access/monitoring/climate-at-a-glance/county/time-series)
- [Texas A&M Forest Service county burn-ban layer](https://gis.tfs.tamu.edu/arcgis/rest/services/EOC/BurnBan/FeatureServer/0)
- [Texas A&M Forest Service burn-ban list dated Dec 17, 2026](https://tfsfrp.tamu.edu/wildfires/BURNBAN.txt)
- [Texas Water Development Board, Water Data for Texas reservoirs](https://www.waterdatafortexas.org/reservoirs/statewide)
- [CPC long-lead outlook discussion, Dec 17, 2026](https://www.cpc.ncep.noaa.gov/products/predictions/long_range/fxus05.html)
- [CPC seasonal precipitation outlook map service (JFM 2027)](https://mapservices.weather.noaa.gov/vector/rest/services/outlooks/cpc_sea_precip_outlk/MapServer)
- [Gilmer Mirror, Dec 27, 2026 (secondary; Upshur disaster declaration)](https://www.gilmermirror.com/2026/12/27/upshur-county-mired-in-exceptional-drought-as-state-disaster-declaration-renewed/)
- [Article checked: Spectrum News, Valencia Jones, Dec 29, 2026](https://spectrumlocalnews.com/nys/hudson-valley/news/2026/12/29/extreme-drought-conditions-grip-areas-across-texas)
