# Judge — news q1, 2026-12-30

**Question/claim:** Fact-check the Bay Area Brief article "U.S. Coal Power Generation Falls Over 6% in 2026 Despite Federal Efforts to Prop Up Plants" (https://thebayareabrief.com/articles/us-coal-power-generation-falls-over-6-percent-2026-eia-wind-solar-dec-28-2026), claim by claim, with a 0-4 Pinocchio grade.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim. A grep for "askamerica" in the everyman and expert files found nothing, so no unaided arm cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 23 | 18 | 28 |
| Central claim (coal down over 6%) | True for Jan-Oct | True | Mostly true (headline says "2026", 10 months exist) |
| Coal, Jan-Oct 2025 to 2026 | 614.1 to 574.5 TWh, -6.4% | same | same |
| Coal share, Jan-Oct | 16.5% to 15.0% | 16.5% to 15.0% | 16.54% to 15.04% |
| Main data | EIA web tables, December outlook, Lazard, PJM, ERCOT | Warehouse EIA tables, EIA-860M November file, Federal Register, LBNL, Lazard, PJM | EIA API, December outlook, Lazard, ERCOT, MISO board paper, POWER |
| "Plants offline" | No listed coal retirement Jan-Oct; capacity -808 MW | No listed coal retirement Jan-Nov | Capacity 168.0 to 167.2 GW; two units left the list, apparently gas conversions |
| "Another year in retreat" | Misleading | Partially false | False as worded |
| Demand from data centers and factories | Partly supported, no sales data | Partially false; industrial sales +0.4% (Jan-Sep) | Partly supported; industrial sales +0.3% |
| "Energy economists say" | Direction supported, attribution unverifiable | True | Attribution unsupported, direction backed |
| Queue claim | Largely false | Partially false | False for PJM, unsupported for MISO, holds for ERCOT |
| Visual | None (one table) | Report plus 3-panel dashboard | Report plus 6-panel dashboard |

## Verification

- **Central claim.** I read EIA Table 1.1. Coal is 614,066 thousand MWh for Jan-Oct 2025 and 574,526 for Jan-Oct 2026, or -6.4%. Jan-Oct 2024 is 544,431. Calendar 2024 to 2025 is 652,156 to 734,928, or +12.7%. This supports all three arms.
- **Retirements.** EIA Table 6.4 (Jan-Oct 2026) lists no coal unit. This supports everyman and askamerica directly. Expert's "almost none retired" is consistent, and only expert explains the small capacity loss. Its conversion explanation rests on search excerpts, which it says.
- **Cost.** The Lazard file shows existing coal at $34-69, new solar plus storage at $61-156, new combined cycle at $51-129 and existing combined cycle at $32-51 per MWh. All arms quote it correctly. Everyman leaves out existing gas, the cheaper competitor.
- **PJM.** The August 3 release gives 201.5 GW, with gas 99.8, storage 60.0, solar 11.8 and hybrids 7.5. It also says "There is no remaining backlog from prior queues." Expert's 220 GW is the earlier application total from April; everyman and askamerica use the newer accepted total. The conclusion is the same.
- **MISO (from a search summary; I did not open either page).** Modo Energy gives gas 51% of the 78 GW 2026 cycle, as everyman says. S&P Global gives 271 GW active in 2026 with solar still largest at 117 GW. So the solar-led mix is defensible for the whole MISO queue, and everyman's "largely false" is somewhat strong there. No arm found support for "record" in MISO.
- **MISO total, unresolved.** Askamerica has 350 GW active at end-2025 from the warehouse. Expert has 169 GW in November 2025 from a MISO board paper and warns it may exclude later intake. Scopes probably differ. Askamerica already ran the total, so a rerun would not settle it. Open item: compare the MISO active total in `energy.interconnection_queue` with LBNL's published MISO figure and with the board paper's definition.
- **LBNL.** Search results for the 2026 edition say capacity fell in 2025 in every region except ERCOT and SPP. This supports askamerica's point on "record".
- **EconoTimes date.** The page shows Dec 28, 2026, 9:18 PM UTC. Askamerica said the page shows no date and marked the claim down to "mostly true". That is an error. Everyman and expert were right.
- **Unnamed economists.** EconoTimes mentions no economists, no 2027 outlook, no queues and no costs. This supports expert's finding for that source. I could not open Ars Technica.
- **Vintage.** Askamerica's regional queue mix is as of end-2025. It says so, and adds the PJM 2026 cycle, but it did not look up MISO's 2026 cycle. Everyman's fleet age (45 years) is a 2021 figure; the other two computed current ages.
- **Engine rating versus agent.md.** The report states "Two Pinocchios" and agent.md states 2. No mismatch. The report's scores are honesty 73/100 and bias +84/100 for the author. The tally of 8 true, 3 mostly true, 4 partially false, 1 mostly false and 2 unsupported matches `claims.json`.
- No fabricated figure among those checked. I did not check the ERCOT, Goldman, retail sales, California, fleet age or coal capacity figures against their sources.

## Ranking rationale

1. **expert.** It has the widest coverage and the most careful grades. It splits sentences that hold two claims: the shift in utility spending is "mostly true", while the "hundreds of millions" boiler figure is "unsupported". It separates the economists' forecast from the missing attribution. It checks the article's own source list and finds that much of the content is in neither cited article. It measures demand by sector and finds the capacity change. Weak points: several policy items rest on search excerpts, its MISO finding is thin, which it states, and it did not grade the "limits of federal policy" claim.
2. **askamerica.** Its core evidence is as strong as expert's. It has the freshest retirement check (November file), sector sales, current fleet age, California 2026 generation and state capacity additions. It alone grades "limits of federal policy" as unsupported. It loses to expert on calibration. It grades four claims "true" while its own notes say a part was not measured or not sourced: unnamed economists, boiler refurbishment spending, upkeep cost, and competition for clean-power contracts. It also got the EconoTimes date wrong.
3. **everyman.** The verdicts are sound, the most misleading points are well chosen, and it alone found MISO's 2026 cycle. It handles the unnamed economists and the boiler figure better than askamerica. It ranks third because its evidence is thinner: no sales data behind the demand verdict, an old fleet-age figure, more search summaries, no check on the "limits of federal policy" claim, and no chart.

**What would change the ranking.** Second and third are close. If calibration on attribution counted for more than measured evidence, everyman would pass askamerica. If askamerica had graded the four compound claims by their weakest part and checked MISO's 2026 cycle, it would compete for first.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Unnamed experts.** Everyman and expert both split "energy economists say" into the forecast and the attribution. Askamerica graded the whole claim "true" while noting that no economist is named. The existing recipe `fact-check-a-news-article` has a rule for statements attributed to an agency, office or official, and rule 41 for a named source's statistic. My keyword search found no rule for unnamed experts.
- **Claims with an unmeasured part.** Askamerica graded three more claims "true" with a note that a part was not measured. Rule 45 of the same recipe already ends: "When your own limits or context section says the evidence covers less than the claim, the grade above it must already reflect that." The call log shows the recipe was served. The rule was available and not applied. It sits under a heading about headlines and theses, which may be why.
- **Proposed change to `fact-check-a-news-article`:**
  - Rule 45: say plainly that it applies to every claim. A reason that says a part was "not measured" caps the grade at "mostly true".
  - New: for "economists say", "analysts expect" and similar wording with no name, grade the forecast and the attribution apart. Open each source the piece lists and look for the statement. If none carries it, the claim is at most "mostly true" and the inaccuracy says the attribution could not be found.
- **Queue claims.** `energy.interconnection_queue` is a year-end snapshot. Use `q_status='active'` and sum `mw_1` to `mw_3` by `type_1` to `type_3` for each `region`. Then read each named operator's current-year cycle release, for every region the claim names, before grading "dominated by" or "record".
- **Capacity check.** Net change in coal capacity is a useful second test beside a retired-units list, since conversions leave the coal fleet without appearing as retirements. The candidate table is `energy.eia_power_plants` (`technology`, `operating_status`, `nameplate_capacity_mw`, by `report_year`). I did not confirm that it holds a 2026 vintage.
- Cause of not ranking first: (b) reachable pattern not used.

Proposed resolution: b — in `fact-check-a-news-article`, make rule 45's cap explicit for every claim with an unmeasured part, add a rule for unnamed-expert attributions, and check queue claims against each named operator's current-year cycle.

## Corpus gaps stated

None stated as a missing table, and no claim graded "not checkable here". Related limits it gave:

- "Queue composition by region is as of the end of 2025."
- "2026 totals were not measured" (queue totals for PJM and MISO).
- "coal-to-gas conversions were not checked."
- Its table marks claims 3, 6, 7, 9, 11, 14, 15 and 16 as resting mainly on outside sources. The retirement check used EIA's November file from the web, not a warehouse table.
