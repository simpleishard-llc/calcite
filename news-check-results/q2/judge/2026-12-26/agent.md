# Judge — news q2, 2026-12-26

**Question/claim:** Fact-check of Capital Press, "Washington loses ground in meeting 2030 climate goal" (Dec. 23, 2026).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
A case-blind grep of the everyman and expert files for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Ecology report (through a text-conversion service), RCW, OFM, FRED | Ecology report and data file, RCW, session law, FRED, warehouse (GDP, gasoline, generation) | Ecology report and data file, RCW, session law, EIA prices and CO2, FRED |
| Window | 2023-24, 2000, 1990; 2002 value not read | 1990-2024; gasoline 2019-2026 | 1990-2024 every start year; gasoline 2019-2025 |
| Overall grade | Two Pinocchios | One Pinocchio | One Pinocchio |
| Claims graded | 22 rows plus 4 quote or view rows | 32 rows | 31 rows |
| Central claim (emissions rose, state fell farther behind) | True (100.4 to 100.7); "incomplete" on the trend | True | True; "fell farther behind" Mostly true |
| Cars-and-trucks sentence | False | Mostly false | Misleading |
| Headline figures | 100.7, +0.3%, 77.5 and 56.4 left, population about +36% | 100.7, +0.3%, 77.5 and 56.4, population +34%, GDP 2.13x | 100.7, +0.3%, 77.5 and 56.3, population +34%, GDP 2.13x |
| Visual | none | two charts (trend, scenario bars) | five panels |

## Verification

**Central claim, checked against primary sources.** Ecology's Dec. 22 release says emissions "rose .3% from 2023 to 2024" and fell 1.3% from 2022 to 2024. The data file (2614120other.xlsx) gives 100,386,417 t for 2023 and 100,671,687 t for 2024. RCW 70A.45.020 sets 50,000,000 t for 2030. All three arms' "true" verdict is supported.

**Other numbers checked.**
- Data file: 1990 98.77, 2000 111.62, 2001 104.12, 2002 93.72, 2012 92.73 MMT. askamerica's "2002 (second-lowest)" and "2000 (second-highest)" are correct. expert's "2002 is the lowest year of 1990-2010" is correct.
- Report PDF: on-road 23.2 in 2024. "The single largest factor in the 2000-2024 decline was a 26% drop in electricity emissions".
- Report PDF, p. 30: "For the agriculture sector ... updated data for 2023 and 2024 were not available, so 2022 data was carried forward for these years." The data file shows Agriculture at 8.318 MMT in each of 2022, 2023 and 2024. everyman and expert caught it. askamerica did not; its row reads "Mostly true ... 8.3 MMT CO2 equivalent" and never says the value is a 2022 one.
- RCW 70A.45.020 does name 90,500,000 t for the 1990 level and requires net zero by 2050. expert's 11% point stands. everyman and expert mention net zero; askamerica does not.
- Data file: electricity 16.9 MMT in 1990 and 17.2 in 2024, as expert says. Coal 10.64 to 5.69 from 2019 to 2024 is a 46.5% fall (46% and 47% are both rounding). 2024 electricity gas is 5.149 MMT, so expert's 5.1 is right and askamerica's "4.4 to 5.2" is a small rounding error.

**Arm-specific problems.**
- everyman graded the 2002 rise "Not checkable here". The evidence was open to it: the Excel supplement, which everyman says it did not open, holds 93.72, so the 7.4% is correct. This is a miss on a checkable claim. Its trough-year concern itself is correct.
- everyman has no row for Myers's claim that money was "squandered on pet political projects".
- everyman's row 5 presents the 5 MMT 2050 limit as something the law adds beyond the article. The other two arms list it as an article claim.
- everyman has no row for the "gas-fired power replaced coal" sentence, the "existential threat" sentence, or Hove's "encouraging first step" remark.
- everyman's "tax" point and its note on the April-to-December revision of 2022 (96.1 to 102.0) are sound.
- askamerica graded "private efficiency, not policy" as **mostly false**. Its evidence is Ecology's own attribution for one sector, and Ecology is a party to the dispute. No counterfactual was run. The evidence does not settle a causal claim that firmly.
- askamerica graded "raised energy costs without yielding results" as **partially false**. It rebuts "no results" with the coal phase-out, while saying itself that cap-and-invest cannot yet be judged. expert left both points open, which fits the evidence better.
- askamerica's summary says the article "cut[s] against its own case". This phrase is unclear to a reader.
- expert's electricity point (16.9 in 1990, 17.2 in 2024) is a real omission that the other two missed. Its US comparison covers energy CO2 only and stops at 2022; expert says so.

**askamerica rating match.** report.html says "Rating: 1 Pinocchio". agent.md says 1 Pinocchio. No mismatch. The report also shows group scores (author claims "Honesty 88/100"; Myers "58/100", which rests partly on the two contestable grades above).

**Vintage and tables.** No stale vintage or wrong-table pick found. askamerica's gasoline gaps agree with expert's EIA figures to within a cent. GDP 2.13x agrees across arms.

**Open item.** askamerica's in-state generation figures (energy.eia_electricity_generation, WA, coal 6.7 to 2.8 TWh and gas 11.1 to 18.1 TWh, 2014 to 2024) need a live query to confirm. They do not affect the ranking.

## Ranking rationale

1. **expert.** Right central verdict and the widest useful context: the carried-forward agriculture value, net zero, the statute's 90.5 MMT, every start year, and electricity flat against 1990. It leaves the causal and opinion claims open where the evidence cannot settle them.
2. **askamerica.** Right central verdict, wide claim coverage, primary sources, the 2002 value read from the data file, and a clear cars-and-trucks finding. It falls below expert for the missed agriculture caveat, the missing net-zero requirement, and two grades on Myers that go past the evidence.
3. **everyman.** Right core and a good correction text. It left a checkable 2002 figure ungraded with the supplement unopened, and skipped some article claims. Its Two Pinocchios is a defensible judgment but harsher than the findings need. The margin between second and third is narrow and rests on coverage and the 2002 miss.

**What would change the ranking.** askamerica would tie or pass expert if it had flagged the carried-forward value and marked the two Myers claims as not settled. everyman would pass askamerica only if the two Myers grades were judged serious errors that outweigh everyman's 2002 miss and coverage gaps.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Carried-forward values.** Both unaided arms read the source's methodology and found that the 2024 agriculture figure is the 2022 value. askamerica had the same PDF open and did not. A grep of recipes.json for "carried forward" and "imputed" found no coverage. `fact-check-a-news-article` should be broadened. No warehouse table holds this inventory, so the method is the connector's `web_fetch`: on the agency report use `find` for "carried forward", "not available", "held constant", then read that methodology page with `start_page`. State the true data year in the claim's reason. A match with the published figure stays "true" (step 7); put the data year in the inaccuracy only when the piece presents the value as measured for that year.
- **Legal targets.** Read the whole statute subsection and name each condition the piece leaves out. Step 24 of the same recipe covers pledges and targets credited to a company or official; widen its wording to statutory targets.
- **Causal or credit claims.** The recipe makes each attributed cause its own claim and tests causes a source credits to part of a period (step 40). A grep found no rule for how hard to grade a credit claim. Add: when the only counter-evidence is an interested agency's own attribution and no comparison case was tested, report the attribution and say the cause is not established; do not grade "mostly false".
- **Start-year claims.** askamerica did this well from the agency's data file. No change needed.

askamerica is not #1. The cause is a reachable pattern that was not used. The missing statewide GHG inventory in the warehouse did not cost it the place, since it used Ecology's own file, as expert did.

Proposed resolution: b — broaden `fact-check-a-news-article` so it checks the source's methodology for carried-forward or estimated values, reads every condition of a statutory target, and does not mark a causal credit claim false on one agency's attribution.

Open item for the orchestrator: in calls.jsonl seq 28, econ.regional_income (SAINC1, line 2, Washington) returned 1 row for the three years asked (1990, 2000, 2024), with low-coverage diagnostics. The arm then used FRED for population. This may be a warehouse gap; a live query would settle it. askamerica did not state it as a gap.

## Corpus gaps stated

- agent.md: "The AskAmerica warehouse has no statewide all-sector greenhouse gas inventory, so Washington Ecology's December 2026 inventory is the only source for the emissions figures".
- report.html, limits: "The AskAmerica warehouse has no statewide all-sector greenhouse gas inventory for Washington, so emissions figures come from Ecology's December 2026 report, not from an independent measurement."

No other gap statement was found in report.html ("Limits of this check" read; searched for "not in the warehouse", "no table", "not loaded", "does not hold").

"Not checkable here" grades (opinion or forecast, not corpus gaps), reasons from claims.json:
- "It's not going to happen": "A forecast about 2030 that no present evidence can settle".
- Hove, goal is "driving change": "A personal judgement about the value of a target; interview wording unconfirmed."
- Money "squandered": "'Squandered' and 'pet' are value judgements about spending priorities".
- "Taking credit for what free-markets are great at": "A belief about markets".
- Hove, "encouraging first step": "'Encouraging' is a judgement".
- Hove, no more major laws, "laser focused": "A personal expectation and statement of priorities; no evidence can test it."
