# Judge — news q9 utah-peak-snowpack-down-30-percent, 2026-12-16

**Question/claim:** Grist (Leia Larsen, Dec 11 2026): Summit County, Utah peak snowpack is down about 30 percent since the late 1970s/early 1980s, even counting record 2023. Fact-check the piece.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. Grep of the everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (USU, KPCW, Tribune, TownLift, WMO) | Warehouse (ag.nass_farm_operations, census.pep_population) plus web (USU, KPCW, TownLift, Park Record, NOAA, WMO, Grist COP31) | Web plus USDA county profile PDF |
| Vintage | 2026 coverage; no Census/NOAA | 2022 Ag Census, PEP 2022-23, NOAA NCEI | 2022 Ag Census |
| Pinocchio grade | 1 | 1 | 0 |
| Claims graded | 13 | 16 (claims.json) | about 10 table rows (report says about 16) |
| Central claim verdict | Verified (about 30%) | Mostly true; "even accounting for 2023" clause not found | Supported; baseline varies |
| Not checkable / unsupported | 3 (NOAA summer, farms, quotes) | 3 unsupported (cause statement, Morgan quote, Hotaling quote); superlative untested | Park City, quotes, population, clean energy |
| Visual | none | report.html, dashboard.png | agent-report.html, dashboard |

## Verification

- Central claim: a web search confirms the USU Extension report (Summit County, 1979-2025) shows peak-snowpack water down nearly 30 percent versus the early 1980s. Coverage varies on baseline (1979, early 1980s, 1985). All three arms support it. Askamerica and expert both note the baseline varies. Only askamerica says the "even accounting for 2023" clause was not found.
- 760 farms, 398,230 acres: askamerica (warehouse query) and expert (USDA profile) agree. Everyman did not check it.
- Population: askamerica 42,759 (2023) and 43,045 (2022). Expert "plausible, 2020 census about 42,400", not fetched. Everyman did not check it.
- Frost-free 51 to 95: all three support. Only askamerica notes TownLift calls these long-term trend values, not observed years.
- Park City "half snowpack": askamerica found Tribune snowfall 171 vs 350 in and flags snowfall versus snowpack. Everyman cites 158 of 355 in. Expert cites Deer Valley 144 vs 300 and leaves it unconfirmed. Numbers differ by source and I did not resolve this.
- Summer 2026 hottest and warmest winter West/Southwest: askamerica checked NOAA NCEI. Everyman marked the summer claim "not checked." Expert did not check.
- WMO/FIS report: askamerica and everyman verified (Nov 3 2026). Expert did not check.
- Askamerica engine rating versus agent.md: report.html carries no Pinocchio rating, only the headline "somewhat biased and accurate, with misleading framing; 1 claim could not be confirmed." agent.md says 1 Pinocchio. The headline says 1 unconfirmed claim, but claims.json has 3 "unsupported" verdicts. Minor count mismatch to flag.
- Open item: none needs a live warehouse query. The two ag/census numbers match an external primary source (expert's USDA figure).

## Ranking rationale

1. askamerica: widest claim coverage (16), the only arm to test farm and population numbers against warehouse data and to confirm NOAA and WMO claims. It caught real framing issues (snowfall versus snowpack, trend values shown as observations, precipitation understated) and used "unsupported" with stated reasons. It said the warehouse SNOTEL table starts in 2010 and so could not recompute the 1979 trend, which is the correct limit. Weaknesses: headline says 1 unconfirmed claim but 3 are unsupported; "somewhat biased" wording is loose.
2. everyman: 13 claims, correct central verdict, good context notes (single-season versus trend, one-farmer anecdote). It left the NOAA summer claim and the farm and population numbers unchecked, and had no primary data.
3. expert: correct central verdict and a primary USDA check, but fewest claims, skipped NOAA, WMO, COP and Park City. A 0 Pinocchio grade is a little generous given the unconfirmed Park City claim and the trend-value caveat it did not raise.

What would change the ranking: if the engine rating contradicted the stated grade materially, or if the farm and population numbers proved wrong. Neither is the case.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` covers this workflow. Askamerica followed it: warehouse for county farm and population numbers, web for the rest.
- Everyman's useful pattern (separating a single bad season from the long-term trend) is already within the framing askamerica applied. Expert's direct USDA county-profile check matches the warehouse query askamerica ran.
- No new recipe warranted. The SNOTEL start year (2010) is a data limit, not a missed pattern.

Proposed resolution: d — askamerica ranked first; no actionable cause for a loss.

## Corpus gaps stated

- "weather.snotel_daily starts in 2010. The 1979-based snowpack, temperature and frost-free trends therefore could not be recomputed." (stated reason: table starts in 2010)
- Failed fetch of the USU report PDF, HTTP 403 (not a warehouse gap).
- Unsupported, no published text: Andrea Morgan farm quotes (private interview remarks).
- Unsupported: Hotaling "a couple degrees" quote wording not in USU release, KPCW or TownLift.
- Unsupported: "The USU study doesn't address the causes of climate change" ("No source I read says either way").
- Not tested: "highest-elevation county in Utah" superlative.
