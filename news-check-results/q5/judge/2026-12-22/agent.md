# Judge — news q5 CalMatters, how Gavin Newsom changed California, 2026-12-22

**Question/claim:** Fact-check https://calmatters.org/politics/2026/12/how-gavin-newsom-changed-california/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers (and the expert report page) for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | Two Pinocchios | One Pinocchio | Two Pinocchios, low end |
| Claim rows | 41 (10 contain "Unverified") | 39 | 47 |
| Data used | web search and fetch | HUD, permits and BEA state GDP tables, plus primary pages and CalMatters stories | downloaded HUD, Census, CEC, BEA, IMF, DHCS, IPEDS files |
| Homelessness since 2019 (article 14%) | False, 16.2% | Partially false, 16.2% | False, 16.2% |
| Permits (article 867,104) | 852,449, "mostly true" | 867,104 exact | 867,104 exact |
| Poverty 17.3% vs 16.4% | two measures mixed | two measures mixed | two measures mixed |
| $18B "by the state" | "mostly true, thinly verified" | partially false | false |
| Passed Japan in 2024 | true | true | outdated |
| Real GDP rise | about 19% | +18.4% | +18.4% |
| Visual | none | report page with charts, dashboard | report page, dashboard |

Engine grade check: report.html shows One Pinocchio and agent.md says One Pinocchio. No mismatch. The report also shows Honesty 75/100 (capped by claim #2, 85 before the cap). claims.json holds 39 claims: 26 true, 8 mostly true, 4 partially false, 1 unsupported.

## Verification

The piece is a list of 11 numbers with no single thesis. I treat the homelessness change as the central claim (the engine flagged it so), and also checked the two other disputed headline items.

**Homelessness.** HUD's 2019 California report (files.hudexchange.info, CoC_PopSub_State_CA_2019.pdf) reads "Total Homeless Persons ... 151,278". 175,836 / 151,278 = 1.162, so the rise is 16.2%, not 14%. All three arms are right. I did not separately check the 175,836 preliminary figure.

**Japan.** FRED CANGSP gives California 2024 = 4,054,078 ($M) and 2025 = 4,297,450. The IMF DataMapper (NGDPD, JPN) gives Japan 2024 = 4,207.63 and 2025 = 4,453.09 ($B). On current data California did not pass Japan in 2024. This supports the expert. The April 2025 announcement ($4.10T vs $4.02T) was right on the data of that day. askamerica and everyman both graded the sentence true on that announcement. This is the largest miss in the set.

**Poverty.** A web search result summary (California Budget Center, PPIC) gives 17.3% as the 2025 Supplemental Poverty Measure and 17.4% as the 2024 California Poverty Measure. PPIC's page returned 403 to me, so this rests on the summary. All three arms agree on the mix of measures.

**4.8-point gap.** The same summary attributes "4.8 points above the national rate" to PPIC. everyman calls it wrong for 2025 alone (4.2 by 17.3 less 13.1) and infers that 4.8 matches the three-year averages (17.8 against about 13). askamerica reaches the three-year basis with sources. The expert notes a second reading (California against the rest of the US).

**Death row.** A web search shows the state Supreme Court has not approved the multi-felony group, reports a 3-2 split short of four votes, and says no final ruling had issued. everyman and the expert report the setback. askamerica grades "sought to commute 548" true and never mentions the court outcome or the 166 fallback.

**Housing targets.** The 3.5 million pledge had a 2025 deadline, which has passed. everyman and the expert report it. askamerica grades the goal true and gives no deadline. Both unaided arms also note that the 2.5 million target covers a different window from permits counted since 2019. askamerica grades that sentence plain true.

**EV order of events.** askamerica and the expert both found that the waiver revocation came before the 29.1% peak. everyman called the sentence misleading (single quarter, tax credit) without that point.

**Smaller items.**
- Community-college gain: the expert measures from 2020-21, before the 2021-22 change (+99,824). askamerica measures from 2018-19 (+97,631). The expert's base fits the sentence "since Newsom approved changes" better.
- Medi-Cal peak month: May 2025 (expert) against June 2025 (askamerica). Both say the decline began before the freeze took effect.
- Quote "big, hairy audacious": askamerica grades it true. The other two arms say a verbatim use by Newsom was not located.
- Net price: the expert checked it with IPEDS and College Scorecard (9 of 9 UC, 18 of 23 CSU fell). askamerica graded it unsupported and said this is not evidence it is wrong. everyman left it unverified.
- Prison count: only everyman says the 90,000 is state prisons only and leaves out county jails.

## Ranking rationale

**1. expert.** It alone caught the outdated Japan ranking. It also has the 14% error, the mixed poverty measures, the "by the state" error, the court setback, and the full-year EV share (22.9%) beside the one-quarter peak. It reproduced counts from downloaded files and tested net price, which the others did not. It states its blocked sources.

**2. askamerica.** Strong coverage and exact reproductions: 867,104 permits, 1,807 CARE agreements and plans, 1,064,177 Medi-Cal enrollees. It caught the "by the state" error that everyman passed. It has four real weaknesses: Japan graded true, the court setback left out of the commutation claim, the passed 2025 housing deadline left out, and the quote graded true. Several claims lean on CalMatters' own reporting, which it says openly. Its One Pinocchio is lenient given the Japan miss.

**3. everyman.** It found the main errors and two omissions the connector arm missed or lacked (court setback, county jails). But many rows are left unverified, including the CARE count, the Medi-Cal count and the Cal Grant growth. Its permit sum (852,449) did not reproduce an exact figure. It passed "by the state" and Japan.

**What would change the ranking.** askamerica would tie or pass the expert only with the Japan recheck and the court outcome, and it would still need the net price test. everyman would pass askamerica if the court omission were weighted above askamerica's much wider verification; I do not weight it that way.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Worth teaching:
- **Cross-country ranking.** A "passed X to become Nth largest" claim must be recomputed on current data for both sides, not graded from the original announcement. `fact-check-a-news-article` already requires ranks to be tested and revisions to be checked, but I found nothing in it that names a ranking across countries resting on an old announcement. The expert found this; askamerica did not.
- **Method in the warehouse.** Take California from `econ.state_gdp` (SAGDP2, line 1, year 2024). Take Japan from `econ.world_indicators` (World Bank current-dollar GDP, `countryiso3code = 'JPN'`, `date = 2024`). I saw the table definition in the econ schema YAML, which is outside the brief's read list. askamerica's calls show no query of it.
- **Pending actions (secondary).** For "sought to" or "proposed" claims, look for the latest ruling or status and report it as an omission.

Open items for the orchestrator:
- Confirm that `econ.world_indicators` holds Japan current-dollar GDP for 2024 and 2025 (likely indicator `NY.GDP.MKTP.CD`), and compare it with the IMF values above.
- Check whether any edu table holds net price by family-income band. askamerica says none does. The `ipeds_financial_aid` columns I saw give overall Title IV net price, not bands.

Proposed resolution: b — Broaden `fact-check-a-news-article` so that any "overtook" or cross-country rank is recomputed on current figures for both sides (`econ.state_gdp` against `econ.world_indicators`), with the announcement treated as a dated claim.

## Corpus gaps stated

- 175,836 homeless in 2026: "warehouse ends at 2025".
- Electricity, 67% non-carbon: "Primary (Energy Commission); warehouse data not comparable". The report adds "in-state generation for electricity".
- Net price: "no income-band net price" (report). The claim was graded "unsupported", not "not checkable here".
- General: "The warehouse covered only homelessness (through 2025), permits (through 2025) and state GDP."
- General: "Primary" is defined as "no suitable table exists and outside sources were used". In the claim table it labels the gas-car goal and the 67% electricity rows.
- Report: "For the other measures the warehouse holds no series, or only one that is not comparable".
- Not stated but relevant: askamerica's call log has no mention of `world_indicators` or Japan. Its "covered only" line may be overstated for Japan's GDP, pending the row check above.
