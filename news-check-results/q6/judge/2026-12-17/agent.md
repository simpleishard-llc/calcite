# Judge — news q6 governing-home-insurers-premiums-up-59pct-claims-up-28pct, 2026-12-17

**Question/claim:** Fact-check Governing, "What's Really Behind the Rise in Home Insurance Costs?" (Carl Smith, Dec. 15, 2026): home insurer premiums up 59% vs claims payouts up 28% (NAIC data, 2021-2025), with loss-ratio, Texas, Vanderbilt, 44%-unpaid and APCIA rebuilding-cost claims. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers (agent.md and agent-report.html) for "askamerica" found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search snippets only; no primary PDF opened | AFR report pages, two Vanderbilt PDFs, Yale/GMU page; warehouse CPI and Treasury FIO Texas ZIP loss ratios | Public Citizen full PDF (pp. 4, 12-14, 23, 52), Yale/GMU, Inman, Verisk/APCIA; recomputed ratios |
| Vintage / window | Report 2021-2025; coverage says 2025 ratio 55% | 2021-2025; warehouse FIO ZIP 2018-2022 (does not reach 2025) | 2021-2025; combined ratio 2025 |
| Headline figures | +59% vs +28% supported; ratio "69% to 55%"; year label unresolved | +59% / +28% true; 55.1% is 2025, 2024 is 61.5%; Texas matches AFR | +59.1% / +27.6% recomputed; 55.1% is 2025, 2024 is 61.5% (38.5 cents left) |
| Overall Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 10 (3 "not checkable here" or unverified) | 10 (with a central flag on two) | 13 (2 not checked) |
| Verdict on central claim (+59% / +28%) | Supported as the report's finding; not recomputed | True; matches AFR; not reproduced (warehouse has no 2021-2025 NAIC data) | Verified; recomputed 59.1% and 27.6% |
| Visual | None | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim. I searched for the Public Citizen / AFR / Revolving Door Project report (released Nov. 19, 2026). Coverage of the report gives premiums $113.9B (2021) to $181.2B (2025), +59%, and claims about $78.4B to just over $100B, +28%. It gives the national loss ratio as 68.8% (2021) and 55.1% (2025). All three arms' central verdict (the article relays the report's figures correctly) is supported. The numbers are the advocacy report's analysis of NAIC data, which all three note.

Year error. The article says 55 cents paid in 2024 and 45 cents left. The report gives 55.1% for 2025. Askamerica ("2024 was 61.5%") and expert ("2024 61.5%, 38.5 cents left, 1.9x") both caught it. Both quote the same 61.5% and it matches the Vanderbilt 61.51% that askamerica cites. Everyman saw "55% (2025)" in coverage but wrote "unresolved" and graded the claim "partly checked". It missed the error.

Texas. Askamerica says the +78% and -23% match AFR Part 2 and adds the Winter Storm Uri base-year point. Expert says verified and that $11.7B to $9.1B computes to -22.2%. Both are consistent. Everyman said "not checkable here". It did not try the AFR state page.

44% unpaid. Askamerica and expert both traced it to a WSJ analysis relayed by AFR, noted USAA's dispute, and noted "closed without payment" is not "denied". Both note the U.S. News link timed out. Askamerica grades it "mostly true" and expert gives "medium" confidence. Both are calibrated. Everyman said "not checkable here".

Collins "nearly 50 percent". All three could not confirm it. Askamerica: "unsupported", with 35-43% industry figures. Expert: "not verified", with 30-37% (public APCIA figures). Everyman: "partly supported", citing 44% (APCIA 2023 testimony) and 43% (Verisk). Askamerica's "unsupported" is a little firmer than expert's "can be neither confirmed nor refuted". Expert's wording is the better calibrated.

Loss-ratio definition. Askamerica flags that the article defines loss ratio as "what's left over from premiums after payouts" and grades this "mostly false". The loss ratio is claims paid divided by premiums. Expert and everyman did not flag this. The catch is correct.

Other checks. Askamerica alone checked the Schupak "exceeds inflation" claim (premium revenue +59% vs CPI +18.8%, from `econ.inflation_metrics` 270.97 to 321.94; ratio 1.188, matches). Expert alone checked the combined ratio (2025 all-lines 92.9%, Verisk/APCIA). Askamerica did not grade the combined-ratio and IBHS claims. Everyman checked the combined ratio (101.5% NAIC 2023).

Askamerica rating check. `claims.json` has 10 claims. Two are central (59%/28%, graded true; Collins, graded unsupported). `report.html` states "1 Pinocchio" and `agent.md` states "Rating: 1 Pinocchio". No mismatch.

Warehouse use. The Texas query (`housing.homeowners_insurance_zip` joined to `geo.zip_county_crosswalk`) returns 2020-2022 only, so it cannot test 2025. Askamerica says so. It is context, not a test of the claim. The CPI query is a valid, relevant use. Open item for the orchestrator: none needed; the CPI values were quoted from `claims.json` and are consistent (321.94 / 270.97 = 1.188).

Penalties. Everyman graded "supported" on secondary coverage but disclosed that it had only snippets. It missed the year error and the reversed definition, and labelled two checkable claims (Texas, 44%) "not checkable here". No arm graded a claim true or false with no evidence.

## Ranking rationale

1. askamerica. Correct central verdict. Caught the year error, the reversed loss-ratio definition and the "paying out less" framing (the dek says payouts fell, the report shows +28% nationally). It added the abnormal 2021 base year and the 2025 catastrophe-loss context. It read the primary report pages and both Vanderbilt PDFs. It covered the Schupak and Yale claims with evidence. Gaps: it did not grade the combined-ratio and IBHS claims. It did not recompute the ratios as expert did. "Unsupported" on Collins is slightly firmer than the evidence allows.
2. expert. Correct central verdict, recomputed figures from the full PDF, caught the year error, the 1.9x correction, and the "45 cents is not all profit" point. It covered 13 claims including combined ratio. It missed the reversed definition and the Schupak claim, and left IBHS and authorship unchecked. Close to first. The edge for askamerica is the extra misleading-framing catches.
3. everyman. Same 1 Pinocchio grade and correct central verdict, but it worked from search snippets and a summary of the article. It missed the year error and marked Texas and 44% "not checkable here" where primary evidence was reachable.

What would change the ranking: if the reversed-definition catch were judged a quibble (the article may mean the "cut" in plain terms), expert would edge ahead on recomputation and the combined-ratio check.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` (recipes.json line 1532) was served at call 2 and covers this item. Askamerica followed it well (claim extraction, primary report fetch, framing flags). Nothing from everyman or expert is missing from askamerica that a recipe could teach, other than the combined-ratio check, which is a content point, not a method. One minor point: expert recomputed the report's own ratios (59.1%, 27.6%, -22.2%) from the stated dollar figures, a cheap check askamerica did not do. `fact-check-a-news-article` could say to recompute any percent-change claim from the source's own endpoints. No warehouse table is involved, since the warehouse has no NAIC homeowners premium or loss series for 2021-2025 (`housing.homeowners_insurance_zip` ends 2022). Askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica ranks first; no actionable cause, with an optional note to the existing fact-check recipe to recompute percent changes from the source's endpoints.

## Corpus gaps stated

- "The warehouse has no 2021-2025 NAIC data (housing.homeowners_insurance_zip ends 2022)" (central claim 59%/28%; reason: graded true on the AFR report's analysis, not reproduced).
- Texas claim: "Warehouse cannot test 2025; it shows the 2021 spike." (Treasury FIO ZIP data covers 2018-2022.)
- Collins quote: "APCIA statement not found online"; "I could not find the statement or the figure"; CPI-U "is not a construction index". Also, the warehouse query for construction-cost series (`econ.fred_indicators`) returned a low-coverage diagnostic and no series was used.
- Schupak claim: "I tested no cost or risk series."
- 44% claim: "The U.S. News link the article cites timed out."
- "I did not open the full PDF" for the AFR report (provenance note, not a warehouse gap).
