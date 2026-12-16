# Judge — news q3 fortune-penn-wharton-social-security-trust-fund-2033, 2026-12-16

**Question/claim:** Fortune (Dec 16, 2026): Penn Wharton now projects the combined Social Security trust funds run dry in August 2033, 18 months sooner than its June outlook.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. A grep of the everyman and expert answers (and expert agent-report.html) for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only. PWBM Dec page not found; CBO 403 | PWBM Dec page, Census release, CRS IF13256, warehouse (econ.social_security_trustees_projections, health.ssa_oasdi_county, census.pep_components_of_change) | PWBM Dec page, June page, Trustees via snippets, CRFB |
| Vintage | PWBM June, Trustees 2026, CBO Feb 2026 | PWBM Dec 10, 2026, Trustees 2026 | PWBM Dec 10, 2026, Trustees 2026 |
| Pinocchio grade | 1, "provisional" | 1 (engine rating also 1) | 1 |
| Claims graded | 14 | 15 in claims.json | about 12 bullets |
| Central verdict | "Consistent, primary page not found" | True, PWBM estimate correctly attributed | Verified, high confidence |
| Findings beyond the headline | 78% payable called misleading (wrong, see below); 6.30% and 22.1 years left unverified | 49% vs 60% basis mismatch; 71M includes SSI; unsupported Smetters quote | 78% is PWBM's own figure; 22.1 years is a 2035-2099 average; NRA 1983 imprecise |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked against PWBM's December page (WebFetch): combined OASDI depletion August 2033 versus February 2035 in June, which is 18 months. Shortfall 6.30% versus 4.65% June; Trustees 4.42%, CBO 4.57%. Share payable after depletion: "78% of scheduled program costs in December, versus 86% in June". The page footnote says the 2100 shares are not comparable: 49% December is a share of scheduled costs, 60% June is a share of scheduled benefits; on a benefits-paid-in-full basis income covers 52%.

- Central verdict: all three agree with the primary page. everyman reached it only by inference from June (Feb 2035 minus 18 months); it never found the December page.
- 49% vs 60% mismatch: only askamerica caught it, and the page footnote confirms it. Its claims.json grade "partially false" is supported.
- 78%: askamerica graded "mostly true" with a nuance (PWBM's measure is continuing income against costs; Trustees 83%). Expert said it matches PWBM December. Both fit the page. everyman graded it "misleading as worded" by treating it as the Trustees' OASI-only figure. The page shows 78% is PWBM's own combined-fund figure, so everyman's call is wrong.
- everyman marked 6.30%, wage growth, immigration, COLA, and the 22.1-year life figure "not checkable" or unverified. The December page has them, so these were reachable.
- askamerica listed life expectancy 22.1/19.5 and 23.9/22.7 as matching. I did not re-fetch those. The page was fetched with a summary only, so I cannot confirm the 19.5 baseline. Expert's note that the 22.1 is a 2035-2099 average was not checked by me either.
- Smetters "turned out to be right": askamerica and expert both note PWBM's June date (Feb 2035) was later than the Trustees' (Q3 2034). Consistent with the page.
- askamerica engine rating (report.html): 1 Pinocchio. agent.md: 1 Pinocchio. No mismatch. The report summary matches claims.json (two flaws named).
- Open item for the orchestrator: askamerica's SQL figures (Trustees -4.42, depletion_year 2034, payable 83 and 65, OASDI beneficiaries 68.8M, 2025 population 341,784,857) are warehouse values I cannot query. The 4.42 and 2034 values match the public Trustees report and CRS.
- Minor: askamerica's agent.md names the article "Social Security shortfall: America's long-lived grandmothers help spur one-fifth cut by 2033", while the other two use the "run dry in August 2033, 18 months sooner" headline. The item label points to the same URL. This may be a different headline variant. I did not resolve it.

## Ranking rationale

1. askamerica. Correct central verdict on the primary page. Widest claim coverage (15 claims, with grades that include a defensible "unsupported" and "not checkable" use). It is the only arm that found the 49% vs 60% base mismatch, a real error confirmed by the PWBM footnote. It used warehouse tables for Trustees values and beneficiary counts. Its "not checkable" calls are narrow (Smetters's private interview figures, the interactive tool that loaded empty).
2. expert. Reached the PWBM December page and verified the headline, 6.30%, wage, immigration and Census figures with correct confidence labels. Good caveats on 78% and the 22.1-year figure. It missed the 49% vs 60% mismatch and graded fewer claims. It relied on search snippets for Trustees and CBO.
3. everyman. Right overall grade, but it never found the December page. It graded the central claim from the June page by arithmetic, marked many reachable claims "not checkable", and got the 78% call wrong. Its grade was labelled provisional, which was honest.

What would change the ranking: if the live warehouse check showed askamerica's beneficiary or Trustees values wrong, it would still lead on the PWBM-footnote finding. If the 49% vs 60% footnote were read as not material, askamerica and expert would be close, with askamerica ahead on coverage.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- everyman: nothing worth teaching. Its 78% reading is a pattern to avoid: assigning a figure to the wrong source without opening the cited page.
- expert: its caveat that 22.1 years is a 2035-2099 average rather than a current 65-year-old's value is a useful check. askamerica did not make it. This is a nuance, not a recipe.
- askamerica did well: it read the footnote on a cited page and compared bases. No new warehouse method needed. The recipes.json grep for "social security" returned no matching text lines in this check (grep -o on keyword printed nothing); the file has 41 lines matching news, fact-check or claim terms, so a news fact-check recipe likely exists. I did not read the ids.
- askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica ranked first; no actionable cause.

## Corpus gaps stated

- "Not checkable: Smetters's private interview figures (60/20/10 split, 74.6%)." Reason: private interview figures, no source.
- claims.json grade "not checkable here" for "longer lives ~60%" and "74.6% of revenue needed to cover scheduled-law benefits".
- "The PWBM interactive loaded empty" (4.46 of 6.30 points, graded unsupported; arithmetic 70.8% holds).
- "ssa.gov returned 403, so Trustees figures come from CRS and the warehouse." This is a fetch limit, not a warehouse gap.
- "the warehouse carries only the Trustees' projections, not PWBM's" (claims.json, central claim). The PWBM figure rests on the PWBM page.
