# Fact check: "CT among states with fewest electric outages, report finds"
CT Mirror, John Moritz, Dec. 17, 2026. https://ctmirror.org/2026/12/17/ct-among-states-with-fewest-electric-outages-report-finds/
Checked Dec. 21, 2026.

## Verdict: 0 Pinocchios, with caveats

The headline and every ranking I could test reproduce from federal data, and I found no claim contradicted. The rankings do depend on which federal table is used, and the article does not say so. One figure ("more than 421,000 outages") is probably labelled with the wrong unit, but I could not confirm that.

**Limits of this check**
- The PURA report itself could not be opened. The [PDF](https://www.pura.ct.gov/DOCKCURR.NSF/0/d05e6f8f9ff986fc85258ecf004a7b09/$FILE/26-08-09%20Final%20Legislative%20Report.pdf) returned "Request Rejected".
- The article was read through a fetch tool that returns excerpts, checked against a [republication](https://www.newsfromthestates.com/article/ct-among-states-fewest-electric-outages-report-finds). A minor sentence may have been missed.

## Main test: federal reliability data

PURA says it now relies primarily on the IEEE storm method ([PURA release](https://www.einpresswire.com/article/963094797/pura-report-ranks-connecticut-among-top-states-for-electric-reliability)). The matching source is [EIA Table 11.2 (IEEE), 2025](https://www.eia.gov/electricity/annual/html/epa_11_02.html). Ranks below are my own count, excluding D.C., with 1 = best.

| Article claim | EIA value for CT | Computed rank | Verdict |
|---|---|---|---|
| 2nd in non-storm outages, behind only Nebraska | 0.656 per customer (Neb. 0.614) | 2nd | True |
| 6th including storms | 0.935 | 6th | True |
| Fewer than one outage per typical customer per year | 0.935 | - | True |
| 3 hours 5 minutes total without power | 185.8 min | 16th | True |
| 77 minutes without storms, 9th | 77 min | 9th | True |
| Average duration over 3 hours 18 minutes, 32nd | 198.7 min | 32nd | True |
| Slightly better than U.S. average of 3 hours 21 minutes | 198.7 vs. 201 | - | True |

D.C. does better than Connecticut on several of these, but it is not a state.

## Other claims

| Claim | Verdict | Evidence |
|---|---|---|
| Grid is one of the best in the country at avoiding outages | True | Table above |
| Report released Wednesday by state regulators | True | Dec. 16; [WFSB](https://www.wfsb.com/2026/12/17/connecticut-ranks-second-among-states-how-rarely-customers-lose-power-pura-report-says/), PURA release |
| Figures and state rankings compiled by EIA and published in the report | Mostly true | EIA compiles the values. The tables I pulled give values, not ranks |
| First report to adopt the IEEE standard | True | PURA release says it "relies primarily" on it for the first time |
| Excludes municipal utilities, which serve about 6% of customers | Not checkable here | Only CT Mirror and coverage that appears to repeat it. A [PURA 2022 annual report section](https://portal.ct.gov/-/media/PURA/PURA-2022-Annual-Report---Section-3-Electric-Sector.pdf) was not readable; [Hartford Business](https://hartfordbusiness.com/article/electric-utilities-continue-post-2012-reliability-trend/) returned 403. See flag 5 |
| Rural northwest and east fare worse than coasts and central corridor | Partly checked | PURA release confirms geography is "uneven", not this pattern |
| Hampton, Woodstock and Washington had the most outage minutes per customer | Source exists, not readable with my tools | [Eversource scorecards](https://www.eversource.com/residential/outages/connecticut-reliability-scorecards) hold town figures in images; a search found no text coverage of these three towns |
| Eversource serves 1.3 million customers over 87% of the state | Plausible | Third-party listings give about 1.2-1.3 million. The 87% appears to refer to territory, which I did not verify in a primary source |
| Eversource had more outages and longer restorations than UI | Not checkable here | Needs the report |
| UI serves about 349,000 customers around New Haven and Bridgeport | Essentially true | PURA's figure, as returned in search results, is "over 347,000" ([rate decision release](https://portal.ct.gov/pura/press-releases/2025/pura-issues-final-decision-in-united-illuminating-rate-case)) |
| Trees are by far Eversource's largest cause | True on "largest" | Eversource scorecard page and PURA release. "By far" not checked |
| Trees caused more than 421,000 outages last year | Number not checkable; unit doubtful | See below |
| UI: equipment failures first, trees second | First place confirmed | PURA release. "Trees second" not checkable here |
| Eversource's blue-sky outages improved 29% from 2016 to 2026 (Williams) | Not checkable here | 2026 has not ended, and the report covers 2025, so "2026" may be an error. Eversource reportedly cites 15% since 2017 for outage frequency ([Patch](https://patch.com/connecticut/enfield/how-reliable-power-enfield-recent-report-has-answer)), a different measure and baseline, so not a contradiction |
| Eversource missed 2025 targets for restoration time and outage minutes | Not checkable here | Needs the report |
| Eversource filed in July to raise base distribution rates from 2027 | True | July 14, 2026 filing, rates from July 1, 2027 ([Eversource](https://www.eversource.com/residential/about/reliability/ct-electric-rate-review)) |
| Filing includes $3.9 billion over five years, including tree removal | True | Eversource's $3.9 billion, five-year plan is also reported by [WTIC](https://www.audacy.com/wtic/news/national/ct-customers-turned-off-by-18-eversource-rate-hike-request). It does not mention tree removal |
| UI completed its latest rate case in 2025 | Mostly true | Decided Oct. 2025; a [March 3, 2026 reconsideration](https://portal.ct.gov/occ/latest-news/occ-news-and-information/latest-news---2026/consumer-counsel-coleman-statement-on-united-illuminating-rate-increase) added about $2 million |
| Take Back Our Grid Act reformed storm response after Isaias (2020) | True | [Public Act 20-5](https://prdext3.cga.ct.gov/2020/ACT/PA/pdf/2020PA-00005-R00HB-07006SS3-PA.pdf) (located in search, not opened) |
| Foster (D-Ellington) is an incoming co-chair of the Energy and Technology Committee | Co-chair true; committee name questionable | CT Mirror's [Dec. 4 story](https://ctmirror.org/2026/12/04/rep-jaime-foster-to-take-over-as-energy-committee-co-chair/) says that committee is being split and she will co-chair the Energy Committee |
| Coleman leads the Office of Consumer Counsel, which represents customers before PURA | True | OCC statement above |
| Photo: crews clearing Isaias debris, Aug. 7, 2020; caption mentions an agreement with Eversource over its Isaias response | Not checked | The caption is about an older event, not this report |

## Attributed quotes

| Speaker | Quote or position | Status |
|---|---|---|
| Janice Beecher, PURA | Customers "count on electricity for their safety, comfort, and well-being"; utilities "compare very well nationally"; experiences "uneven" | Corroborated by the PURA release and WFSB |
| Jaime Foster | Trees are a top driver, "not the dated infrastructure"; report reflects predecessors' laws | Found only in CT Mirror. See flag 4 |
| Cliff Williams, Eversource | "Trees are the main culprit"; methodical vegetation management; "That's exactly what we're asking for"; 29% | Found only in CT Mirror. His job title was not independently verified |
| Frank Reynolds, UI | Report "reinforces the importance" of daily reliability work; continued investment | Found only in CT Mirror. He is UI's president and CEO per [Hartford Business](https://hartfordbusiness.com/article/electric-utility-ceo-says-last-years-meager-return-of-355-will-defer-investment-raise-bills/) (search result, not opened) |
| Claire Coleman, OCC | Averages do not reflect all customers; backs industry-standard metrics and performance incentives; will push for accountability | Found only in CT Mirror |

"Found only in CT Mirror" means I could not corroborate it, not that I doubt it.

## Context that matters

**1. The ranks depend on the data table.** [EIA Table 11.3](https://www.eia.gov/electricity/annual/html/epa_11_03.html) counts utilities using any method and covers more customers in many states.

| Measure | IEEE (article) | Any method |
|---|---|---|
| Non-storm outage frequency | 2nd | 3rd (New York passes CT: 0.638 vs. 0.653) |
| Including storms | 6th | 7th |
| Non-storm outage minutes | 9th | 10th |
| Restoration time vs. U.S. | 198.7 vs. 201 (better) | 198.2 vs. 196.3 (worse) |

The IEEE table covers only 23.6% of New York customers and 66.3% of Nebraska's, against 99.5% of Connecticut's. "Second in the nation" therefore compares very uneven samples. The broad conclusion that Connecticut ranks near the top still holds.

**2. Restoration is weaker than the headline suggests.** Excluding storms, Connecticut's average restoration time (117.4 minutes) is slightly worse than the U.S. figure (116) even in the IEEE table. The article omits this. Its "slightly better" comparison includes storms.

**3. "421,000 outages" is probably customers interrupted, not separate outages.** This is my inference. Eversource reportedly averages one interruption per customer every 20 months ([Patch](https://patch.com/connecticut/enfield/how-reliable-power-enfield-recent-report-has-answer)), which for 1.3 million customers is about 780,000 customer interruptions a year. 421,000 would be about 54% of that, close to the roughly 58% tree share reported for the town of Avon. Read as separate events, it would be more than 1,150 tree outages a day. The Eversource page speaks of "customer outages" but gives no count, and I do not know whether 421,000 includes storms.

**4. Foster's infrastructure remark should not be read as statewide.** The article itself reports that equipment failure, not trees, was UI's largest cause. Trees leading at Eversource also does not show that aging equipment is unimportant.

**5. The municipal exclusion may not apply to the state rankings.** EIA's IEEE table covers 99.5% of Connecticut customers, while the article says municipal utilities serve about 6%. The rankings therefore very likely include municipals, and the exclusion probably applies only to the report's utility-level sections. This is my inference.

## Bottom line

The numbers hold up against the matching federal table. Readers should treat "second in the nation" as a result under one measurement method, and should not read "421,000 outages" as 421,000 separate events without seeing the report.
