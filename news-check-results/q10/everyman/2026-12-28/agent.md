# Fact check: "What women and their economic data look like in every Colorado county"
Colorado Sun, Tamara Chuang, Dec. 28, 2026
https://coloradosun.com/2026/12/28/women-economy-data-colorado-child-care-children-income/

## Rating: Two Pinocchios (of 4)

Most figures match the Women's Foundation of Colorado (WFCO) material or public data. The problems are in what some figures measure:

1. **"Sedgwick has zero" child care slots is wrong as a plain statement.** The state registry lists two licensed centers in the county, with 60 seats.
2. **The child care slot measure appears to leave out a large license category**, "preschool and school age." That understates supply in the article's lead number and county comparisons.
3. **Cost, housing and ranking figures carry more certainty than the data support.**

The article mostly relays the foundation's numbers accurately, which is why this is not a Three.

## The main problems

### 1. Sedgwick is not at zero
The [state licensed-facility data](https://data.colorado.gov/resource/a9rr-k8mu.json?$where=county%20in('Sedgwick','San%20Juan')) (read Dec. 28) lists:
- **Julesburg Early Education Center:** a school district program, 40 seats, quality rating 4, rating awarded April 2025. [Colorado Shines](https://www.coloradoshines.com/program_details?id=001o000000JBG4SAAX) shows it licensed for preschool, with 16 openings and accepting children.
- **Revere Lil' Raiders, Ovid:** 20 seats.

All 60 seats are licensed as "preschool and school age." Infant and toddler seats are zero, so "no licensed infant or toddler care" would be supported.

### 2. The slot measure (my reconstruction, strong but inferred)
WFCO [defines the measure](https://wfco.org/wp-content/uploads/2026/12/She-Counts-Indicators-and-Sources-12.2026.pdf) as "preschool and under" slots per 100 children aged 0–5. I recomputed all 64 counties from the current registry and the [State Demography Office's 2024 child counts](https://data.colorado.gov/resource/q5vp-adf3.json).

| | Article / WFCO | Infant + toddler + preschool only | Also counting home and "preschool and school age" seats |
|---|---|---|---|
| County median | 18.4 | 18.5 | 43.0 |
| Middle half of counties | 12.6–26.5 | 10.6–26.8 | 34.0–52.2 |
| Routt | 18.8 | 19.6 | 49.7 |
| Sedgwick | 0 | 0 | 51.7 |
| San Juan | 104.2 | **104.2** | 187.5 |

- The narrow count reproduces the published median, San Juan and Sedgwick almost exactly.
- The broad column is an **upper bound**, because combined seats can be used by school-age children.
- I did not see the dashboard's code or data. Its data date is unknown, and Lake and Park do not match on current data (5.6 and 5.7 against the foundation's 2.0 and 3.9).
- San Juan's "more than enough" rests on one center and about 24 children.

**The foundation also contradicts the article's top figure.** Its [press release](https://wfco.org/wp-content/uploads/2026/12/She-Counts-Press-Release_12.7.26.pdf) says supply "ranges from 2.0 slots per 100 children in Lake County to **45 in Cheyenne County**." The article reports San Juan at 104.2.

### 3. "A single mother... will spend 86% of her earnings"
The [report](https://wfco.org/wp-content/uploads/2026/12/She-Counts-Report-12.2026.pdf) supports 86% as a ratio. "Will spend" does not follow from it.
- The cost is a **2022 price estimate adjusted for inflation**, not what families pay. It does not reflect what a subsidy would take off.
- WFCO's definition says **income** of female-headed households with children, not earnings.
- The likely source figure for Routt is very noisy. Census median family income for female householders with their own children is **$37,321 ± $18,168** ([ACS 2020–24, table B19126](https://api.censusreporter.org/1.0/data/show/latest?table_ids=B19126&geo_ids=05000US08107)). Holding cost fixed, that margin puts the ratio anywhere from about 58% to 168%. I infer WFCO used this table; it does not say so.

### 4. Housing: the newest single-year data look different
The article uses present tense. WFCO pools **2023–2025** survey responses. The [2025-only fact sheets](https://coloradohealthinstitute.org/research/colorado-health-access-survey-2025) show trouble paying rent or mortgage as:

| Area | 2025 |
|---|---|
| Pueblo | 15.2% |
| El Paso | **11.1%** |
| Northeast (six counties) | **8.3%** |
| Southeast | 10.3% |
| Statewide | 11.3% |

On 2025 alone, El Paso and the northeast are at or below the state figure, not among the highest. These are all-respondent figures, and the dashboard may use women only or differ because of pooling. So this is a caution, not proof that 19% and 16% are wrong.

### 5. An undisclosed connection
Katie Carroll, the article's central example, [spoke at the foundation's She Counts presentation](https://www.denver7.com/news/local-news/new-womens-foundation-of-colorado-research-finds-women-cant-get-ahead-as-costs-outpace-incomes). I saw no mention of that in the article text I retrieved. It does not make her account untrue, but readers should know she was part of the launch.

## Claim-by-claim

### Child care

| Claim | Verdict |
|---|---|
| Routt has 18.8 slots per 100 children 5 and under, near the county median | **Matches the method** (median 18.4 in WFCO material). The Routt value itself is dashboard-only; I get 19.6. See problem 2 |
| Half of counties are between 12.6 and 26.5 | **Roughly consistent** (I get 10.6–26.8); exact values not checkable here |
| Sedgwick has zero | **Misleading to false** (problem 1) |
| A Sedgwick center is to open "Monday" | **Not checkable here.** I found no public record |
| San Juan has 104.2, "more than enough" | **Arithmetic reproduces**; conflicts with the press release; thin basis |
| No statewide affordability rate; median of 48 counties is 53% | **Not checkable here.** Not in the PDFs. "Average median" is garbled |
| Routt single mother, 86% for infant and toddler care | **Matches report; overstated as fact** (problem 3) |
| Cheyenne has the lowest "childcare affordability rate," 20% | **Number matches; wording confusing.** It is the lowest cost *burden*, so the most affordable |

### Pay and economics

| Claim | Verdict |
|---|---|
| Routt women make 74 cents per male dollar | **True.** $44,850 against $60,378 = 74.3% ([ACS B20017](https://api.censusreporter.org/1.0/data/show/latest?table_ids=B20017&geo_ids=05000US08107)). Covers all workers with earnings, including part-time |
| Routt median earnings exceed most neighbors | **True.** $54,196 overall, above all six I checked (Eagle, Grand, Garfield, Moffat, Rio Blanco, Jackson) |
| Morgan has a high earnings-to-self-sufficiency rate | **Not checkable here** (dashboard value) |
| Morgan has the most paid family leave claims per 1,000 residents | **Not checkable here.** The state statistics page refused access |

### Housing

| Claim | Verdict |
|---|---|
| Pueblo 19%, El Paso 16%, among the highest | **Exact values not checkable here**; see problem 4 |
| They join eight far-northeast counties | **Not checkable here.** The northeast survey region I checked has six counties; the other two are not identified |
| Southeast has the lowest share of women worried about stable housing | **Not checkable as stated.** The 2025 all-respondent figure is 6.2%, above the state (5.8%) and the northeast (4.5%) |
| El Paso affordability improved last year as prices fell, per the National Association of Realtors | **Direction partly supported** by local reporting of a lower price-to-income ratio. I did not find the Realtors figure |
| The measure is a survey of perceived problems | **True** (Colorado Health Access Survey) |

### Report, index and voting

| Claim | Verdict |
|---|---|
| WFCO's She Counts covers all 64 counties: economics, housing, caregiving, health, safety | **True** |
| Front Range women have better health care access than those near the eastern edge | **Broadly consistent** (24 counties have no maternal care providers); not tested region by region |
| Inspired by California's Women's Well-Being Index | **True** (report acknowledgements) |
| The index is in the report, weights indicators equally | **True** (19 indicators) |
| The index compares counties to the state **median** | **Conflicts with the report**, which says state **average** |
| Eastern Plains, San Luis Valley and Pueblo struggle more than the I-70 resort counties | **Supported in substance.** The report cites southern and northeast Colorado |
| Counties with higher female turnout also have more women with bachelor's degrees | **Supported by a proxy.** Total 2024 active-voter turnout ([Secretary of State](https://coloradosos.gov/pubs/elections/Results/2024/2024BiennialAbstract.pdf)) against women's degree share gives a moderate correlation, r = 0.43. It does not show cause |

The article leaves out the report's warning that the index "should not be interpreted as a definitive ranking." Some survey inputs are regional, so counties in a region share a score.

### Ballot measures

| Claim | Verdict |
|---|---|
| Amendment 87 and Proposition NN passed in November | **True.** Amendment 87 had [51.4% at the AP call](https://coloradosun.com/2026/11/06/amendment-87-results-passes-graduated-income-tax/) (not an official canvass figure) |
| Both change how some state taxes are collected and distributed | **True** |
| Both are intended to benefit early childhood and education | **Mostly true.** NN's [text](https://leg.colorado.gov/ballots/keep-and-spend-money-for-education-and-other-purposes/files/second-draft) (a draft analysis) says K-12 and "programs that support children," then any purpose after ten years. It does not single out early childhood |
| Allocation is still unclear | **True** |

### People and attribution

| Claim | Verdict |
|---|---|
| Louise Myrland is WFCO vice president of programs | **True** |
| Phyllis Resnick is executive director of the Colorado Futures Center | **True** |
| Resnick oversaw data collection with colleague Jennifer Newcomer | **Not confirmed.** The report's research team names Resnick, Jennifer Greenfield, Jason Evans and Melissa Reed, not Newcomer |
| Carroll is a Steamboat Springs working mother of two | **Consistent** with Denver7 |
| Routt Thrive by Five works on an early childhood investment fund | **Partly confirmed.** It works on sustainable early childhood funding; I did not confirm a fund |
| Author cofounded The Colorado Sun in 2018 | **True**, per the Sun's author page |

### Quotes and personal details: not checkable here
These appear to come from the reporter's interviews, and I found no independent record of the wording.
- **Carroll:** "not enough slots"; the spouse's 11-hour overnight wait; the son's employer-sponsored preschool and lost day; about 30% of after-tax income on child care; paying for Tuesday care for a 5-year-old; thinking of moving; "called on the right day"; the quotes on luck, friends in Steamboat and systemic fixes. Her launch remarks, as reported by Denver7, are consistent in theme.
- **Myrland:** "compounding challenges"; "we had a hard time finding everything"; the ballot-measure and child care investment remarks.
- **Resnick:** the quotes on perceived housing costs across incomes; women facing more challenges; the pattern not surprising lawmakers; Pueblo perhaps being better than 20 years ago; voter turnout and the "low-hanging fruit" remark.

## Limits of this check
- The fetch tool returned the article in excerpts, not one verbatim copy, so a sentence or disclosure could have been missed.
- I could not load the interactive dashboard's data.
- My slot recalculation uses today's registry, not WFCO's snapshot.

## Suggested corrections
1. Change "Sedgwick has zero" to "no licensed infant or toddler slots," and say which license types the measure excludes.
2. Reconcile 104.2 (San Juan) with the foundation's stated maximum of 45 (Cheyenne).
3. Say 86% compares estimated 2022-based prices with median income, with a wide margin of error.
4. Label the housing figures as pooled 2023–2025.
5. Disclose Carroll's part in the foundation's launch.
