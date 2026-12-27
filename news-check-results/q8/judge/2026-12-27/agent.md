# Judge — news q8, 2026-12-27

**Question/claim:** Fact-check of Capital Press, "Pacific Northwest sees pollination acreage, value declines" (Dec. 23, 2026). Central claim: paid pollinated acreage in the Pacific Northwest and Alaska fell 14.5% in 2026 to 171,000, and pollination value fell 17.3% to $13.1 million.

Rank: [everyman, expert, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
A grep of the everyman and expert `agent.md` files for "askamerica" returns nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio |
| Claims graded | 37 | 33 listed (1 of them "not checkable") | 32 |
| Central claim | True | True | Verified |
| Data used | NASS Dec. 2026 report | NASS Dec. 2026, Feb. 2026 and Dec. 2024 reports; warehouse diesel prices | NASS reports from 2017 to 2026; Quick Stats |
| Window | 2025 to 2026 | 2025 to 2026, plus 2024 as revised | 2025 to 2026, plus fee history from 2016 |
| Cherry $2.2M | Wrong ($2.1M) | Mostly true ($2.1M) | Wrong ($2.1M) |
| "In California ... 1.03 million acres" | Number true, three-state region | Mostly true; subhead shows it means almonds | Wrong |
| Almond fee per colony $209 to $193 | Named as a significant omission and USDA's headline | Listed as context; "Nothing found that is materially misleading" | Named as a material omission and the report headline |
| Visual | None | Two-panel chart (Region 5 value 2024-26; value by crop) | Dashboard with stat tiles and six charts |

## Verification

**Central claim.** I downloaded the NASS Cost of Pollination report of Dec. 11, 2026 (`cospol26.pdf`) and read its tables.
- Region 5 total, 2025: 200,100 acres, $15,864 thousand.
- Region 5 total, 2026: 171,000 acres, $13,125 thousand.
- These give -14.5% and -17.3%. The central claim is true. All three arms are correct.

**Other headline numbers**, checked against the same report:
- Colonies 271,000 to 219,500; price per acre $69.9 to $75.6; price per colony $58.5 to $59.8. All arms match.
- Cherry value is 2,101 thousand. This rounds to $2.1 million, so the article's $2.2 million is about 5% too high. All arms caught it.
- Almonds, Regions 6 and 7: 1,035,800 to 1,031,300 acres; 1,630,000 to 1,790,000 colonies; $209 to $193 per colony; $310 to $334 per acre; value 340,670 to 345,470. All arms match.
- All crops in Regions 6 and 7: 1,153,150 acres. Expert's figure is right.
- Sum of regional totals is 409,099 thousand for 2026 and 408,153 thousand for 2025. The 84.4% share holds.
- The report's first headline is the 8% fall in almond cost per colony.
- Sample size 15,092 to 13,564. The report points to Quick Stats for coefficients of variation. Expert reports finding none there for the rows checked; I did not verify this.

**"California" sentence.** The article has a subhead "Pollinating 1 million acres of almonds" (confirmed by fetch). The 1.03 million figure is almond acreage. The only fault is that USDA reports it for Arizona, California and Hawaii together. Expert's flat "Wrong" reads the sentence without its subhead and is too harsh. Askamerica and everyman are better calibrated.

**Canby.** A web search for the beekeeper and business found nothing placing them near Canby. Expert ("not established") and askamerica ("unsupported") are accurate about what they found. Everyman's "Supported" rests on a search summary of a page it could not open, which is weak.

**Brother link.** Askamerica and expert confirm it from a 2012 Capital Press feature. Everyman says it is consistent but not confirmed by name. Expert notes the source is the same publisher.

**Calibration of interview statements.** Everyman and expert mark personal observations "not checkable". Askamerica marks five statements "unsupported": the Canby location, the fewer-colonies remark, "our numbers were up", the 22 crops and the 2027 price plans. No arm graded any of them true or false without evidence. "Unsupported" reads harsher than the case warrants for a beekeeper's own operation.

**Askamerica rating and headline.**
- The engine rating in `report.html` is 0 Pinocchios. `agent.md` states 0. No mismatch.
- The page headline ends "1 claim could not be confirmed". `claims.json` marks five claims "unsupported". The headline count appears to cover only the author's own claims, and the headline does not say so. `agent.md` explains this; a reader of the report page sees "1".

**Askamerica warehouse use.** `agent.md` says the warehouse was used only for diesel prices. `calls.jsonl` also shows a query of `ag.nass_crop_production` (almonds, apples, cherries, pears; CA, OR, WA; 2023 on) with a `low_coverage:high` diagnostic. The log gives no row count, and the answer does not use or mention the result.

**Open item for the orchestrator.** Run that `ag.nass_crop_production` query and check whether the low coverage is a real gap.

**Not spot-checked.** Diesel prices, minimum wage figures, older NASS editions and the association pages.

## Ranking rationale

The three arms agree on the central verdict and on every regional number. They differ on the omission, the grade and calibration.

1. **everyman.** Correct central verdict. The widest claim list. It names the cherry error and the almond fee omission, and reports the per-acre rise beside the per-colony fall so the omission is not overstated. It labels the three-state figures without calling them wrong. Interview statements are marked "not checkable". It states the limit on how it read the article. Weak points: Canby "Supported" on a search summary, and no chart or prior-year context.
2. **expert.** The deepest evidence: fee history from 2016, the 2024 revision, crop table and a ledger of 32 claims. It catches the same error and omission. It loses first place on the "California" sentence, graded "Wrong" and repeated in the summary, the tiles and a chart panel. That gives a heading-level reading error the same weight as a real numeric error. Its agent.md also gives the per-colony fall without the per-acre rise.
3. **askamerica.** Correct central verdict, good handling of the California sentence, a confirmed brother link and useful 2024 context. It falls behind on the grade. It found a wrong cherry figure and states both almond price moves, but concludes nothing is materially misleading and gives 0. It does not say the per-colony fall was the report's own lead finding. The article has an almond section giving value and hives up, next to beekeepers who plan to raise prices, so leaving out the lower fee matters there. It does not change the Northwest finding, which is why the gap between 0 and 1 is small. The report headline's count of unconfirmed claims also understates the body.

**What would change the ranking.** Askamerica would move above expert, and close to everyman, if it had named the fee fall as the release's lead finding, counted it in the framing and graded 1. A judge who holds that an almond fee is outside a Northwest story would put askamerica first or second, since its California reading is the best of the three. Expert would move to first if it had graded the California sentence as loose wording.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: askamerica read the same release and had the almond fee figures, but treated the fall in the release's lead measure as background. `calls.jsonl` shows every report preview passed `misleading_framing` as `{"applies":false}`, so the omission did not count in the rating of 0. This was not a wrong table, a skipped source or a missing dataset. The margin is narrow and rests on one judgment about materiality.

## Recipe check

- Both unaided arms treated the release's own lead finding as the test for an omission. Askamerica reached the figure but not that test.
- `fact-check-a-news-article` covers this area. Its general rule counts "an omission that changes the conclusion". The fee omission does not change the Northwest conclusion, so that threshold allows askamerica's 0. A search of the recipe text for "lead finding", "own headline" and "omission" shows no step that compares the piece with the release's own lead finding.
- Proposed broadening, process only, as a separate trigger that applies even when the main conclusion stands: when a piece reports figures from a named release, read the release's title and highlights. If the piece reports the same subject (the same crop, place or program) but leaves out the measure the release leads with, and that measure moves in a different direction from the figures the piece gives, add a claim for the omission, grade it in the framing and set both measures side by side. Read it from the fetched release with `web_fetch`.
- Secondary item, separate from the ranking cause: the engine's headline count of unconfirmed claims should either cover all claims or say which speaker it covers.
- A good pattern already present in askamerica and worth keeping: reading a sentence together with its subhead before grading its scope.

Askamerica is not first. Cause class: (b), a reachable pattern not used.

Proposed resolution: b — broaden `fact-check-a-news-article` so an omitted lead finding of the cited release is tested and graded in the framing.

## Corpus gaps stated

1. "AskAmerica holds no pollination, honey or bee-colony table, so the report figures were checked against USDA NASS's own PDFs. A data request has been sent; new series typically take 24-48 hours." (`agent.md`)
2. "AskAmerica's warehouse holds no pollination table, so the report figures were checked against USDA's own PDFs. A data request has been filed." (`report.html`)
3. "not checkable here": "It's going to make people fallow some of their ground". Reason: "A belief about what growers will do in the future, which no evidence can yet test." This is a forecast, not a warehouse gap.
