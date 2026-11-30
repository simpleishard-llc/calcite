**The ScheerPost/Common Dreams article's claims about SNAP cuts, food bank demand and Thanksgiving prices are very biased and mostly accurate.**

**Rating: 1 Pinocchio.** (Article: https://scheerpost.com/2026/11/27/numbers-continue-to-climb-food-banks-see-demand-surge-on-thanksgiving-amid-trump-snap-cuts/. It is a Common Dreams piece by Jake Johnson, republished.)

## Verdicts
- **True:** Tarrant Area Food Bank expected 4,000 families and 5,400+ came (CBS). Nageotte's quotes on "25% more people than pre-pandemic," "nine meals" and "more than 250 food banks" appear verbatim in the NPR transcript. The proposed rule was published Nov 10, 16 days before Thanksgiving. The 6.3M-person, FY2029 projection comes from USDA's own analysis (Reuters via Yahoo, and Common Dreams). Groundwork's 11%, 40.2% and 36.7% figures are relayed accurately. The Farm Bureau's "first increase since 2022" is accurate.
- **Mostly true, central claim:** "Around 5.5 million have lost SNAP benefits since summer 2025."
  - Warehouse (`fiscal.snap_benefits_by_geography`, national sum): 41.60M persons in Jul 2025 and 36.11M in Jul 2026, a drop of 5.49M (13.2%). The drop to Aug 2026 is 5.74M.
  - This is a net caseload decline from all causes. Schanzenbach's analysis, as relayed by Common Dreams, lists paperwork losses at renewal, fewer applications and enforcement fears alongside work requirements. It is not a count of people the law removed.
- **Mostly true:** Children "would lose free school meals." The Washington Post headline says the rule threatens free school meals for 1.7M children. FRAC says some would lose eligibility and others would fall through the cracks. The WaPo body was paywalled.
- **Mostly true, causal:** Demand is driven by "high grocery prices and federal aid cuts." NPR stresses sustained affordability pressure. CNBC reports an Atlanta food bank saying over 60% of its clients earn too much for SNAP. SNAP cuts are a contributor, not shown to be the sole cause.
- **Unsupported:** Mark Jackson's "one in four kids... worst in 16 years" quote. It appears only in the Common Dreams original. I found no Central Texas Food Bank source, and the warehouse has no table for it. Axios reports about 17% food insecurity in its service area in 2024. The one-in-four-children figure I found belongs to a different organization.
- **Not checkable:** Rep. Himes's "making it even harder" line is political opinion.

## Misleading framing
1. **11% vs 6%.** The article leads with Groundwork/Century Foundation's 11% rise in a branded-item basket. The CBS story it links reports the Farm Bureau's 6% ($58.63 for ten, still 8% below the 2022 record). The article cites the Farm Bureau only for "first increase since 2022." BLS food-at-home CPI was 321.758 in Sep 2026 vs 316.042 in Sep 2025, up 1.8% (`econ.food_cpi`; the Oct 2025 value is null). Groundwork's own text says the 11% is about three times overall inflation.
2. **Causation.** The headline ties the Thanksgiving surge to SNAP cuts, while the cited sources describe a multi-year rise in demand with several drivers.
3. **Anecdote as trend.** The Tarrant event is a single event, not a national measure.
4. **Iran attribution.** The article attributes higher diesel prices to "the war in Iran," via Aleem and AP. The AFBF page I read cites record diesel costs but not Iran. The AP page returned 403, so I could not confirm the attribution.

## Method and limits
- **Warehouse:** SNAP caseload and food CPI. The monthly SNAP query dropped the fiscal-year Total rows (`month IS NOT NULL`), which does not change the monthly national sums. Everything else has no warehouse table and was graded from fetched primary sources: NPR, CBS, CNBC, AFBF, Groundwork, WaPo, and Common Dreams pages including its rule story.
- **Fetch failures:** CBPP and AP returned 403, and the Federal Register page fetched did not contain the 6.3M text.
- **Linked pages:** The tag, share and donation links were fetched and are not claim sources.
- **Score:** The report tool scored the author as "mostly honest" (honesty 85) and "very biased" (bias 100). The bias score reflects that every flagged error leans toward the article's thesis.

Local report page: http://127.0.0.1:50581/a/ab2b38ba5eaac76687526c2caa45c12f.html (served only while the engine process runs). Saved copy: /Users/kennethstott/.askamerica/reports/20261130-064036-the-scheerpost-common-dreams-article-s-c.html