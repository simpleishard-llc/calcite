# Fact check: Parking garages in new single-family homes, 2025

![board](agent-dashboard.png)

## One Pinocchio: the numbers reproduce, but the 2-car size-range claim fails for 4,000-4,999 sq ft homes

- **The headline findings are correct.** 10.1% of single-family homes completed in 2025 had a 1-car garage (highest since 1989), 63.8% a 2-car, 15.3% 3+ car, 1.6% a carport and 9.2% neither. The division figures and nearly all size figures reproduce from Census data.
- **One claim is wrong as worded.** The article says 2-car garages were the leading choice for homes of 1,200 to 4,999 sq ft. At 4,000-4,999 sq ft, 3+ car leads, 54.9% to 40.9% (n=676). The sentence holds only if 4,000-4,999 homes are pooled with smaller ones (for example, 3,000-4,999: 56.8% vs 38.2%). I do not know which bands NAHB tabulated. NAHB's 2024 post carries the same sentence.
- **"Declining steadily" is loose.** The 3+ car share fell from 23.8% (2015) to 15.3% (2025) but rose in 2018 and 2021.
- **Small differences are presented without uncertainty.** Census puts the standard error of the national shares at about 1 point. So 10.1% vs 9.2% (1-car vs none), and 10.1% vs 10.4% in 1989, cannot be separated. The single-year changes are of similar size.
- **Context omitted.** Attached homes (townhouses) rose from 12.7% of completions in 2021 to 18.4% in 2025, and 34.6% of them have 1-car garages against 4.7% of detached homes. In an attached/detached shift-share decomposition, the mix shift accounts for about 1.2 to 1.7 of the 3.8-point rise in the 1-car share (1.2 weighting by 2021 rates, 1.7 by 2025 rates); the rest is higher 1-car rates within types, mostly attached. This is a decomposition, not a causal explanation.
- **Not checked:** the article's map (not retrievable). The article quotes no person. The site blocked direct download, so I read it through a page-retrieval tool that summarizes; claim wording here is paraphrased apart from short quoted phrases.
- **What would change the rating:** if NAHB published or intended a pooled band that includes 4,000-4,999 with smaller homes, the flagged sentence is misleading rather than false and the piece would be near zero Pinocchios.

## Step 1. Retrieval and claim extraction

**Answer**

22 checkable items were extracted (table in step 4). The piece has no attributed quotes from people. It is by Catherine Koh, dated December 14, 2026. A direct download returned a Cloudflare block page and was not retried; the text came through the web fetch tool.

**Key Values:** 22 items; 0 quotes from people; 1 map

**Sources:** [NAHB article](https://eyeonhousing.org/2026/12/parking-garages-in-newly-built-single-family-homes-2025/)

**Confidence:** Medium: a summarized retrieval could omit a sentence or alter nuance.

## Step 2. National figures and history

**Answer**

All national percentages match the published Census table when computed from its counts. 2025 completions: 1,005 thousand; 1-car 102k, 2-car 641k, 3+ 154k, carport 16k, none 92k. Row RSEs: 1-car 11%, 2-car 3%, 3+ 4%, carport 33%, none 9%. The table gives about 1 point SE for each percentage.

**Key Values:** 10.1 / 63.8 / 15.3 / 1.6 / 9.2% of 2025 completions; 1987-2025 history

**Sources:** [Census parking table](https://www.census.gov/construction/chars/xls/parking_cust.xls)

**Confidence:** High: official published table.

## Step 3. Divisions and house size

**Answer**

Computed from the 2025 microdata, completions dated 2025, weighted by `WEIGHT`: 13,440 records (1,000k weighted, against 1,005k published). The 165 records (1.1% weighted) with parking not reported are excluded, and size uses `SQFS` (not-reported size excluded). This basis matches the article's rounded figures. Using final square footage (`FSQFS`) gives the same 4,000-4,999 reversal (54.3% vs 41.4%). The reversal also appears in 2021, 2022 and 2024 but not 2023 (2-car 47.8% vs 46.2%), using FSQFS. Division shares carry more sampling error than national ones; I did not compute design-based errors for them.

**Key Values:** 2025: 2-car 51.6-68.8% across the nine divisions (n=298 to 3,650); 3+ car high 34.8% in West North Central (n=820); 2-car 82.8% at 2,000-2,399 sq ft (n=2,430); 3+ vs 2-car 54.9% vs 40.9% at 4,000-4,999 sq ft (n=676)

**Sources:** [SOC microdata (soc21-soc25.xlsx)](https://www.census.gov/construction/chars/microdata.html); [codebook](https://www.census.gov/construction/chars/pdf/socmicro_info.pdf); [NAHB 2024 post](https://eyeonhousing.org/2025/09/parking-trends-in-newly-completed-single-family-homes-2024/)

**Confidence:** High for point estimates; medium on NAHB's banding.

## Step 4. Claim-by-claim verdicts

**Answer**

| # | Claim (paraphrased) | Article | Census check | Verdict |
|---|---|---|---|---|
| 1 | 1-car share is the highest in more than three decades | 10% | Pub: 102/1005k = 10.1%; 1989 10.4%, 1990 9.7%, 1991 9.5% | True (highest since 1989) |
| 2 | 1-car share has risen four straight years | 4 years | Pub 2021-25: 6.3, 7.0, 7.5, 8.7, 10.1% | True on point estimates |
| 3 | 1-car just surpasses homes with no garage or carport | 10% vs 9% | 10.1% vs 9.2% (92k); SE about 1 pt each | True; gap not statistically meaningful |
| 4 | 2-car fell one point from 2024 to 64% | 64% | 65.4% to 63.8% (rounded 65 to 64; unrounded 1.6 pt) | True |
| 5 | 3+ car held at 15% | 15% | 15.2% (2024), 15.3% (2025) | True |
| 6 | 3+ car "declining steadily" since its 2015 peak | steady decline | 23.8% (2015) to 15.3%; rose in 2018 (21.1) and 2021 (19.0) | Mostly true; "steadily" overstated |
| 7 | Carports uncommon | 2% | 16/1005k = 1.6% (RSE 33%) | True |
| 8 | 2-car most common in every division | 52% (Mid Atlantic) to 69% (Pacific) | 51.6% to 68.8%, all nine lead | True |
| 9 | 3+ most common: W N Central, Mountain, E N Central | 35, 28, 27% | 34.8, 27.6, 26.6% | True |
| 10 | 3+ least common: Mid Atlantic, New England, South Atlantic | 6, 8, 9% | 6.3, 7.7, 9.1% | True |
| 11 | 1-car outnumbers 3+ in Mid Atlantic, South Atlantic, New England | 27, 16, 9% | 26.8, 16.0, 9.0% (3+: 6.3, 9.1, 7.7) | True; New England margin too small to separate (n=298) |
| 12 | E South Central has the lowest 1-car share | 4% | 3.8% (next: E N Central 5.0%) | True; margin small |
| 13 | "Other" share: New England, E South Central, Mountain | 20, 19, 4% | 20.0, 19.5, 4.1% | True |
| 14 | Garage capacity generally rises with floor area | trend | 3+ share rises from 1% to 71% across bands | True |
| 15 | Under 1,200 sq ft mostly "Other" | about 70% | 69.4% (n=594) | True (sentence is garbled) |
| 16 | 5,000+ sq ft: Other, and 3+ car | 1%, 71% | 1.2%, 71.1% (n=470) | True |
| 17 | 3+ share rises steadily with floor area | trend | 1.3, 2.0, 4.9, 7.4, 17.5, 32.9, 54.9, 71.1% | True |
| 18 | 2-car is the leading choice from 1,200 to 4,999 sq ft | all sizes in range | 4,000-4,999: 3+ 54.9% vs 2-car 40.9% (n=676). Pooled 3,000-4,999: 2-car 56.8% vs 38.2% | False for 4,000-4,999 |
| 19 | 2-car peaks at 2,000-2,399 sq ft | 83% | 82.8% (n=2,430) | True |
| 20 | 1-car most common at 1,200-1,599 sq ft (as share of band) | 26% | 26.3% (n=1,540) | True |
| 21 | Source is NAHB analysis of Census Survey of Construction; "Other" includes carports and off-street parking | attribution/definition | Census codebook GAR=4: carport, other off-street (incl. driveway with no garage), other | True |
| 22 | A map shows regional differences | map | Map did not come through the text retrieval | Not checkable here |


**Key Values:** 19 true (some with caveats), 1 mostly true, 1 false in part, 1 not checkable

**Sources:** [Published table](https://www.census.gov/construction/chars/xls/parking_cust.xls); [microdata](https://www.census.gov/construction/chars/microdata.html)

**Confidence:** High, except items resting on margins of 1-2 points.

## Step 5. Rating and misleading framing

**Answer**

**One Pinocchio** (scale 0-4): mostly true, with one secondary claim that is wrong for part of its stated range, one overstated adverb and unflagged sampling error. Nothing overturns the headline. The regional and size comparisons are descriptive; size, attached/detached status and region are related to each other, so none of them alone is shown to cause garage choice.

**Key Values:** Rating 1 of 4

**Sources:** Steps 2-4

**Confidence:** Medium: the rating is a judgment.

## Sources

- NAHB Eye On Housing article: https://eyeonhousing.org/2026/12/parking-garages-in-newly-built-single-family-homes-2025/
- NAHB 2024 parking post: https://eyeonhousing.org/2025/09/parking-trends-in-newly-completed-single-family-homes-2024/
- Census Characteristics of New Housing: parking table: https://www.census.gov/construction/chars/xls/parking_cust.xls
- Census SOC microdata: https://www.census.gov/construction/chars/microdata.html
- Census SOC microdata codebook: https://www.census.gov/construction/chars/pdf/socmicro_info.pdf
