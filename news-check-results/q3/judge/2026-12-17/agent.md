# Judge — news q3 mississippitoday-mississippi-homicide-rate-highest-in-nation, 2026-12-17

**Question/claim:** Mississippi Today (2026-12-14): "Mississippi averages more homicides than any other state." Mississippi's 2024 rate of 19.7 per 100k is above Mexico's reported 2025 rate of 17.5, plus rural-county gun homicide claims.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no match. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (USAFacts, WLOX, INEGI via search) | Warehouse tables health.cdc_state_injury_mortality, health.cdc_county_injury_mortality, census.acs_poverty, plus web | Web only (USAFacts, CAP, Giffords, INEGI, Mexico News Daily) |
| Vintage | MS 2024, Mexico 2025 | MS 2024 (also 2023, 2022-24 county), ACS 2022-24 | MS 2024, Mexico 2025/2024, CAP 2024 |
| Headline figures | MS 19.7, US 6.2, Mexico 17.5 vs INEGI 21.4 | MS 18.6 crude (19.7 age-adjusted), DC 25.3, Mexico 17.5 vs 21.4, Leflore 78.1 vs Holmes 73.4 | MS 19.7, US 6.2, Mexico 17.5 vs 21.4/25.8, Holmes 102.8 (CAP 2024) |
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios (Mexico claim alone 3) |
| Claims graded | 15 listed; 4 verified, 1 true-caveated, 1 indirect, about 9 not checked | 8 graded (3 true, 1 mostly true, 3 partially false, 1 unsupported) | About 6 verified or partly verified; rest listed as not checkable |
| Central claim verdict | Core US figures verified; Mexico comparison caveated, misleading | True (19.7 vs 6.2); Mexico comparison only holds against the lower series | Verified; Mexico comparison misleading |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim, checked by WebSearch. CDC 2024 age-adjusted homicide rate: Mississippi 19.7, highest of the 50 states, with D.C. higher at 23.3 (CDC WONDER via secondary reporting). INEGI 2025 Mexico: "27 989 presuntos homicidios ... tasa de 21.4" (down from 25.8). I did not find 17.5 in an INEGI source; it is the SESNSP-based figure all three arms attribute to the security system. The primary data supports all three arms: Mississippi tops the states, and the Mexico comparison only holds against the lower preliminary series. The arms agree on every one of these numbers.

- askamerica's 19.7 vs 18.6 is explained (age-adjusted vs crude) and the 3.2x ratio holds either way. Substring check: 19.7 appears in both everyman and expert as age-adjusted. Consistent.
- D.C. point: askamerica says DC 25.3 (crude, warehouse); outside source gives 23.3 age-adjusted. Direction supported. Neither everyman nor expert caught it. The article's headline says "any other state", so DC does not falsify the headline; askamerica's own paraphrase "leads the nation" is graded partially false, which is fair for that wording but minor.
- County claims: askamerica ranked Leflore above Holmes (78.1 vs 73.4, 2022-24 mean from CDC model-estimated rates). Expert cites CAP (CDC WONDER) with Holmes highest in 2024 at 102.8 per 100k. These conflict by data source and method. askamerica flagged that the table is model-estimated and that the article may pool differently. Open item for the orchestrator: a live query cannot settle which is right, but the WONDER-based CAP figure suggests the warehouse table (modelled small-county estimates) may mis-rank counties. askamerica's "partially false" on Holmes and on Wilkinson rests on modelled data, so it is weaker than stated.
- Expert's catch that the 45% rural firearm figure is all gun deaths (CAP 16.6 vs 11.5) and that for homicides rural is lower (3.5 vs 5.1) is a real context finding. askamerica and everyman did not check that claim (the article text was a teaser for askamerica).
- Holmes poverty 38.0 (ACS 2023) vs 36.4 (ACS 2024): askamerica verified from the warehouse and noted the newer vintage. Everyman and expert did not check.
- askamerica and everyman both worked from partial article text (403). All three disclosed this.

askamerica report.html versus agent.md: engine summary says "Rating: 2 Pinocchios"; agent.md says "2 Pinocchios". No mismatch. claims.json has 8 assertions, matching the report's "3 true, 1 mostly true, 3 partially false, 1 unsupported".

Grading calibration: everyman marked 4 claims "verified" and many "not checked" with candid reasons. It rated "2 Pinocchios" while 9 of 15 claims were ungraded. Expert graded only what it could source and listed the rest as not checkable. askamerica marked the $22 million claim "unsupported" after searching; the only source was a restatement of the article, so "not checkable" might fit better than "unsupported", but it explained why.

## Ranking rationale

1. askamerica. Correct central verdict, backed by warehouse numbers and a primary-source cross-check of the Mexico series. Only arm to use CDC state and county tables and Census poverty directly, and the only one to catch the D.C. nuance. Weakness: the county re-ranking relies on a modelled table and may overstate "partially false".
2. expert. Correct central verdict, strong calibrated "not checkable" use, and the best context find (rural firearm 45% is suicide-driven; reverse for homicide). No warehouse-style primary data, so fewer claims actually checked.
3. everyman. Correct central verdict and the same Mexico caveat, plus a useful note that the headline mixes rate and counts. Most claims left unchecked; Marshall County event wording flagged but unresolved.

What would change the ranking: if a live query shows the warehouse county table mis-ranks Holmes against CDC WONDER, askamerica's two county verdicts become wrong and expert could rank first. If the article text shows the "rural 45%" claim was framed as homicide, askamerica's omission would weigh more.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Relevant existing recipes: `fact-check-a-news-article` (served, used) and `surface-known-dissent-on-contested-claims`. Expert found a pattern askamerica did not reach: testing whether a rural-vs-metro firearm figure is homicide or all-intent (the warehouse has intent splits in health.cdc_state_injury_mortality and health.cdc_county_injury_mortality: All_Homicide, FA_Homicide, firearm all-intent could be queried). A short addition to `fact-check-a-news-article` is warranted: when an article cites a firearm-mortality gap, query the same table by intent (homicide vs suicide vs all) before grading. Also worth teaching: warn that small-county rates in cdc_county_injury_mortality are model-estimated, so county ranking verdicts should be graded "not checkable" unless WONDER-pooled data confirms. askamerica is #1, so no loss classification applies.

Proposed resolution: b — add an intent-split check for firearm-gap claims and a small-county-estimate caution to fact-check-a-news-article (no loss to classify; askamerica ranked first).

## Corpus gaps stated

- "mississippitoday.org returned 403 on the engine fetch, on /amp/ and on WebFetch" (article text unavailable; used Magnolia State Live teaser).
- $22 million juvenile detention: "unsupported ... No independent source was found; only the Magnolia restatement of the article carries it."
- Top-five counties: "The article may pool the data differently, and I did not test that."
- No "no table" or "not in the warehouse" statements.
