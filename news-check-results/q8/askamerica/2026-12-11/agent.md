**The Common Dreams article's claims about MIT's data-center pollution study, Harvard's Denmark comparison and Amazon's Texas gas plant are mostly accurate, with misleading framing.**

Rating: 1 Pinocchio.

Report page: http://127.0.0.1:58293/a/f9f6c77c5e93401cf14e437668633110.html (saved at /Users/kennethstott/.askamerica/reports/20261211-090636-the-common-dreams-article-s-claims-about.html; report_id 20261211-090636-the-common-dreams-article-s-claims-about).

Article: https://www.commondreams.org/news/ai-data-center-pollution (Julia Conley, Dec 7, 2026)

## Verdicts

| # | Claim | Verdict |
|---|---|---|
| 1 | ERL study "found ... could kill as many as 650 people" a year | Mostly true. 650 is the central 2023 modeled estimate (513 PM2.5 + 137 ozone), not a maximum. The 95% intervals reach about 740. |
| 2 (central) | MIT study "directly linked" AI data centers to hundreds of premature deaths | Mostly true. It is a counterfactual dispatch and chemistry model for 2023, not an observed link. It covers all data centers, not only AI. |
| 3 | Victims may not live near data centers | True. The paper finds a geographic mismatch. |
| 4 | Nebraska and Iowa see the biggest air pollution increase; Virginia and Texas host the most data centers | Mostly true. Virginia (33.9 TWh) and Texas (21.8 TWh) are the largest loads. Nebraska (6.5 deaths per million) and Iowa are among the highest per-capita mortality. MIT's release ranks Iowa, Nevada, South Dakota and Kansas highest. |
| 5 | Ammonia amplifies particulate formation | True. |
| 6 | Coal propped up, partly for AI, after dozens of plants closed | True. Warehouse: 234 plants with a retired coal steam generator in 2014-2023 (497 generators), so "dozens" understates it. Energy Secretary Wright tied coal to "winning the AI race". |
| 7 | Harvard: about 400 AI data centers emit as much as Denmark, published days before the MIT study | Mostly true. Harvard studied 403 hyperscale facilities, not specifically AI. Central estimate 25.7 Mt CO2 (range 21-31), against Denmark's roughly 30-37 Mt depending on CO2 or CO2e. Timing is right (Nov 16 and Nov 19). |
| 8 | Amazon's Pecos County 7.65 GW gas plant "could emit 33 million tons", the largest US source | Mostly true. 33 Mt is the permit maximum, not a forecast. EPA GHGRP puts the largest operating plant, Miller (AL), at 16.56 Mt CO2e in 2023 and 21.8 Mt in 2022. |
| 9 | BAAJA passed last week and is expected to open the way for more data centers and fossil infrastructure | True. House vote 249-176 on Dec 1, after the Senate's 62-33. |
| 10-12 | Quotes from Selin (two) and Chen | True. Each matches MIT's release; Chen's ellipsis fairly elides the middle. |
| 13 | Selin is senior author and an MIT IDSS professor | True. |

## Misleading framing

- "As many as 650" presents a central estimate as a ceiling.
- "Directly linked" hides that this is a 2023 model that assumes all data-center load is grid-supplied. It excludes on-site generation and dispatch-driven primary PM.
- The paper itself cites another estimate of about 400 deaths for 2023 (Han et al.).
- The 33 Mt permit cap is presented as if it were expected emissions.

## Methods and limits

- The warehouse has no table for the study. A catalog search returned only unrelated CDC/CHR mortality tables, so the study claims were graded against the open-access ERL paper and MIT's release (read via ScienceDaily).
- Warehouse checks used `energy.eia_power_plants` (EIA-860) for coal retirements and `environment.ghg_facility_annual` (EPA GHGRP) for Miller.
- One Miller query used `total_co2e IS NOT NULL`, which excluded facility-years with null totals. A re-run without it gives Miller 16.56 Mt for 2023, so Miller was not excluded.
- The Washington Post article and climate.mit.edu were not readable (timeout and 403). The "WaPo reported Monday" attribution is ungraded.
- NYT/Cleanview was not opened; the Amazon claim rests on the linked Common Dreams piece and secondary reports.
- The Harvard paper is paywalled; it was graded from the abstract.
- The Trump-coal-for-AI motive rests on the fetched Common Dreams coal article and search results, not on a primary DOE document. The Fortune piece was not opened.
- The remaining linked Common Dreams pages were fetched and none carries a claim from this piece.
