# Judge — news q8 reuters-coal-plant-nox-so2-q3-2026-up-8pct-vs-2024-record-low, 2026-12-17

**Question/claim:** Impakter digest (republishing Reuters, Tim McLaughlin, Dec 9, 2026): US coal-plant NOx plus SO2 emissions rose 8% in Q3 2026 versus Q3 2024, a record low, per EPA data.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts were composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep for "askamerica" in the everyman and expert answers (agent.md and agent-report.html) found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Impakter article, sister Impakter piece, one search. Reuters blocked. No syndicated copy found. | Two Reuters syndications (KFGO, Duke FM), Equinor shareholder page, Guardian, Euronews, OilPrice, plus warehouse table energy.eia_plant_generation (EIA-923) | Impakter, Reuters syndication (kwsn.com), piqmarkets.com. EPA CAMPD not used (key needed). |
| Vintage/window | Q3 2026 vs Q3 2024 | Q3 2024, 2025, 2026 generation; Q3 emissions via Reuters | Q3 2026 vs Q3 2024 and ~Q3 2025 |
| Headline figures | 8.8% not 8%; no 2025 comparison | 8.8% not 8%; +0.4% vs 2025 (~326,000 vs 327,198); fleet coal generation +8.0% vs 2024; Belews generation +1.8% vs NOx +62% | 8.8% not 8%; +0.4% vs 2025; record-low base |
| Overall grade | 1 Pinocchio, provisional | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 10, almost all "not checkable here" | 15 (11 on the coal story, 4 on other digest items) | 11 rows (coal story), digest extras marked not checkable |
| Central verdict | Plausible, unverified; flags 8% vs 8.8% | Mostly true (8.8%), framing omits 2025 | Supported (8.8%), omits 2025, record-low base |
| Visual | none | dashboard.png and report.html (emissions and generation bars) | agent-dashboard.png and agent-report.html |

## Verification

Central claim, primary-adjacent check: a WebSearch returned the Reuters text (US News, Yahoo, investing.com copies). It states emissions were 8% higher than Q3 2024, 327,198 tons from 195 plants versus 300,703 tons in 2024 (the record low) and about 326,000 tons in 2025, with West Virginia and North Carolina about half the increase and Belews Creek at 4,194 tons NOx, +62%. I did not reach EPA CAMPD itself. All three arms match this.

Arithmetic: 327,198 / 300,703 = 1.0881, so +8.8%. All three arms flagged it. Versus 2025: 327,198 / 326,000 is about +0.4%. askamerica and expert state this. everyman does not give the 2025 figure and calls the 2025 skip only "confusing wording".

The central verdict is supported by Reuters in all three arms. The framing finding (the rise is against a record-low base and flat versus 2025) is in askamerica and expert, and only partly in everyman.

Number checks (comma and zero-stripped substring): 327198, 300703, 4194, 62%, 76%, 98%, $4.6 billion all appear identically in the Reuters copy and in the arms. No fabrication found.

askamerica warehouse numbers (192.5, 205.7, 207.8 TWh; Belews 3,237 and 3,297 GWh) come from energy.eia_plant_generation; the SQL is in claims.json (Q3 months 7 to 9, fuel COL, plant_id 99999 excluded). I cannot query the warehouse, so this is an open item for the orchestrator: re-run that SQL and confirm 2026 Q3 completeness (the arm itself says it may be partial). The +1% 2026 vs 2025 generation is consistent with flat emissions vs 2025, so the numbers look coherent.

askamerica engine rating versus agent.md: report.html shows engine scores Honesty 92/100 (honest) and Bias +75/100 (very biased) across 12 author claims, with a headline "very biased and mostly accurate, with misleading framing". The summary states "2 Pinocchios", same as agent.md, so no text mismatch. But honesty 92 sits uneasily with 2 Pinocchios, and "very biased" is strong for a faithful Reuters rewrite whose fault is omission. Flag as a calibration question for the orchestrator, not a mismatch.

Penalties:
- everyman graded nothing true or false, which is calibrated, but it could have found the syndicated Reuters copies (they exist) and did not. Its "not checkable" calls are mostly avoidable.
- askamerica graded four claims on other digest stories (Hargreaves, Euronews, OilPrice, Equinor) as "true" on partial or secondary reads, and its own Limits section admits partial reads. Minor overreach on items outside the coal story. The "Partially false" grade on an omission-framing claim is a self-added claim, defensible.
- expert's White House nuance (the $1.1B statement does not link pollution to policy) is a catch the others did not make. expert also notes SO2 is mainly particulate, not smog-forming, and that Impakter does not name Reuters in the body.

## Ranking rationale

1. askamerica. Correct central verdict, the most claims graded, two syndicated Reuters copies, and an independent warehouse test of the "ran harder" causal claim. That test is real added value: fleet generation +8.0% explains the fleet rise, but Belews generation was +1.8% against NOx +62%, so the plant-level rise is a rate effect. Neither unaided arm did this. Weaknesses: 2 Pinocchios looks a notch high next to an honesty score of 92, and some off-topic digest items were graded on thin reads.
2. expert. Correct and well calibrated, 1 Pinocchio fits a faithful rewrite with an omitted comparison. Good catch on the White House attribution. It did not test the causal "ran harder" claim and left the other digest items unchecked.
3. everyman. Right direction, flagged 8.8%, but no primary or syndicated source was reached, so almost every claim is "not checkable". Coverage is adequate, evidence is thin. It missed the 0.4% vs 2025 point.

What would change the ranking: if the orchestrator's live query shows the EIA-923 Q3 2026 figures are wrong or heavily partial, askamerica's added evidence falls away and expert would rank first. If the 2 Pinocchio grade is judged clearly too harsh for omission-only framing, expert and askamerica could swap.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- everyman: nothing worth teaching.
- expert: its attribution check (White House statement versus Reuters' own context) is covered by the existing recipe `fact-check-a-news-article` and the rule on statements attributed to an agency or official (recipes.json around line 1601).
- askamerica: its pattern of testing a causal "ran harder" claim with EIA-923 generation is good and is a warehouse-native method (energy.eia_plant_generation, mer_fuel_type_code COL, Q3 months). The existing `fact-check-a-news-article` recipe covers claim extraction and own-grain testing. A short addition naming energy.eia_plant_generation as the check for coal-plant "ran harder / generation up" claims would help, but it is optional.
- Quarterly plant-level NOx and SO2 (EPA CAMPD) is not in the warehouse, which is why the emission totals were graded on Reuters' relay.

askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica ranked first; optionally note the EIA-923 generation check in `fact-check-a-news-article`, and treat quarterly plant emissions (EPA CAMPD) as a possible sourcing item.

## Corpus gaps stated

- "the warehouse has no quarterly plant-level NOx or SO2 table. It holds only annual national and state EPA trends and eGRID through 2023. The emission totals are therefore graded on Reuters' relay of EPA data, not on EPA's own data."
- Claim 1 reason: "warehouse has only annual national EPA trends and eGRID to 2023, no quarterly plant emissions."
- White House $1.1B: "the $1.1B itself not verified (no warehouse table)."
- Duke 76% and 98%: "percentages are Duke's own and unverified (no Duke-level data in the warehouse)."

## Orchestrator check

askamerica's EIA-923 query was run again live on the dev engine (energy.eia_plant_generation, coal, July to September, plant_id <> 99999). It returned 192.47 TWh for 2024, 205.67 TWh for 2025 and 207.78 TWh for 2026, and all three months are present in every year. That matches askamerica's figures, so the ranking stands. This was a same-day rerun of askamerica after the fact-check-a-news-article recipe change (blocked wire source leads to a search for a syndicated copy). The original run could not reach the Reuters text and produced no rating.
