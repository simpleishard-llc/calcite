# Fact check: Daily Yonder, rural counties, disability and quality of care (Dec. 29, 2026)

![Dashboard](agent-dashboard.png)

## Core finding holds, but a key comparison is wrong: Two Pinocchios

**Two Pinocchios (of 4).** The article is right that 2021 Medicare quality measures were worst in rural counties with the most disability: flu vaccination 32.8% against 51.5% in the least-disabled urban counties, and mammography 35.1% against 47.2%. I reproduced the University of Minnesota figures from public county data. But it garbles important numbers around that finding.


- **The hospitalization comparison is wrong.** 3,194 per 100,000 is the *highest*-disability urban group, not the lowest. The lowest is 2,417, so the contrast with rural 3,429 is 42%, not 7%. The error understates the contrast the sentence describes.
- **The death rates are mislabeled.** 834 and 693.4 per 100,000 are 2019 age-adjusted deaths from *all causes* (CDC), not deaths "from major medical conditions" in a 2025 analysis.
- **"Rural was worse on all three" is misleading.** Rural counties had *fewer* preventable hospital stays than urban ones in three of four disability quartiles. The source brief's own summary makes the same overstatement.
- **The top-quartile rural excess in hospital stays is fragile.** The brief compares the top quarter of rural counties (42.7%+ disability) with the top quarter of urban ones (38.2%+). With one shared set of cut-offs it is 3,324 vs 3,292 (my calculation, p=0.28). Even on the brief's own groups I get p=0.25, against its reported p<0.001.
- **Sourcing slips:** the 2.6-times figure links to the wrong (Korean) study, and the Brookings "quote" splices two sentences.
- **Not established:** that disability or rurality causes the gaps. Disability tracks low income (r=-0.58); adjusting for income and uninsurance shrinks the mammography rural gap from 2.9 to 0.4 points and the flu gap from 8.8 to 5.3.
- **Could not check:** remarks made only to the Daily Yonder, whether Heitkamp and Sununu led the June session, and the ACP paper's full text (the journal returned HTTP 403).

**What would change the grade:** a correction fixing the 3,194 sentence, the death-rate label and the link would bring it near One Pinocchio. A checker who weights the two false numbers above the sound headline finding could reasonably give Three.


## Step 1. The central study and its numbers

**Answer:** The flu and mammography figures are exact. The hospitalization sentence has one right number and one wrong comparator.

**Key values:**
- Flu, 2021: rural 40.0 / 38.0 / 35.8 / 32.8%; urban 51.5 / 47.8 / 43.2 / 39.6% (quartile 1 to 4).
- Mammography, 2021: rural 45.0 / 42.5 / 39.5 / 35.1%; urban 47.2 / 45.0 / 42.5 / 39.1%.
- Preventable stays per 100k, 2021: rural 2,355 / 2,717 / 2,916 / 3,429; urban 2,417 / 2,744 / 2,925 / 3,194.
- n, rural/urban counties: about 478-487 and 293-295 per quartile (hospital stays 462-483 and 292-295).
- Recalculation matched all rural hospital figures exactly; urban ones within 23 per 100k (8 Connecticut counties could not be matched, one possible reason).

**Sources:** UMN brief; CHR 2024; ACS B18101; USDA ERS.

**Confidence:** High: published figures and an independent rebuild agree.

## Step 2. Does the comparison mean what it appears to?

**Answer:** Disability and worse measures go together. The rural-versus-urban contrast depends on the measure and on how quartiles are cut.

**Key values:**
- Top quartile with shared cut-offs, rural vs urban: flu 33.1 vs 37.9% (n=599/171); mammography 35.6 vs 37.6% (n=598/171); stays 3,324 vs 3,292 (n=586/171, Kruskal-Wallis p=0.28).
- County correlation with disability: flu -0.39 (n=3,115), mammography -0.45 (n=3,113), stays +0.32 (n=3,065). After log income and uninsured share: -0.12, -0.28, +0.15.
- Rural coefficient, raw / with disability / plus income and uninsured: flu -8.8 / -7.5 / -5.3 points; mammography -2.9 / -1.5 / -0.4 points; stays +34 / -120 / -379 per 100k.
- Rurality and disability correlate weakly (r=0.19). Leaving out any one state keeps the brief-style top-quartile stay gap positive (154 to 257 per 100k).
- Direction: the 2019 release of each measure also predicts 2022 disability (r=-0.32 flu, -0.44 mammography, +0.34 stays; the last slightly stronger than the 2024 release, +0.32). The data cannot say disability drives quality. The periods overlap, so this is a weak test.
- These are county averages (ecological): they say nothing about whether a disabled person gets worse care. A causal claim needs person-level claims data with individual disability status and a longitudinal design.
- Claims-based flu and mammography rates cover only fee-for-service enrollees and may miss care billed elsewhere.

**Sources:** My calculations from the public files above (unweighted county means unless stated).

**Confidence:** Medium: solid arithmetic, simple controls, observational county data.

## Step 3. The background studies

**Answer:** The death-rate label is false and one link is wrong. The maternal, cancer-screening and IDD statements broadly hold.

**Key values:**
- Deaths: 834.0 rural vs 693.4 urban per 100,000, 2019, all causes, age-adjusted.
- Maternal ICU admission, 2019: rural/urban rate ratio 1.14.
- Cervical screening, substantial vs no self-care difficulty: 37% vs 78%; breast 52% vs 79% (NHIS 2021 and 2023).
- IDD diabetes hospitalization: 2.6 times (Ontario).

**Sources:** NCHS; ACP; Harrington; Kozhimannil; ACS and Cancer; Balogh; Youn.

**Confidence:** High on the death rates, link and IDD; medium on how the ACP paper words its figures, which I could not read.

## Step 4. Brookings, quotes and policy context

**Answer:** The Brookings material is a symposium summary, and the quotation is spliced. Interview quotes cannot be independently checked.

**Key values:**
- Symposium: June 25, 2026.
- Rural Health Transformation Program: $10 billion a year, half split equally, $100 million per state.
- Median household income, rural top-disability counties: $49,141 vs $57,305 urban top-disability (CHR 2024).

**Sources:** Brookings; CMS; CHR 2024.

**Confidence:** High on the wording and program structure; low on who led the session.

## Step 5. The rating

**Answer:** Two Pinocchios: significant errors and omissions, with a sound central finding.

**Key values:**
- 28 items: 13 correct, 5 mostly correct, 4 misleading / altered, 2 false, 4 not checkable.
- Materially misleading even where numbers are right: rural "poorer on all three"; "residents hospitalized" for stays; quartiles that are not like-for-like; no mention that data are from 2021 or cover only traditional Medicare.
- Errors in the source brief, not the article: it attributes the rural-urban codes to OMB (they are USDA ERS), and I could not reproduce its p<0.001 for top-quartile hospital stays.

**Sources:** Washington Post Fact Checker scale; steps 1-4.

**Confidence:** Medium: grading is judgment and sits between Two and Three.

## Claim by claim

| # | Claim or quote | Verdict | Evidence |
|---|---|---|---|
| 1 | Earlier studies show rural residents and people with disabilities face barriers to quality care | Correct | Consistent with the sources below and the CMS work the UMN brief cites. |
| 2 | New research finds residents of high-disability rural counties face "even steeper gaps" | Mostly correct | Levels are worse on all three measures. The rural-urban gap widens for mammography and hospital stays but NARROWS for flu (11.5 to 6.8 points). |
| 3 | A new University of Minnesota RHRC study looked at rurality and disability together | Correct | Policy brief, October 2026. |
| 4 | Care often depends on distance; urban residents live near dense specialist networks; new research shows steeper rural barriers | Mostly correct | Fair background. The new brief did not measure distance or access; it measured three county-level quality rates. |
| 5 | A 2025 Annals of Internal Medicine analysis found rural people have significantly worse outcomes across major conditions | Mostly correct | It is an American College of Physicians position paper (PubMed type: consensus statement) summarizing others' work, not an original analysis. ACP confirms higher rural death rates for the listed causes. |
| 6 | Age-adjusted, 834 rural vs 693.4 urban per 100,000 "died from major medical conditions" | False | 834.0 and 693.4 are CDC/NCHS 2019 death rates for ALL causes (Data Brief 417). Deaths include injuries and everything else, and the data year is 2019, not 2025. |
| 7 | Disparities include heart disease, cancer and chronic lower respiratory disease | Correct | ACP release also lists unintentional injury and stroke. |
| 8 | Rural pregnant patients face higher rates of severe complications and intensive care admission | Correct | Harrington et al. (AJPH 2023), 2019: ICU admission rate ratio 1.14, a small gap. Kozhimannil et al. (2019): 9% higher adjusted odds of severe morbidity or death (raw gap 1.40% vs 1.35%). |
| 9 | A 2026 American Cancer Society study: adults with disabilities have lower breast, cervical and colorectal screening | Mostly correct | Holds for several disability types. Omitted: stool testing for colorectal cancer was HIGHER with substantial mobility difficulty (22% vs 16%). Data: NHIS 2021 and 2023. |
| 10 | Adults with IDD were 2.6 times more likely to be hospitalized for diabetes-related ambulatory care-sensitive conditions | Correct | Figure is right: Balogh et al., Diabetic Medicine (online 2014, print 2015), Ontario adults 30-69. |
| 11 | Link offered as the source of the 2.6 figure | Misleading / altered | The link goes to Youn et al. 2022 (Scientific Reports), a Korean cohort of newly diagnosed type 2 diabetes patients, 2002-2013. Its abstract has no 2.6 figure; its intellectual-disability hazard ratio is 5.52. |
| 12 | Henning-Smith is lead researcher and co-director of the RHRC | Correct | First-listed author; co-director per 2026 listings. |
| 13 | Three fee-for-service Medicare measures: flu shots, mammograms, preventable hospitalizations | Correct | Correct. Omitted: 2021 data (a pandemic year), ages 65+ (mammography 65-74), Medicare Advantage enrollees excluded. |
| 14 | Method: county rates analyzed by rurality and county disability prevalence | Correct | Disability means the share of residents 65+ with a disability; quartiles were cut separately inside rural and urban counties. The article says neither. |
| 15 | Rural counties had poorer quality than urban counties (all three measures) | Misleading / altered | Faithful to the brief's "Key Findings", but its own Figure 3 shows rural hospital stays LOWER (better) in three of four quartiles. All-county means: 2,855 rural vs 2,822 urban. |
| 16 | As disability prevalence rose, quality fell on all three measures | Correct | Matches the figures and my recalculation. |
| 17 | Top-disability rural counties had the worst flu, mammography and hospitalization rates | Correct | True of the point estimates. For hospital stays, my test cannot separate rural from urban top quartile (p=0.25). |
| 18 | Quote: "The magnitude of the difference was really striking ... underperforming on all of these quality measures" | Not checkable | Interview given to the Daily Yonder. The factual content about low rates and worst rural high-disability counties fits the data. |
| 19 | Flu: 51.5% urban low-disability vs 32.8% rural high-disability | Correct | Brief Figure 1; recalculated 51.4% and 32.8%. |
| 20 | Mammography: 47.2% vs 35.1% | Correct | Brief Figure 2; recalculated 47.3% and 35.1%. |
| 21 | 3,429 rural high-disability residents per 100,000 were hospitalized | Mostly correct | Number is right (recalculated 3,429). Unit is wrong: hospital STAYS per 100,000 fee-for-service Medicare enrollees, not residents or distinct people. |
| 22 | 3,194 per 100,000 is the rate for urban residents in the LOWEST-disability communities | False | 3,194 is the urban HIGHEST-disability quartile. The lowest is 2,417. The correct contrast is 42% higher (3,429 vs 2,417), not 7%. |
| 23 | Quote: these are among the least well-resourced counties; lower quality leads to greater need and a "vicious cycle" | Not checkable | Quote itself not checkable. "Least well-resourced" fits my check: rural top-disability counties have the lowest median household income of the eight groups ($49,141) and highest child poverty (26.7%). The forecast is opinion, not graded. |
| 24 | Brookings researchers "found similar connections" | Misleading / altered | It is a research summary of a Brookings-AEI symposium, not a study of disability or care quality. It names disability as one way poor health weakens local economies. AEI is omitted and the name is misspelled "Brooking". |
| 25 | A June 2026 symposium examined the economic and community consequences of declining rural health | Correct | Held June 25, 2026; summary published August 19. It also covered social determinants and chronic disease. |
| 26 | The panel was led by former Sen. Heidi Heitkamp and former Gov. Chris Sununu | Not checkable | They do co-chair the Brookings-AEI commission. The summary names neither, and I found no agenda showing they led this session. |
| 27 | Quoted as one finding: "...cause and a consequence of economic disadvantage and ... poor health outcomes," and "limited economic opportunity forms a self-reinforcing cycle" | Misleading / altered | Two separate sentences are cut and joined. The original second sentence is "Poor health outcomes and limited economic opportunity form a self-reinforcing cycle in many rural communities." "form" became "forms". |
| 28 | Quote: rural communities are not monolithic; Rural Health Transformation money should be targeted, not spread equally | Not checkable | Interview opinion. Context omitted: half of each year's $10 billion is split equally among states by design ($100 million each, CMS). |

## Sources

- [The article under review](https://dailyyonder.com/quality-of-care-for-rural-communities-with-high-disability-rates-is-lacking-research-shows/2026/12/29/)
- [UMN RHRC policy brief, October 2026](https://rhrc.umn.edu/wp-content/uploads/2026/10/County-Level-DIfferences-in-Medicare-Quality-Measures_final.pdf)
- [County Health Rankings 2024 analytic data](https://www.countyhealthrankings.org/sites/default/files/media/document/analytic_data2024.csv)
- [County Health Rankings 2019 analytic data](https://www.countyhealthrankings.org/sites/default/files/media/document/analytic_data2019.csv)
- [CHR 2024 measure sources and years](https://www.countyhealthrankings.org/sites/default/files/media/document/2024%20Select%20and%20additional%20measures%2C%20data%20sources%20and%20years_1.pdf)
- [Census ACS 2018-22, table B18101](https://www2.census.gov/programs-surveys/acs/summary_file/2022/table-based-SF/data/5YRData/acsdt5y2022-b18101.dat)
- [USDA ERS Rural-Urban Continuum Codes 2023](https://www.ers.usda.gov/media/5768/2023-rural-urban-continuum-codes.csv)
- [CDC NCHS Data Brief 417](https://www.cdc.gov/nchs/products/databriefs/db417.htm)
- [ACP position paper (abstract via Europe PMC; full text blocked)](https://www.acpjournals.org/doi/10.7326/ANNALS-24-03577)
- [ACP press release, March 31, 2025](https://www.acponline.org/acp-newsroom/acp-says-rural-communities-need-support-to-decrease-health-disparities-and-improve-access-to-care)
- [Harrington et al., AJPH 2023 (abstract)](https://doi.org/10.2105/AJPH.2022.307134)
- [Kozhimannil et al., Health Affairs 2019 (seen through search excerpts)](https://www.healthaffairs.org/doi/10.1377/hlthaff.2019.00805)
- [American Cancer Society release, Sept. 10, 2026](https://pressroom.cancer.org/adults-with-disabilities-lower-screening-rates)
- [Mazzitelli et al., Cancer 2026 (abstract)](https://doi.org/10.1002/cncr.70557)
- [Balogh et al., Diabetic Medicine (abstract, PMID 25185567)](https://pubmed.ncbi.nlm.nih.gov/25185567/)
- [Youn et al., Scientific Reports 2022 (the linked study)](https://www.nature.com/articles/s41598-022-05557-5)
- [Brookings research summary, Aug. 19, 2026](https://www.brookings.edu/articles/health-outcomes-in-rural-america/)
- [Brookings-AEI commission launch page](https://www.brookings.edu/events/americas-rural-future-brookings-aei-launch/)
- [CMS Rural Health Transformation fact sheet, Nov. 9, 2026](https://www.cms.gov/newsroom/fact-sheets/rural-health-transformation-program-year-2-awards)
- [RHRC people page (title of Henning-Smith, seen through search)](https://rhrc.umn.edu/about-rural-health-research-center/people)
