# Judge — news q10, 2026-12-30

**Question/claim:** Fact-check the Daily Yonder article of Dec. 29, 2026, "Quality of Care for Rural Communities With High Disability Rates Is Lacking, Research Shows" (https://dailyyonder.com/quality-of-care-for-rural-communities-with-high-disability-rates-is-lacking-research-shows/2026/12/29/). Central claim: a University of Minnesota (UMN) study finds that quality of care falls as county disability rises, and is worst in rural counties with the most disability.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: the unaided arms were checked by the orchestrator; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Site citation check: a search for "askamerica" in the everyman and expert answers, and in expert's HTML report, found nothing. No discount applies.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 31 numbered items, plus the photo | 22 in `claims.json` (19 author, 3 speaker) | 28 items (4 not checkable) |
| Central claim | True | True | Holds (mostly correct; "even steeper gaps" fails for flu) |
| Data used | UMN brief with its figures, CDC, CHR source list, cited papers | UMN brief text, CDC, cited papers, 5 warehouse tables (4 for proxies, 1 for a death-rate check) | UMN brief with its figures, CDC, cited papers, own rebuild from county files |
| Vintage of the three measures | 2021, stated | Not stated | 2021, stated |
| 3,194 comparison | False; correct figure 2,417, read from Figure 3 | Partially false; "about 2,417", inferred | False; 2,417, read and rebuilt |
| 834 vs 693.4 | Numbers real, description wrong (2019, all causes) | Partially false (2019, all causes) | False (2019, all causes) |
| "Rural poorer than urban" | Overstated; fails for stays in 3 of 4 groups | Mostly true; caveat dropped | Misleading; fails for stays in 3 of 4 groups |
| Visual | Tables only | Four-panel dashboard | Eight tiles and six panels |

## Verification

**Central claim.** I fetched the UMN brief and read its text and Figure 3. The file is byte-identical to expert's copy. The brief says the poorest quality on each of the three measures "was within rural counties with the highest rates of disability". All three arms are right on this.

**3,194.** The article says this is the rate for urban communities "with the lowest prevalence of disability". Page 4 of the brief gives 3,429 rural and 3,194 urban, both "in the highest quartile". Figure 3 prints:

| Quartile | Rural | Urban |
|---|---|---|
| 1 | 2355 | 2417 |
| 2 | 2717 | 2744 |
| 3 | 2916 | 2925 |
| 4 | 3429 | 3194 |

The article is wrong and all three arms caught it. The gap is 42% (3,429 / 2,417), not 7%. askamerica reached 2,417 by inference from the range on page 1. The inference is right and it was disclosed.

**"Rural poorer than urban" on all three.** Figure 3 shows rural lower, so better, in quartiles 1 to 3. This supports everyman ("Overstated") and expert ("Misleading"). askamerica's "mostly true" is lenient. It noted the "few significant differences" caveat and compared 2,355 with 2,417, but did not have the full pattern.

**834 and 693.4.** CDC Data Brief 417 gives 834.0 rural and 693.4 urban for 2019, all causes. All three arms are right. askamerica's 2017 check values (urban 710.7, rural 845.8) match the CDC table. Its warehouse check used 2017 to test a 2019 figure, and the query log shows a `stale_year_pin:caution`. It gave the year and compared like with like, so this is a stale vintage but not an error.

**Data year.** The 2024 County Health Rankings source list gives 2021 for flu vaccination, mammography and preventable stays. everyman and expert say the article omits this. askamerica does not mention it in `agent.md` or `report.html`.

**Subheadline.** The page reads "in a number of metrics of care for residents with disabilities, rural communities lag behind". The brief measures all fee-for-service Medicare enrollees in a county, not people with disabilities. Only everyman graded this line, and called it misleading. askamerica and expert make the general point that county averages do not describe disabled people, but neither ties it to the subheadline. The brief's own conclusion uses similar wording, which everyman notes.

**Cancer screening.** All three found the stool-test exception. askamerica still graded the claim "true"; the other two graded it "mostly".

**expert's own calculations.** It reports matching all rural stay figures and coming within 23 per 100,000 for urban. It reports 3,324 vs 3,292 with shared cut-offs (p=0.28), and p=0.25 on the brief's groups against the published p<0.001. I did not rerun these. The brief confirms that quartiles were cut separately for rural and urban counties, so the like-for-like concern is valid. The p-value conflict is unresolved and expert states it as its own result.

**askamerica rating match.** `report.html` shows One Pinocchio, with "Honesty 87/100" and "Bias 0/100". `agent.md` says 1 Pinocchio. No mismatch.

**Open items for a live query.** askamerica's poverty and premature-death quartile tables can only be checked in the warehouse. It should also be checked that 2017 is the latest annual year in `health.cdc_mortality`, and that no fresher table exists. The proxies are labelled as such. They do not affect the ranking.

No figure in any arm looked fabricated. No arm used a wrong table for a headline number.

## Ranking rationale

**1. expert.** It has the right central verdict and all the main errors. It rebuilt the study from public county files, so its check does not rest only on the brief. It alone found that the flu gap narrows with disability (11.5 to 6.8 points) and that the quartiles are not like-for-like. It marks interview remarks as not checkable. Weak points: it is dense, and it does not grade the subheadline.

**2. everyman.** It has the full quartile table, the 2021 data year, the subheadline problem and the widest claim coverage. Its two-Pinocchio grade is argued and fits two wrong statistical statements, an altered quote and a wrong link. It lists usable corrections. It did not recompute anything, and says so.

**3. askamerica.** It caught the same main errors, and its sourcing is sound. It falls behind on three points. It missed the 2021 data year. It did not grade the subheadline. It graded the rural-versus-urban sentence and the screening claim too kindly. One Pinocchio is lenient for this set of errors. Its warehouse tables are honest proxies but test none of the article's figures. The poverty proxy does add evidence for the "least well-resourced" remark, which everyman left untested. That result (highest of eight groups) holds only with Puerto Rico excluded, which it disclosed.

**What would change the ranking.** If expert's rebuild proved wrong, everyman would lead. If askamerica had stated the data year, graded the subheadline and read Figure 3, it would be level with everyman or ahead of it because of the poverty evidence. The gap between second and third is modest.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Concrete cause: it worked from the extracted text of the brief and never obtained the bar labels in Figures 1 to 3. It also did not follow the brief's stated source (2024 County Health Rankings) to the years of its measures, and did not make the displayed subheadline a claim. The catalog search was not the cause, and web sources were used well.

## Recipe check

`fact-check-a-news-article` is the governing recipe and was served. Broaden it; a new recipe is not needed.

Rules that exist and were not fully followed:

- Item 40: test a source's summary sentence against the source's own figures, and fetch the data file behind a chart. This covers "rural poorer than urban". askamerica quoted the caveat but did not get the values by quartile.
- Item 45: a claim wider than its evidence is not "true". This covers the population mismatch and the screening claim.
- Item 30: account for every remaining sentence, including photo captions. askamerica did not list the photo caption.

Rules that are too narrow (everyman reached both points, askamerica did not):

- Item 30 does not name the subheadline. Add: grade the displayed subheadline as its own claim, and compare the population it names with the population the study measured. A county average is not a result for a subgroup living in the county.
- Item 47 asks for the true data year only when a report carries values forward. Add: when a cited study uses a compiled dataset, open that dataset's source-and-year list and record the collection year of each measure. If the piece omits an old or unusual year, add that to `misleading_framing`.

Warehouse method for a county study by rurality and disability: join `census.acs_disability` (`geography` = 'county') to `geo.rural_urban_continuum` on `county_fips`. Check whether the study cut its groups within each place type or across all counties. `health.chr_premature_death_trends` holds premature death only, not the other County Health Rankings measures.

`outcome-gap-between-place-types-needs-several-outcomes-and-the-published-benchmark` also applies in part. It already points to NCHS Data Brief 417.

There is a real data gap too: the three county measures are not in the warehouse. It is a secondary cause. everyman had no county data either and still ranked higher from the brief and the source list.

Proposed resolution: b — broaden `fact-check-a-news-article` so item 30 names the subheadline (graded against the population studied) and item 47 requires the collection year of each measure when a cited study uses a compiled dataset.

## Corpus gaps stated

- County quality measures: "The warehouse does not hold the brief's three county measures, so those were checked against the brief itself." A sourcing request was sent (`report_issue`) for County Health Rankings flu vaccination, mammography screening and preventable hospital stays by county.
- Death rates by rurality: "The warehouse has no rural-urban split". Its last annual year in `health.cdc_mortality` is 2017.
- Distance to care: "the warehouse has no distance measure".
- Disability aged 65 and over: the proxies "use all-ages disability (the brief uses 65+)". This is stated as a limit of the proxies, not as a missing table.
- Claims graded "not checkable here": none in `claims.json`. Four Henning-Smith remarks were left ungraded "as opinion or prediction", and the interview wording "cannot be independently verified".
