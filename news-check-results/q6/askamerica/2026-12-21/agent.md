# The Eye on Housing article's claims about one-car garages, garage mix by Census division and parking by home size are mostly accurate.

**Rating: 1 Pinocchio.** Article: [Parking Garages in Newly Built Single-Family Homes, 2025](https://eyeonhousing.org/2026/12/parking-garages-in-newly-built-single-family-homes-2025/) (NAHB, Catherine Koh, December 14, 2026). I fetched it directly. It contains no attributed quotes. I graded 20 claims: 18 true, 1 mostly true, 1 partially false. I found no materially misleading framing.

## What is wrong or overstated

**Partially false: "Two-car garages were the leading choice for homes between 1,200 and 4,999 square feet."**
- At 4,000-4,999 sq ft, three-or-more-car garages led, 54.3% to 41.4% (662 sample houses, completions in 2025).
- Three-plus also led on the started-2025 and sold-2025 bases, and in 2024 completions.
- Pooled over the whole 1,200-4,999 range, the sentence is true: two-car is about 67% and three-plus about 14%. It fails when read band by band, which is how the neighboring sentences read.

**Mostly true: the three-plus share has been "declining steadily from its recent peak in 2015".**
- Census shows 24, 22, 20, 21, 19, 18, 19, 19, 17, 15, 15 for 2015-2025.
- The fall and the peak are right, but the series rose in 2018 and 2021. Those upticks are within sampling error. The published series is still not a steady decline.

## The central claim holds

**"One-car garages reached their highest share in more than three decades."** True.
- Census counts put 2025 at 102 of 1,005 thousand (10.1%), above 1990 (9.7%) and 1991 (9.5%) and below 1989 (10.4%).
- Census prints 10% for 1990, 1991 and 2025. The margin over 1990-91 is within sampling error.
- Even treating them as ties, 1991 was 34 years earlier, so "more than three decades" still holds.

## All other claims: true

| Claim | Check |
|---|---|
| Fourth straight year of one-car increases | 6.37 (2021), 7.01, 7.55, 8.81, 10.15 (2025) |
| 10% one-car vs. 9% no garage or carport | Census 10% and 9%; the gap is within sampling error |
| Two-car down 1 point to 64% | Census 65% to 64% |
| Three-plus unchanged at 15% | 15% both years |
| Carports 2% | Census 2% |
| Two-car leads every division, 52% to 69% | 51.6% Middle Atlantic, 68.75% Pacific |
| Three-plus highest: 35%, 28%, 27% | 34.8, 27.6, 26.6 |
| Three-plus lowest: 6%, 8%, 9% | 6.3, 7.7, 9.1 |
| One-car beats three-plus only in Middle Atlantic, South Atlantic, New England (27, 16, 9%) | 26.8, 16.0, 9.0; the list is complete |
| East South Central lowest one-car share, 4% | 3.75% |
| "Other": New England 20%, East South Central 19%, Mountain 4% | 20.01, 19.46, 4.09 |
| Garage capacity rises with house size | Yes |
| Under 1,200 sq ft, about 70% "Other" | 69.3%; the sentence is garbled |
| 5,000+ sq ft: 1% "Other", 71% three-plus | 1.08%, 70.98% |
| Three-plus share rises steadily with floor area | Rises in all eight size bands |
| Two-car peaks at 83% (2,000-2,399 sq ft) | 83.2% |
| One-car most common at 1,200-1,599 sq ft, 26% | 26.499%; highest of any band |

## Limits
- **Sources.** National figures were checked against the warehouse and Census's published parking table. Carports and the years before 1999 came from the Census table only.
- **Division and size figures.** These were recomputed from Census public microdata (`housing.soc_new_single_family_houses`), with not-reported parking left out. NAHB used the same survey, so this verifies its arithmetic and is not a second independent survey.
- **Near-tie.** Pacific (68.75%) and West South Central (68.4%) are effectively tied for the top two-car share. With not-reported homes included, West South Central ranks first.
- **Small differences.** A one-point difference in these shares is generally within sampling error.

## Sources
- [Article under test](https://eyeonhousing.org/2026/12/parking-garages-in-newly-built-single-family-homes-2025/)
- [Census parking table, 1971-2025](https://www.census.gov/construction/chars/xls/parking_cust.xls)
- [Census SOC microdata](https://www.census.gov/construction/chars/microdata.html)
- [Census current characteristics tables](https://www.census.gov/construction/chars/current.html)
- [Census SOC overview](https://www.census.gov/construction/soc/about.html)
- [NAHB 2024 parking post](https://eyeonhousing.org/2025/09/parking-trends-in-newly-completed-single-family-homes-2024/)

Report page (local to this machine): http://127.0.0.1:55839/a/d3f365b4399d3f905cd23e73792b35f3.html
