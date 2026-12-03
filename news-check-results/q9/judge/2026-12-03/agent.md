# Judge — news q9, Tax Foundation "FY 2026 deficit vs CBO baseline: tariff revenue shortfall" (2026-12), 2026-12-03

**Question/claim:** Fact-check the Tax Foundation's comparison of FY2026 actuals to CBO's February 2026 baseline: a deficit of almost $2 trillion, about $140B above projection (6.2% vs 5.8% of GDP); customs duties at 41% of projection after the Supreme Court's IEEPA ruling, with about $126B refunded; spending, revenue and macro line items; CBO's debt path and tariff-update estimates. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim on the engine-dev jar.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| Claims graded | ~10 (from a fetch summary) | 27 (full text) | ~15 |
| Deficit $1.99T, +$140B | supported (snippets) | MTS $1,992.5B; CBO baseline change $139.4B | $2.0T verified; overshoot not checkable |
| Customs 41% of projection | supported (snippets) | $173.2B / $418.4B = 41.4%, monthly path matched | $173B; ratio not checkable |
| $126B refunded | $130-145B in other sources | mostly true (126/165 = 76%) | $130-145B in other sources |
| Debt path 107% (2030), 120% (2036) | not checked | 107.7%, 120.2%, 175.1% (2056) from the warehouse CBO table | 100.6% FY2026 only |
| Medicaid $723B, defense $917B | not checked | unsupported; defense function $965B | not checked |
| Macro (GDP, unemployment, 10-yr) | not checked | checked against FRED in the warehouse | partly (Q3 GDP only) |
| Visual | none | report.html, dashboard.png | agent-dashboard.png, agent-report.html |

## Verification

I read askamerica's raw query results. `econ.mts_outlays_by_function`, `classification_desc='Customs Duties'`, gives the monthly path it quotes (May -0.04, June -25.56, ...). `fiscal.cbo_budget_projections` vintage 2026-02 returns `chg_deficit_net_total` 139.445 and the long-term debt share 175.076 for 2056. The headline figures in its answer trace to those rows.

One miss, checked directly: the warehouse holds `fiscal.usaspending_account_balances`. Account 075-0512 (Grants to States for Medicaid) shows FY2026P12 gross outlays of $739.2B. Askamerica's `search_catalog("Medicaid outlays fiscal year 2026 Treasury", limit 3)` did not surface that table, so it graded the $723B claim unsupported. The account figure is gross, not net, so it would have supported "consistent with" rather than a match; the grade would move from unsupported to mostly true. This was a catalog-navigation miss, not a corpus gap, so no issue was filed.

Claim shape: four claims attributed to CBO or the administration are `fidelity`; the rest are `author_claims`. Split used. Compliant.

## Ranking rationale

1. **askamerica** — worked from the full article text and graded all 27 claims. It reproduced the deficit, the customs ratio and its monthly path, the CBO debt path and the macro figures from warehouse tables (Treasury MTS, CBO's February baseline, FRED). It also caught that defense on a functional basis is $965B, not $917B. Its weak points are the missed Medicaid account and refund and sensitivity figures that rest on search summaries because cbo.gov returned 403.
2. **expert** — confirmed the topline totals and the CBO tariff update, and reconciled the refund figure across four sources. But it was blocked from CBO's PDFs and so left the 41% ratio, the overshoot and the macro averages unchecked. Askamerica checked all three from warehouse copies of the same CBO and Treasury data.
3. **everyman** — worked from a fetch summary and search snippets. Its supported verdicts are right but rest on secondary text.

What would change it: nothing close. Expert would need the CBO baseline it could not fetch.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

One candidate, not acted on. The Medicaid miss is a catalog-navigation issue: a program-level outlay question should reach `fiscal.usaspending_account_balances` by federal account symbol. This is a single instance; no unaided persona demonstrated the pattern, and askamerica won the story. Per the evidence threshold, it is logged here, with no recipe written. BEA investment components are tracked in #1796.
