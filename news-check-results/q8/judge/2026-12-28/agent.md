# Judge — news q8, 2026-12-28

**Question/claim:** Wolf Street, Dec. 23, 2026. Central claim: incomes are outpacing the new inflation wave; income excluding capital gains rose 4.8% over the year in November, 1.0% after PCE inflation.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search for "askamerica" finds nothing in everyman `agent.md`, expert `agent.md` or expert `agent-report.html`.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | BEA release, FRED copies of BEA series, BLS | Warehouse (PI, PCEPI, PCE, saving rate, unemployment; quarterly T20100), FRED, BEA release | BEA flat files and release, BLS, SSA, CMS, FRED |
| Window | Nov 2025 to Nov 2026 | Same, plus 2021-22 and 24-month saving rate | Same, plus 2021-26 monthly |
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio, close to 2 |
| Claims graded | 40 (plus 1 opinion not rated) | 38 (36 author claims, 2 fidelity) | 40 |
| Central claim | True | True | True |
| Rental $2.14T | False ($1.22T) | False ($1.22T) | False ($1.22T) |
| Visual | None | Two-panel board and HTML report | Scorecard and five charts |

## Verification

**Central claim (checked here).** FRED copy of BEA series: PI 26,731.4 (Nov 2025) to 28,017.8 (Nov 2026) = +4.81%. PCEPI 128.045 to 132.847 = +3.75%. Real = +1.02%. Real income excluding transfers (W875RX1) 16,960.6 to 17,120.1 = +0.94%. The BEA release states PCE prices up 3.8% from a year earlier and a saving rate of 4.2%. All three arms' "True" is supported.

**Other figures checked.**
- Rental income (A048RC1): 1,221.7 in Nov 2026. The article says "$2.14 trillion". All three are right that this is false.
- Saving rate: 5.7 (Nov 2024), 4.9 (Nov 2025), 4.2 (Nov 2026). The 2010-2019 average is 6.15 (askamerica) and the 2019 average is 7.31 (everyman). Both match.
- Saving rate history: 815 months, minimum 1.4. About 8.5% of months are below 4.2 (everyman said "about 8%"). Matches.
- Veterans' benefits (W826RC1): the article says $310 billion, up 14.9%. October was 310.1, up 14.85%. November was 313.9, up 14.94%, which is also $310B at two figures. Both months fit. Expert's statement that $310B "is October's value" is an inference, not an established error. Everyman and askamerica grade the claim True, which is defensible.
- BLS Real Earnings, November 2026 (fetched here): real average hourly earnings -0.7% and weekly -0.4% over 12 months; production and nonsupervisory -0.2% and -0.3%. Everyman and expert match.
- Expert `agent-report.html` carries no decimal figure that is absent from its `agent.md`.
- First wave: W875RX1 year over year was negative May to November 2022 (September -0.01), low -1.10 in June. Everyman's and askamerica's wording matches.
- Money funds (MMMFFAQ027S): 8.385T in Q3 2026, 8.441T in Q2, 7.774T a year before. Everyman's +7.9% and the "fell in Q3" statement by askamerica and expert are both correct.

**Article definition error.** The text says "Disposable income = income from all sources tallied above (except capital gains), minus taxes." The listed sources are before the social insurance contribution deduction. Expert and askamerica catch this. Everyman does not.

**Smaller defects by arm.**
- everyman grades the 9.2% interest share True; 2,562.6 / 28,017.8 = 9.15%, which rounds to 9.1%. It also grades "continued to plunge" without noting that unemployment benefits were flat since September.
- askamerica: `claims.json` gives the rental claim a `warehouse_value` of "$1.20T (2026Q3)", a quarterly figure against a monthly claim. `agent.md` and the reason text use the monthly 1.222T, so the verdict is unaffected. The claim on "never a month since 1960" has `warehouse_value` "Minimum 1.4% since 1967", which does not reach back to 1960 (open item below).
- askamerica: the report flags "Citejacking: #30" and a bias score of +36 ("somewhat biased"). `agent.md` does not explain either. The title repeats "somewhat biased" without support in the findings.
- expert: "$2.14T equals nonfarm proprietors' income ($2,139.5B)" (labelled a guess) and the 79% imputed rent share were not checked here. It gives the card loan window as "Dec 2025-Dec 2026" with the month of December 2026 not complete.

**Engine rating versus stated grade (askamerica).** `report.html` shows "Rating: 1 Pinocchio"; `agent.md` states 1. No mismatch. The report's "36 claims graded" matches 38 entries in `claims.json` less 2 fidelity entries.

**Not checkable.** No arm graded a factual claim "not checkable here". No arm graded the central claim without evidence.

**Open items for the orchestrator.**
1. Run `SELECT MIN("date") FROM econ.fred_indicators WHERE series='PSAVERT'`. FRED's series starts in January 1959. If the warehouse starts in 1967, that is a history gap and askamerica's "since 1960" rests on the FRED fetch, not the warehouse.

## Ranking rationale

1. **expert.** Widest coverage. It has the disposable income error, the interest share slip, the flat unemployment benefits, the saving fall, real wages +0.2%, BLS real hourly earnings -0.7%, and the imputed items in "income". The visual is the most informative.
2. **askamerica.** It catches the disposable income error, the interest share slip, the flat unemployment benefits and the Q3 fall in money funds, all checked against the article's own text or linked post. It states the saving fall and weak real wages clearly. It misses the BLS per-hour earnings fall and the imputed-income caveat.
3. **everyman.** Correct central verdict, clear write-up, and useful context (BLS real earnings -0.7%, imputed income). It grades the 9.2% share True, omits the disposable income definition, and passes "continued to plunge" without noting the flat recent months.

The gap between second and third is narrow. Everyman's BLS and imputation points are stronger on framing; askamerica is ahead on errors in the article itself.

**What would change the ranking.** Everyman would pass askamerica if it had caught the disposable income formula. Askamerica would draw level with expert with the per-hour pay check and the imputed-income caveat, with no new errors.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Patterns worth teaching, found by the unaided arms and not reached by askamerica:

1. **Aggregate income is not pay per worker.** When a piece says incomes beat inflation using national totals, also test real average hourly and weekly earnings. `nominal-pay-growth-needs-inflation-beside-it` covers the deflator but does not ask for a per-worker measure, and this piece used an already-deflated total. Broaden it: query average hourly and weekly earnings in `econ.fred_indicators` (for example CES0500000003; confirm the series is loaded), deflate with CPIAUCSL year over year, and report total wages and per-hour pay side by side.
2. **National income includes non-cash items.** When a piece treats personal income as money households receive, note employer contributions, payments to providers and imputed rent and interest. Method: take the imputation lines from `econ.national_accounts` if the table is loaded (not confirmed here); otherwise cite the BEA handbook.

Askamerica is not #1. Cause: (b). The monthly component series are absent from the warehouse, but askamerica read them from FRED and lost no figure because of it. It filed a sourcing report for monthly Table 2.6. The missed items are checks it could have run.

Proposed resolution: b — broaden `nominal-pay-growth-needs-inflation-beside-it` to test per-hour and weekly real earnings beside aggregate income.

## Corpus gaps stated

- "the monthly components are not loaded in AskAmerica, so they were read from FRED's copies of the BEA series, alongside BEA's November release. A data request was sent; new series typically take 24-48 hours."
- "The warehouse holds the components only quarterly (econ.national_accounts, table T20100)."
- "The warehouse enrollment series ends in 2024, so the recent rate is inferred from it." (Medicare enrollment, `claims.json`)
- Filed issue (`calls.jsonl`): "Monthly BEA NIPA Table 2.6 (personal income by component) not loaded".
- "BEA's notes that Medicare and Medicaid are paid to providers and that veterans' benefits fall in both categories (no defining document was read)." This is a limit on what was graded, not a warehouse table gap.
