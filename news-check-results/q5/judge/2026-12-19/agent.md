# Judge — news q5 — clsbluesky-2026-ipo-proceeds-230b-record-count-down-37pct, 2026-12-19

**Question/claim:** Fact-check the CLS Blue Sky Blog post (Foley & Lardner, 2026-12-18) on the record 2026 IPO year: about $230B raised through Dec 8, up about 533 percent, deal count down about 37 percent, three deals about 80 percent of proceeds.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (fingerprint markers present); askamerica used the fixed news-check dispatch prompt. A grep for "askamerica" in the everyman and expert answers found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Renaissance stats, press, SEC order, NBER | Renaissance via search snippets, GAO report read in full, PCAOB/SEC items, warehouse sec.stock_prices (to 2026-12-10) | Renaissance, CNBC, Wikipedia, GAO, SEC 33-11419, NBER |
| Vintage | Renaissance as of 12/19 | Renaissance as of a later cutoff; closes 12-10 | Renaissance 12/6-12/19 |
| Headline figures | $230.3B, 125 IPOs (-38.1%), ~80% concentration | $230.3B (+423%, not 533%), 125 IPOs, 79.4% (base) or ~90% (greenshoe) | $230.3B, +423% vs 533%, 79.4%, 125 vs 124 |
| Overall grade | 1 Pinocchio | 1 Pinocchio (engine report also 1) | 2 Pinocchios |
| Claims graded | 8 | 15 graded (about 20 in the table incl. fidelity) | 13 rows |
| Central claim verdict | Supported | Mostly true; concentration understated | Verified (79.4%) |
| Visual | none | dashboard.png (533 vs 423; close vs offer) | agent-dashboard.png |

## Verification

- Primary check. Renaissance Capital Stats page (fetched today): "$230.3 billion, up 423.0% from the same period in 2025"; "125, down 38.1%". Article text (fetched): "up about 533 percent from a year earlier"; "only about 124 companies priced IPOs through December 8"; "Many of the year's largest debuts now trade below their offering price."
- So the headline $230B, the record and the count fall (-37% vs -38.1%) are right. The +533% does not match Renaissance's +423.0%. The article's cutoff is Dec 8 and Renaissance's is Dec 19, so a different same-date base is possible, but a gap that large is not explained by 11 days. askamerica and expert both flagged it. everyman did not test it.
- Three-deal share: 75 + 81.3 + 26.5 = 182.8, which is 79.4% of 230.3. All three agree. askamerica added that the article's own greenshoe figures give about $206B (about 90%).
- "Trade below offer": askamerica used warehouse closes (ANT 116.20 vs $83, SPCX 139.22 vs $135, SKHY 124.62 vs $149) and graded partially false. expert reached the same direction from one aggregator, with different percentages (SpaceX +14%, SK hynix -11%). everyman did not check this claim.
- Stale vintage / wrong table: none found. The warehouse has no IPO-proceeds table, and askamerica said so.
- Rating consistency: askamerica's report.html says 1 Pinocchio; agent.md says 1 Pinocchio. No mismatch. The engine also shows Honesty 85/100 and Bias +57. The 1 Pinocchio is somewhat generous given the wrong lead statistic and one overreach. expert's 2 is better calibrated on that point.
- Open item for the orchestrator: askamerica's closes (sec.stock_prices, 2026-12-10) can only be confirmed by a live query. expert's SpaceX +14% differs from askamerica's +3.1%, since the dates differ.

## Ranking rationale

1. askamerica. Caught the wrong +533% and the "six times" gloss, checked the below-offer claim against warehouse prices, read the GAO report in full and found the gloss, and flagged the omitted 200,000-comment record. It marked two claims unsupported and two uncheckable with stated reasons rather than guessing. Weak points: 1 Pinocchio is lenient, and Renaissance pages failed to load, so figures came from snippets.
2. expert. Caught the 533% mismatch and the below-offer overstatement, and graded 2 Pinocchios. Fewer claims (13), no warehouse price check, and several points rest on secondary sources. It marked "~190 companies / $6B" as not checkable, which is fair.
3. everyman. Verified $230.3B and the count, but missed the 533% error, so the article's lead statistic passed as "Supported". It also skipped the below-offer claim and the GAO gloss. It noted its fetch tool returned only a summary, so no quotes were checked.

What would change the ranking: if sec.stock_prices closes prove wrong on a live query, askamerica drops below expert. If the 533% turns out to be a real Dec-8 same-date figure, expert and askamerica lose their lead error and the ranking turns on the secondary findings, where askamerica still leads.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica did what the existing recipe `fact-check-a-news-article` asks: extract claims, check with primary sources, use warehouse where it applies (sec.stock_prices for post-IPO prices).
- A pattern worth keeping: compare a stated percentage change against the agency's own stats page, and test the article's implied base year. askamerica did this in the claims.json windows_tested field. No new recipe is needed.
- Gap: the warehouse has no IPO proceeds or count table, so the central numbers needed web sources. SEC registration/prospectus filings (424B) are not a proceeds table.
- askamerica is #1, so no cause classification is required.

Proposed resolution: d — askamerica ranked first; the only open item is an IPO-proceeds dataset gap, which is a sourcing question rather than a recipe change.

## Corpus gaps stated

- "The warehouse has no IPO-proceeds table (search_catalog)."
- Renaissance 2Q26 quote ("like to see the window widen further for themes beyond AI and defense"): unsupported; "The Renaissance 2Q26 review would not load."
- "IPOs of $100 million or more posted solid double-digit gains" in Q2: unsupported; same source problem.
- 2024 $30B proceeds figure: "was not located."
- Comment File CLL-16, Atkins "minimum effective dose", conflict-minerals GAO statement: "not separately graded."
- The "37 of 53 $1B+ IPOs" endnote: "not verified."
