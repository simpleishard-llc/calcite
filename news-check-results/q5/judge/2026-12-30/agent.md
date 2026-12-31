# Judge — news q5, 2026-12-30

**Question/claim:** Fact-check "Editorial: Jobs report brings troubling numbers for Connecticut" (Yahoo Finance, Dec. 27, 2026), https://finance.yahoo.com/economy/articles/editorial-jobs-report-brings-troubling-111900640.html. Central claim: Connecticut's jobless rate is "highest-in-the-nation" at 5.1%, up from 4.3%, alongside a falling labor force and population.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim. Neither unaided arm mentions askamerica or cites askamerica.ai, so nothing is discounted.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 33 rows | 27 claims | About 35, in 7 steps |
| Central claim | Needs qualification: top state, D.C. is 5.2% | Mostly true: same reason | True for the 50 states, false with D.C. |
| Data used | FRED, BLS, Census file, MERIC, press | Warehouse BLS, BEA price levels, CBP, permits; Census, BEA and BLS releases on the web | BLS API, CT DOL PDF, Census file, BEA files, permit files |
| Vintage | Nov 2026; Census 2026; price index Q3 2026 | Nov 2026; Census 2026; price levels 2025 | Nov 2026; Census 2026; price levels 2025 |
| Labor force, employed | -32,656; -46,130 | -32,656; -46,130 | -32,656; -46,130 |
| 9,085 "moved out" | Net, not gross; called a misquote | Net, not gross; quote matches the first version | Net, not gross; quote matches the first version |
| Immigration argument | Not established; notes the national drop | Unsupported; state correlations +0.49 and +0.33 | Not supported; national drop measured; r = 0.52 and 0.37 |
| Best unique finding | About 88,500 gross departures in 2024 | Employer records (QCEW) show 0.1% growth, against 0.5% for the US | US net international migration also collapsed; labor force up 22,264 since August |
| Visual | None | Five-panel dashboard and report | Eight tiles and six panels |

## Verification

**Central claim, checked at source.** The BLS November 2026 release (Dec. 18) says: "The District of Columbia had the highest unemployment rate, 5.2 percent, followed by Connecticut, 5.1 percent." It lists Connecticut at +0.8 point over the year. All three verdicts agree with this.

**Population.** I pulled the Census file. Connecticut: 3,691,959 to 3,686,500, or -5,459, the eighth-largest numeric drop. Net domestic migration is -9,085. Net international migration went from 18,073 to 1,313. All three arms match. The US figure went from 1,256,385 to -28,344, as expert says.

**The 9,085 quote.** The live CT Mirror page says "lost an estimated net of 9,085 residents to other states." askamerica and expert each report an early copy with the editorial's wording. My own fetch of the archived copy returned nothing, so I rely on those two separate finds. everyman calls the line "misquoted", which is probably wrong about the editorial. It does say it could not see the original version.

**GDP.** I recomputed Q3 from BEA's state file: Connecticut 5.31% annualized, ninth among states, US 4.25%, New England 4.1%, Massachusetts 3.88%. expert's figures match exactly. askamerica's 5.3%, ninth, and "annualized" note are right. everyman took the rank from a press report and said so.

**Cost of living.** BEA 2025 price levels: Connecticut 104.062 (10th), Alaska 104.044 (11th). askamerica and expert are right. Only expert says the two are close to tied. everyman used a different index and also got 10th.

**Job growth cross-check.** The BLS Connecticut release confirms QCEW growth of 0.1% to June 2026, with 0.5% for the US. The BLS preliminary benchmark is -5.1 thousand (-0.3%) for March 2026. askamerica quotes both correctly ("5,100" against BLS "-5.1" thousand). The 5,100 figure is not in its call-log arguments, but the log shows it fetched that BLS page.

**Permits: an askamerica weakness.** askamerica reports 7,009 units in 2025, up from 6,499. Those match the Census December year-to-date files, which are preliminary. The final annual files show 7,273 and 5,926. So growth was 22.7%, not about 8%. Its `claims.json` lists the 7,273 and 5,926 figures, but the answer does not mention or explain the gap. everyman and expert use 7,273. expert also reports January-November 2026 at 5,278, down from 6,287. I confirmed both. That fall supports the editorial's "painfully slow", and the other two arms missed it.

**Half-year job growth: an everyman error.** Row 16 says the "strong first half" pattern "also holds in payroll data for 2022-2026". The 2025 first half was weak: about +1,400 jobs in the figures of both other arms. everyman should have qualified the quote.

**Gross departures.** The USAFacts page confirms everyman's figure: about 88,500 left for other states in 2024.

**Claims missed.**
- everyman never checks whether Connecticut has sanctuary status. Row 32 only tests its effect. askamerica and expert both cite the Trust Act.
- everyman has no row for the "bulwark" or "predictably rosy" lines. Both are opinion, so the cost is small.
- askamerica does not mention the Dec. 17 or Dec. 18 release date question. everyman flags it and expert notes both dates.

**Correlation.** I get r = 0.515 for 2025 international migration against price level, n = 51. This matches expert's 0.52. askamerica's 0.49 is close; its population source may differ. That needs a live query to settle.

**Engine rating against stated grade.** `report.html` says 1 Pinocchio and `agent.md` says 1 Pinocchio. No mismatch.

**Calibration.**
- askamerica graded "shortages inflate rents and make it harder for newcomers" true. Its evidence shows a shortage, not the effect on newcomers. expert ("plausible, not tested") and everyman ("not tested here") are better calibrated.
- askamerica's "not checkable here" grades are all on opinions, which is the right use.
- No arm made up a figure that I could find.

## Ranking rationale

**1. expert.** It has the central verdict right and the widest primary-source base. It is the only arm that measures the main hole in the editorial's argument. The immigration drop was national, and Connecticut stayed above the US rate (0.36 against -0.08 per 1,000). It also shows the labor force rising for three months, the 2026 permit decline, the near tie in the cost ranking, and half-year job figures for each year. Its weak point is that it only mentions second hand, through CBIA, that payroll growth may be overstated.

**2. askamerica.** It has the central verdict right, the same grade, and clear claim-by-claim evidence. Its QCEW and benchmark check is the best single finding of the three, because it bears directly on the "faster than the nation" quote. It also traced the 9,085 wording to its source. It ranks below expert for three reasons. It never says the immigration drop was national, though it fetched the Census release on that subject. It gives preliminary permit totals without saying so. It grades one causal claim true on thin evidence.

**3. everyman.** Nearly all its numbers are right and its limits are stated openly. It beats askamerica on three points: it notes the national migration drop, uses the final permit count, and does not grade the "newcomers" claim true. These are outweighed. It misses the QCEW and benchmark evidence, passes the first-half claim without noting weak 2025, calls the 9,085 quote a misquote, and skips the sanctuary status check. Many of its political rows and its GDP rank rest on search results or press reports. It has no chart. Two Pinocchios is on the harsh side for a piece whose figures nearly all hold, though it is defensible.

**What would change the ranking.** askamerica would be level with or above expert if it had set Connecticut's migration drop beside the US total and used final permit counts. Second against third is the closer call. A reader who puts the immigration argument above the job-growth evidence could reverse it.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

**Pattern to teach, found by expert and everyman.** When a piece blames a state policy for a state change, compare the same change for the US and every state first. If the change is national, the state policy does not explain it.

**Existing coverage.** `state-labor-force-change-needs-every-state-and-the-payroll-count` already has the "every state" step and a separate grade for causes, but only for labor force and job counts. It was not served in this run. askamerica searched "state unemployment rate ranking highest in the nation" and got `fact-check-a-news-article` and two unrelated recipes. `fact-check-a-news-article` mentions `census.pep_components_of_change` only for checking outside estimates of a national total.

**Proposed change: broaden `state-labor-force-change-needs-every-state-and-the-payroll-count`.**
1. Add triggers: "highest unemployment rate", "highest in the nation", "state population decline", "international migration", "sanctuary".
2. Add a migration step. From `census.pep_components_of_change`, sum `international_migration` and `population_estimate` by `state_fips` and `"year"`. Compute the rate per 1,000 for the state, the US and all states, for the latest year and the year before. Report the state's rank and the US change before grading any state-level cause.
3. If the latest estimate year is not loaded, say so and state the vintage used. The Census state totals file is a fallback only.
4. For labor force, show the last several months from `econ.regional_employment` as well as the 12-month change, so a recent turn is visible.
5. Add an employer-record check to the payroll step: set payroll survey growth from `econ.regional_employment` beside growth in `annual_avg_emplvl` from `econ.county_qcew`, summed to the state and the US without double counting ownership or industry totals. That table is annual, so compare full years.

**Data trap for permits.** In `census.building_permits`, rows with `survey_month = 12` appear to hold preliminary year-to-date totals. They can differ from the final annual file. Say "preliminary year to date", or use the final annual count.

**Open items for the orchestrator (live query needed).**
- Does `census.pep_components_of_change` hold 2026? askamerica queried only 2025 there and took 2026 from the web.
- Does `census.building_permits` hold the final annual counts under another `survey_month` value?
- Does the warehouse hold quarterly QCEW through 2026 Q2? askamerica took its QCEW figures from the BLS web page.
- Confirm the +0.49 and +0.33 correlations.

askamerica is not first. The cause is (b): the comparison was within reach, since it had the 2025 table and the Census release in hand, and it did not make it.

Proposed resolution: b — broaden `state-labor-force-change-needs-every-state-and-the-payroll-count` with triggers and a step that compares a state's migration change with the US and all states before grading a state-level cause.

## Corpus gaps stated

- State GDP: "BEA/FRED (primary; warehouse ends Q2)"; in `claims.json`, "Warehouse state GDP ends 2026 Q2". BEA published Q3 on Dec. 23, so this is a freshness lag.
- Legal immigrants: "No evidence offered and no legal-immigrant data found." In `claims.json`, "no legal-immigrant settlement data was found". Graded unsupported.
- "Not checkable here", all five as opinion and not as data gaps: leaders "have done their best"; "not a recipe for sustained, meaningful economic growth"; DOL "predictably" rosy; "clearly anti-business"; "bulwark".
- Source access, not corpus: "The CBIA site refused every fetch"; "The CBP primary release was also refused; the warehouse CBP data was used."
