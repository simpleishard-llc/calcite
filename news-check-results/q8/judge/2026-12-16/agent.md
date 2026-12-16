# Judge — news q8 forest-service-wildfire-resource-requests-denied-3170, 2026-12-16

**Question/claim:** CBS News (Dec 15, 2026): crews fighting 2026 wildfires had requests for help "denied" 3,170 times (Forest Service Unable-to-Fill records), and Forest Service resources may shrink further under the USDA reorganization.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. Grep of everyman and expert files for "askamerica" found no hits; no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (InciWeb, KATU, Stateline, ProPublica, Guardian) | Warehouse (OPM workforce, WFIGS wildfire by state-year) plus web (NIFC, InciWeb, Forest Service page, Oregon LFO) | Web (GAO-27-108734, InciWeb, NIFC, news) |
| Vintage | 2026 | OPM Dec 2024-Mar 2026; WFIGS 2026 | 2026 |
| Headline figures | Big Grass 578,600 ac; 2,417 UTFs through Jul 26 2024 baseline | FS headcount 31,665 to 27,909 (-11.9%); OR 2,488,356 ac vs 1,967,014 (2024); Big Grass 578,637 vs Morrill 642,029 | FS -12% (GAO); Big Grass 578,637 vs Morrill 642,029; 9.5M acres by Dec 11 vs 4.9M 2025 |
| Pinocchio grade | 1 | 2 | 1 |
| Claims graded | 19 | 15 | 13 |
| Central claim (3,170 UTF) | Not checkable; adds UTF-is-not-denial and baseline context | Unsupported, not false; framing misleading (no denominator, article concedes unfilled is not unreceived) | Not checkable; corroborated in kind by Grist/E&E; notes record fire year |
| Visual | none | dashboard.png + report.html | dashboard png + report html |

## Verification

- Central claim: 3,170 comes from Forest Service records only CBS holds. All three arms say it cannot be checked publicly. I did not run a separate search; I found no reason to expect a public table. All three verdicts are consistent with that.
- Big Grass "second-largest": askamerica and expert both found NIFC Morrill (NE) 642,029 ac ahead of Big Grass 578,637 ac, so second place is supported. Everyman said "not confirmed" and suggested Alaska might be larger. It did not find the NIFC ranking. Weaker.
- Workforce: askamerica reproduced -11.9% from OPM headcount ("at least 12%" true, rounding). Expert cited GAO-27-108734 (12%). Everyman said "no such GAO product found". That is wrong, since expert located the GAO report by number. Everyman missed a claim the others caught.
- Judge ruling: all three confirm "almost certainly". Dates differ (everyman Oct 14; askamerica and expert Oct 13). Two of three say Oct 13.
- House stopgap through March 19: askamerica verified (Dec 9, 344-74). Expert "no source found". Everyman "not verified". askamerica also flagged the "Senate needs to pass it" line as stale (Senate 82-14 on Dec 11). I could not check that vote count; open item for the orchestrator is low priority.
- Appeal: expert found only a November motion to lift the stay and called the appeal unverified. Everyman did not check. askamerica did not list it.
- askamerica claims.json versus report: engine report.html states "Rating: 2 Pinocchios", agent.md states 2 Pinocchios. No mismatch. claims.json has 15 claims (7 true or mostly true, 6 unsupported, 1 stale vintage, plus central unsupported).
- Grade calibration: with the central count unverifiable and framing overstated, 1 to 2 Pinocchios are both defensible. 2 fits the framing finding (headline "denied" exceeds body). Not decisive.
- No arm graded a claim true or false without evidence. Everyman's "plausible" for the 12% claim and "supported" for the judge quote are sourced.

## Ranking rationale

1. askamerica: best coverage of verifiable claims with primary or warehouse evidence (OPM headcount, WFIGS acreage), caught the NIFC ranking, the House vote, a stale Senate statement and the lack of a denominator on the central count. Used "unsupported" only where it searched and found nothing, and gave reasons (GAO 403 stated). Report and claims.json agree with agent.md.
2. expert: found the GAO report and NIFC ranking, correct restraint on the central claim, useful note that a record fire year can drive UTFs. agent.md is terse, fewer claims (13), missed the House vote and did not use warehouse-style primary data.
3. everyman: widest claim list (19) and good context on what UTF means and a 2024 baseline. But three wrong or weak verdicts: Big Grass rank not confirmed, GAO "not found", House vote unverified. Several quote claims left "not checked".

What would change the ranking: if the Senate 82-14 or the OPM figures prove wrong on a live check, askamerica would drop below expert. If everyman's UTF baseline (ProPublica 2,417 through July 2024) were sourced to a primary table, it would close on expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers this task. Things worth reinforcing: (1) everyman's UTF-is-not-a-denial and prior-year baseline framing (ProPublica 2,417 UTFs by Jul 2024) was a good context point that askamerica folded in only partly (it noted no denominator, not a baseline); (2) expert's GAO report number lookup, which askamerica could not read (403) and replaced with OPM data, a good warehouse-native substitute (officials.federal_workforce_by_agency, disasters.wildfire_occurrence_by_state_year). No new recipe is needed; a note in the existing recipe to state a prior-year baseline when a count is unverifiable would help. askamerica is #1.

Proposed resolution: d — askamerica ranks first; no actionable cause beyond an optional baseline note in the existing fact-check recipe.

## Corpus gaps stated

- "Warehouse has no table for UTF orders, burnovers or relocation counts."
- "No warehouse table carries this; the records are non-public and held by CBS." (3,170 UTF)
- Burnover claim: "no federal burnover series in the warehouse or in search results."
- GAO figures: gao.gov, the GAO PDF and a Maryland Matters copy returned HTTP 403; GAO wording not read, figures reproduced from OPM data.
- Five claims "not confirmed": Big Grass five-day size, burnover rate, 6,500 workers/fire militia, nine regional offices to 15 state directors, and the USDA/Interior/Kotyk statement wording.
