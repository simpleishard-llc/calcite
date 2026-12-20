# Judge — news q9 ipwatchdog-uspto-total-patent-inventory-1-28m-highest-since-fy1974 (IPWatchdog, 2026-12-16), 2026-12-20

**Question/claim:** IPWatchdog (2026-12-16) says USPTO total patent inventory is 1,280,373 (Nov 2026), "nears 1.3 million", the highest since at least FY1974, with oversight questions (GAO, Squires). Fact-check it and grade on the 0-4 Pinocchio scale.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). Grep of the everyman and expert answers for "askamerica": no hits. Neither unaided arm cites askamerica.ai.

Article access: no arm read the full text. everyman got search summaries and a NewsBreak teaser (403, archive blocked). expert got the RSS lede, the NewsBreak teaser and the comment feed (403, archive offline). askamerica got a search summary only (403, Wayback 404, no syndicated copy). Access was equal in kind; the difference is what each arm did with it.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | GAO-27-108491, PPAC snippets, Unified Patents; dashboard did not load | Warehouse patents.patent_operations_monthly, GAO report, Squires Senate testimony; dashboard HTML did not render | USPTO dashboard CSV (patents-main.csv), PAR FY2012/FY2014 tables, GAO, Unified Patents, UK IPO |
| Vintage | Nov 2026 claim unconfirmed; GAO to Aug 2026 | Jan 2025 to Oct 2026 warehouse | Sep-15 to Nov-26 dashboard; FY1992-FY2014 PAR |
| Headline figures | 838k to 756k backlog; attrition 2.9% to 7.6%; reexam/IPR counts | 837,928 (Jan 2025), 745,074 (Sep 2026), 747,372 (Oct 2026); pendency 26.2 to 29.0 months (+10.7%) | 1,280,373 exact; highest in all series obtained; prior peak 1,246,141 (FY2012); backlog 837,928 to 745,822 |
| Overall Pinocchio | 1 Pinocchio, provisional | None given (declined) | 0 Pinocchios, provisional |
| Claims graded | 5 (1 and 5 not checkable) | 4 (2 true, 1 true GAO, 2 unsupported counting central and tax claim; 5 rows with the GAO items merged) | 6 |
| Central claim verdict | Not checkable; "plausible" | Unsupported, not contradicted | True, exact; "since FY1974" verified to FY1992 only |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

askamerica claims.json holds 4 claims: central total-inventory (unsupported), Squires backlog (true), GAO fidelity (true), patent tax (unsupported). Counting is 2 true, 2 unsupported.

## Verification

Central claim, primary source: I fetched https://www.uspto.gov/dashboard/data/patents/patents-main.csv. The row "Total UPR Applications" ends `...1242664,1273647,1279983,"1,278,658",1278820,1280373`. The last value is Nov-26 = 1,280,373. Sep-15 is 1,147,595 and no earlier dashboard value exceeds 1,280,373. This supports expert's verdict exactly. The "highest since FY1974" part cannot be checked from the dashboard (series starts Oct-08, sparse before Sep-15). expert's PAR check back to FY1992 (peak 1,246,141 in FY2012) is the best available and it states the limit.

- expert: 1,280,373, Oct-26 1,278,820, Sep-26 1,278,658, Aug-26 1,279,983 all match the CSV row. Correct.
- askamerica: stated "The warehouse has no total-inventory series". The CSV above shows the total series exists at USPTO; the warehouse table only carries upr_unexamined_inventory. Its 837,928 and 745,074 figures agree with expert's 837,928 and 745,822 (different month, same source family). Open item for the orchestrator: confirm by live query that 745,074 (Sep 2026) and 747,372 (Oct 2026) are in patents.patent_operations_monthly. The Squires quote ("below 754,000", "almost 838,000") and the "patent tax" absence from testimony were not checked by me.
- everyman: the 838k to about 756k and 2.9% to 7.6% figures match the GAO figures expert also cites. everyman's 745,074 matches askamerica's warehouse value. Correct but secondary.
- Penalties: askamerica graded the patent-tax claim "unsupported" from a search summary alone; that is calibrated (not true/false) but it is a claim from a source it never read. everyman marked claim 4 (reexam/IPR) "VERIFIED" through secondary sources only; expert marked the same "True (secondary sources)" with medium confidence. everyman's label is stronger than its evidence. Neither unaided arm graded the central claim wrongly.
- Missed claims: expert alone caught the Bloomberg passage that the author revised after commenters objected. askamerica alone checked Squires's testimony claims directly. everyman and expert both covered reexam/IPR; askamerica did not.

Engine rating versus agent.md: the report.html header says "too few to rate"; the engine computed no overall rating. agent.md states "No Pinocchio rating is given". No mismatch. The deliver_report call refused once when the verdict stated "1 Pinocchio" and the rewrite removed it; that is engine behaviour.

## Ranking rationale

1. expert. It reached the primary file and confirmed the central figure exactly, with the correct caveat on the FY1974 clause. It graded six items, caught the Bloomberg correction, and flagged framing (record is small and flat, backlog down 11%). A provisional 0 Pinocchios is consistent with that evidence and states what is unread.
2. everyman. It could not verify the central figure and said so ("NOT CHECKABLE HERE"). It covered the GAO, attrition and reexam/IPR claims and gave a labeled provisional 1 Pinocchio. The rating is a guess on the central figure, but it is flagged as provisional. Its framing note (backlog vs total inventory) is correct.
3. askamerica. Its framing flag is the same as the others and its Squires and warehouse checks are real primary-source work. But the central claim stays unverified even though the primary file was reachable, it missed the reexam/IPR and attrition claims, and it gave no rating. Declining to rate was partly calibrated: the article body was unread and the central claim unverified, and the engine's own gate enforced it. But everyman and expert both rated provisionally with stated limits, and the rating-free output gives the reader less. I judge the refusal a coverage failure more than a calibration win: the central claim was checkable (expert did it with one CSV), so the cause of "too few to rate" is the unverified central claim, not a lack of evidence in the world.

What would change the ranking: if the live query shows askamerica's Squires figures fit and the patent-tax claim is in the article, askamerica could pass everyman. If askamerica had fetched the dashboard CSV it would have tied or beaten expert on evidence, since it also had GAO and the testimony.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Cause: the central total-inventory claim was left "unsupported" because the warehouse lacks the total UPR series and the web_fetch of the dashboard HTML returned no chart data; the CSV at uspto.gov/dashboard/data/patents/patents-main.csv was never tried. It also gave no rating.

## Recipe check

- Existing recipe: `fact-check-a-news-article` (served in call 2). It covers the news path. It did not push the agent to look for the agency's raw data download (CSV) when the dashboard page does not render.
- expert's pattern worth teaching: when a USPTO dashboard page shows no data, fetch the dashboard's data file (patents-main.csv) and read the named row. Warehouse-native method: add the "Total UPR Applications" row (and design total) from that file to patents.patent_operations_monthly as a measure such as upr_total_inventory, so the central claim is checkable by query.
- Also worth adding to the recipe: when the article body is unreadable, still give a provisional rating when the central claim is checkable and checked, stating the unread portion, as everyman and expert did.

Classification: (a) data gap in the warehouse. patents.patent_operations_monthly has upr_unexamined_inventory but no total-inventory measure, and the central claim of this article rests on it.

Proposed resolution: a — ingest the USPTO dashboard "Total UPR Applications" series into patents.patent_operations_monthly as a total-inventory measure so a total-vs-unexamined backlog claim is checkable by SQL.

## Corpus gaps stated

- "The warehouse has no total-inventory series, and the USPTO dashboard chart data did not render. No independent source was found." (central claim 1,280,373, graded unsupported).
- claims.json, central claim: "Total-inventory series not in warehouse; dashboard chart data not retrievable; no independent source found."
- Patent tax claim: "Not in Squires testimony text; no primary source found; search summary only." (graded unsupported; source access, not a corpus gap).
- Overall rating: "too few to rate"; article body unread (403, Wayback 404, no syndicated copy).
