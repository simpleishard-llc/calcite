# Judge — news q7 cub-illinois-gas-utility-prices-down-vs-dec-2025, 2026-12-07

**Question/claim:** December 2026 gas supply prices were lower than December 2025 at all nine major Illinois utilities, from about -4% (Illinois Gas) to about -38% (MidAmerican); Nicor 28.00 cents/therm, down about 28% (Citizens Utility Board).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). Grep of the everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Nicor rates page, CUB posts (Dec 2025, Aug 2026), Sun-Times search snippet | CUB Dec 2025, Nov 2026 and July 2026 posts, CUB supply-charge history page, DCEO page; one warehouse query (FRED DHHNGSP, empty) | CUB Dec 2026 and Dec 2025 posts, nicorgas.com |
| Vintage/window | Dec 2025 vs Dec 2026 (Nicor only) | Dec 2025, Nov 2026, Dec 2026, plus implied Dec 2024 | Dec 2025 vs Dec 2026 for 3 utilities |
| Headline figures | Nicor 39 to 28 cents (-28%); Nov 31 cents | All nine YoY recomputed, -3.8% to -38.3%; all nine MoM match; Nicor Dec 2024 $0.25 vs $0.28 | Nicor 39.00 to 28.00 (-28.2%); Peoples 40.63 to 36.82 (-9.4%); North Shore 51.53 to 42.48 (-17.6%) |
| Pinocchio grade | 1 (low confidence) | 1 (borderline 0) | 0 |
| Claims graded | 7 listed; 2 verified, rest not checkable or not checked | 7 in claims.json, all graded (6 true, 1 mostly true) | about 5 listed; 3 confirmed, rest not checkable |
| Central claim verdict | Not checkable for 8 of 9 utilities; Nicor verified | True (all nine lower) | Confirmed for 3 of 9; others not checkable |
| Visual | none | report.html with claim table | agent-report.html and dashboard png |

## Verification

- I fetched the CUB article. It states: Ameren 34.82 (-21% YoY, -17% MoM), Consumers 39.16 (-20%, +47%), Illinois Gas 47.36 (-4%, -7%), Liberty 32.13 (-21%, -37%), MidAmerican 41.53 (-38%, -10%), Mt. Carmel 48.68 (-27%, -36%), Nicor 28.00 (-28%, -10%), North Shore 42.48 (-18%, +8%), Peoples 36.82 (-9%, +5%). This matches the central claim as given.
- The article is the publisher's own table. The central claim is "CUB reports all nine are lower". The primary agency (ICC or utility tariff) was not reachable by me either, so the independent check is CUB's own prior posts. That supports askamerica's "true" and the others' partial confirmation.
- askamerica's recomputations (Illinois Gas 47.36/49.23 = -3.8%, MidAmerican 41.53/67.31 = -38.3%, Nicor -28.2%, Peoples -9.4%, North Shore -17.6%) agree with the expert's three recomputed values, and with the article's rounded figures. Mt. Carmel computes to -26.5%, which rounds to -27% (article) versus -26.5%: within rounding.
- Everyman: Nicor 39 cents Dec 2025 and 28 cents Dec 2026 agree with expert and askamerica. Everyman says nicorgas.com lists Dec 2026; expert says the Nicor site lists only through Aug 2026. This conflict is unresolved (open item: orchestrator may check the live page). It does not change the ranking, since both land on the same Nicor numbers.
- askamerica claims.json versus report.html: report rating "1 Pinocchio (borderline 0)" and agent.md "1 Pinocchio (borderline 0)". No mismatch. The report lists claim 1 true (central), claims 2 to 6 true, claim 7 mostly true (causal, overreach).
- Penalties: everyman graded 1 Pinocchio while verifying only Nicor, so the grade is only weakly grounded (it did flag low confidence). Expert graded 0 yet listed base-effect and delivery-rate misleading risks; its 0 sits oddly beside those and it left the month-over-month claims unchecked even though CUB's Nov 2026 post was reachable (askamerica reached it). Everyman missed the high-base effect. Everyman and expert both skipped the supply-charge history page that askamerica used.
- Vintage: no stale vintages. No wrong-table picks (askamerica used no warehouse table for the verdict).

## Ranking rationale

1. askamerica: graded every claim, checked the central claim for all nine utilities and all month-over-month changes, and found the base effect (Dec 2025 was 3% to 63% above Dec 2024; Nicor and Peoples remain above Dec 2024) using CUB's history page. It states the limit plainly: CUB checked against CUB, not independent.
2. expert: correct recomputation for three utilities, found the base effect (Nicor +56% in Dec 2025) and the supply-versus-total-bill point, and marked the rest "not checkable" fairly. Coverage is narrower, and the 0 grade is less well calibrated.
3. everyman: verified Nicor only, no base-effect finding for Dec 2024, grade 1 with low confidence. It did raise the supply-only point and the Nicor delivery rate case.

What would change the ranking: if the ICC or utility tariffs show a Dec 2026 figure differing from CUB's table, the "true" verdicts would be wrong for askamerica, and expert's caution would look better. If Nicor's page does not list Dec 2026, everyman's "verified" for claim 1 is unsupported.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Orchestrator fact: the warehouse has energy.eia_natural_gas_sector_prices (monthly state prices including Illinois citygate and residential, series like N3010IL3). askamerica's catalog search did not return it, and it queried only FRED DHHNGSP (empty).
- Would it change a verdict? No. The claims concern utility-level PGA supply rates in cents per therm; an EIA state citygate series is a statewide average and cannot confirm Nicor 28.00 or MidAmerican 41.53. The EIA monthly series also lags about two months, so a Dec 2026 point is unlikely to exist. It would not turn any "true" into anything else.
- Would it change the base-effect context? Mildly. An Illinois citygate or residential series for Dec 2024, Dec 2025 and the latest month would give an independent (non-CUB) check that Dec 2025 was a high base statewide, which askamerica derived only from CUB's own posts. That strengthens the "framing" finding but does not alter the grade. Whether Dec 2025 data exists in that table is an open item for a live query.
- Existing recipes: grep of recipes.json for natural gas, citygate, utility and baseline found nothing specific to retail gas rate claims. The closest is `disclose-modeling-assumptions-and-baseline-vintage-behind-headline-risk-figures`, about baseline vintage, which fits the base-effect idea only loosely.
- A broadened recipe is warranted: for retail energy price claims, run `search_catalog` for EIA natural gas price tables and query energy.eia_natural_gas_sector_prices (Illinois citygate/residential, N3010IL3-style series) as an independent statewide trend and base-year check, and state that it cannot confirm utility-level PGA rates. Also add catalog keywords ("citygate", "natural gas retail price by state") so the table appears for PGA-style searches.
- askamerica is #1 here, so no ranking-cause classification is needed beyond the catalog discoverability gap above.

Proposed resolution: b — broaden a recipe (and table comment keywords) so retail gas price claims use energy.eia_natural_gas_sector_prices for an independent state-level base-effect check.

## Corpus gaps stated

- "No warehouse table carries Illinois PGA rates (energy.eia_utility_annual is EIA-861 only; the Henry Hub query returned no rows)." Reason: utility-level PGA rates not found in the warehouse; the catalog search did not surface energy.eia_natural_gas_sector_prices, which exists (statewide citygate/residential, not utility-level PGA).
- "ICC filings were not found. Verification rests on CUB's own earlier posts and pages, which proves consistency, not independence." Reason: no primary regulator filing reachable.
- "The pass-through ('no markup') statement ... I did not read the statute." Reason: statute text not opened.
