# Judge — news q7 kcur-missouri-naloxone-overdose-deaths-third-year-decline, 2026-12-18

**Question/claim:** KCUR/KBIA (2026-12-16): Missouri distributed 656,975 naloxone kits in FY26 despite a $3M state funding cut; 1,205 overdose deaths in 2025; 2025 was the third straight annual decline.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (no compose_prompt fingerprint by design); everyman and expert prompts were composed by compose_prompt.py today with fingerprints. A grep of the everyman and expert answers for "askamerica" returned no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: STLPR copy, UMSL (via search), Missouri Independent, Missourinet, KY3 | Warehouse: CDC VSRR state overdose deaths, CDC injury mortality; plus STLPR, KY3, UMSL blog | Web only: STLPR, Missouri Independent, KY3, KFF provisional |
| Vintage | 2025 deaths, FY26 kits | CDC 12 months ending Dec 2022-2025 | 2025 deaths, FY26 kits |
| Headline figures | 1,205 vs 1,450 (-17%), via STLPR | CDC MO 2,212 / 2,014 / 1,482 / 1,238; 1,205 is the state count | 1,205; KFF shows 1,149 and 1,216 |
| Pinocchio grade | 1 Pinocchio | None in the report (engine gate); the text says "too few to rate" | 0 to 1 Pinocchio |
| Claims graded | 10 rows (11 items incl. quotes) | 5 in claims.json | 8 rows |
| Central claim (third straight decline) | Supported (secondary, STLPR/UMSL) | TRUE, from CDC data | Supported (STLPR) |
| Visual | None | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

- Central claim. A web search returned DHSS (June 2026) text saying overdose deaths fell three consecutive years since 2023. It also shows 1,450 deaths in 2024 (down from 1,948 in 2023). So the central claim is true. All three arms reach "true". Only askamerica confirms it from a primary dataset (CDC: 2,212, 2,014, 1,482, 1,238).
- 1,205. I could not find 1,205 in a primary source by search. It is the state figure as relayed by STLPR. askamerica reports CDC 1,238 (a 2.7% gap) and explains the basis difference. expert cites KFF 1,149 and 1,216 and says vintage or definition differs. everyman accepts 1,205 via STLPR with a "preliminary" note. askamerica and expert are better calibrated here.
- 1,450 for 2024 matches the DHSS figure I found. askamerica's CDC 1,482 differs by 2%, which fits an occurrence-basis difference.
- $3M cut. everyman and expert both traced it to the April 2026 House $8M cut and Senate ~$5M restoration (net ~$3M, labelled as inference) and found no enacted line. askamerica missed the Missouri Independent piece. It graded the claim "unsupported" and said the proposed $8M cut was "removed in House budget proceedings". I did not check that last statement. Open item: the orchestrator or a human should confirm that wording against the KY3 text.
- Framing. everyman and expert both flagged that the $3M cut belongs to FY27 while the kit counts are FY26, so a reader could think output rose while funding fell in the same year. askamerica did not flag this. It flagged the unmentioned $8M cut and the untested causal claim.
- Engine rating vs. stated grade (askamerica). claims.json has 5 claims: 1 true (central), 1 mostly true, 2 true (fidelity only), 1 unsupported. report.html shows no Pinocchio rating. agent.md says "No Pinocchio rating is given". These match; there is no mismatch. The calls.jsonl log shows deliver_report refused an earlier "0 Pinocchios" verdict, which is why no rating appears.
- Penalty check. Nobody graded a claim true or false with no evidence. askamerica's "true" on the fidelity claims is limited to "fair relay only" and says so. expert and everyman graded "supported (secondary)", also labelled.

## Ranking rationale

1. askamerica. It is the only arm that checked the central claim and the death count against a primary dataset, with SQL logged. It caught the CDC-versus-state count difference and gave a second table (state of residence) with the same downward path. It used "unsupported" and "not checkable" with stated reasons. Weaknesses: no overall grade (engine behavior, not penalised), only 5 claims, missed the Missouri Independent House/Senate detail, and missed the FY26-versus-FY27 framing gap.
2. expert. Correct central verdict, good calibration on the $3M cut (net of House and Senate action, labelled inference), a KFF cross-check on deaths, and the FY mismatch caveat. No primary dataset for the central claim. Used secondary sourcing for the kit figures and said so.
3. everyman. Same correct verdicts and the FY mismatch and causation caveats, plus the broadest claim list. All death and kit figures rest on one secondary outlet, with no independent cross-check of the death count.

What would change the ranking: if the "removed in House budget proceedings" statement in askamerica is wrong, askamerica falls to second behind expert. If expert's KFF figures prove misread, expert and everyman would swap or tie.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article` was served on seq 1 and 2 of calls.jsonl. It covers the work here.
- Pattern everyman and expert reached that askamerica did not: tying a budget-cut claim to its fiscal year and comparing it with the fiscal year of the output figures (FY27 cut vs FY26 kits), and finding the Missouri Independent House/Senate net figure. This is a web method. Warehouse-native part: none, since there is no state budget table.
- askamerica's own strength to keep: two-table cross-check of deaths (occurrence basis in `health.cdc_state_drug_overdose_deaths`, residence basis in `health.cdc_state_injury_mortality`).
- A small addition to `fact-check-a-news-article` is warranted: when a claim pairs a funding cut with an output figure, state each one's fiscal year and flag a mismatch.
- askamerica is #1, so the cause class applies only to the minor miss: (b) reachable pattern not used.

Proposed resolution: b — add a fiscal-year alignment check for "output despite a cut" claims to the fact-check-a-news-article recipe.

## Corpus gaps stated

- "The warehouse has no naloxone or state-funding table." Stated reason for grading the $3M cut "unsupported". This matches the orchestrator note (state budget data, not a federal source).
- "Not independently confirmed" for the UMSL FY26 figures (656,975 kits, nearly 1,500 agencies, 46,176 trained): reason given: the Canva report links return an "unsupported browser" page and the UMSL FY25 release returned 403. Graded true as a fair relay only.
- claims.json "why_not" for the $3M cut: "The only passage with the $3 million figure is the STLPR copy of the same reporter's story, which is the article itself, not independent evidence."
- No overall rating: "the engine's scoring found too few checkable claims to rate."
- Second table `health.cdc_state_injury_mortality` "has no 2025 row."
