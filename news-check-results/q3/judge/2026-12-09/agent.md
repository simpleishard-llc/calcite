# Judge — news q3 (Fortune, Goldman AI layoffs vs data-center construction jobs), 2026-12-09

**Question/claim:** Fortune, 2026-12-04: Goldman Sachs economists count 208,000 AI-attributed layoffs (May 2023 to Oct 2026) against 319,000 data-center-exposed construction jobs added above trend since 2022. Is the piece accurate?

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both fingerprint markers (composed by compose_prompt.py); askamerica used the product's own news prompt verbatim. askamerica was resumed once for a claim-grouping fix only (Curtis and Challenger quotes moved to subject_claims). Its engine restarted during the resume, so it re-ran fetches and swapped two 403 sources on the Goldman claim for readable pages; verdicts unchanged. calls.jsonl holds two sessions. Grep for "askamerica" in the everyman and expert answers and expert report found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; secondary outlets (IBTimes etc.), Fortune June piece, BLS via press | BLS release and table B-1 read directly, warehouse econ.fred_indicators PAYEMS, CBS, TheStreet, Fortune June, Census story | Web only; IBTimes, Fox Business, Stateline, TradingEconomics, HCA Mag, Fed note |
| Vintage | Nov 2026 payrolls, Challenger to Oct | Same | Same |
| Overall grade | 1 Pinocchio | 0 Pinocchios (engine and agent.md agree) | 0 Pinocchios |
| Claims graded | 12 rows (8 supported, 4 not checked or not checkable) | 10 (5 true, 3 unsupported, 1 opinion not checkable; 2 are speaker quotes, one true, one unsupported) | About 8 groups (4 confirmed, 3 not checkable lines) |
| Central claim verdict | Supported, secondary only; Goldman note not found | Unsupported, not false (Goldman note not public) | Confirmed at medium-high confidence, secondary only |
| Extra checks | Flags apples-to-oranges pairing; -6,000 within sampling error | Flags "new jobs" framing and May-to-October swing; checks Curtis and Challenger quotes; checks 8.8k and 6.5k | Notes Challenger 121,401 YTD differs from Goldman measure; says not misleading |
| Visual | None | dashboard.png and report.html | agent-dashboard.png and report |

## Verification

Central claim. I searched the web. Many outlets (IBTimes, Startup Fortune, wisevoter, urgent.news, inkl, others) relay the 208,000 and 319,000 figures and credit Sarah Dong and Joseph Briggs. They describe 319,000 as a deviation from trend, not a headcount. I found no primary Goldman page. So the figures are corroborated by secondary relays and not by a primary source. everyman and expert are right that relays exist. askamerica's reason, "The only appearance of 208,000 is Fortune's own headline", is wrong as a statement of the web; its grade "unsupported, not false" is still defensible because no primary source was readable, and it did not call the claim false.

Payrolls and Challenger. All three agree: -6,000 in November, 78,000 combined revision, Challenger 38,579 (May), 1,265 (October). Only askamerica read the BLS release and table B-1 and matched the warehouse series (Oct 159,215k, Nov 159,209k, a -6k change). Only askamerica confirmed +8,800 specialty trade (3.2 + 3.3 = 6.5) and the Andy Challenger quote verbatim at CBS. everyman marked the 8.8k "Not checked here". expert did not mention it.

Quote claims. askamerica graded the Curtis quote unsupported (paywalled). The others did not address the Curtis or Challenger quotes. A claim the others missed counts for askamerica.

Over-confident points. expert gave 0 Pinocchios after not retrieving any primary page and leaving four claims uncheckable; it also called the pairing "not misleading as written". everyman's 1 Pinocchio is closer to calibrated, and its misleading-context flags are good. askamerica's May Challenger figures rest on search summaries, which it states.

Engine rating versus stated grade. report.html: "Rating: 0 Pinocchios on the engine's claim-level scoring"; agent.md: 0 Pinocchios. No mismatch. (An earlier first-session attempt stated 1 Pinocchio and deliver_report refused it; the final text matches.)

Open items: none that needs a live query. The PAYEMS match was read from calls.jsonl rows (18 rows), not re-queried.

## Ranking rationale

1. askamerica. Widest claim coverage, includes both quotes, the only arm that read BLS directly and used the warehouse, calibrated "unsupported, not false" on the Goldman, capex and Census items, and strong misleading-framing section. Weakness: it missed the secondary relays of the central claim and stated a false reason for the gap.
2. everyman. Broad claim table, honest "not checked" labels, best catch of the sampling-error and apples-to-oranges framing, calibrated 1 Pinocchio. No primary sources, missed 8.8k and quotes.
3. expert. Correct figures but thinner coverage, no quote checks, medium confidence yet 0 Pinocchios, and a "not misleading" call that ignores the headline pairing.

What would change the ranking: a primary Goldman note supporting the figures would favor expert and everyman's central verdict and weaken askamerica's "unsupported". A finding that the Curtis quote is false would raise askamerica further.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Pattern worth teaching: when the primary note is not public (Goldman tracker), search for independent outlets that relay it and cite them as secondary corroboration, instead of stating the figure appears nowhere else. Existing recipe: `fact-check-a-news-article` (step 1 covers finding another outlet's copy of the article, but not relays of a non-public source report). A small broadening is warranted: when a claim rests on a non-public report, web_search the headline figure and name the relaying outlets in `reason`, keeping the verdict "unsupported" if no primary page is readable. askamerica is #1, so no loss cause applies.

Proposed resolution: b — broaden fact-check-a-news-article so a non-public-source claim records secondary relays and never asserts the figure appears only in the article.

## Corpus gaps stated

- "The catalog has no Goldman or Challenger data." (limits section)
- "Only the payroll claim could be checked against the warehouse."
- Central Goldman claim: "Goldman tracker is not public. The only appearance of 208,000 is Fortune's own headline." (why_no_page: "Goldman note is not public; Goldman's insights page lacks the figures and the third-party relay returned 403.")
- Capex/GDP/60% claim: "Not found in any accessible source; the warehouse holds no Goldman data."
- Census 25.0%: "Census BTOS data tables for the latest wave were not reached."
- Curtis quote: "Note is paywalled; the public page fetched lacked the text."
- Opinion claim: "not checkable here" ("An interpretive judgment no data can settle").
