# Judge — news q7, Fortune (The Conversation reprint) "electricity rates up 43%... data center discounts", 2026-12-15

**Question/claim:** Fact-check the Fortune piece (Rob Frieden): "U.S. electricity rates have increased 43% since 2020 — and secret discounts for data centers mean your bill is subsidizing them."

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design. Grep for "askamerica" in the everyman and expert answers (and expert agent-report.html) returned 0 hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | EIA explainer and STEO via search; no BLS pull | Warehouse: EIA monthly prices, BLS CPI-U all items (econ.inflation_metrics), EIA generation, Henry Hub; web for Goldman, Harvard, E3 | EIA API v2, EPA table 2.4, BLS API (CUUR0000SA0 and CUUR0000SEHF01), LBNL, Goldman relay |
| Window | EIA 2020 to 2025 annual | Jan-Sep 2020 vs 2026, Sep to Sep | Nov 2020 to Nov 2026, Jan-Sep 2024 vs 2026 |
| Central claim (43%) | QUESTIONABLE; about +30%, "not reproduced" | "Partially false"; EIA residential +38.9%, all sectors +35.5%; headline overstates by 4 to 7 points | Matches BLS CPI electricity +43.1%, not EIA average residential +38.8% |
| Other headline figures | 10.9% plausible; 3.7% CPI "likely wrong", not confirmed | 10.9% mostly true; 3.7% is one-year CPI; Goldman 95 GW is capacity not demand; flat charge is 11.4% not 11.1% | Same CPI, Goldman and 11.4% catches; kWh vs kilowatts; residential vs business rate error; Asian gas +51% to +80% |
| Pinocchio grade | 2 | 2 | 2 |
| Claims graded | 12 (7 marked not checked) | 15 (1 unsupported) | about 10 findings (1 not checkable) |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim, checked myself. BLS data.bls.gov series CUUR0000SEHF01 (CPI-U electricity, US city average, NSA): Nov 2020 = 213.787, Nov 2026 = 305.957. 305.957 / 213.787 = 1.4311, so +43.1%. This supports expert exactly. The article's 43% is a BLS CPI electricity figure. It is not an EIA average-price figure.
- askamerica's central verdict ("partially false", 43% overstates EIA by 4 to 7 points) is wrong in framing. Its own EIA number (+38.9%) is right for that series, and the warehouse has no CPI electricity index (orchestrator fact, govdata-ops #2146), so it compared the wrong series and graded the claim down. It did flag that the linked EIA page has no 43% figure, which is true, but it never tested the CPI electricity index.
- everyman's central verdict ("QUESTIONABLE, about +30%, not reproduced") is also wrong in framing. Its +30% used 2020 to 2025 only, and it stopped there. It said "43% would need ... a different series", which is the right hint but was not pursued.
- 3.7% CPI: askamerica and expert both find all-items CPI +3.7% is a one-year change (Sep 2025 to Sep 2026 for askamerica; Dec 2025 to Nov 2026 for expert) set against a two-year price change. Consistent. everyman only guessed this.
- 10.9%: askamerica residential Jan-Sep +11.1%, all sectors +10.9%. Expert residential Jan-Sep 16.43 to 18.22 = +10.9%. The two arms differ by series, and the difference (residential vs all sectors) is small. Neither is checkable by me here.
- Goldman: askamerica and expert both say 95 GW is end-2027 capacity and 2027 demand is 66 GW. everyman marked it not checked.
- Flat charge: 9.00 / 8.08 = 1.1139, +11.4%, not 11.1%. askamerica and expert catch it. everyman called the 11.1% "arithmetic correct", which is wrong.
- Generation mix and kWh vs kilowatts: askamerica and expert catch the unit slip. Expert adds that 4.43 trillion is all US generation, not utility-only (2.30 trillion).
- Expert's "residential rates not below business rates" claim and Asian gas range (+51% to +80%) are from its own pulls; I did not re-check them. askamerica did not verify the Asian doubling (IEEFA 403).
- Open item for the orchestrator: askamerica's warehouse figures (EIA residential 13.14 to 18.24 c/kWh, CPI 324.8 to 336.94 for Sep 2025 to Sep 2026) need a live query to confirm. Not needed for ranking.
- Engine rating vs agent.md: report.html says "Rating: 2 Pinocchios" and its summary line reads "very biased and partly false". agent.md says 2 Pinocchios. No mismatch. claims.json has 15 claims (1 central: partially false; 1 unsupported).

## Ranking rationale

1. expert. Pulled the BLS CPI electricity index and found the exact source of the 43% (+43.1%). Correct central verdict: the number is real but unsourced and uses a different series than the EIA price page the article links. Caught Goldman, the 11.4% slip, the unit slip, the one-year CPI mismatch, and the omitted counter-evidence (LBNL). Flagged what it could not check.
2. askamerica. Widest claim coverage (15) with SQL logged, and caught the same secondary errors as expert. Honest about 403s. Central verdict is wrong in framing: it graded the 43% as overstated because the warehouse lacks the CPI electricity index and it did not say that gap affected the verdict. It did not state that a different index might explain 43%.
3. everyman. Seven of twelve claims "not checked", central number not reproduced, wrong on the flat-charge arithmetic, and the CPI call was a guess. Calibrated hedging is to its credit but evidence is thin.

What would change the ranking: if the warehouse carried CUUR0000SEHF01, askamerica would likely have matched expert and could rank first on coverage. If expert's residential vs business claim or Asian gas range proved wrong, its lead narrows but not enough to fall below askamerica on the central claim.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- everyman: nothing worth teaching.
- expert: pulled the BLS CPI electricity series and matched it to the claim's 43%. Pattern: when a claim's percentage does not match the obvious source series, test the sibling series (here CPI component vs average price) before grading. The existing recipe `fact-check-a-news-article` covers the overall method; grep of recipes.json shows no mention of SEHF01 or CPI component series.
- askamerica did not state that its comparison series was a substitute and that a CPI electricity series might explain 43%. It had no such series (orchestrator: #2146).
- Cause: the warehouse lacks the CPI electricity index (econ.inflation_metrics has no CUUR0000SEHF01). A recipe tweak (say "if the claim's number does not match your series, name the missing series and grade 'not checkable' rather than 'partially false'") would help too, but the root cause is the data.

Proposed resolution: a — add CUUR0000SEHF01 (CPI-U electricity) to econ.inflation_metrics (govdata-ops #2146).

## Corpus gaps stated

- "The warehouse holds no customer-class tariff data." Reason: used for the "residential customers subsidizing large users" claim (graded partially false from Harvard, E3 and the Warren report).
- "The BLS page returned 403, so CPI comes from the warehouse BLS series" (all-items CPI, not an electricity index; the electricity index is absent).
- "Utilities have maxed out production capacity": unsupported. Reason: CRS R49326 returned 403 and the PJM sources show shortages in PJM only (a fetch failure, not a warehouse gap).
- "The Asian doubling was not verified (IEEFA page 403)" (fetch failure).
- Header line: "1 claim could not be confirmed" (the maxed-out-capacity claim).
