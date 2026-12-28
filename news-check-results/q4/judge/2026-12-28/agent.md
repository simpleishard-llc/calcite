# Judge — news q4, 2026-12-28

**Question/claim:** November feedlot placements (1.51 million head, down 5%) were the lowest for any November since the series began in 1996. Article: https://www.foodworldnews.com/articles/82168/20261222/us-feedlot-placements-lowest-november-since-1996.htm

Rank: [everyman, expert, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A grep of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 1 Pinocchio | 0 Pinocchios (corrected by the orchestrator; the judge had written 1) |
| Claims graded | about 42 rows | 38 | about 45 items (not numbered) |
| Central claim | True (USDA states it) | True (NASS states it) | True (NASS states it) |
| Data used | NASS report, ERS outlook, BLS, DTN, Terrain | Same, plus warehouse WASDE, steer weights, Dec. 2025 state on-feed | Same, plus WASDE and a 2017-2026 placement series parsed from NASS releases |
| "Texas still holds the most" | **False** | True | Levels graded true; "still" not addressed |
| Beef and veal CPI +3.3% left out | Found | Found | Found |
| Nogales opened Nov. 30 | Flagged as misleading | Mostly true, notes the last day | Flagged as misleading |
| Visual | None | Two-panel chart | Six-panel board |

## Verification

**Central claim.** I downloaded the NASS Cattle on Feed release of Dec. 18 (cofd1226.pdf) and read its text. It says: "Placements in feedlots during November totaled 1.51 million head, 5 percent below 2025" and "Placements were the lowest for November since the series began in 1996." The national table shows 1,509 against 1,594 (thousand). All three verdicts are supported. No arm rebuilt 1996-2016. askamerica and expert both say so. everyman relies on the USDA statement and says that.

**Texas "still" leads.** The article says: "Texas still holds the most cattle on feed at 2.59 million head." The same release's state table (thousand head):

| State | Dec. 1, 2025 | Nov. 1, 2026 | Dec. 1, 2026 |
|---|---|---|---|
| Nebraska | 2,670 | 2,610 | 2,580 |
| Texas | 2,610 | 2,580 | 2,590 |

Nebraska led a year earlier and a month earlier. Texas passed it on Dec. 1. "Still" is false. everyman is right. askamerica graded the full sentence, with "still", as true. expert checked the three levels and the year-earlier comparison, never addressed "still", and so missed the error. askamerica's `agent.md` table row drops the word; the full sentence marked true is in `claims.json`. That entry carries `warehouse_value` "Dec. 1, 2025 on feed: TX 2,610,000; NE 2,670,000; KS 2,440,000" beside verdict "true". Its own query contradicted the word it certified.

**Other figures.** National inventory 11,528 against 11,727, marketings 1,512 against 1,520, the weight groups and the state placements match the release wherever an arm gives them (everyman shows five weight groups, with 900 lb and over combined). BLS Table 2 confirms beef and veal +3.3%, steaks +5.5%, ground beef +3.2%, roasts -0.1%, eggs -11.8%, food at home +3.1%. ERS (page dated Dec. 23) gives beef and veal +9.0% for 2026. The Dec. 18 Food World News article that askamerica cites does print that figure.

**Coverage.** everyman did not grade the opening claim that these feedlots supply most steaks and roasts, the Key Questions answer that this is not the lowest month since 1996, the line that beef is a large share of what restaurants and butchers buy, the claim of more live cattle coming from Mexico and Canada, or the 75,000 head placed at 1,000 lb or more. askamerica and expert graded them. everyman says its article text came through a fetch tool in excerpts. The full article text (read from expert's saved copy) confirms those sentences exist.

**Smaller points.**
- expert says "fell across the board" is false by state. The sentence sits in a passage about analyst expectations and weight groups, so this is a weak point. expert labels it "True by weight, false by state".
- expert's weekday adjustment (21 against 20) is labelled as its own calculation and is a fair addition.
- everyman marks pack-size pricing "not checkable here". It is a price claim, so evidence is possible in principle. This is minor.
- askamerica's "Unsupported" on beef's share of restaurant purchases states the search run. That use is acceptable.
- Open item for a live query: askamerica's steer dressed weights of 931 lb (2024) and 955 lb (2025) from `ag.nass_livestock_slaughter`.

**Engine rating.** `report.html` states "One Pinocchio" and `agent.md` states "One Pinocchio". No mismatch.

## Ranking rationale

1. **everyman.** It found the only false statement in the article, with the three-column table that proves it. It also raised the beef index and the Nogales timing. It has no chart, and it skipped a few minor claims. Those gaps weigh less than certifying a false sentence as true.
2. **expert.** Widest independent check: it rebuilt 2017-2026 placements, confirmed the five record-low months from each release, gave the port dates and flagged the Nogales placement in the story. It missed the Texas error: it checked the levels and the year-earlier changes without testing the order word. It ranks above askamerica because it did not certify the word itself, and it treats the Nogales placement more firmly.
3. **askamerica.** Clear report, 38 claims, correct central verdict, correct beef-index finding, honest limits. It missed the Texas error while holding the figures that show it. Its Nogales grade is softer than the others.

**What would change the ranking.** If askamerica had graded the "still" claim false, it would rank first or level with expert: its coverage is wider than everyman's. If "still" were read as only "Texas is on top now", everyman would drop to third on coverage and visuals. The article's own word and the release's table do not support that reading.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: an unread result. askamerica queried Dec. 1, 2025 on-feed inventory and got Nebraska above Texas, then graded "Texas still holds the most" as true. It bundled the order claim with the three level figures, so "still" was never tested on its own.

## Recipe check

everyman's pattern is worth teaching and askamerica did not reach it: a word of continuity ("still", "remains", "again", "keeps the lead") asserts the order in an earlier period too.

The existing recipe `fact-check-a-news-article` covers this in part. It requires a rank among places to be its own claim, tested by ranking every state. I searched its body for "still", "remain", "previous period", "prior period", "year earlier", "continu", "overtak" and "lead": no rule says that "still" or "remains" requires the same ranking for the prior period. It should be broadened.

Warehouse-native method:
- Split "X still leads in M" into two claims: X ranks first now, and X ranked first in the comparison periods (previous period and year earlier).
- Query `ag.nass_livestock_inventory` with `commodity_desc='CATTLE'`, `short_desc='CATTLE, ON FEED - INVENTORY'`, `agg_level_desc='STATE'`, one `reference_period_desc` at a time (first of the previous month, and the same month a year earlier), ordering all states by value.
- Take the newest month from the NASS release with `web_fetch` when the table does not hold it, and rank from the release's state table, which prints all three columns.
- Data trap: on-feed classes have one row per month, so never sum across `reference_period_desc`.

Cause class: (b), a reachable pattern not used. The data needed was in askamerica's own result and in the NASS PDF it fetched. A possible addition at the point of use is the claim guidance in `QuestionGuidance.java`, but the recipe change is the single proposed resolution.

Proposed resolution: b — broaden `fact-check-a-news-article` so that "still", "remains" and similar words become a separate claim that ranks the units in the earlier period as well as the current one.

## Corpus gaps stated

From `agent.md`, `report.html` and `claims.json`:

- "**Not in the warehouse:** monthly feedlot placements and marketings, and a CPI beef series. These were checked against NASS, ERS and BLS documents."
- "AskAmerica's warehouse has no monthly feedlot placements or marketings table, so those figures were checked against the NASS report, ERS and trade reporting." (report)
- "It has no CPI beef series, so beef prices come from BLS tables." (report)
- "**Not rebuilt:** the 1996-2025 November history." (A check not done, not a missing table.)
- "Carcass weights rose (warehouse data run through 2025; Terrain says they remain historically heavy)".
- Graded "not checkable here": "Restaurants and small butcher shops have more at stake". Reason: "This is a judgment about who has more at stake, with no measure of stake that evidence could test."

Notes on the stated gaps, from the schema files:
- Placements and marketings: `ag.nass_livestock_inventory` is fetched with `statisticcat_desc=INVENTORY` only, so this gap is real.
- CPI beef: confirmed from the schema. `econ.food_cpi` has a row filter that drops the beef and veal sub-series carried in the same BLS file, and the 33 series listed for `econ.inflation_metrics` include none for beef. `econ.average_prices` does carry beef price items in dollars, which askamerica did not query.
