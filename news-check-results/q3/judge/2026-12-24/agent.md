# Judge — news q3 Brownfield Ag News, ethanol production and first weekly imports since 2023, 2026-12-24

**Question/claim:** Fact-check https://brownfieldagnews.com/news/ethanol-production-pulls-back-after-record-high/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A search for "askamerica" in the everyman and expert answers (and the expert report) finds nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 0 Pinocchios | 0 Pinocchios | 0 Pinocchios |
| Claims graded | 10 | 12 (11 true, 1 mostly true) | 10 (claim 3 split) |
| Central claim (pullback after record) | True | True | True |
| Data used | EIA weekly pages, STEO, WASDE, RFA, Growth Energy | Warehouse (stocks by region, corn crop), EIA pages, WASDE, RFA | EIA pages, API and overview PDF, RFA weekly note, RFA trade, Growth Energy, EIA monthly, WASDE, NASS calendar |
| Window | Week to Dec 18; Dec WASDE | Same, full weekly series for the record | Same, full weekly series |
| "First imports since Sept 2023" | Fact true, RFA attribution not checkable | True, RFA remark not found | True, RFA remark quoted |
| "Industry expects demand" | Not checkable attribution, partly supported | Mostly true | Unattributed, no matching statement |
| Visual | None | Two-panel chart and HTML report | Multi-panel dashboard and report |

askamerica rating check: the engine report says 0 of 4 and `agent.md` says 0. No mismatch.

## Verification

Checked against primary sources today:

- EIA weekly production: 1,205 (Dec 11), 1,190 (Dec 18), released Dec 23. The earlier high shown for 2026 is 1,196 (Jan 9). This supports the "true" verdict on the central claim in all three arms.
- EIA weekly imports: 7 on Dec 18, zero on Dec 4 and 11; the last nonzero weeks before were Sept 1 (22) and Sept 15, 2023 (20). All three arms are right.
- RFA weekly note (constantcontact): "Imports of ethanol totaled 7,000 b/d, marking the first recorded weekly imports since mid-September 2023." Expert quoted it correctly. everyman and askamerica both said they could not find it. It was public.
- The article itself (read only as a fetch-tool summary) matches the claim lists. No arm missed a factual claim.

Not re-checked by me: stocks by region, exports, and the WASDE corn lines. The arms agree on them. askamerica's warehouse stock values (24,121 to 24,580; East +448, Midwest +31, Rocky Mountain +12, Gulf -27, West -4) match the expert's EIA figures. No live-query item is open.

No fabricated figure found. No stale vintage or wrong-table pick found. askamerica used the current-estimates table for the 2026 corn crop.

Smaller points:

- askamerica graded the whole RFA claim "true" while saying it had not found the RFA remark. The verdict turned out right and the gap was disclosed. everyman's split (fact true, attribution not checkable) was better calibrated.
- askamerica's "mostly true" on "industry expects" rests on one trade group and a September export comment. Expert's "unattributed, no matching statement" is the safer reading.
- The askamerica report shows "Bias +100/100 — too few errors to characterize" beside a single "mostly true". A reader may not understand that line.
- Monthly import totals differ by source (RFA under 0.5 million gallons through October; Growth Energy far higher for shorter periods). Expert and everyman both show this. askamerica only says small imports occurred earlier in 2026.

## Ranking rationale

1. **expert.** Only arm that confirmed the RFA attribution from RFA's own text. It shows the monthly import conflict and says it could not reconcile it. It gives the Jan 4 NASS corn-use release beside the Jan 12 WASDE date. It notes the EIA outlook was finalized before the E15 signing. It adds blender input and gasoline supplied for the demand sentence. Its dashboard carries the most context. The write-up is long, which earns nothing by itself.
2. **askamerica.** Close to everyman. It has per-claim sources, regional stocks from the warehouse with the query shown, the prior record (1,196) checked over the whole series, the Grain Crushings caveat on "next estimate", RFA statements tested for the demand line, and a chart. It is weaker on import context and leaves the E15 signing out of its omitted-context list, using it only as support for claim 11.
3. **everyman.** Correct on every number. It is better than askamerica on the RFA attribution, the import caveat (about 2 million gallons for the week, monthly sources in conflict), the E15 omission and the corn stocks table. It misses the NASS release, has no visual, and read the Jan 12 date from a search result. Like askamerica, it used ChiniMandi for year-earlier export figures.

The second and third places are close. askamerica is ahead on claim-level evidence and presentation; everyman is ahead on context and on one calibration point.

**What would change the ranking:** If a reader weighs import and E15 context and attribution calibration above claim-level sourcing and the chart, everyman would pass askamerica. askamerica would challenge expert if it had quoted the RFA weekly note and set the monthly import data beside the weekly "first since" claim.

## Severity invariant

No flag. askamerica ranks above everyman, narrowly.

## Recipe check

Worth teaching, from expert:

- Trade associations often publish weekly commentary as an email newsletter that is not on their website's news pages. Search a distinctive phrase plus the week-ending date to find it before saying the attributed remark was not found.
- For a "first imports or exports since" claim built on a weekly estimate, set the monthly customs-based figures beside it and say whether they agree.
- For a "next USDA estimate" line on crop use, separate the forecast release from the measured-use release. askamerica already did this.

`fact-check-a-news-article` covers the first two in part: it requires finding the attributed body's own statement, and it requires an independent government series for a trade association's "first time" figures. The attribution rule is worded around agencies, offices and officials. Broaden it to associations and their weekly or newsletter editions, process only. No new recipe is needed.

Cause of askamerica not ranking first: (b). The warehouse lacks the weekly ethanol production, import and export series, but askamerica got the same figures from EIA pages, so that gap did not decide the placement. The RFA note and fuller import context were reachable by web.

Proposed resolution: b — broaden `fact-check-a-news-article` so an association's attributed remark is searched in its weekly or email commentary (distinctive phrase plus week date) before it is reported as not found, and a weekly "first since" trade claim is set beside monthly trade data.

## Corpus gaps stated

- "The weekly EIA ethanol production and trade series are not in AskAmerica. A data request was sent; new series typically take 24-48 hours." (`agent.md`)
- Sourcing request filed through `report_issue`: "EIA weekly fuel ethanol production, imports, exports and blender inputs are not in the warehouse". The body says `energy.eia_petroleum_stocks` holds weekly ethanol stocks only.
- No claim was graded "not checkable here" by askamerica.
