# Judge — news q7 (cardinal-met-coal-price-down-58pct-since-2022-costs-up-35-50pct-since-2019), 2026-12-19

**Question/claim:** Fact-check Cardinal News, 2026-12-18, "Buchanan County mines impacted as United Coal shutters operations in Virginia, Tennessee and West Virginia." Central claim: United Coal is permanently closing all operations in VA, TN and WV and laying off all 309 employees by Feb. 13.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (123456789/987654321 markers present); askamerica used the fixed news-check dispatch prompt. A grep for "askamerica" in the everyman and expert answers (agent.md, and expert's agent-report.html) finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article read | Summary only (WebFetch did not return the verbatim text) | Full text via the connector's fetch | Full text |
| Data used | Secondary outlets (WhatJobs, Metaintro), USAFacts, Data USA | WV MetroNews, Cardinal 2025 stories, SteelOrbis; warehouse census.acs_poverty and census.saipe_poverty | EIA QCR Table 12 PDF (Q2 2026), EIA ACR Table ES5, VEC WARN entries, Census QuickFacts, USAFacts, Interfax/intellinews/SteelOrbis |
| Vintage/window | ACS 2020-24 | ACS 5-yr 2021-2024, SAIPE 2021-2024 | QCR Apr-Jun 2026; ACR 2022; ACS 2020-24; pop. 2020 to 2024 est. |
| Headline figures | 309; 25.2% poverty; price "not checkable" | 309; ACS 25.2% (4,585/18,183), SAIPE 23.5%; universe 19,747 to 18,183 (-7.9%); price unsupported (EIA 403) | 309; met export price $141.82 (Q2 2026); 2022 annual avg $284.49, so -50%, not -58%; 2023 VEC entries 12 + 15 vs. claimed 135; pop. 20,355 to 18,632 |
| Claims graded | 10 | 9 | 15 |
| Central verdict | Supported (secondary) | True | Supported (secondary) |
| Pinocchio grade | 1 | 0 | 0 (provisional, leaning Geppetto) |
| Visual | None | Dashboard: Buchanan poverty, ACS vs SAIPE 2021-2024, plus universe tile | Dashboard + HTML report |

## Verification

- **Central claim.** I read WV MetroNews (2026-12-19): 309 employees across VA, WV and the Johnson City HQ, all operations ending (Wellmore in VA, Pocahontas/Affinity in WV), a WARN notice with closure "within 60 days," and the release's "no longer financially viable." This supports all three arms' central verdict. Only askamerica cited this outlet and the verbatim release sentence. everyman and expert relied on job-board aggregators.
- **Met coal price (article: "about $141 a ton" in Q2 2026, "down about 58% since a spike in 2022," per EIA).** I fetched EIA QCR Q2 2026 Table 12 (t12p01p1.pdf). Total met coal export price, Apr-Jun 2026: 141.82. Article "about $141" against 141.82: matches (it rounds to $142; trivial). This supports expert's "half verified." expert's 2022 annual average of $284.49 gives -50%; the 58% needs a 2022 peak quarter of about $338. I could not retrieve a 2022 quarterly Table 12, so the 58% is still open. Open item: a 2022 quarterly QCR Table 12 value would settle it.
- **Orchestrator note on askamerica claim 5.** The recipe askamerica was served (fact-check-a-news-article) contains the figure "$141.82 per short ton" from EIA QCR Table 12 as an example. askamerica's answer cites a "prior ... reading of EIA Table 12" that "gives $141.82" (agent.md line 20). That figure came from the recipe text, not from its own reading. It gets no credit for that figure. On what it fetched itself, every EIA route returned 403 (landing page, import_export page, Today in Energy, Wayback of qcr.pdf, the t12p01p1.pdf Table 12 PDF, acr.pdf), and so did S&P Global. "Unsupported" is the right grade for what it could see. It did not test the 58%; expert did.
- **Same PDF, different result.** The URL that returned 403 to askamerica's web_fetch (t12p01p1.pdf) returned the PDF to my WebFetch and to expert's shell. The block is specific to the connector's fetch client, not to EIA.
- **Engine rating vs. agent.md.** report.html does not compute one overall Pinocchio. Per party it gives: author Honesty 100/100 (4 true, 1 unsupported); company release 100/100; Stiltner 75/100 (mostly true); Beakes no checkable claims. The report summary and agent.md both say 0 Pinocchios. No mismatch.
- **Wellmore 2023 layoffs (135).** askamerica graded "true" on WJHL as cited by Cardinal itself, which is circular. expert found two July 2023 VEC WARN entries of 12 and 15 and graded "partly supported." expert's evidence is closer to primary. askamerica's "true" is overconfident.
- **Wellmore 23 (Virginia Works).** askamerica graded "true" from search snippets and says it did not open the listing. everyman and expert graded "not checkable here." askamerica's grade is a little generous, but the figure matches the outlets.
- **Poverty.** ACS 25.2% appears in all three: everyman 25.2, askamerica 25.2 (4,585/18,183), expert 25.2. Only askamerica also gave SAIPE (23.5%) and a warehouse-backed population trend (poverty universe -7.9%). expert used QuickFacts for population: 20,355 to 18,632. Both support "declining."
- **Metinvest "fifth straight loss."** askamerica (unsupported, with the H1 2026 $202M loss from SteelOrbis) and expert (not checked) agree it is unconfirmed. everyman did not extract this claim.
- **Unreported failed query.** askamerica ran `energy.eia_coal_mines` with columns `year` and `employee_count`. It failed ("Column 'employee_count' not found"). The real columns are `report_year` and `avg_employee_count`. It never retried and never mentioned the failure. That table could have given Wellmore/United Coal mine headcounts as context for the 309.
- **everyman calibration.** It gave 1 Pinocchio without naming any claim it found wrong or imprecise. Its "date problem" on the divestiture is about framing, not an error. It did not read the article's verbatim text and treated the price claim as not checkable without finding EIA.

## Ranking rationale

1. **expert.** It covered the most claims (15). It read the primary EIA table and reproduced $141.82, which I confirmed. It tested the 58% against EIA's 2022 annual average and showed the gap (-50%). It checked the 2023 layoff count against VEC WARN entries. Its "not checkable here" grades are used where no evidence was reachable. Weak spots: secondary aggregators for the central claim; McGlothlin not searched.
2. **askamerica.** Correct central verdict, with the best central-claim source (a named outlet quoting the release verbatim). It gave warehouse-backed poverty with two sources and a population trend, and read SteelOrbis for Metinvest. It loses to expert on the article's headline number: it did not obtain the EIA value itself and did not test the 58%. It also graded 135 and 23 "true" on thin evidence, and it hid a failed warehouse query.
3. **everyman.** Correct central verdict, but on aggregators and without the article's text. No primary data for the price claim. Fewest distinct checks. Its 1-Pinocchio grade is not backed by any identified error.

What would change the ranking: if askamerica's web_fetch had reached the Table 12 PDF (or the warehouse held EIA met coal export prices) and it had tested the 58% against the 2022 values, it would match expert on the headline claim and lead on the central claim and poverty. That would put it first. If a 2022 quarterly peak near $338 is confirmed, expert's "-50%" framing becomes too harsh, but its rank holds.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Pattern askamerica did not reach: reading EIA QCR Table 12 and testing a "down X% since peak" claim against the base period.** expert did this. The existing recipe `fact-check-a-news-article` already tells the agent to try the per-table PDF and Wayback. askamerica followed that and still got 403 on every route, so another recipe line would not help. The warehouse-native fix is data: energy has `eia_coal_mines` but no coal price table. A quarterly EIA coal export price table (met and steam, by destination; the EIA API v2 coal export/import quantity-and-price endpoint, or QCR Table 12) would let the agent answer from `energy` without fetching eia.gov.
- **Pattern nobody used: testing Beakes's "materials up 35-50% since 2019, roof bolts up 80-90%" against PPI.** The warehouse has `econ.ppi_commodity` and `econ.ppi_industry`, with series titles in `econ_reference.ppi_commodity_series`. askamerica's catalog search ("mining supplies roof bolts cost increase since 2019") returned nothing useful and it graded the claim unsupported. A grep of recipes.json finds no recipe that mentions ppi_commodity or ppi_industry. A new recipe is warranted: for an industry input-cost claim, find the series by title in `econ_reference.ppi_commodity_series` (for example bolts, nuts and screws; mining machinery; steel mill products), then compute percent change in `econ.ppi_commodity` from the claim's base year, excluding period M13.
- **Pattern askamerica broke: a failed query left unreported and not retried** (`energy.eia_coal_mines`, wrong column names). This is an instruction issue at the query tool: a column-not-found error should prompt a describe of the table and a retry.
- **Pattern askamerica did well that the others did not:** citing a named outlet quoting the release verbatim, and pairing ACS with SAIPE for a county poverty claim.
- **Process note:** the served `fact-check-a-news-article` recipe text describes this same item (news q7, United Coal) and its Table 12 value. That leaks the answer into the arm being tested. The orchestrator should keep item-specific values out of recipes served on the same item.

Cause for askamerica not ranking #1: the headline price claim. Its fetch path was blocked, and the warehouse holds no coal price series to fall back on.

Proposed resolution: a — add a quarterly EIA coal export price table (met and steam, $/short ton, from QCR Table 12 or the EIA API v2 coal export price endpoint) to the energy schema so met coal price claims can be graded from the warehouse.

## Corpus gaps stated

- agent.md, met coal price: "The warehouse has no met coal price series." (Every EIA route also returned 403.)
- claims.json, Beakes cost claim (why_no_page): "No public source for MCPA cost figures; catalog has no mining input-cost series; S&P Global coal page returned 403." This is not correct as stated: `econ.ppi_commodity` / `econ.ppi_industry` hold producer price series that could test it. The catalog search did not surface them.
- No claim was graded "not checkable here."
