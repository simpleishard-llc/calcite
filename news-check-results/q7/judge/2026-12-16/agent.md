# Judge — news q7 missouri-ag-fertilizer-cartel-nitrogen-470-to-1400, 2026-12-16

**Question/claim:** Fact-check the Farm Policy News article (Dec 11, 2026) "Missouri sues top fertilizer companies, alleges price fixing". Central claim: the Missouri AG sued eight fertilizer producers and groups on Dec 9 alleging a price-fixing cartel; complaint says nitrogen rose from about $470 to $1,400 per ton in 2021.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. Grep of the everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web: Agri-Pulse, DTN, KCTV5; AP, Reuters, AG release blocked | Warehouse search (no fertilizer series), then the 66-page complaint PDF, AG release, Agri-Pulse, DTN, AgWeb, X | Web: AP/KTAR, DTN, AG release, SupermarketNews, News Tribune; complaint not retrieved |
| Vintage | Dec 2026 | Dec 2026 | Dec 2026 |
| Pinocchio grade | 0 (says "0 to 1", picks 0) | 0 | 1 |
| Claims graded | 14 | 11 (9 true, 2 unsupported) | 17 |
| Central verdict | Suit filed Dec 9, verified; figures are allegations | True; allegation accurately relayed | Verified; $470 to $1,400 "not reconciled" |
| Visual | none | report.html with claim table | dashboard png and html |

## Verification

Central claim (suit filed Dec 9 by Missouri AG, E.D. Mo.): I fetched the AG release. It is dated December 9, 2026. It names Nutrien, Mosaic, CF, Koch and Yara and mentions Canpotex, IFA and TFI. All three arms support the verdict that the claim is true.

Price figure: the AG release gives nitrogen +95% in 2021 and does not contain "$470 to $1,400". Askamerica says it is verbatim in complaint para. 3 (p. 4) and that $470 to $1,400 is about +198%. I could not open the complaint. Everyman also found the 95% versus 198% tension via Agri-Pulse. Expert saw the same tension but left it unresolved and marked potash and phosphate "+$400" as not checkable, although the complaint text askamerica read has them. That is a missed primary source, not a wrong grade.

"Other states join" claim: askamerica and expert both could not confirm it (Reuters blocked); the AG release does not state it. Everyman did not list this claim at all. Askamerica graded it "unsupported", expert "not checked". Both fine.

Linville "net importer" quote: askamerica graded unsupported (own post only). Expert marked plausible, not verified. Everyman marked not checkable. All calibrated.

Askamerica engine rating (report.html): 0 Pinocchios. agent.md: 0 Pinocchios. No mismatch. claims.json holds 11 rows; the central ones are graded true with sources.

Open item: no warehouse number is in play (askamerica found no fertilizer price series), so nothing needs a live query.

## Ranking rationale

1. askamerica: only arm that read the complaint itself and quoted the price figure verbatim with page. Traced Willott and Linville quotes to AgWeb and X. Searched the warehouse first and stated honestly that no fertilizer price series exists. Caught the 95% versus 198% conflict and flagged "unsupported" where no source existed. Grade of 0 is defensible, though the unreconciled figures could argue for 1.
2. everyman: good coverage, 14 rows, mostly verified through Agri-Pulse and DTN. Found the 95% versus 198% tension and omissions (profit claim, Koch divestiture). Hedged grade ("0 to 1", then 0). Did not verify against the complaint and missed the "other states" and "net importer" claims.
3. expert: most rows (17) and the best calibration, and it fetched the AG release. But it left the headline price figure and potash/phosphate figures unchecked, and checked more claims against the AP syndication only. Stated "confidence: medium" and 1 Pinocchio for an unreconciled number it did not try to resolve with the complaint.

What would change the ranking: if the complaint PDF does not contain the quoted paragraph 3 text, askamerica loses its main edge and expert/everyman move up.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. Askamerica followed it: warehouse first, then primary documents. Everyman and expert did nothing that askamerica lacked. Askamerica ranks #1.

Proposed resolution: d — askamerica is #1; no actionable cause.

## Corpus gaps stated

- "There is no fertilizer price series. The only hits were barge fertilizer tonnage, EIA gas prices and ERS costs, and the FRED query returned zero rows." Graded claims against primary documents instead.
- Claim 5 (other states) "unsupported": Reuters unreadable, other sources silent.
- Claim 11 ("net importer and flush with gas") "unsupported": "no table or independent source read states the US nitrogen net-import position."
- "No independent price series backs the price claims."
