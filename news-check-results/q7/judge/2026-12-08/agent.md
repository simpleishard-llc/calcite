# Judge — news q7 thehill-dow-dioxane-record-discharge, 2026-12-08

**Question/claim:** Fact-check The Hill piece "Dow dumped record amount of toxic chemical into Mississippi River: Report" (https://thehill.com/policy/energy-environment/6264088-dow-chemical-mississippi-river-pollution/). Extract claims, verify against primary sources, grade 0-4 Pinocchios, flag misleading framing.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. No unaided arm cites askamerica.ai (grep of everyman and expert agent.md for "askamerica" found nothing).

Process note: askamerica's answer is a same-day rerun after an engine change to the refused-fetch rule (fetch the publisher's AMP copy first); its subagent was resumed once with a shape-only message (regroup quotes as subject_claims). The judge ranks the current answer files only. Its report.html shows the engine's honesty/bias scores instead of a Pinocchio line; agent.md states the grade. govdata-ops #2034 (TRI before 2008) and #2037 (copy gate refuses AMP page) were filed today.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Read the article | No (403; rebuilt from search summary) | Yes (AMP copy) | Yes (AMP via curl) |
| Data used | Floodlight/Guardian republications, Common Dreams; no primary data | environment.tri_releases (EPA TRI 2024), Floodlight, Guardian, Yale FAQ, Yale E360, White House proclamation | Floodlight, proclamation text, Yale FAQ, ehn.org; TRI not queried |
| Vintage/window | 2024 release | 2024 release; air record checked over TRI 2008-2024 | 2024 release |
| Headline figures | ~25,000 lb river, 55,000+ lb air; "record" only for air/combined | Air 61,924 lb, water 25,651 lb, total 87,575 lb (43.8 short tons); 3 facilities above on water | ~55,000 lb air, ~25,000 lb river (Floodlight figures) |
| Pinocchio grade | 1 (provisional, low confidence) | 2 | 2 |
| Claims graded | 12 rows, most "not checked" | 12 | about 8 bullets |
| Central claim verdict | "Record" accurate only for air or combined; softened to 1 Pinocchio | Partially false: record is air, not river | Headline misplaces the record; air only |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

Central claim checked against Floodlight (WebFetch today): about 55,000+ lb to air and 25,000 lb to the river, total roughly 40 tons; the "largest in nearly 30 years" claim is for air; three other facilities released more to water since 1999, so Dow's river release ranks fourth. The Hill AMP copy (WebFetch) reads "illegally polluted the river with over 40 tons" and "over 100 companies", and carries the White House quote. This supports askamerica and expert (record is for air, not river) and shows everyman's 1 Pinocchio is too lenient.

askamerica's TRI numbers match Floodlight within rounding: 25,651 lb water vs "25,000 lb"; 55,557 fugitive air vs "55,000+ lb". Total 87,575 lb / 2000 = 43.8 tons matches "over 40 tons". I cannot query the warehouse; the per-facility water figures (APG Polytech 44,406, Eastman 33,440, Alpek 29,684) are an open item for the orchestrator, but they agree with Floodlight's "three facilities."

askamerica claim 2 ("mostly false": over 40 tons was air plus river, only 12.8 tons to the river) is a sharp catch that everyman and expert reach only partly. Expert says the same in prose. everyman treats "over 40 tons" as matching Floodlight and does not flag that The Hill puts it all in the river.

White House quote: askamerica and expert both say "overly restrictive" is not in the linked proclamation and mark it unverified. Both calibrated. askamerica grades it "unsupported" (not scored) rather than false. Good.

"Over 100 companies": askamerica "unsupported", with reason. Expert says it is really facilities (52 entries, 25 companies in Proclamation 10957); that is a useful finer point askamerica lacks. everyman did not address it.

everyman: could not read the article, so it graded claims "as relayed" from a search summary. It was honest about this and calibrated its confidence, but it graded nothing against primary data and missed the exemption, 100-companies and White House-quote claims entirely. It graded "Alleged illegal pollution" without testing the river-vs-air point, which expert did.

Engine score vs stated grade: report.html shows Honesty 63/100 (mixed), Bias +67/100 (biased) for the article's author, with 5 claims graded and 4 fell short; the other parties show too few claims to characterize. agent.md states 2 Pinocchios and "biased and partly false." Honesty 63 with mixed wording is consistent with 2 Pinocchios. No mismatch. claims.json has 12 claims with 3 central ones (author, White House, Dow), verdicts match agent.md.

Note: askamerica's claim 6 and 7 are grouped as subject claims under Dow, and its "Dow statements" are graded "mostly true" while the timeline shows delays; that is fair.

## Ranking rationale

1. askamerica: read the article via AMP, ran TRI queries for the central number (air vs water, rank among facilities), read five primary or near-primary sources, graded 12 claims including the exemption annex and the White House quote, and used "unsupported" with stated reasons for the two it could not confirm. Grade of 2 Pinocchios fits the evidence. Warehouse use directly settled the central claim.
2. expert: also read the article, reached the same central verdict and the same grade, and added the facilities-vs-companies point and the omitted LDEQ air-cap raise and Dow suit. It did not query TRI; the record claim rests on Floodlight. Fewer claims graded and no primary release data.
3. everyman: could not read the article, no primary data, grade of 1 Pinocchio is too lenient and low confidence by its own account. It was honest about limits.

What would change the ranking: if the orchestrator's live check shows askamerica's TRI figures are wrong, expert would move to first. If expert had queried TRI, the two would be closer.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` (recipes.json line 1468) already covers extracting claims and the 403 fallback (search another outlet's copy). The AMP-first rule was just added in the engine; askamerica used it successfully. Expert's finer point (over 100 "companies" vs facilities, 52 entries across 25 companies) is a counting pattern that askamerica did not reach; it fell back to "unsupported" because no catalog table counts exemptions. This is a source for web reading, not a warehouse table. The recipe could add a line telling the model to tally annex entries on the proclamation page when an article gives an exemption count.

Proposed resolution: d — askamerica ranks first; no actionable defect, though the exemption-count tally could be added as a small broadening of fact-check-a-news-article.

## Corpus gaps stated

- Claim 11 ("over 100 companies" exempted): "Catalog search returned no table counting exemptions; Hill's linked page returned 403; the HON proclamation annex lists 25 company entries and Yale E360 says more than 50 petrochemical facilities; the total across the several 2025 proclamations was not tallied." Graded unsupported.
- Claim 12 (White House quote): not a corpus gap. The linked proclamation page loaded and the phrase was absent; "may be in a sibling proclamation or fact sheet not fetched."
- TRI coverage window: the air record is stated as "the highest of any facility in TRI 2008-2024" (earlier years not loaded; govdata-ops #2034).

## Orchestrator follow-up (live check, 2026-12-08)

`environment.tri_releases`, 1,4-dioxane in pounds, ordered by water_release: APG Polytech WV 2020 44,406 lb and Eastman TN 2018 33,440 lb reproduce askamerica's figures. Alpek SC 29,684 lb was not re-queried. The first askamerica run today (before the engine change) graded a republished copy and ranked last; that run is kept outside the results tree and is not part of this ranking.
