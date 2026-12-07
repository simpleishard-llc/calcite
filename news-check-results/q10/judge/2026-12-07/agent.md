# Judge — news q10 capitalpress-cobank-beef-imports-20-percent-supply, 2026-12-07

**Question/claim:** Capital Press (Dec 4, 2026): imports will supply 20% of the 2026 beef supply, up from 17% in 2025; October BLS ground beef and sirloin prices were almost identical to January; 53% of pasture and rangeland was poor to very poor in September (CoBank's Abbi Groves).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). A grep for "askamerica" in the everyman and expert answers returned 0 hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (FRED/USAFacts, Federal Register); no primary tables opened | Warehouse: econ.average_prices, ag.nass_crop_progress. Web: White House proclamation, NDSU WASDE table, syndicated CoBank copy | FRED/BLS, ERS LDP-M-389, NASS prog3726/3826 and catl0726, CBP status, CoBank coverage |
| Vintage | Jan and Jul 2026 prices; no Oct | Oct 2026 prices; Sep 2026 pasture weekly | Oct 2026 prices; Sep pasture; Jul 2026 cattle report |
| Headline figures | Ground beef Jan $6.75, Jul $6.89; "not checkable" on 20/17%, 19%, 53% | Ground beef $6.752 to $6.755; sirloin $13.837 to $13.848; pasture US 53/51/53/51; imports 19.7% (WASDE) | Same prices; imports 6.436B lb, +19%; heifers +2.7%; quota 37% Sep, 31% Oct; pasture 53% Sep 6 |
| Pinocchio grade | 1 (provisional) | 1 | 1 |
| Claims graded | 10 (about 5 left unchecked) | 11 (9 graded, 2 unsupported) | 13 |
| Central-claim verdict | Supported via secondary CoBank coverage; the three stated numbers unverified | True (CoBank via syndicated copy); price and pasture numbers confirmed from warehouse | Price and pasture claims verified; imports +19% verified; 17% not rechecked |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

- BLS prices: askamerica and expert match exactly (6.752/6.755 and 13.837/13.848 vs 13.848). Everyman did not reach October. Askamerica adds that the all-uncooked ground beef series rose 2.9%, a useful caveat.
- Pasture: askamerica US 53% (Sep 6) and state values TX 60/58/60/59, OK 69/64/67/65, NE 62/59/57/43. Expert's state values for Sep 13 and 20 (TX 58/60, OK 64/67, NE 59/57) match askamerica's rows for those weeks. Both conclude only Oklahoma is clearly over 60%. Everyman did not check.
- Central claim (imports 20%, up from 17%): askamerica found 19.7% from NDSU's WASDE table (31,784M total, 6,262M imports). Expert computed 6.436/31.8 = 20.2% from ERS LDP-M-389. The two figures differ by vintage (Sep WASDE vs Nov ERS outlook). Both support "about 20%". Neither located the 17% for 2025. I tried to fetch the ERS PDF; it was unreadable binary, so I could not confirm the 6.436B / +19% figure myself. Open item for the orchestrator or a human: confirm LDP-M-389 shows imports +19% and the Jul 2026 NASS Cattle report (catl0726) shows replacement heifers +2.7%.
- Askamerica graded "USDA projects imports up 19%" and "July heifer-retention uptick" as unsupported. Expert reports both as verified from ERS LDP-M-389 and NASS catl0726 (named release files). Askamerica's own claims.json says it did not reach the ERS or WASDE originals, so "unsupported" here means "not found", which the report labels as an evidence gap. Per the grading scale, "unsupported" reads as stated-without-evidence, so two likely-true claims were marked down, and one of them (July heifer) is tagged central in claims.json.
- Everyman graded no claim false and left the 20%, 19%, 53% and heifer claims unverified, though 53% and the prices were reachable.
- askamerica claims.json vs report.html: the engine summary says "Rating: 1 Pinocchio" and agent.md says "1 Pinocchio". No mismatch.

## Ranking rationale

1. expert: verified the most claims against primary tables (BLS, ERS, NASS, CBP), including the two claims askamerica could not support. It was honest about not checking quotes, carcass weights and the 17% base. Its one gap is that the Sep 6 state pasture figures were not retrieved.
2. askamerica: correct central verdict, exact warehouse numbers for prices and pasture, good misleading-framing analysis (22% prior rise, 2.9% broad series, quota-fill base). It lost ground by marking two claims unsupported that a primary release supports, and by not reaching ERS or the July NASS release.
3. everyman: correct tone and grade but most numeric claims were left unchecked and primary tables were never opened.

What would change the ranking: if LDP-M-389 does not show +19% or catl0726 does not show the heifer uptick, expert's "verified" would be overstated and askamerica would move to first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: fact-check-a-news-article was served and used. It covered the workflow.
- Warehouse reach: ag schema has nass_livestock_inventory (annual, per its comment; cattle by class, and the table notes monthly on-feed rows) and nass_crop_progress. There is no ERS livestock/meat outlook or supply-and-use table in the ag schema (tables listed: nass_*, ers_farm_income*, ers_commodity_costs_returns, fas_export_sales, agricultural_imports, etc.). So the imports +19% and 20%/17% share claims are reachable only from the web (ERS LDP-M-389 / WASDE), unless agricultural_imports gives actual past beef import volume, which would not cover a forecast.
- The July heifer-retention claim may be reachable: the July Cattle report is a NASS product. Askamerica's query (seq 8, 11) returned the Jan 1 series and its own result says replacement heifers +1% (Jan 2026). Whether nass_livestock_inventory carries July 2026 reference periods was not tested (it filtered year 2025 and 1960). A query on reference_period_desc = 'FIRST OF JUL' for 2026, class heifers for beef cow replacement, would settle it. I cannot run it; open item for the orchestrator.
- Classification: split. The imports forecast is (a) a data gap (no ERS meat outlook / WASDE livestock table); the July heifer claim is possibly (b) if the July report is loaded.

Proposed resolution: a — add an ERS Livestock, Dairy and Poultry Outlook / WASDE beef supply-and-use table to the ag schema; separately check whether the July NASS cattle report is loaded in nass_livestock_inventory.

## Corpus gaps stated

- Claim 8 (ERS supply 31.8B lb, imports 20%, up from 17%): "The 17% for 2025 was not found." and sourcing note "Not reached: USDA ERS and WASDE originals" (read via NDSU's table, not the warehouse).
- Claim 9: "ag.nass_livestock_inventory starts in 1994 (a 1960 query returned nothing), so pre-1994 history cannot be tested in the warehouse."
- Claim 10 (July heifer uptick): Unsupported — "No July report was found, and the CoBank text read says rebuilding has not begun." CoBank original and Beef Magazine returned 403.
- Claim 11 (imports up 19%): Unsupported — "The Sept WASDE table gives 2026 imports but no 2025 base. No source states +19%."
- Claim 7: "CBP primary reports were not read."
- Warehouse tables used: only econ.average_prices and ag.nass_crop_progress; no warehouse table for imports forecast, quota fill or CoBank content.

## Orchestrator follow-up (after judging)

The schema shows `ag.nass_livestock_inventory` observed coverage 1994-2025: no 2026 rows are loaded, so neither the January nor the July 2026 cattle report was reachable in the warehouse (the 2026 ag refresh is pending under govdata-ops #1678). The ag schema has no ERS red meat supply-and-use or WASDE table. Both unsupported grades therefore trace to data, not to a missed query. Resolution (a): filed govdata-ops #2014. The ranking stands.
