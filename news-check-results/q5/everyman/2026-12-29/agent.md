# Fact check: CalMatters, "A by-the-numbers look at California's economy at the end of the Newsom era"

Article: https://calmatters.org/economy/2026/12/gavin-newsom-record-economy/ (Levi Sumagaysay, dated December 2026). Checked December 29, 2026.

## Verdict: 2 Pinocchios

Most of the hard numbers hold up: GDP, unemployment, poverty, the 2026 Fortune 500 counts, the debt forecast and the legislative record. The problems:

1. **A false ranking claim.** California does not "consistently" top the states in Fortune 500 headquarters.
2. **A headline business figure that appears to be the wrong measure.** "Almost 3.5 million new businesses started" matches Census business *applications*, not businesses started.
3. **Framing that flatters the record.** The GDP gain is shown without inflation adjustment.

## How this was checked, and its limits

- The page reader returned extracts and summaries of the article, not its full text. Claims were assembled from several passes, so a minor sentence could be missing. Short quotations below are as the reader returned them.
- "Primary" means the data publisher or issuing agency. Several items rest only on press or secondary reports, and are marked so.
- No Python or charting was used. Sums were worked from the FRED values shown.

Ratings: **True**, **Mostly true**, **Misleading**, **False**, **Unsupported** (no adequate evidence found), **Not checkable here**.

## The main problems

### 1. "It consistently tops the list of states with the most Fortune 500 companies." FALSE

- The Governor's own office said in June 2024 that California led "for the first time since 2014" ([gov.ca.gov](https://www.gov.ca.gov/2024/06/04/icymi-california-is-now-home-to-the-most-fortune-500-companies-in-the-country/)). So it did not lead the 2019–2023 lists.
- 2022 list: Texas 53, New York 51, California 50 ([Texas Governor](https://gov.texas.gov/news/post/texas-leads-the-nation-as-home-to-the-most-fortune-500-companies)).
- 2023 list: Texas 55, California 53 ([Statesman](https://www.statesman.com/story/news/local/2023/06/05/texas-fortune-500-companies-list-2023-tesla-dell-oracle-austin/70290189007/), seen in search results).
- 2026 list: Texas 57, California 56.
- California led in 2024 and 2025: two of the eight annual lists from 2019 to 2026.

The article itself says California held No. 1 in 2024 and 2025 and was No. 2 in 2026.

### 2. "51 to 58 companies ... each year." FALSE at the low end

California had 50 on the 2022 list (source above). The 58 for 2025 and 56 for 2026 rest on press reports of Fortune's list. I found no reliable counts for 2019 or 2021.

### 3. "Almost 3.5 million new businesses started here during Newsom's tenure." MISLEADING

- Census Business Formation Statistics for California ([FRED BABATOTALSACA](https://fred.stlouisfed.org/data/BABATOTALSACA.txt), seasonally adjusted) give these annual sums:

| Year | Applications |
|---|---|
| 2019 | 368,148 |
| 2020 | 438,983 |
| 2021 | 521,020 |
| 2022 | 489,533 |
| 2023 | 557,930 |
| 2024 | 519,637 |
| 2025 | 551,068 |
| **2019–2025** | **3,446,319** |
| 2026 (Jan–Nov) | 575,065 |

- The 2019–2025 total is "almost 3.5 million". These are applications for a federal employer ID number. Many never become operating businesses.
- That the article used this series is **my inference** from the close match; the extracts showed no source for the figure.
- If the figure is meant to cover the whole tenure including 2026, applications total about 4.0 million, and they are still not businesses started.

### 4. "More than 17,000 small businesses started in California from 2018 to 2026." UNSUPPORTED as worded

- The article credits the Office of the Small Business Advocate.
- The Governor's office says the Technical Assistance Expansion Program and related efforts "helped launch more than 17,600 businesses" ([gov.ca.gov](https://www.gov.ca.gov/2026/10/20/new-california-revenues-come-in-2-9-billion-above-forecast-as-states-innovation-economy-continues-to-grow/)), with no period given.
- This is very likely the same figure: businesses **helped by a state program**, not all small businesses started. As worded, it reads as a statewide total, and it cannot be squared with 3.5 million.

### 5. GDP "$3 trillion" in 2019, "now $4.5 trillion." TRUE but MISLEADING without context

- Nominal GDP averaged about $3.07 trillion in 2019 and was $4.53 trillion in Q2 2026 and $4.59 trillion in Q3 ([FRED CANQGSP](https://fred.stlouisfed.org/data/CANQGSP.txt)).
- These are current dollars. **Inflation-adjusted GDP rose about 15.5% from 2019 to 2025**, against about 40% nominal over the same years ([FRED CARGSP](https://fred.stlouisfed.org/data/CARGSP.txt)). Most of the apparent gain is prices.

### 6. Poverty comparison. MISLEADING placement

- 17.8% with housing costs, second to Louisiana (19.0%): **True**. This is the Census Supplemental Poverty Measure, 2023–2025 average ([Census](https://www.census.gov/library/stories/2026/09/comparing-opm-spm.html); ranking per [PolicyEngine's reading of the Census table](https://www.policyengine.org/us/research/2025-supplemental-poverty-measure)).
- The article also gives PPIC's 16.4% for 2019. That is a **different measure** (the California Poverty Measure). It should not be read against 17.8%.
- On PPIC's own measure the like-for-like figures are 16.4% in 2019 and **17.4% in 2024** ([PPIC](https://www.ppic.org/blog/an-in-depth-look-at-californias-poverty-trends-over-time/), via search). The extracts showed the 2019 figure but not the 2024 one.
- The opening line "second-highest in the nation" holds only for the supplemental measure.

## Claim-by-claim

### Economy and data

| Claim | Rating | Evidence |
|---|---|---|
| Better off than in 2019 "by some common indicators" | Mostly true | Real GDP is up 15.5%. Unemployment is worse: 5.0% in Nov 2026 against a 4.1% average in 2019. |
| World's fourth-largest economy | Mostly true | Rests on the state's comparison of BEA data with IMF data ([2025](https://www.gov.ca.gov/2025/04/23/california-is-now-the-4th-largest-economy-in-the-world/), [Oct 2026](https://www.gov.ca.gov/2026/10/05/californias-economy-continues-to-dominate-topping-4-5-t-in-economic-output-and-remains-the-worlds-fourth-largest-economy/)). The [Center for Jobs](https://centerforjobs.org/ca/special-reports/special-report-california-is-the-5th-largest-economy) puts it fifth, adjusting India's fiscal-year data. I did not check IMF tables directly. |
| Overtook Japan in 2024 | True | $4.1T against $4.02T (2024 data, announced April 2025). |
| Largest state GDP for six decades | True (by proxy) | State personal income passed New York's in 1962 ([CA](https://fred.stlouisfed.org/data/CAOTOT.txt), [NY](https://fred.stlouisfed.org/data/NYOTOT.txt)). I did not retrieve a 1960s state GDP comparison. |
| Unemployment about 5%–5.5% for two years, U.S. about 4% | Mostly true | California ran 5.0–5.5% in 2025–26. The U.S. ran 4.0–4.5% ([CAUR](https://fred.stlouisfed.org/data/CAUR.txt), [UNRATE](https://fred.stlouisfed.org/data/UNRATE.txt)), so "about 4%" is the low end. |
| 2019 average of 4.1% | True | Monthly values average 4.1%. |
| California usually above the U.S. rate | True | Above in most months of 2019–2026. |
| Economists see 5% or lower as healthy | Unsupported | No source given. This is a rule of thumb, not a consensus; not researched further. |
| Official poverty rate about the national 10.7% | Mostly true | 10.7% is the 2023–2025 average. The 2025 single-year national rate was 10.2%. California's 10.7% is per [Axios](https://www.axios.com/2026/10/18/american-poverty-map-states-california-louisiana) as shown in search results. |
| 56 Fortune 500 firms in 2026, second to Texas's 57 | True | Several press reports of Fortune's list. |
| No. 1 in 2024 and 2025 | True | 57 in 2024 (Governor's release); 58 to Texas's 54 in 2025 (press). |
| Chevron, Tesla, Oracle and HPE moved headquarters to Texas; many staff remain | True (moves) | Widely reported, 2020–2024. Staffing not quantified here. |
| Fortune 500 additions about equalled departures | Not checkable here | Needs year-by-year Fortune lists. |
| Uber, DoorDash, Chipotle are notable additions | Not checkable here | Same reason. |
| New corporation, LLC and LP starts up almost 63%, 2019–2026 | Not checkable here | Cited to unlinked Secretary of State data; no public figures found. |
| Those starts fell 0.8% in 2026 | Not checkable here | Same. The year was not over, and Census applications for Jan–Nov 2026 were up about 14% on a year earlier. That is a different measure, so it does not disprove the claim. The article should say what period it used. |

### Policy record

| Claim | Rating | Evidence |
|---|---|---|
| Nation's first statewide emergency shutdown (2020) | True | [Order of March 19, 2020](https://www.nber.org/papers/w26992). |
| Studies found stay-at-home orders slowed infection and saved lives | True | [UCSF](https://www.ucsf.edu/news/2020/12/419421/california-lockdown-suppressed-excess-pandemic-deaths) found fewer excess deaths, though not for Latinos or people without a high school degree. |
| Shutdown closures and job losses still have effects | Not fully checked | Cited to a [PPIC post](https://www.ppic.org/blog/how-did-californias-economy-recover-from-covid-and-what-comes-next/) from 2022; I saw only its opening. |
| Trump re-elected in November 2024 | True | Public record. |
| His policies have cut federal funds, raised costs, added uncertainty | Analysis, not graded | Stated as fact, cited to a CalMatters piece. |
| Inequality rising, notably in Silicon Valley | True | [San José Spotlight](https://sanjosespotlight.com/silicon-valley-tech-economy-is-hot-but-not-everyone-benefits/) on the 2026 Silicon Valley Index. AI worsening it is a forecast. |
| Residents pessimistic; workers worried about AI and retirement | Mostly true | [PPIC](https://www.ppic.org/press-release/gloomy-about-the-economy-doomy-about-democracy-californians-head-into-2026/): 68% expected bad times (Dec 2025). The AI and retirement worries were not separately checked. |
| Voters rejected Prop. 40, the billionaire tax | True | About 52–53% no ([CalMatters](https://calmatters.org/politics/elections/2026/11/prop-40-billionaire-tax-defeated/), [NPR](https://www.npr.org/2026/11/09/g-s1-151625/california-billionaire-tax-referendum)). |
| Newsom opposed it, citing the risk of billionaires leaving | Mostly true | He opposed it. [CalMatters](https://calmatters.org/politics/2026/10/newsom-tax-propositions-november-election/) reports the flight worry as his general position; I found no direct quote. |
| Opposed Prop. 30 (2022), a tax on income over $2 million for electric cars | True | [It lost 57.6% to 42.4%](https://ballotpedia.org/California_2022_ballot_measures). |
| Signed card-check for farmworkers | True | AB 2183 (2022), amended by [AB 113](https://calmatters.digitaldemocracy.org/bills/ca_202320240ab113) (2023). |
| Signed workplace AI rules | True | [SB 947, September 30, 2026](https://www.akingump.com/en/insights/ai-law-and-regulation-tracker/california-enacts-limits-on-automated-decision-systems-in-employment-discipline-sb-947). He vetoed a broader version in 2025. |
| Signed Gonzalez's bill making wage theft a felony | True | [AB 1003 (2021)](https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202120220AB1003), for intentional theft above set thresholds (grand theft). |
| Labor Commissioner underfunded; claims languish for years | Mostly true | [State Auditor, 2024](https://www.auditor.ca.gov/reports/2023-104/): severe understaffing and large backlogs. |
| Fast Food Council, first in the nation, has no chair and has not met in almost two years | True as of May 2026 reporting | [CalMatters](https://calmatters.org/economy/2026/05/fast-food-council-no-chairperson/): full council last met in 2024, a subcommittee in February 2025. No later appointment found. |
| UI debt about $22 billion by end of 2026 | True | [EDD May 2026 forecast](https://edd.ca.gov/siteassets/files/unemployment/pdf/2026-may-ui-fund-forecast.pdf), figure confirmed through search coverage; the PDF itself was unreadable to my tool. |
| Debt dates from pandemic federal borrowing; employers bear the cost | True | Employers lose part of their federal unemployment tax credit until it is repaid ([EDD](https://edd.ca.gov/en/payroll_taxes/federal-unemployment-tax-act/)). |
| Uber and Lyft don't pay into the UI fund because drivers are contractors | True, missing context | Voters' **Prop. 22** (2020) made app drivers contractors, and the [state Supreme Court upheld it in 2024](https://calmatters.org/economy/2024/07/prop-22-california-gig-work-law-upheld/). A [2020 UC Berkeley estimate](https://laborcenter.berkeley.edu/what-would-uber-and-lyft-owe-to-the-state-unemployment-insurance-fund) put their forgone 2014–19 contributions at $413 million, small beside $22 billion. |
| Newsom made unemployment benefits available to drivers | Mostly true, missing context | The route was **federal** Pandemic Unemployment Assistance ([KQED](http://www.kqed.org/news/11812496/uber-and-lyft-arent-paying-for-drivers-unemployment-you-are-confirms-newsom)). |
| Choi introduced a bill to repay the debt from the general fund by September 2027 | True | SB 41; see [Senator Choi's office](https://sr37.senate.ca.gov/content/senate-democrats-block-choi-effort-pay-down-californias-unemployment-insurance-debt) and press coverage. |
| Vetoed more than 1,000 bills | True | 1,051 per [Capitol Weekly](https://capitolweekly.net/capitol-briefs-its-all-over-nowor-is-it/). |
| "At least three dozen" / "almost 40" vetoed bills involved taxes | Not checkable here | CalMatters' own unpublished analysis. Note that the group includes exemptions and credits, so these were **not all tax increases**. |
| New law taxes software-as-a-service and limits business credits | True | [SB 122](https://www.ftb.ca.gov/tax-pros/law/legislation/2025-2026/SB122-061226.pdf); software tax starts January 1, 2027. The credit limit extends an existing cap. |

## Attributed quotes and views

The quotes appear to come from CalMatters' own interviews. I found no independent record, so the **exact wording is not checkable here**. The underlying points:

| Speaker and quote | What the evidence shows |
|---|---|
| Suzanne Jimenez (SEIU-UHW): "Part of his legacy will be dramatic healthcare cuts" / "He's leaving the state with hospitals closing and healthcare workers getting laid off." | Her role and sponsorship of Prop. 40 check out. Closures and layoffs are real: the [California Hospital Association](https://calhospital.org/file/financial-instability-infographic/) reports layoffs and hospitals in distress. Blaming them on Newsom is opinion; federal Medicaid cuts are a major cited factor. |
| Ben Golombek (CalChamber): "He was in the ads, was the reason that was defeated" / "We saw it in the polling." | Support for Prop. 30 fell after the ads ([PPIC and Berkeley polls](https://kqed.org/news/11930190/support-for-prop-30-slips-following-newsoms-opposition-blitz-new-poll-shows)). That the ads were **the** reason is unproven. |
| Golombek: Newsom was "an important backstop"; strong ties with business | Opinion; not graded. |
| Golombek: "a silent tax, particularly on small businesses" | Characterization. The employer tax increase is real. |
| Lorena Gonzalez (labor federation): "He joins the parade, signs the bill, then what?" | Opinion on enforcement. |
| Gonzalez: "He could've gone to those companies and got some of that money back" | Speculative, and omits Prop. 22 (see above). |
| Gonzalez: strikers' benefits cannot come until the debt is repaid | A political forecast; not graded. |

## What is materially misleading even where facts check out

- **GDP in current dollars** makes the gain look like 50% when real growth to 2025 was about 15.5%.
- **"Better off"** leads the piece, though unemployment is higher than in 2019 and, on PPIC's measure, so was poverty in 2024.
- **Two poverty measures** appear without a like-for-like trend.
- **Business figures** mix applications (apparently), program-assisted starts and Secretary of State filings without telling the reader they measure different things.
- **The Uber and Lyft complaint** leaves out the voter-approved law that settles their drivers' status.

## Suggested corrections

1. Replace "consistently tops" with "topped the list in 2024 and 2025".
2. Change "51 to 58" to "50 to 58", after checking every year against Fortune.
3. Source the 3.5 million and, if it is Census data, call it business applications.
4. Say the 17,000 were businesses helped by a state program, if confirmed.
5. Add inflation-adjusted GDP.
