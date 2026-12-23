# The CT Mirror article's claims about Connecticut's outage rankings, outage causes and Eversource's performance are balanced and mostly accurate.

**Rating: 1 Pinocchio (out of 4).** Source: https://ctmirror.org/2026/12/17/ct-among-states-with-fewest-electric-outages-report-finds/ (fetched directly).

The headline and every state ranking and outage-time figure check out. The errors are in supporting details. No misleading framing of the piece as a whole was found: it states itself that the ranking drops to 6th, 16th and 32nd on other measures.

## What checks out (warehouse: energy.eia_utility_reliability, EIA-861, 2025)

Ranks among 50 states, DC excluded (with DC in brackets).

| Claim | Warehouse | Verdict |
|---|---|---|
| 2nd behind Nebraska, blue-sky frequency | 0.656 interruptions; 2nd (3rd) | True |
| 6th with storms; under one outage per year | 0.93; 6th (7th) | True |
| 3h05m, 16th | 185.8 minutes; 16th (17th) | True |
| 77 minutes, 9th | 77.0; 9th (10th) | True |
| 3h18m+, 32nd; US 3h21m | 198.7 min, 32nd (33rd); US about 201 | True |
| UI about 349,000 customers | 348,263 (eia_utility_annual) | True |
| Eversource more outages and longer restoration than UI | 1.005 vs 0.66; 216 vs 111 minutes | True |

DC is the only unit excluded. Without DC, Connecticut's all-in duration rank went from 10th (2024) to 16th (2025); with DC, from 11th to 17th.

## Errors and weak points

1. **"Municipal utilities ... serve about 6% of customers": partially false.** PURA's report (p. 26) says 6% of Connecticut *territory*. By customers it is about 4% (roughly 77,000, per CT Mirror's March 2026 story).
2. **Trees caused "more than 421,000 outages": partially false.** PURA's figure is 421,000 *customers* whose service was interrupted, with major storms left out. Trees are still clearly the largest cause at Eversource.
3. **The figures and state rankings were "published as part of Wednesday's report": partially false.** The report gives only the storm-adjusted ranks (9th and 2nd). The other ranks are correct against EIA data but are not in the report.
4. **Rep. Foster as incoming co-chair of the "Energy and Technology Committee": mostly true.** She was named co-chair of a revamped Energy Committee that is being split from Technology (CT Mirror, Dec. 4).
5. **"Coasts and central corridor" vs. northwest and east: mostly true.** The report contrasts the central corridor with the east and west and does not name the coasts as a group.
6. **Williams: 29% fewer blue-sky outages "between 2016 and 2026": unsupported, treat with caution.** 2026 is not over. CL&P's storm-adjusted frequency went 0.91 (2016), 0.649 (2024, -29%), 0.685 (2025, -25%). It was 0.70 in 2015, so 2016 was a spike. The company may use a different count.
7. **"As a result of those investments": unsupported.** A UConn study from the Eversource Energy Center found trimming reduced tree-caused outages in 2009-2015. That supports the mechanism, but predates the period claimed.
8. **Foster: "it's not the dated infrastructure": unsupported.** Equipment age is not measured. Equipment failure is the top cause at UI and second at Eversource.
9. **Foster: the report "highlighted" the Take Back Our Grid Act: unsupported.** The report never mentions the act.

## Also true (primary sources, not warehouse)

- Report released Dec. 16, required by law, first to rely primarily on the IEEE storm method, replacing PURA's earlier method.
- Trees are one of the biggest drivers (Foster) and "the main culprit" (Williams, Eversource territory).
- UI: equipment failure first, trees second.
- Hampton, Woodstock and Washington had the most outage minutes (with storms; without them North Canaan, Hampton, Sharon).
- Eversource: 1.3 million customers, 87% of area.
- Eversource missed its duration targets (it met the frequency target, which the article omits).
- July 14 rate filing, rates from July 2027, over $3.9 billion five-year plan.
- UI rate case decided October 2025.
- Take Back Our Grid Act followed Isaias in 2020.
- Coleman's office represents utility customers before PURA.

## Quotes

- **Beecher:** confirmed against PURA's release, except that the article's second sentence adds "across the state" inside the quotation marks. Meaning unchanged. Her claim that utilities compare well holds for frequency and total duration, not restoration time.
- **Coleman** ("system-wide averages do not reflect ... all customers") and **Reynolds** ("strong reliability performance"): the assertions are true. Their wording, like Williams's and Foster's, was found only in this story and copies of it.
- Positions and opinions (Coleman on incentives and accountability, Williams's "that's exactly what we're asking for") are not testable.

## Context the article leaves out

- Eversource's outages got more frequent and longer in 2025 (PURA: storm-adjusted 77 to 85 minutes, all-in 152 to 208; the EIA filing shows all-in 158.8 to 216.6).
- PURA prints UI's 2025 all-in minutes as 35, below its storm-adjusted 39, while UI's EIA filing shows 73.3 all-in. PURA's all-in figures leave out scheduled and customer-caused outages, which may explain part of the gap. It was not resolved and does not affect the article's claims.
- The article's Eversource plan link is broken by a stray apostrophe.

## Limits

- EIA's table page refused the fetch (HTTP 403), so ranks come from the warehouse's copy of EIA-861.
- State figures are customer-weighted averages of IEEE-basis filings; they reproduce PURA's printed US and Connecticut values.
