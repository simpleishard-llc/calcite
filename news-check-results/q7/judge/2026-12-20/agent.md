# Judge — news q7 nebraska-examiner-record-cattle-weights (States Newsroom / Investigate Midwest, 2026-12-16), 2026-12-20

**Question/claim:** Fact-check "America's cattle are bigger than ever. The animals are paying the price" (https://newsfromthestates.com/article/americas-cattle-are-bigger-ever-animals-are-paying-price). Central claims: steer carcass weight averaged 1,000 lb in the second week of November; the headline's welfare claim.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). A grep of the everyman and expert answers (agent.md, and expert agent-report.html) for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

Article access: the target URL returned 403 for all arms.
- everyman never read the article text. It used sibling versions (Investigate Midwest Feb 2026, Harvest Public Media Dec 2026), so it graded a different text and says so.
- askamerica read a full copy from the Wayback Machine (capture 2026-12-17). Coverage came from the real text.
- expert read the full text from the Investigate Midwest original (and a Kiowa County Press copy). Coverage came from the real text.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article text read | No (siblings only) | Yes (Wayback) | Yes (original site) |
| Data used | Web only: USDA via Investigate Midwest, Angus Assoc., Drovers | Warehouse: ag.ers_meat_supply_disappearance, econ.average_prices, ag.nass_livestock_inventory (inventory only, 1994-2025); web for the rest | Web: NASS Livestock Slaughter 2017 and 2025 summaries, NASS Cattle, Elanco, Tyson, NAAB, CNN |
| Vintage | Weekly figure dated Nov 2025 vs "Nov 2026" left unresolved | 2026 weekly and Jan 2026 inventory; prices through 2026 | Nov 14, 2026 week; 2017/2024/2025 annual |
| Pinocchio | 1 (provisional, low confidence) | 1 (engine report also 1) | 1 |
| Claims graded | 7 rows, plus a "not checkable" list | 12 | 25 claim groups |
| Central verdict | 1,000 lb is one week's steer figure, not annual; supported | TRUE, via Drovers citing USDA; AMS table not read | Verified, medium-high confidence, via Peel/Drovers; AMS behind 403 |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

Per-claim differences:
- Experior: askamerica "mostly false", expert "misleading". Both say the $200M / 80% figure is Elanco's 2025 result, placed in a 2024 paragraph. everyman did not reach it.
- Tyson $200M: askamerica "FALSE". expert "Unconfirmed". Both found only the 2022 Amarillo project.
- 1,432 lb live weight: askamerica "unsupported". expert "Verified" against the NASS 2025 Livestock Slaughter summary (1,432 lb, +33 lb vs 2024).
- Slaughter down about 1.5M head, 2025 vs 2017: only expert checked it (1,568.7k fewer, from NASS).
- Herd 86.2M, lowest since 1951: askamerica and expert both true.
- Imports and record prices: askamerica checked both in the warehouse. expert checked imports via the Argentine quota news and said prices were not pulled. everyman skipped both.
- Condemnation percentages (+20%, +44%, +36%): askamerica "unsupported", expert "not checkable". Both are calibrated. expert also computed the per-head rise (about +54% and +45%, from its own arithmetic).

## Verification

Central claim, checked myself with WebSearch. Beef Magazine reports FI slaughter data showing steer carcass weight 1,000 lb for the week ending Nov 14. Beef Central, citing Derrell Peel, says it was the first time steer weights hit 1,000 lb and heifers were 907 lb. Drovers carries the same numbers. I did not reach the USDA AMS table for that week. The search result I found covered a different week, and the year was not stated in the excerpts. The year (2026) fits the late-October 995 lb report. This supports all three arms' verdict that the 1,000 lb claim is true as a single weekly figure. everyman's caution that it is not an annual average is sound, but everyman dated its week to Nov 2025 per Drovers and could not reconcile it. askamerica and expert both anchor on Nov 14, 2026, which my search matches.

Numbers across arms:
- 86.2M head / lowest since 1951: askamerica "86.2M head, the lowest since 1951"; expert "86.2 million head on 1 Jan 2026 (lowest since 1951)". Match.
- 1,000 lb / 907 lb: askamerica "1,000 lb ... heifers at 907 lb"; expert "steers 1,000 lb, heifers 907 lb". Match.
- Experior year: askamerica and expert agree on the 2025 attribution; Elanco is quoted the same way by both.
- Live weight 1,432 lb: expert quotes NASS exactly; askamerica's own claim text matches that figure and it still graded it unsupported. That is a missed check, not an error.
- everyman's "890 lb average carcass, 1975 to 2024" and "931 lb steer 2024" fit expert's NASS steer dressed 931 lb (2024). Consistent.
- everyman says Belk's "almost doubled" looks overstated against USDA averages. That is a reasonable flag but it came from a sibling text, not the target.

Penalties:
- askamerica graded Tyson "false" on absence of evidence. Its own reason says "Assumes the Amarillo project is the one meant". "Unconfirmed" is the calibrated grade. This is a grade where no evidence was possible.
- askamerica missed the 1,432 lb live weight, the slaughter-head decline, the population claim and the beef-on-dairy claim that expert caught.
- everyman checked only claims in sibling text and missed the Experior-year and Tyson errors entirely.
- expert's "Verified" for the Lawrence 65% dressing claim is arithmetic on a quoted example; thin but harmless.

askamerica engine rating versus agent.md: report.html says "Rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch. claims.json holds 12 claims: 5 true, 1 mostly false, 1 false, 1 partially false, 3 unsupported, 1 not checkable. The headline says "3 claims could not be confirmed", but 4 claims are unsupported or not checkable (3 unsupported plus the Gleghorn quote). Minor count mismatch. The engine ran no Pinocchio-line issue to penalise.

Open items for the orchestrator (live query only): ag.ers_meat_supply_disappearance imports (3,725 / 4,635 / 5,388 million lb) and econ.average_prices ground beef ($5.39 / $6.09 / $6.80). I could not query the warehouse.

## Ranking rationale

1. expert. Read the real text, graded 25 claim groups, and used primary NASS slaughter summaries for live weight, dressed weight and head counts. It caught the Experior year error and kept Tyson at "unconfirmed". Its "not checkable" use is calibrated, and its limits note names every 403. Gap: no price or Census series pulled, and the central weekly figure came via trade press.
2. askamerica. Read a full Wayback copy and got the same Experior finding and same central verdict. It was the only arm to pull imports and record prices from the warehouse, with SQL logged. Weaknesses: only 12 claims, "false" on Tyson without evidence, and "unsupported" on a live-weight number that NASS publishes. Its coverage of the piece's claims is about half of expert's.
3. everyman. Never read the target text, said so, and graded provisionally with low confidence. It missed the two figure errors that both other arms found. Its caveat on the weekly-versus-annual point is useful, but coverage is thin.

What would change the ranking: if the Tyson "false" were backed by a Tyson statement, askamerica's grade would stand and the gap narrows. If a warehouse table held NASS slaughter weights and askamerica had used it, askamerica could reach #1 on the strength of query evidence.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article` in recipes.json covers the overall method; `surface-known-dissent-on-contested-claims` is nearby.
- Patterns expert found that askamerica did not: NASS Livestock Slaughter annual summaries (live weight, dressed weight, head slaughtered, 2017 vs 2025). No such table was used. calls.jsonl shows only ag.nass_livestock_inventory queries (inventory, 1994-2025) and the warehouse does not carry weekly carcass weights, per askamerica's own note.
- askamerica did a right thing worth keeping: it used the warehouse for imports and prices, which expert did not.
- Wrong: grading Tyson "false" on absence of a source. The recipe should say "no evidence either way" maps to unconfirmed.
- Cause classification: (a) data gap in the warehouse. Missing: the NASS Livestock Slaughter summary (annual live weight, dressed weight and head slaughtered by class). A web path to the NASS release also exists, so a small recipe note to search it is a secondary fix.

Proposed resolution: a — add a NASS Livestock Slaughter annual summary table (live and dressed weights, head slaughtered by class) so cattle-weight and slaughter claims are checkable in the warehouse.

## Corpus gaps stated

- "the warehouse does not carry weekly carcass weights" (central claim graded on Drovers, AMS table not read).
- "The warehouse table ag.nass_livestock_inventory covers only 1994-2025, so I graded this on the NASS release as reported by AgWeb" (herd lowest since 1951).
- Condemnation figures (+20%, +44%, +36%): "no public table exists in the warehouse or on the web pages I found" (claims.json: "Not in warehouse").
- 1,432 lb live weight: "No page read states a 2025 national live weight" (graded unsupported; NASS summary does state it).
- Packer discount threshold 1,000 to 1,100 lb: unsupported, no packer grid data found.
- Gleghorn "lungs and hearts" quote and other conference/podcast quotes: "an expert opinion and is not checkable here".
