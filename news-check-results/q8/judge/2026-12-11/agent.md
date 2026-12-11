# Judge — news q8 commondreams-mit-data-center-pollution-650-deaths, 2026-12-11

**Question/claim:** Common Dreams (Julia Conley, 2026-12-07): an MIT study found power for data centers could cause up to 650 premature US deaths a year, with Nebraska and Iowa seeing the largest pollution increases.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no hits; neither cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: MIT News, Harvard/PBS coverage, E&E | Paper and MIT release via web; warehouse `energy.eia_power_plants`, `environment.ghg_facility_annual` | Web only: MIT, PBS, E&E, TNW, whitehouse.gov |
| Vintage | 2023 model year; Nov 2026 releases | Same, plus EIA-860 to 2023, GHGRP to 2023 | Same as everyman |
| Headline figures | 650 = 2023 single year (513+137); Harvard 403 sites, 25.7 Mt; Pecos 7.65 GW | Same, plus CI up to ~740, Han et al. ~400, Miller AL 16.56 Mt vs 33 Mt permit, 234 retired coal plants | 650 (513+137); 25.7-28.3 Mt; 33 Mt permit ceiling |
| Pinocchio grade | 2 | 1 | 1 |
| Claims graded | 11 | 13 (12 entries in claims.json, quotes grouped) | about 6, not enumerated |
| Central claim verdict | "Mostly accurate, with a framing problem" | "Mostly true" (modeled, not observed; all data centers, not AI only) | "Mostly accurate; loose framing" |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

Central claim, checked against MIT News (news.mit.edu, 2026-11-19): it says data center use "resulted in about 650 premature deaths." The "as many as 650 ... in 2023" wording is the Washington Post's. The MIT piece says rates were "highest in Iowa, Nevada, South Dakota, and Kansas." Nebraska is named only with ammonia and agriculture. The article text (fetched) reads "could kill as many as 650 people in the US annually" and "Nebraska and Iowa identified as those that are experiencing the biggest increase in air pollution." So: 650 is a 2023 central estimate, not a ceiling or an annual rate; Nebraska/Iowa "biggest increase" is loose against MIT's ranking. All three arms reached that same reading. Everyman and expert called the Nebraska/Iowa line loose or partly unverified. Askamerica graded it "mostly true" but quoted the MIT ranking and listed it under misleading framing. That is slightly lenient but disclosed.

Number checks (commas and units stripped): 513+137=650 in all three. Harvard 403 sites, 25.7 Mt in all three. 7.65 GW and 33 Mt permit in all three. Expert's 28.3 Mt is a second source figure, labelled as differing.

Askamerica extras I could not contradict: BAAJA House vote 249-176 on Dec 1 (from a linked Common Dreams report), Miller AL 16.56 Mt CO2e in 2023 and 234 coal plants retired 2014-2023 (live queries; open item for the orchestrator to re-run). It disclosed its own filtered-query slip (`total_co2e IS NOT NULL`) and re-ran it.

Askamerica claims.json vs report.html: report.html rates the piece 1 Pinocchio; agent.md says 1 Pinocchio. No mismatch. The central claim is marked central with verdict "mostly true", consistent with agent.md.

Penalties: everyman did not read the full article (summary only) and graded the Selin quote "accurate, paraphrase-level" without the verbatim text; it also rated 2 Pinocchios, which is harsher than the evidence (all headline facts check out, framing is the issue). Expert gave no claim table, covered fewer claims, and did not grade any quote verbatim. Neither everyman nor expert caught the BAAJA claim as a graded item (expert mentioned it as verified); neither caught the coal-retirement claim or the Han et al. alternative estimate.

## Ranking rationale

1. askamerica: widest coverage (13 claims including three quotes matched verbatim to MIT's release, the bill, the coal claim), primary-source evidence (paper, release, EIA, EPA), the best framing findings (central estimate shown as a ceiling, permit cap shown as a forecast, an alternative 400-death estimate), and a rating that matches the evidence. Weakness: "mostly true" on Nebraska/Iowa is soft; the Washington Post and NYT items were left ungraded with stated reasons.
2. everyman: good claim table with sensible catches (Nebraska not in MIT's list, single-year framing, Harvard not AI-only). No quote verification, no coal or bill claims, 2 Pinocchios is somewhat harsh.
3. expert: correct verdict and the same key catches, but short, no per-claim table, few claims graded, shell time not used to open the paper or check quotes.

What would change the ranking: if the orchestrator's live check shows the Miller 16.56 Mt or the 234-plant count is wrong, askamerica's lead narrows but still rests on coverage and quotes. A stricter reading of the Nebraska/Iowa claim as "false" would favor everyman and expert on that item only.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` already covers this task (claim extraction, primary-source grading, quotes). `surface-known-dissent-on-contested-claims` and the "other published estimates" rule are consistent with what askamerica did (it cited Han et al.). One narrow lesson: askamerica graded "Nebraska and Iowa biggest increase" as mostly true while both unaided arms called it loose against MIT's own ranking. A rank-or-superlative claim should be graded on the source's own ranking; recipe `fact-check-a-news-article` step 2 already says this for ranks. Nothing new is warranted. Askamerica is #1.

Proposed resolution: d — askamerica ranked first; no actionable cause beyond a mildly lenient grade on the Nebraska/Iowa ranking already covered by recipe fact-check-a-news-article step 2.

## Corpus gaps stated

- "The warehouse has no table for the study. A catalog search returned only unrelated CDC/CHR mortality tables" (the MIT study; graded from the paper and release instead).
- "State table is not in the warehouse; graded on the paper's text" (Nebraska/Iowa claim).
- "Model estimate; no warehouse table carries the study, so graded on the paper itself" (650 claim).
- Washington Post and climate.mit.edu unreadable (timeout, 403): "The 'WaPo reported Monday' attribution is ungraded."
- NYT/Cleanview not opened; Fortune not opened; Harvard paper paywalled, graded from the abstract. No claim was graded "not checkable" without evidence being attempted.
