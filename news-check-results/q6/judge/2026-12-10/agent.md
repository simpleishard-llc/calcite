# Judge — news q6 nahb-heat-pumps-overtake-forced-air-new-homes, 2026-12-10

**Question/claim:** NAHB (Eye on Housing, "HVAC in New Construction in 2025"): heat pumps were the primary heating system in 49% of new single-family homes started in 2025 vs 47% forced air, the first year heat pumps outnumbered forced air; electricity is the primary fuel in 57% of starts.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). Grep of the everyman and expert answers for "askamerica": no hits. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | NAHB 2024 post, search summaries, Census page metadata; Census xls unreadable | Article, NAHB 2024 post, Census Highlights (completed homes), AGA paper, NAHB IECC page; 8 catalog searches (no table) | Census SOC 2025 public-use microdata (soc25.xlsx), soc24, soc99, Census completions tables, CA and WA code documents |
| Vintage | 2025 claims vs 2024 post | 2025 completed-home fuel shares; 2024 NAHB/AGA | 2025 starts, recomputed; 2024 comparison |
| Overall grade | 1 Pinocchio | 1 Pinocchio (stated in agent.md; engine printed none) | 0 Pinocchios |
| Claims graded | 8 rows (some grouped) | 14 in claims.json: 12 unsupported, 2 mostly true | 11 rows, 9 supported, 1 partly checkable, 1 unverified inference |
| Central claim | "Plausible ... Supported" via NAHB's own 2024 post; raw cells "not checkable" | Unsupported (rests on NAHB's tabulation); 2-point gap likely inside sampling error | True: 49.1% vs 47.4%; under 2 SE; completions table reverses (forced air 49, heat pump 48) |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- I fetched the article. It says 97% heat pump or forced air; 49% vs 47%; "first year"; Pacific heat pump 47% to 72%; Pacific electricity 53% to 81%; electricity 57%, gas 38%, propane 4%, oil <0.1%; central AC 98%, 85.5% in 2000. It states no margin of error and links no Census files. This matches what everyman and askamerica quoted.
- I fetched Census's current-tables page. Heating system, fuel and air-conditioning tables are labeled completed, sold, or multifamily only. The only "started" tables are age-restricted starts and contract price. So the article's started-home figures cannot come from a published Census table. A "SOC Microdata" page exists at https://www.census.gov/construction/chars/microdata.html. This supports expert's route (public-use microdata) and supports askamerica's statement that no published started-home table exists.
- Expert's recomputed values (49.1, 47.4, 57.1, 38.1, 3.5, 0.06, 97.8, Pacific 46.8 to 71.9) match the article after rounding. I did not re-run the microdata. Expert is the only arm with evidence on the central claim; its reading (true, narrow gap, not statistically solid, order reversed for completions) fits what the Census pages show. Askamerica's completions cross-check (56% electric, 42% gas for completed homes) is consistent with expert's note that completions differ from starts.
- everyman graded the central claim "Supported" using the 2024 NAHB post (47% vs 50%). That is the same publisher, so the support is weak. It also graded fuel "Supported by search summary". Both are graded on thin evidence while its own header says the cells were unread.
- askamerica claims.json: all 14 claims graded; 12 "unsupported", 2 "mostly true"; none "not gradable". Engine rating in report.html: no Pinocchio; headline says "too few to rate", with "Honesty 75/100 — too few checkable claims to characterize". agent.md states 1 Pinocchio and says the rating is its own. This is disclosed in agent.md, so it is a labeled addition, not a hidden mismatch. Note the two differ: the engine declines a rating, the agent gives one.
- Askamerica's catch of word-for-word reuse of the 2024 AC text, and of the New England propane jump (33% to 46%), is correct per the 2024 post it read; neither other arm raised the New England jump. Expert saw the AC figures match to 2025 microdata (97.8%, 85.8% New England), so the "carry-forward" suspicion did not turn into an error. It stays a fair flag, but the figures hold.
- Over-reach check: askamerica graded the central claim "unsupported" where evidence was possible (microdata). That is a miss of reachable evidence, not a false verdict.
- Open item for the orchestrator: whether askamerica's web_fetch can read an .xlsx from census.gov (it guessed three xlsx URLs and got 404; it never fetched microdata.html). I cannot test this.

## Ranking rationale

1. expert: recomputed every headline number from the official microdata, reported coverage of almost every claim, caught the completions/starts reversal and the statistical weakness, and marked the 2000 baselines and the code causation as unverified with reasons. Calibrated use of "not checkable".
2. askamerica: honest grading (no false "true"), found two real weaknesses others missed (recycled AC text, New England propane jump), used Census completed-home figures as a real cross-check, covered 14 claims. Fell short by not reaching the microdata, so it left the central claim and 10 other claims ungraded when they were checkable. Its 1 Pinocchio is stated without evidence either way, and the engine itself declined to rate.
3. everyman: similar limits (no raw cells) but graded the central claim and fuel claim "Supported" from the publisher's own prior post and search summaries. Fewer claims, no independent Census cross-check. Its notes on starts vs completed and heat pump definition are sound.

What would change the ranking: if askamerica's web_fetch could read soc25.xlsx and it skipped it, the gap to expert is a reachable-pattern miss (still expert first). If expert's microdata figures were wrong, everyman and askamerica would move up. If everyman had used Census completed tables as askamerica did, it could tie askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article` (grep recipes.json) was served and used. It covers claim extraction and primary-source fetch of quotes. I found no recipe text covering "a government survey's public-use microdata page when the published tables stop short of the claim's universe".
- expert's pattern worth teaching: when an article cites a Census survey figure and the published tables use a different universe (completed vs started), look for the survey's public-use microdata page and recompute the shares. Askamerica listed Census current-data tables, then stopped at "not published" and never opened https://www.census.gov/construction/chars/microdata.html.
- Could askamerica have reached the Census SOC microdata or completions tables through its own web_fetch? Completions tables: yes, in part. It fetched the Highlights page and used completed-home fuel shares. The completions xls files (heatsystem_cust.xls, heatingfuel_cust.xls, aircond_cust.xls) are linked from the current-tables page it fetched; it guessed other URLs (started_cust.xlsx, heatsys_cust.xlsx) and got 404 instead of reading the link list. It did not open those xls files, so it missed the heat pump 48% vs forced air 49% completions reversal. Microdata: the page link is on the page it fetched, but whether web_fetch parses an xlsx download is untested here. Expert used a shell, so the full recompute needed a shell or a fetch that reads xlsx.
- Warehouse-native method: none; the warehouse has no SOC heating table (8 search_catalog queries found none). A sourcing addition (Survey of Construction heating system/fuel/AC by division, single-family starts and completions) would let the connector grade this directly.

Cause classification: (b) reachable pattern not used (follow the current-tables link list instead of guessing URLs; open the microdata page and the completions xls). Part (a) also applies: no SOC heating table in the warehouse.

Proposed resolution: b — extend the fact-check recipe so that when published tables use a different universe than the article's claim, the agent reads the table link list from the survey's current-tables page, fetches the completions files, and opens the microdata page; log the SOC heating tables as a sourcing gap.

## Corpus gaps stated

- "Warehouse check. Eight search_catalog queries found no Census Survey of Construction heating, fuel or AC table. The warehouse only has housing starts, permits and sales series."
- Claims.json: "Warehouse has no SOC heating table (searched)."
- Claims.json: "Catalog search found no energy-code table."
- Claims.json (division fuel, heat pump, gas claims): "No off-site page publishes started-home fuel shares by division." / "No off-site page publishes 2025 started-home heat pump shares by division."
- Claims.json (AC): "Census's 2025 air-conditioning tables cover completed homes; xls links not exposed (guessed URLs 404)" and "Census division AC tables for started homes not exposed to the fetch tool."
- agent.md: "Census publishes 2025 heating and AC tables only for completed and sold homes. Its tables for started homes are not published."
