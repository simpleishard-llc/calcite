# Judge — news q4, 2026-12-26

**Question/claim:** Fact-check Marketplace, "Could the mortgage rate lock-in effect be easing?" (Justin Ho, Dec. 25, 2026).

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
A search of the everyman and expert answers for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | FHFA NMDB files (outstanding, new loans annual), Freddie/FRED, NAR | FRED and HMDA tables; FHFA shares taken from newsletters; NAR | FHFA NMDB files (outstanding and new loans quarterly), Freddie weekly file, NAR |
| Vintage | Outstanding to Q3 2026; DTI to 2025 | Q3 2026 headline, Q1, Q2 and Q3 2025 from older printings; DTI to 2025 | Outstanding to Q3 2026; DTI to Q1 2026 |
| Grade | 2 Pinocchios | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 15, plus quotes and titles | 14 (table); engine counts 6 author, 3 Kushi, 4 Fratantoni | 17 |
| Central claim | Data real; inference needs context | Mostly true; goes beyond the evidence | Mostly true, incomplete |
| Below 4%, Q1/Q2/Q3 2026 | 49.4 / 48.5 / 47.9 | 49.9 / 49.1 / 47.9 | 49.4 / 48.5 / 47.9 |
| Visual | none | report page and board | report page and board |

## Verification

**Central claim.** I recomputed from the FHFA outstanding-mortgage CSV (national, all mortgages, the copy in the everyman folder).

- Share below 4% by loan count: Q3 2025 51.0 (19.8 + 31.2), Q1 2026 49.4, Q2 2026 48.5, Q3 2026 47.9 (18.8 + 29.1).
- Share at 6% or more, Q3 2026: 23.6, so 76.4 below 6%.
- Average outstanding rate: 4.4 in Q3 2025, 4.5 in Q3 2026.
- Freddie Mac page: 30-year 7.21% on Dec. 24, 6.18% a year earlier.
- NAR release: 3.49M in November, down 14.7% on the year, lowest since July 2010.

So the cheap-loan share is falling while the rate gap grew from about 1.8 to 2.7 points. All three arms reach this: the data are real and do not by themselves show that lock-in is easing. The arms differ on the grade only. The piece hedges with "could", so 1 versus 2 is a judgment call, and the primary data do not settle it.

**askamerica's stale figures (confirmed error).**

- askamerica: "49.9% Q1, 49.1% Q2, 47.9% Q3". FHFA file: 49.4, 48.5, 47.9.
- askamerica: Q3 2025 "51.5%" (also "51.0%" from a second source, left unresolved). FHFA file: 51.0.
- askamerica: below 3% "20.0% in Q3 2025". FHFA file: 19.8.

The 49.1 figure is what CalculatedRisk printed on Oct. 1, 2026 (confirmed on the page); FHFA now shows 48.5. The 49.9 and 51.5 values are consistent with older printings too, but I did not confirm that. 49.9 and 49.1 are in the claim table and on the board chart; 51.5 is in Limits and claims.json. The chart shows 49.1 to 47.9 from Q2 to Q3, a 1.2-point drop. FHFA's file gives 48.5 to 47.9, or 0.6. Mixing vintages doubles the latest quarter's decline on the central claim. The answer does disclose that it used secondary citations.

**Opening claim.** The article says most outstanding mortgages are below 3% or 4%. askamerica graded it "mostly true". Expert said "outdated: false" and everyman said "outdated, misleading". The 47.9% in FHFA's file supports the other two.

**Quote wording.** askamerica graded several Kushi and Fratantoni quotes "true" with no note that the wording was unconfirmed. Both other arms marked the exact wording not checkable. The fact-check recipe served to askamerica says unconfirmed wording must be stated and graded no higher than "mostly true".

**Other checks.**

- Expert DTI above 43% (31.0 in 2019 Q1, 39.7 in 2025 Q1, 38.1 in 2026 Q1): matches the FHFA quarterly file, which I downloaded.
- Everyman DTI and new-loan payment figures ($1,738 in 2019, $2,880 in 2025; above-43% share 38.9 in 2025): match the FHFA annual file.
- Expert says the article's FHFA link points to the originations dashboard, not the outstanding one. Confirmed: the link is `nmdb-new-residential-mortgage-statistics`. Only expert caught this.
- askamerica's Fratantoni quote ("just going to reinforce that effect"): confirmed, Fox Business, Oct. 30, 2026. Only askamerica found it.
- Not checked: everyman's MBA applications figures (secondary), the NAHB dollar amounts, and askamerica's HMDA shares (25.1% in 2020, 36.8% in 2025). The HMDA shares need a live query; this is an open item.

**Grading where no evidence was possible.** askamerica's claims.json marks "true" for the supply forecast, the higher-payments statement, the spending forecast and the seller renovation remark (its own note says the seller part was not tested; agent.md labels two of these "True (forecast)"). Expert is the clean arm: it marked forecasts as not gradable or as forecasts and marked the seller side unverified. Everyman shares part of the fault: it graded higher payments "Generally true" and furniture and renovation "Supported" with no seller caveat, though it did label the supply and spending items as forecast or conditional.

**Missed claims.** askamerica has no entry for three statements both other arms graded: the rate gap creates the lock-in effect; rates started rising in 2022 with lock-in in full swing; since then more people took higher-rate mortgages.

**Engine rating versus stated grade.** report.html states "Rating: 2 Pinocchios" and agent.md states 2. The engine appends the headline clause "are mostly accurate, with misleading framing" (ClaimScoring.java), and its rating check refuses a page that states any other number. No mismatch. Per-party honesty scores are 75 (author, capped by the central claim), 92 (Kushi) and 100 (Fratantoni).

## Ranking rationale

1. **expert.** Primary files throughout, with correct figures. Most claims covered. The only arm with 2026 DTI data, and it shows the ratio is not higher than a year earlier. It adds the balance-weighted view and catches the wrong dashboard link. It states its excerpt limit and what would move the grade to 2.
2. **everyman.** Same primary outstanding data, correct figures, clear gap and sales points, and a sound note that a mover who buys again adds one listing and removes one. DTI stops at 2025, some support is secondary or seen through search summaries, and there is no chart.
3. **askamerica.** The verdict and framing are sound, and it has a board, HMDA evidence and the Fratantoni quote. It ranks last because the key distribution figures are second-hand and partly stale (the chart overstates the latest decline), the outdated opening claim is graded "mostly true", three claims are missing, unconfirmed quote wording is not flagged, and several forecasts are marked "true".

**What would change the ranking.** With FHFA's own shares (49.4, 48.5, 51.0), the three missing claims added, the opening claim marked outdated, quote wording flagged and forecasts left ungraded, askamerica would pass everyman on the strength of its visuals and the Fratantoni quote. Weighting the grade toward 2 Pinocchios would not by itself lift everyman over expert.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: the warehouse has no table of FHFA outstanding mortgages by interest-rate band, and the connector's web_fetch did not yield the contents of FHFA's zip file. The arm fell back to newsletters that carry pre-revision values. Separately, it marked forecasts "true".

## Recipe check

- Worth teaching (from everyman and expert): read the outstanding-loan series and the originations series separately; compare the rate gap now with a year earlier, not the cheap-loan share alone; check which dashboard the article links to; give the balance-weighted share beside the loan-count share.
- `fact-check-a-news-article` already says a "true" verdict needs a source that states the figure, and covers revisions between printings. `coverage-gap-means-fetch-primary-data-not-just-literature` already says to try the primary source. The arm did try the FHFA zip and could not read it.
- Existing rule not followed: the fact-check recipe's quote-wording requirement (state that wording is unconfirmed, grade no higher than "mostly true"). No new recipe is needed for it.
- A grep found no recipe on the outstanding-mortgage rate distribution. The only NMDB content in the housing schema that I found is the CFPB delinquency table, which has no rate bands.
- Cause class: (a). Add a housing table from the FHFA NMDB outstanding residential mortgage statistics CSV: quarterly, national and census areas, `series_id` (PCT_INTRATE_*, AVE_INTRATE, AVE_PAYMENT, TOT_LOANS), loan-count value and balance-weighted value, suppression flag. Each load should replace history, since FHFA revises past quarters. Once loaded, a recipe can say: query the bands, compare year over year, and set the average outstanding rate against `econ.fred_indicators` MORTGAGE30US.
- Secondary note for the fact-check recipe or tool text: forecasts should be left ungraded, not marked "true".

Proposed resolution: a — ingest the FHFA NMDB outstanding residential mortgage statistics (rate bands and average rate) into the housing schema.

Note for the orchestrator: askamerica already filed a sourcing report for this dataset (`report_issue`, calls.jsonl seq 34). Check it before filing another.

## Corpus gaps stated

- "AskAmerica has no table of outstanding mortgages by interest rate, and FHFA's zip file could not be read. The Q3 figures (47.9%, 23.6%, 4.5%) come from the Meridian Macro newsletter citing FHFA. A data request was sent; new series typically take 24-48 hours." (agent.md)
- "No outstanding-rate distribution table is in the warehouse; a data request was filed." (claims.json)
- "No 2026 data was found, and the share excludes exempt and unreported ratios" (claims.json, HMDA debt-to-income).
- "The warehouse has no table of outstanding mortgages by interest rate. FHFA's data file is a zip that could not be read." (report.html, limits)
- "The debt-to-income test uses HMDA loan records through 2025; nothing for 2026 was found." (report.html, limits)
- "The outstanding-loan distribution is not in the warehouse and FHFA's zip file could not be read, so those figures rest on secondary citations of FHFA." (report.html, unanswered items)
