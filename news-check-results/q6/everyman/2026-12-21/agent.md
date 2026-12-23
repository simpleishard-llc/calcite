# Fact check: "Parking Garages in Newly Built Single-Family Homes, 2025"

NAHB Eye on Housing, Catherine Koh, December 14, 2026. Checked December 21, 2026.
https://eyeonhousing.org/2026/12/parking-garages-in-newly-built-single-family-homes-2025/

## Verdict: One Pinocchio

The numbers are accurate. I reproduced them from the Census Bureau's own table and microdata. The problems are in the wording and in missing context: one trend is overstated, one size-range summary hides an exception, and the article does not say that townhouses drive much of the one-car story.

The piece contains no quotes from any person. Its only attribution is to NAHB's own analysis of the Census Survey of Construction (SOC).

## Sources and method

- **[T]** Census table, parking facility of new single-family houses completed, national, 1971-2025: https://www.census.gov/construction/chars/xls/parking_cust.xls
- **[M]** Census SOC public microdata, 2025 (also 2021 and 2024 for context): https://www.census.gov/construction/chars/xls/soc25.xlsx, soc24.xlsx, soc21.xlsx
- **[D]** Microdata documentation: https://www.census.gov/construction/chars/pdf/socmicro_info.pdf
- **[C]** NAHB's three embedded Tableau charts (NAHB's own output, used only to see how it grouped the data).

For [M], I kept homes completed in 2025, excluded "not reported" parking, and weighted by the Census sampling weight. Size figures use the SQFS field. The public microdata is disclosure-modified, so small differences from internal Census files are possible. National results match the published table.

## Claim by claim

### National figures

| # | Claim | Finding | Rating |
|---|---|---|---|
| 1 | One-car share is the highest in more than three decades | 10.15% in 2025. The last higher year was 1989, at 10.4% [T]. | True |
| 2 | Fourth straight year of increase | 6.3% (2021), 7.0, 7.5, 8.7, 10.1 (2025) [T]. | True |
| 3 | 10% of homes completed in 2025 had a one-car garage | 102,000 of 1,005,000 [T]. | True |
| 4 | That just surpasses the 9% with no garage or carport | 10.15% vs. 9.15% [T]. | True |
| 5 | Two-car garages are the most common, down one point from 2024 to 64% | 63.8% in 2025. The published rounded figures are 65% and 64%, but the unrounded drop is 1.6 points (65.4% to 63.8%) [T]. | True as published |
| 6 | Three-or-more-car share has been "declining steadily" from its 2015 peak | It fell from 23.8% to 15.3%, but not steadily: it rose in 2018 (20.5% to 21.1%) and in 2021 (18.3% to 19.0%). NAHB's own trend chart shows both rises [T][C]. | Overstated |
| 7 | Unchanged at 15% in 2025 | 15.2% in 2024, 15.3% in 2025 [T]. | True |
| 8 | Carports were 2% | 16,000 homes, 1.6% [T]. | True |

### Census divisions [M]

| # | Claim | Finding | Rating |
|---|---|---|---|
| 9 | There are notable differences across divisions | Yes, see below. | True |
| 10 | Two-car is most common in every division, from 52% (Middle Atlantic) to 69% (Pacific) | 51.6% to 68.8%. | True |
| 11 | Three-or-more is highest in West North Central 35%, Mountain 28%, East North Central 27% | 34.8%, 27.6%, 26.6%. | True |
| 12 | Lowest in Middle Atlantic 6%, New England 8%, South Atlantic 9% | 6.3%, 7.7%, 9.1%. | True |
| 13 | One-car outnumbered three-or-more in Middle Atlantic (27%), South Atlantic (16%), New England (9%) | One-car 26.8%, 16.0%, 9.0%. These are the only three such divisions. The New England gap (9.0% vs. 7.7%) rests on only 298 sampled homes and may not be statistically meaningful (I did not compute a division-level margin of error). | True |
| 14 | East South Central had the smallest one-car share, 4% | 3.75%. | True |
| 15 | "Other" parking was 20% in New England, 19% in East South Central, 4% in Mountain | 20.0%, 19.5%, 4.1%. "Other" means carports plus off-street parking, including a bare driveway [D]. | True |
| 16 | The map shows regional variation | The map is present and its values agree with my tabulation. | True |

### House size [M]

| # | Claim | Finding | Rating |
|---|---|---|---|
| 17 | Garage capacity tends to rise with house size | Yes. | True |
| 18 | About 70% of homes under 1,200 sq ft used "Other" parking | 69.4%. The sentence itself is garbled ("about 70% of smaller homes were most likely to utilize"). | True, badly worded |
| 19 | At 5,000+ sq ft, 1% used "Other" and 71% had three-or-more-car garages | 1.2% and 71.1%. | True |
| 20 | The three-or-more share rose steadily with floor area | By NAHB's smaller-to-larger bands: about 1%, 2%, 5%, 7%, 17%, 38%, 71%. | True |
| 21 | Two-car was the leading choice for homes from 1,200 to 4,999 sq ft | True for that range as a whole and for each of NAHB's bands. **Not true at the top of the range:** at 4,000-4,999 sq ft, three-or-more leads, about 55% to 41% (676 sampled homes). NAHB's chart merges 3,000-4,999, which hides this (57% two-car, 38% three-or-more). | Misleading |
| 22 | Two-car peaked at 83% for 2,000-2,399 sq ft | 82.8%. | True |
| 23 | One-car was most common at 1,200-1,599 sq ft, 26% | 26.3%. | True |

## What a reader could get wrong

**1. Townhouses are missing from the story.** "Single-family" in Census data includes attached homes. In 2025 [M]:

| | Attached (townhouses etc.) | Detached |
|---|---|---|
| One-car share, 2021 | 25.0% | 3.7% |
| One-car share, 2025 | 34.6% | 4.7% |

- Attached homes rose from 12.7% of completions in 2021 to 18.4% in 2025.
- They account for about 63% of all one-car-garage homes in 2025.
- By my decomposition, the shift toward attached homes explains roughly a third to 45% of the 3.8-point rise since 2021, depending on which year is held fixed. Most of the rest is more one-car garages within attached homes.
- A reader could picture detached houses switching to one-car garages. There the change is only about 1 point.

**2. The one-year moves are small relative to sampling error.** The Census table lists a standard error of about 1 point for these national shares [T]. The long climb in one-car garages is clear, but a single year's change of 1 to 1.6 points should be read with caution. The article gives no margin of error.

**3. "Completed" is not "sold" or "started."** The article does say "completed" for its main figures. They should not be read as describing homes now being designed or sold.

## Not checkable

Nothing. Every factual claim could be tested against Census data.

## Rating rationale

On the Washington Post scale, One Pinocchio means some shading or omission but no significant falsehood. That fits here. "Declining steadily" (claim 6) is an exaggeration, the 1,200-4,999 summary (claim 21) misleads about its upper end, and the townhouse context is absent. None of this overturns the article's main findings.

## Files in this folder

parking_cust.xls, soc21.xlsx, soc24.xlsx, soc25.xlsx, socmicro_info.pdf, and nahb_chart_homesize.png, nahb_chart_map.png, nahb_chart_trend.png.
