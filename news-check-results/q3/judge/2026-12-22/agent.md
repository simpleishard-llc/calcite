# Judge — news q3 NAHB Eye on Housing, remodeler employment and input costs in Q3 2026, 2026-12-22

**Question/claim:** Fact-check https://eyeonhousing.org/2026/12/negative-employment-growth-high-input-costs-for-remodelers-during-third-quarter/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.

No unaided arm cites askamerica.ai. A search of the everyman and expert answers (and expert's HTML report) for "askamerica" found nothing.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio (agent.md); report shows Honesty 83/100, Bias -9, no Pinocchio line | 1 Pinocchio |
| Claims graded | 21 | 20 (16 author, 4 source audit) | 22 |
| Central claim (jobs down, input costs up) | True year over year; "during the third quarter" misleading | Mostly true | True year over year; payrolls rose on the quarter |
| Payroll level 454,300 | False (455,300) | Partially false (455,300) | Incorrect, apparent typo (455,300) |
| Five quarters of slowing pay growth | False (four) | Partially false (four) | Incorrect (four) |
| Lower than new construction (10.3%) | Misleading; "about the same" | False, "reversed" (8.57 vs 8.46) | Misleading; a tie (8.57 vs 8.46) |
| Input index method | One BLS component used as a proxy | Rebuilt from NAHB's formula, from the warehouse | Rebuilt from NAHB's formula, from BLS pages |
| Context added | Downgrade of NAHB's forecast; single month vs quarter | Forecast wording history; September improvement spending; monthly energy prices easing | Forecast downgrade; real pay fell; NAICS scope; own Census calculation; energy since September |
| Visual | None | Three-panel chart and HTML report | Multi-panel dashboard and report |

Grade mismatch check for askamerica: the engine report states no Pinocchio grade, so agent.md's 1 has nothing to conflict with. This is the known engine behavior.

## Verification

**Central claim, checked against BLS series CES2023611801 (fetched by the judge).** Q3 2026 months are 452.2, 455.3, 458.4 (average 455.30). Q3 2025 months are 458.9, 455.0, 460.1 (average 458.00). Q2 2026 months are 457.7, 452.9, 451.8 (average 454.13). So the fall of 2.7 thousand year over year and the rise of 1.2 thousand on the quarter are both right. This supports all three verdicts. It also confirms 454,300 is wrong.

**Input cost side.** The NAHB October post says inputs to new residential construction were "10.3% higher than a year earlier" in September and final demand was "up 6.3% over the year". The BLS September PPI release also gives 6.3%. So both comparison figures are September readings set beside a quarterly 8.6%. All three arms caught this.

- The Q3 average for new construction (8.46%) is the same in all three answers. The rebuilt index (8.57%) matches between askamerica and expert. The judge did not recompute these from the PPI series.
- A 0.11 point gap does not support a reversed ordering. askamerica's agent.md table says "False" and "Reversed on matched periods"; its claims.json says remodeling costs "rose slightly more". Its own summary says "essentially equal". Expert's "tie" is the better calibration. The article's "lower than" is still unsupported on matched periods.

**Other numbers.**
- Wages: all three give $38.23, $37.91, and the same year-over-year path (4.2, 4.8, 3.3, 3.1, 2.3, 1.4).
- Everyman's energy figures match the BLS release: "10.8%" in the month and "35.4%" over the year for final demand energy.
- askamerica's report says "improvement spending down 18.0% year over year in September". The NAHB November post does say "down 18.0%". But NAHB published October data on December 2, showing remodeling spending 10.3% below October 2025 and up 9.5% from September. askamerica dated its figure correctly (September falls inside the quarter) but left out the October rebound that was already published. This is a minor point. Expert cites the December post.

**Real pay (expert only), checked by the judge.** FRED series CPIAUCNS gives year-over-year CPI of 3.37% (July), 3.40% (August) and 3.74% (September), about 3.5% for the quarter. Against 1.4% nominal pay growth, expert is right that real pay fell. Expert's Census calculation (-6.6%, -12.5% deflated) was not recomputed. The February +3% forecast also appears in askamerica's claims.json.

**Claim coverage.** No arm missed a claim that mattered. No arm graded a claim true or false where no evidence was possible. All three treated the full-year forecast as not yet observable or graded only the attribution. The judge's fetch shows that the immigration and data center wording is in a link address, not the body text, as expert said.

**Unsettled.** Everyman says the article has three charts it could not read. Expert says there are none. The judge's fetch showed none, but that tool can drop embedded charts. This did not affect the ranking.

**Open items for the orchestrator (live queries).**
1. askamerica says hourly earnings are not in the warehouse and filed a sourcing report. Its one check of `econ.fred_indicators` failed on a wrong column name (`period`) and was not retried. Check whether CES2023611803 or CES2023610003 is present there or elsewhere.
2. Check whether the warehouse carries Census construction put in place (private residential improvements). askamerica relayed NAHB's figure after querying only `econ.private_fixed_investment`. That query returned a `low_coverage:high` diagnostic, which neither agent.md nor the report mentions.
3. Confirm the rebuilt index values (8.57%, 6.70%) and new construction (8.46%) from `econ.ppi_commodity`.

## Ranking rationale

**1. expert.** It has the widest coverage and the best-calibrated verdict on the one disputed point. It rebuilt the index and matched both published values. It added material context: pay fell in real terms (checked), NAHB's forecast moved from +3% to negative without the article saying so, and payrolls cover only one industry code. It used the October spending data (checked). Its weaknesses are a hard-to-read step format and BLS values transcribed by hand through a fetch tool, which it disclosed.

**2. askamerica.** It reached the same three errors, rebuilt the index from the warehouse, and shows SQL for the warehouse claims. That is stronger evidence on the input cost claims than everyman's. It is below expert mainly for two reasons. It labelled a 0.1 point tie as "False" and reversed. It did not set 1.4% nominal pay growth against inflation. Smaller points: it left out the October spending rebound, and its agent.md is much thinner than its report.

**3. everyman.** Its verdicts are right and its limits are stated openly. It called the comparison "about the same" and noticed the weaker forecast wording. But it used one component as a proxy and did not rebuild the index, so claims 16, 17, 20 and 21 rest partly on NAHB's own figures. It took the 77/23 weights from the method document but could not identify the series for the larger part. It gave no visual.

**What would change the ranking.** askamerica would tie or pass expert if it graded the comparison as a tie, used the October spending data and added the real pay comparison. Everyman would pass askamerica if a live query showed askamerica's rebuilt index values were wrong.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Things worth teaching:
- **Nominal pay growth needs an inflation check** (expert only). When a piece reports nominal wage growth, add CPI for the same quarter as framing context. Warehouse method: `CPIAUCSL` in `econ.fred_indicators`, or `CUUR0000SA0` in `econ.inflation_metrics`, averaged by quarter and compared year over year.
- **Use the newest release for any supporting figure** (expert did; askamerica did not). Before quoting a monthly figure relayed by a trade post, search for a later month's release and quote that one.
- **A gap of about 0.1 to 0.2 points between two price rates is a tie** (expert). Grade the ordering "misleading" or "not supported", not reversed.
- **Match periods in comparisons** (all three did this). No new teaching needed.

`fact-check-a-news-article` covers trend and streak testing, partial-period comparisons and matching a figure's basis. The keyword grep found tie guidance there only for weather ranks, and found no rule on real wage growth. A search for newest or later releases found vintage rules for missing geographies and archived pages, but none for a supporting monthly figure relayed by a trade post. `deflate-multi-year-dollar-comparisons` covers multi-year dollar spans, not one-year wage growth. Broaden `fact-check-a-news-article` with the three points above.

Cause of askamerica not ranking first: (b). The CPI series and the later release were both reachable and not used. The missing hourly earnings table did not affect its rank, since it got the right values from BLS.

Proposed resolution: b — broaden `fact-check-a-news-article` to compare nominal wage growth with same-quarter CPI from the warehouse, use the newest release for relayed figures, and treat a 0.1 to 0.2 point rate gap as a tie.

## Corpus gaps stated

- "Hourly earnings are not in the warehouse and were read from data.bls.gov." (agent.md)
- "Hourly earnings are not loaded there, so they were read from BLS series CES2023611803 and CES2023610003 on data.bls.gov." (report.html)
- Sourcing report filed: "CES average hourly earnings for detailed construction industries (e.g. residential remodelers) not loaded". Body begins "econ.national_industry_employment carries only data type 01 (all employees)." (calls.jsonl; unconfirmed, see open item 1)
- Defect report filed, a metadata fault and not a data gap: "describe_table returns no columns for econ.national_industry_employment". (calls.jsonl)

No claim was graded "not checkable here".
