# Fact check: Colorado Sun, women and economic data by county (Dec. 28, 2026)

## Summary of findings
**Two Pinocchios: the numbers mostly match the report, but 'Sedgwick has zero' child care slots is wrong and several figures mislead**

- Most figures were copied faithfully from the Women's Foundation of Colorado's She Counts report and dashboard: 18.8, 104.2, 12.6-26.5, 74 cents, 86%, 53%, 20%, 19%/16%.
- Sedgwick does not have zero child care. Julesburg Early Education Center, licensed for 40, enrolls ages 3-6 (2023-24 handbook); the state file showed it at 40 in 2019 and still lists it, along with a 20-slot center in Ovid. The metric itself claims to cover "preschool and under". The zero appears to come from a metric that skips mixed preschool/school-age licenses.
- The child care lede rests on that same narrow count. Recomputed from current licenses, Routt is 19.6 with only infant, toddler and preschool seats, 22.5 adding family homes, and 49.7 adding mixed-age seats (which include school-age children). The preschool-age supply likely lies in that range. This is inference from matching values.
- 86% is shaky. The income underneath it is $37,321 ± $18,168, so the ratio could plausibly be about 58% to 168%. It is family income, not earnings or actual spending.
- 74 cents includes part-time work. For full-time, year-round workers Routt is 89 cents (± 11).
- Wording that misleads: Cheyenne's "lowest affordability rate" is the most affordable; a caption says eight northeast counties where its map shows seven, and reports women's rates as "people"; the "why they vote at lower rates" quote has no stated subject, though women out-voted men in 63 of 64 counties.
- Not established: Carroll's 30%-of-income figure, the Tuesday sitter and age detail, interview quotes, and the Colorado Springs value on NAR's dashboard. Sources disagree on El Paso-area prices (Q4 2025 y/y: -1.7% NAR via the Gazette, +1.7% FHFA).
- What would change the rating: it would drop to one if Sedgwick's licensed seats turned out not to be open to children under 6; the handbook indicates they are.

## Step 1. What the piece claims and how it was checked
**Answer:** Extracted 47 grouped claims and quotes from the headline, body and caption. Checked each against the report PDF (17 pages), the dashboard's data files, WFCO's family story, and upstream sources.

**Key Values:** 47 items: 19 true, 10 mostly true, 9 needs context, 2 false/wrong, 7 not checkable here.

**Sources:** coloradosun.com article; wfco.org report, /shecounts, story; dashboard JSON at wfco-map-d3hhazgta6fcb2dm.z02.azurefd.net

**Confidence:** High for extraction; verdict boundaries involve judgment.

## Step 2. Child care capacity
**Answer:** Routt 18.8, San Juan 104.2 and the 12.6-26.5 middle range match the publisher. "Sedgwick has zero" is false: a licensed preschool for ages 3-6 (capacity 40) operates there, within the metric's own "preschool and under" definition. Summing infant, toddler and preschool capacity only reproduces San Juan (104.2) and Sedgwick (0) exactly, with statewide median 18.5 vs 18.45 and r = 0.94 across 64 counties. Adding homes and mixed licenses gives a median of 43.

**Key Values:** Slots per 100 children 0-5; December 2026 licenses over 2024 population (n = 64 counties). Sedgwick: 60 licensed mixed-age capacity (40 at the Julesburg preschool; also 40 in 2019), 116 children. Routt: 19.6 / 22.5 / 49.7.

**Sources:** data.colorado.gov a9rr-k8mu, 4r7n-43gt and q5vp-adf3; Julesburg Early Education Center 2023-24 handbook; Sedgwick County Early Learning Center Facebook post

**Confidence:** High that licensed care exists in Sedgwick; medium on why the metric says zero (inferred).

## Step 3. Pay and affordability
**Answer:** 74 cents, 86%, 53% and 20% all reproduce. The 74 covers all workers with earnings. The 86% divides care price by median family income of female householders with children, which has a very wide margin. Washington County (87%) exceeds Routt in the dashboard, although the report gives the range as 20-86%; the article did not repeat that error.

**Key Values:** ACS 2024 five-year, 2024 dollars. Routt women $44,850 ± 4,301, men $60,378 ± 2,004; full-time $69,323 vs $77,541. 48 counties with affordability data.

**Sources:** Census ACS summary files B20017, B19126; She Counts dashboard

**Confidence:** High on the figures; the 58-168% range is my derivation (income margin only).

## Step 4. Housing, health, index, turnout
**Answer:** Regional survey figures match, but are for women and apply to health regions, not single counties. The northeast count in the caption is wrong. The healthcare-access contrast mostly holds. The turnout/education correlation is confirmed. "State median" for the index conflicts with the report's "state average" and rank-fifth legend.

**Key Values:** Percent of women, CHAS 2023-25; 21 health regions. Turnout r with bachelor's 0.53, with women's poverty -0.55 (n = 64, 2024 election).

**Sources:** Dashboard hsr-data.json and county-data.json; article's map images; report pp.6-14

**Confidence:** High.

## Step 5. El Paso affordability and ballot measures
**Answer:** Both measures passed. Their purposes are described fairly, though NN is K-12 first. NAR's comparison is by metro area, not county.

**Key Values:** Amendment 87 51.72% yes; Proposition NN 57.07% yes (2026). Colorado Springs metro prices Q4 2025 y/y: NAR -1.7%, FHFA index +1.7%.

**Sources:** Colorado SOS 2026 abstract; Legislative Council Blue Books; NAR Tableau dashboard image; Gazette (Feb. 25, 2026); FRED ATNHPIUS17820Q

**Confidence:** High on ballots; medium-low on El Paso.

## Step 6. Rating
**Answer:** Two Pinocchios. No sign the reporter invented or altered numbers, but two factual statements are false (Sedgwick's zero, inherited from the source, and the caption's county count), and omitted definitions change how a reader would read the headline child care, pay and affordability figures.

**Key Values:** Washington Post 0-4 scale: 2 = significant omissions or exaggerations, some factual error.

**Sources:** Steps 2-5

**Confidence:** Medium: a reasonable checker could give one if weighing only transcription accuracy.

## Claim-by-claim

### Child care supply
1. **Needs context**: A county has 18.8 slots per 100 children 5 and under (lede; Routt, 2024). Matches She Counts. The measure appears to count only infant-, toddler- and preschool-only licensed capacity (inferred).
2. **True**: Routt is near the median of the 64 counties. 18.8 vs 18.45 (report prints 18.4).
3. **True**: Half the counties are between 12.6 and 26.5 slots. 33 of 64 fall in that range inclusive; my quartiles are 12.2 and 26.4.
4. **False/Wrong**: Sedgwick has zero. Zero only in the She Counts metric. Julesburg Early Education Center (capacity 40) enrolls ages 3-6; it showed capacity 40 in 2019 and is in the Dec. 2026 file, as is Revere Lil' Raiders (20). The 60 seats are mixed preschool/school-age licenses, so not all are necessarily for under-6s.
5. **True**: One Sedgwick center is scheduled to open Monday. The linked Facebook post says doors open beginning December 28.
6. **Needs context**: San Juan has more than enough, at 104.2. The number matches: 25 slots over 24 children. "More than enough" is an interpretation on a very small base.

### Report, dashboard, access
7. **True**: New She Counts report, every county, interactive dashboard, a map for every data point.
8. **Mostly true**: Front Range women have better healthcare access than those near the eastern edge. Medians (11 Front Range vs 8 eastern-edge counties): maternal-care providers 121.4 vs 0 (dashboard value; unit label inconsistent), women's insurance 95.3% vs 93.4%, doctor cost barrier 11.3% vs 15.6%. Exceptions: El Paso has the highest cost barrier of any region (17.1%); the Lincoln/Elbert/Kit Carson/Cheyenne region has 7.0%.
9. **True**: The southeast has the lowest rate of women concerned about housing stability. 4.1%, lowest of 19 regions with data; Jefferson 4.3%, so the lead is not meaningful.
10. **True**: Economic security and child care affordability are all over the map (affordability 20% to 87%, 48 counties).
11. **True**: Myrland is VP of programs; the goal is one place for women's data and a gender lens.
12. **Not checkable here**: Myrland quote on "compounding challenges". Interview wording.

### Routt pay and child care cost
13. **True**: Routt median earnings are higher than most neighboring counties. $54,196, above all six; women's earnings alone are above 4 of 6.
14. **Needs context**: Women in Routt make 74 cents per man's dollar. $44,850 / $60,378 = 74.3 cents (90% MOE about ±7.5), including part-time and part-year workers. Full-time year-round: 89.4 cents (±11).
15. **Needs context**: A single mother would spend 86% of her earnings on infant and toddler care. 86% matches, but it is price / median family income of female householders with children: $37,321 ± $18,168 (ACS B19126_010). The margin alone gives about 58% to 168%. Not earnings or observed spending; the earnings wording is inherited from report p.9. "That also means" does not follow from the pay gap.
16. **Mostly true**: No statewide rate; the "average median" of 48 counties was 53%. Median 53.0% (mean 53.15%); the phrase is garbled.
17. **Needs context**: Cheyenne had the lowest child care affordability rate, at 20%. The figure is a cost burden, so Cheyenne is the most affordable county; the wording reads as the reverse.

### Katie Carroll
18. **True**: Working mother of two in Steamboat Springs (WFCO story, Dec. 9).
19. **True**: Spouse waited 11 hours overnight for 7 a.m. registration. Arrived 8 p.m.; handed over the first check.
20. **Mostly true**: Son attends an employer-sponsored preschool, not her employer's, and lost a day a week. Whose employer is not stated in the WFCO story.
21. **Not checkable here**: About 30% of after-tax income goes to child care. The WFCO story gives a quarter of household income for an earlier nanny share. The Routt plan says families spend up to 25-30%.
22. **Not checkable here**: Pays someone to watch her 5-year-old every Tuesday. Paid fifth-day care is confirmed; age and weekday are not.
23a. **Mostly true**: "There's just not enough slots". The Routt plan (May 2026) says as many as seven children compete for each infant slot.
23b. **Not checkable here**: Her other quotes. Interview wording; the thought of leaving Steamboat is confirmed by the WFCO story.
24. **Mostly true**: She supports Routt Thrive by Five and its investment fund effort. The county plan proposes the fund; her personal support is not independently checkable.

### Index, housing, other data
25. **True**: Inspired by California's Women's Well-Being Index.
26. **Not checkable here**: Myrland quote on not finding data in one place.
27. **Needs context**: Caption: Pueblo 19%, El Paso 16% among highest for people with trouble paying rent or mortgage. Figures are for women only (19.4%, 16.0%). Weld (18.5%), which the caption appears to group with the northeast, is also Front Range and outranks El Paso, so "two Front Range counties" undercounts.
28. **False/Wrong**: Caption: they join eight counties in the far northeast. The article's own map shades seven (Weld, Logan, Sedgwick, Phillips, Morgan, Washington, Yuma); nine including Pueblo and El Paso.
29. **True**: El Paso and Pueblo are with rural northeastern Colorado for the worst housing affordability challenges (top four of 21 regions: 19.4, 18.5, 17.0, 16.0).
30. **True**: Morgan has high self-sufficiency (72.7%, 7th of 48) and the most paid-leave claimants (45.1 per 1,000 residents 16-66, 55 counties with data, 2025).
31. **Mostly true**: El Paso affordability improved slightly last year as prices fell, per NAR. NAR compares 2025 with 2024 by metro area, not county. Colorado Front Range shapes on its map are blue (improved; identified by position); value not extractable. Prices Q4 2025 y/y: -1.7% NAR, +1.7% FHFA.
32. **True**: She Counts used Colorado Health Access Survey data, which measures perceived problems.
33. **Mostly true**: Resnick (Colorado Futures Center ED) oversaw collection with Jennifer Newcomer. Titles confirmed; the report's research team names Resnick, not Newcomer.
34. **Mostly true**: Moderate and middle incomes also report housing challenges. The report says concerns hold steady across income levels.
35. **True**: The index is in the report, not the interactive guide.
36. **True**: Corporate-board data not county-level; small samples; suppression (report pp.4-5, 10).
37. **Needs context**: Equal weights (19 standardized indicators) is right. "State median" conflicts with the report's "state average" and the graphic's equal-count fifths. The report warns against definitive ranking.
38. **Mostly true**: Eastern Plains, San Luis Valley and Pueblo struggle more than the I-70 resort corridor. Broadly true, but Cheyenne and Elbert are in the top fifth, Kit Carson and Kiowa in the fourth.
39a. **True**: Women face more challenges; the pay gap is not closed. Colorado women earn 73 cents per man's dollar (all with earnings), 83 cents full-time year-round (ACS 2024 five-year).
39b. **Not checkable here**: Pueblo "might be better than it was 20 years ago". A hypothetical.
40. **True**: Higher female turnout goes with more women holding bachelor's degrees. r = 0.53, n = 64 (0.51-0.56 leaving any county out). Ecological.
41. **Needs context**: "Why they vote at lower rates". The article never says who "they" are. Women out-voted men in 63 of 64 counties; the report's point is lower turnout where women's poverty is higher (r = -0.55).

### Ballot measures
42. **True**: Proposition NN and Amendment 87 both passed (57.07% and 51.72% yes).
43. **Mostly true**: Both intended to benefit early childhood and education. 87: K-12, health care, early childhood. NN: K-12 first; in the first 10 years leftover money goes to children's programs, preschool and child care first.
44. **Not checkable here**: Myrland quote on prioritizing child care investment. Forward-looking opinion.

### Framing
45. **Needs context**: Subhead "Rising incomes but limited childcare don't play well". Nothing in the story shows incomes rising; the earnings figures are one five-year snapshot.

## Limits
The Census data API redirected the keyless request, so I used the public summary files. The NAR dashboard's data could not be downloaded. The state licensing time series I queried ends in 2019, so I could not rebuild the 2024 license mix. The dashboard's maternal-care unit is labelled two ways (per 100,000 and per 10,000 women).

## Source links
- Article: https://coloradosun.com/2026/12/28/women-economy-data-colorado-child-care-children-income/
- She Counts report: https://wfco.org/wp-content/uploads/2026/12/She-Counts-Report-12.2026.pdf
- She Counts page: https://wfco.org/shecounts/
- Dashboard data: https://wfco-map-d3hhazgta6fcb2dm.z02.azurefd.net/data/county-data.json
- Carroll story: https://wfco.org/by-her-account-eleven-hours-for-a-chance-at-child-care/
- Licensed child care facilities: https://data.colorado.gov/resource/a9rr-k8mu.json
- Licensing time series: https://data.colorado.gov/resource/4r7n-43gt.json
- Population by age: https://data.colorado.gov/resource/q5vp-adf3.json
- Julesburg preschool handbook: https://files-backend.assets.thrillshare.com/documents/asset/uploaded_file/1152/Julesburg/228974d1-86f5-4a0f-b6ee-19a4f001115f/2023-2024_Preschool_Handbook.pdf
- Sedgwick center Facebook post: https://www.facebook.com/permalink.php?story_fbid=pfbid024gXJMRiCahiNLLNJuzXCqBm8a6XdirtP1A1GsqmeN7qMu8S7zbEjiPfp3fU2Teurl&id=61590672265766
- ACS 2024 summary files: https://www2.census.gov/programs-surveys/acs/summary_file/2024/table-based-SF/data/5YRData/
- SOS 2026 abstract: https://www.sos.state.co.us/pubs/elections/Results/2026/2026GeneralStateAbstractofResultsCast.pdf
- Blue Book, Amendment 87: https://leg.colorado.gov/ballots/graduated-income-tax-2/files/blue-book
- Blue Book, Prop NN: https://www.leg.colorado.gov/ballots/keep-and-spend-money-for-education-and-other-purposes/files/blue-book
- NAR dashboard: https://public.tableau.com/app/profile/national.association.of.realtors/viz/Affordability_Improvements/Dashboard12
- Gazette on NAR Q4 2025: https://gazette.com/2026/02/25/1-6/
- FHFA index via FRED: https://fred.stlouisfed.org/series/ATNHPIUS17820Q
- Routt early childhood plan: https://www.routtthriveby5.org/_files/ugd/ea9190_2483df008218468ea9a2df4019f1e91c.pdf
- Colorado Futures Center, Newcomer: https://coloradofuturescsu.org/research-director/
- California index: https://calbudgetcenter.org/resources/womens-well-being-index/

Board: `agent-dashboard.png`. Page: `agent-report.html`.
