# What we found: two Pinocchios. The list figures mostly hold, but several statements around them are wrong

**The piece earns Two Pinocchios.** Its core list figures are correct (177 occupations; wind technicians +71.5% over 2025-35 at a $74,750 median; 5,217 annual openings for the largest; $307,490 for pilots), as are the November 2026 unemployment and payroll numbers. Of 53 claim groups: 23 true, 12 mostly true, 6 misleading, 5 false, 7 not checkable here.

- **AI, the main problem:** the opening says these jobs are unlikely to be displaced by AI soon "according to findings in" the state report. I found no such finding, and the lead author tells the column the question is outside its scope.
- **Key omission:** the column quotes Stanford's "no economy-wide displacement" (misquoted as "economic-wide") and drops the next finding, a 19% employment gap for ages 22-25 in AI-exposed work. It also leaves out the report's data showing postings for exposed jobs 25-35% below 2019 (others +4%).
- **"108 new jobs a year" is wrong:** 108 is annual openings including replacements. Net new is about 29 a year (my estimate from a secondary base of 410 jobs).
- **Regional map (secondary, flagged "pending final verification" by the Sun):** it shows Denver's top job as stockers (5,499 openings, $98,736). Stockers are not a Top Job; registered nurses lead with 2,099.
- **Context:** the report prints 47 newly added jobs, but state data show 57; 28 of those return only because management and catch-all categories were reinstated, including construction managers and business operations specialists ("All Other"). The wind technician entry level is listed above high school, though an employer may accept a diploma.
- **Labor data slip:** participation was flat at 65.3% in November, not up 0.1; the record low was September (65.2%). The reader-poll text also differs from its chart, for reasons I could not determine.
- **Limits:** spoken and emailed quotes could not be verified. The CDLE release was not read directly (403). The BLS API was over its anonymous daily limit, so FRED was used.
- **What would change the rating:** a passage in the report supporting the AI line would bring it to One Pinocchio, as would fixing the AI framing and openings label. Readers who see the AI reassurance as the story's main claim could score it Three.

## A. Top Jobs list

**Answer:** Most figures match the state data; the new-jobs, AI-finding and map statements do not.

**Key Values:** 177 occupations; 57 new vs 2025; 43 dropped; wages are 2025 medians; growth is 2025-35.

| Claim | Verdict | Evidence | Src |
|---|---|---|---|
| 177 occupations are on the 2026 list | True | Report p.37 and state dashboard export: 177 rows (73 Tier 1, 104 Tier 2). | R,D |
| 47 jobs were added to the list | Mostly true | Accurately reported from the report (p.37), but the source is internally inconsistent: the state dashboard flags 57 of the 177 as not on the 2025 list (29 ordinary, 17 management, 11 residual), and 163 - 43 + 57 = 177, while 47 would give 167. The report says 29 added jobs were previously exempt; the dashboard shows 28 (17 + 11). Not counted against the Sun. | R,D,R25 |
| 43 jobs were cut | True | Report p.37; 163 on the 2025 list minus 120 carried over = 43. | R,D,R25 |
| Lawyers, computer hardware engineers, network support specialists and philosophy professors fell off; hardware and network support for growth under 9% | True | Growth 2025-35: lawyers 8.73%, hardware engineers 8.01%, network support 8.76%, philosophy and religion teachers 8.68%; none is a 2026 Top Job. All under the 9% floor. 2025 membership of lawyers and philosophy teachers rests on the article and report churn count; I did not extract the 2025 appendix. | D,R |
| Construction managers were added; median $124,830; 18.2% growth | Misleading | Figures exact. But the state marks it "Yes (management occupation)": management roles were excluded before 2026 and reinstated by a method change. It is not new because of the labor market. | D,R |
| Tier 1 is a median of at least $89,700; Tier 2 is $53,800 to $89,699 | True | Report p.35. The article omits that both thresholds are newly calculated (150% and 90% of the state median). | R |
| Wind turbine technicians: 71.5% ten-year growth, median $74,750, fastest on the list | True | 71.51%, $74,750; next is nurse practitioners at 51.78%. | D |
| Wind turbine technicians: "108 new jobs a year" | False | 108 is projected annual OPENINGS, which include workers who retire or switch occupations (92% of all Colorado openings are such separations, report p.41). Net new jobs are far fewer: my estimate is about 29 a year (410 Colorado jobs, a secondary figure, x 71.5% / 10). Netting 108 a year would need a base of about 1,510 jobs. | D,R,W |
| A number of jobs accept less than "more than a high school degree", for example wind turbine technician | Misleading | The state lists typical entry education as a postsecondary nondegree award, which is above high school. At least one employer reportedly accepts a high school diploma plus about a year of experience (Enbridge posting, seen through a secondary search result). | D,J |
| Most of the 177 jobs want more than a high school degree | True | 135 of 177 (76%) need a postsecondary credential; 42 need high school or less. | D |
| Some of the fastest-growing jobs need no college degree | True | Wind technician (nondegree award) is fastest; no degree required. | D |
| Those jobs are unlikely to be displaced by AI soon, "according to findings in the state's latest report" | False | Unsupported by the cited report: a text search of its AI passages found no assessment of wind technicians or of displacement risk for the fast-growing no-degree jobs. The column itself quotes the lead author saying that question is outside the report's scope. The idea may be reasonable for hands-on work, but it is not a finding of this report. | R |
| Business operations specialists have the most openings: 5,217 a year, median $92,520 | Mostly true | Figures exact. The category is "Business Operations Specialists, All Other", a catch-all that was excluded before 2026. The article drops "All Other". | D,R |
| Airline pilots are highest paid: median $307,490 | True | Exact; next is family medicine physicians at $265,560. | D |
| Highest paid for high school graduates: transportation, storage and distribution managers, $132,610 | True | Exact. Also one of the reinstated management roles. | D |
| Wind technicians also topped the 2025 list, with 61.1% growth then | Mostly true | Checked against the Sun's own 2025 story only; I did not extract the figure from the 2025 report. | S25 |
| Report is also called Top Jobs, serves colleges and workforce centers, and is a legislative mandate | True | Report pp.33-34; C.R.S. 24-46.3-103. | R |
| Regional: food-prep supervisors most plentiful in Northwest and Southwest; fastest growth is health services managers (NW) and electricians (SW) | True | 329 and 214 openings; 31.68% and 26.34% growth. | D |
| Boulder: software developers add the most positions over 10 years; data scientists grow fastest at 32.3% | Mostly true | 32.32% is exact. 441 is annual openings, not positions added. | D |
| Map: Denver's top job is "Stockers and order fillers" (5,499 openings, $98,736, Tier 1) | False | Stockers are not a Top Job (statewide median $42,350). Denver's top Top Job by openings is registered nurses: 2,099 openings, $101,125. $98,736 is the Denver figure for personal financial advisors. The map marks the entry "pending final verification". | D,G |
| Map: Tier One means at least $89,700, and ranks reflect "new jobs added" | False | Regional tiers use regional cut-offs ($79,100 in Colorado Springs, $83,000 in Fort Collins, $104,400 in Boulder). The ranking is by openings, not new jobs. | R,G |

**Sources:** D, G, J, R, R25, S25, W

**Confidence:** High: recomputed from the state's own exports.

## B. Artificial intelligence

**Answer:** The AI attribution in the opening is unsupported and the selection tilts reassuring.

**Key Values:** 19% gap for ages 22-25 (Stanford, data to June 2026); AI-skill postings 3.5% vs 1.9%.

| Claim | Verdict | Evidence | Src |
|---|---|---|---|
| Stanford found "no evidence of widespread, economic-wide job displacement" | Misleading | Actual wording is "economy-wide". The very next finding, reprinted on the same report page, is omitted: employment of workers aged 22-25 in AI-exposed occupations is 19% below where it would be had it kept pace with less-exposed peers. | C,R |
| The report does not assess whether AI is causing job losses (Gedney) | Mostly true | The report makes no estimate of its own of displacement, but it does show Colorado postings for high-AI-exposure jobs 25-35% below 2019 while others are 4% above, and says this "seems to support" Stanford. | R |
| NBER: marketing managers and network architects are highly exposed but adaptable, owing to "financial buffers, diverse skills, and deep professional networks" | Mostly true | Both are in the high-adaptability group (report p.29). The quoted words are verbatim in the authors' Brookings article, where they refer to software developers, financial managers, lawyers and others; I did not find them on the NBER page. | N,B,R |
| Table: left column is "Threatened with AI displacement" | Misleading | The source measures exposure and capacity to adapt, and says exposure is "not inevitable displacement". | N |
| No left-column occupation is a Top Job; many right-column ones are | True | 0 of 15 on the left; about 9 of 15 on the right. | D,N |
| 3.5% of postings mention an AI skill, nearly double a year earlier; appears in legal, protective service and maintenance | True | 3.5% vs 1.9% (1.8 times), January-September. Legal 4.5%, protective service 2.2%, installation and repair 1.1% in 2026. | R |

**Sources:** B, C, D, N, R

**Confidence:** High on the omissions; medium on the NBER quote attribution.

## C. Labor market

**Answer:** Unemployment and payroll figures are right; the participation sentence is wrong.

**Key Values:** 4.4% vs 4.0%; 65.3%; +6,500; +0.6% over 12 months (Nov 2026, seasonally adjusted).

| Claim | Verdict | Evidence | Src |
|---|---|---|---|
| Unemployment 4.4% in November, unchanged from October, 0.6 point above a year earlier | True | Seasonally adjusted: 4.4% Oct and Nov 2026; 3.8% Nov 2025. | FR,K |
| U.S. rate 4.0%, down from 4.5% a year earlier | True | BLS series via FRED. | FR |
| Headline: the rate "climbs to 4.4% in November" | Misleading | It did not move in November; the next sentence says so. | FR |
| More people joined the labor force; unemployed rose more than employed | True | Labor force +3,500; unemployed +2,000; employed +1,500. | K |
| Participation 65.3%, up one-tenth from October, when it was deemed the lowest since 1976 | False | October was 65.3% and November was unchanged. The record low is September (65.2%); the one-tenth rise was September to October. | FR,K,DG,BW |
| Participation has sunk to its lowest since 1976 | Mostly true | Record low was 65.2% in September; 65.3% in November is within 0.1 point of it. The series starts in 1976. | FR,K |
| 6,500 nonfarm jobs added; education and health +3,600; October revised from -5,700 to -2,800 | True | FRED payrolls 2,973.2k to 2,979.7k; October change -2.8k. Sector and first-print figures from the CDLE release as relayed by Kiowa County Press. | FR,K |
| 12-month job growth 0.6% | True | 2,961.1k to 2,979.7k = 0.63%. | FR |
| Job losses last year, first since the pandemic | True | 2025 annual average -7,700 (-0.3%). | L,FR |
| Colorado is forecast to lose jobs again this year once final numbers are in | Mostly true | CU Leeds: preliminary data show +2,000, but a net loss is "probable" after benchmark revisions. Official December state forecasts for this figure were not checked. | L |

**Sources:** BW, DG, FR, K, L

**Confidence:** High: FRED plus three news reports. Figures are preliminary.

## D. Quotes

**Answer:** None of the quoted remarks can be independently verified; one paraphrased age claim checks out in part.

**Key Values:** 6 quote groups uncheckable; 16-24 participation 62.0% (2019) to 60.8% (2026 partial).

| Claim | Verdict | Evidence | Src |
|---|---|---|---|
| Jozwiak (Enbridge) on wind careers; title; team of a dozen in Limon with one opening | Not checkable here | No independent record of the quote. A secondary job-board copy shows an Enbridge technician posting in Limon at $47,840-72,800, below the $74,750 median; team size and title unconfirmed. | J |
| Lieberman: "That's concerning..." | Not checkable here | Said at a Tuesday panel; I found no recording or transcript. | - |
| Barela: two quotes on reaching non-participants and "next skilling" | Not checkable here | Same panel; no recording found. | - |
| Barela: young people, especially men in their late teens and early 20s, participate less than before (paraphrase) | Mostly true | Report Figure 8, ages 16-24: 62.0% in 2019, 62.2% in 2023, 59.2% in 2025, 60.8% in 2026 (partial year). A modest decline, smaller than for ages 55-64. The male-specific part is not checkable here. | R |
| Morris Saunders email quotes; president of the Colorado Technology Association | Not checkable here | Her role (president and CEO) is confirmed; the email is private. | CT |
| Gedney: lead author; email quote on future reports; verbal remarks | Not checkable here | Lead authorship confirmed (report p.116). Email and interview remarks are private. | R |
| Reader quotes from Alan Kania and Jae Sanders | Not checkable here | Private poll submissions. | - |

**Sources:** CT, J, R

**Confidence:** Low ability to check: panel and emails are not public as far as I found.

## E. Other items in the column

**Answer:** Minor items mostly check out; the poll text differs from its chart.

**Key Values:** Poll n=32.

| Claim | Verdict | Evidence | Src |
|---|---|---|---|
| Reader poll: 31.3% "No change", 15.6% "I'm richer", about half doing OK | Misleading | Text and chart differ, unexplained. The percentages equal 10/32 and 5/32, but the chart (32 responses as of Dec. 18) shows 13 no change (40.6%), 7 richer (21.9%), 12 poorer (37.5%). One possible explanation, untested: write-in answers were later sorted into the three categories. | P |
| Avelo began Denver service Wednesday, to McKinney only; Houston-based, launched 2021 | True | Launch Dec. 16; Avelo brand dates to 2021 (the operating company is older). | WW |
| Avelo is DEN's 24th airline | True | Search results report the airport's own release saying 24 airlines; the release page itself returned HTTP 403. | AV |
| Avelo fares from $36 on Friday | Not checkable here | A past advertised fare could not be reconstructed. | - |
| McKinney airport is 36 miles northeast of Dallas-Fort Worth; Avelo also flies from it to Las Vegas, Florida and the East Coast | Mostly true | My straight-line calculation from approximate coordinates gives 32 miles from DFW airport (30 from central Dallas). Fox 4 confirms Florida (Sarasota, West Palm Beach) and East/South routes; Las Vegas was not confirmed. | FX |
| Zillow: "ranch" is Colorado's top search term; also "horses", "mid-century modern", "ranch style" | True | Zillow 2026 Zeitgeist as surfaced by search (the page itself returned 403). The pool comparison was not confirmed. | Z |
| Median-priced home $550,000; prices mostly flat | Mostly true | The source figure is the SINGLE-FAMILY median, down 2.7% year on year (Sun, Dec. 16); not independently checked. | HS |
| Pinnacol Foundation scholarship for children of injured or killed workers; due Feb. 15 | True | Foundation page: scholarships for children of injured workers; apply Nov. 1 - Feb. 15. | PF |
| Teasers: Vail, income-tax revenue, data-center tariff, Waymo, home sales, Comanche 2, Nederland $2.8M, EV rebates | Mostly true | Consistent with the linked Sun stories only; no primary verification. | SUN |

**Sources:** AV, FX, HS, P, PF, SUN, WW, Z

**Confidence:** Medium: several rest on secondary or the Sun's own pages.

## Method and gaps

- Wind net-new estimate: 0.715 growth x about 410 Colorado jobs (secondary figure) / 10 = about 29 a year. The state's employment base was not retrieved.
- Board gap: October 2025 participation was not collected and is left blank, not interpolated.
- Not checked: official December 2026 state-agency employment forecasts; the 2025 appendix occupation by occupation.

## Source key

- AV: Denver airport news page, seen via search - https://www.flydenver.com/about-den/news-and-press/
- R: 2026 Colorado Talent Pipeline Report (PDF) - https://drive.google.com/file/d/1Snhx1xsMZei6o0NJmQGBgBzRJlBYU6E5/view
- D: State dashboards: 2026 Top Jobs, regional Top Jobs, all occupations (CSV export) - https://public.tableau.com/app/profile/dhe.state/viz/2026ListofColoradoTopJobs/2026ColoradoTopJobs
- R25: 2025 Talent Pipeline Report - https://cochamber.com/wp-content/uploads/2025-Talent-Pipeline-Report.pdf
- W: BLS Occupational Outlook, wind technicians; secondary Colorado employment figure (410) - https://www.bls.gov/ooh/installation-maintenance-and-repair/wind-turbine-technicians.htm
- S25: Colorado Sun, 2025 Top Jobs - https://coloradosun.com/2025/12/20/colorado-talent-pipeline-identifies-top-jobs/
- G: Flourish regional map embedded in the column - https://public.flourish.studio/visualisation/31280057/
- C: Stanford, Canaries in the Coal Mine (Aug. 2026) - https://digitaleconomy.stanford.edu/app/uploads/2026/08/Canaries_August2026.pdf
- N: NBER chapter, Manning and Aguirre - https://www.nber.org/books-and-chapters/economics-transformative-ai/how-adaptable-are-american-workers-ai-induced-job-displacement
- B: Brookings article on adaptive capacity - https://www.brookings.edu/articles/measuring-us-workers-capacity-to-adapt-to-ai-driven-job-displacement/
- FR: FRED (BLS LAUS/CES): COUR, UNRATE, LBSSA08, CONA - https://fred.stlouisfed.org/series/LBSSA08
- K: Kiowa County Press on the CDLE November release (secondary) - https://kiowacountypress.net/content/colorado-adds-6500-jobs-november-unemployment-rate-holds-44-percent
- DG: Denver Gazette, October data - https://www.denvergazette.com/2026/11/20/colorados-unemployment-rate-makes-the-largest-jump-in-2026/
- BW: BizWest, November data - https://bizwest.com/2026/12/18/larimer-broomfield-post-lowest-local-jobless-rate/
- L: CU Leeds 2027 Colorado Business Economic Outlook - https://www.colorado.edu/business/sites/default/files/2026-12/2027%20BEOF%20Book%20FINAL%20LR.pdf
- J: Job-board copy of Enbridge posting (secondary) - https://www.tealhq.com/job/wind-turbine-technician-i_ad7310c2-e2cb-43a8-8b84-460202ee4309
- CT: BizWest, CTA appointment - https://bizwest.com/2023/12/05/colorado-technology-association-appoints-new-ceo/
- P: Flourish reader-poll chart - https://public.flourish.studio/visualisation/31288733/
- WW: Westword on Avelo - https://www.westword.com/news/denver-airport-adding-new-affordable-airline-to-texas-40975037/
- FX: Fox 4 on Avelo at McKinney - https://www.fox4news.com/news/avelo-airlines-adds-6-new-nonstop-destinations-out-mckinney-airport
- Z: Zillow Zeitgeist 2026 - https://www.zillow.com/learn/zeitgeist-2026/
- HS: Colorado Sun, November home sales - https://coloradosun.com/2026/12/16/colorado-home-sales-november-decline-low-forecast-2027/
- PF: Pinnacol Foundation - https://www.pinnacolfoundation.org/
- SUN: The article being checked and the stories it links - https://coloradosun.com/2026/12/19/colorado-top-jobs-wages-growth-ai/
