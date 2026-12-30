# Judge — news story q1, 2026-12-29

**Question/claim:** Fact-check Patently-O, "333,000 Utility Patents, 54,400 Design Patents, and a Record Year-End Surge" (Dennis Crouch, Dec 29, 2026). Central claim: the USPTO issued about 333,000 utility patents in calendar 2026.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim. No unaided arm mentions askamerica or cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Patent-number ranges from the Official Gazette, Google Patents spot checks, author's earlier posts | `patents.patent_grants` (2010-2025), USPTO FY2026 Workload Tables, Patent Digest weekly counts | USPTO Patent Public Search counts by issue date, Workload Tables Table 6, Gazette ranges as a cross-check |
| Window | Through Dec 29, 2026 | Observed through Dec 22; Dec 29 inferred | Through Dec 29, 2026 |
| Utility 2026 | 335,849 gross, about 332,500 net | About 325,700 through Dec 22, plus an assumed 7,300 | 332,548 |
| Change from 2025 | +2.2% | +2.2% to +2.4% | +2.31% |
| Design 2026 | 54,493 gross | Not found | 54,427 |
| Nine-week average | 8,000 gross, about 7,920 net | 8,016 over 8 of 9 weeks | 7,925 |
| Weekly average before | 6,136 gross | About 6,090 | 6,075 |
| Claims graded | 14 rows: 12 true (one "missing context"), 1 consistent but not fully verifiable, 1 not checkable | 11: 9 true, 2 unsupported | 14, all true |
| Central claim | True (estimate) | True (estimate) | True |
| Overall grade | 0 Pinocchios | 0 Pinocchios | 0 Pinocchios |
| Visual | None | Two-panel board | Seven-part board |

## Verification

**Central claim, checked by the judge.** I counted the patent numbers listed in all 52 Official Gazette issues for 2026 (patentsgazette.uspto.gov, week01 to week52).

| Measure | Judge's Gazette count (gross) | everyman | expert (net of withdrawn) |
|---|---|---|---|
| Utility, 2026 | 335,819 | 335,849 | 332,548 |
| Design, 2026 | 54,522 | 54,493 | 54,427 |
| Utility, Jan 6-Oct 27 | 263,817 | 263,848 | 261,223 |
| Utility, Nov 3-Dec 29 | 72,002 | 72,001 | 7,925 a week |

My count may include a few stray older numbers listed in an issue. It supports "true" for the central claim. It also supports "true" for the design total of about 54,400. The gap between gross and net is about 1%, as both unaided arms said.

- **everyman's weekly table:** eight of nine weeks match my count exactly. Dec 22 is 7,509 against my 7,510. Its Dec 8 figure, which it said was derived, is also right (5,885).
- **Fiscal year:** USPTO Table 6 shows utility 315,456 (FY2026) against 327,665 (FY2025), or -3.7%. expert and askamerica quote these. everyman used the author's 315,825 and -3.8% and said it did not recount FY2025.
- **Fiscal design record:** Table 6 shows 54,678 against 51,825. askamerica and expert both have 54,678.
- **53 against 52 weeks:** fiscal 2025 had 53 issue Tuesdays. everyman and askamerica report this. expert does not, which is a real omission.
- **askamerica's Jan-Oct comparison:** 269,982 for 2025 includes withdrawn patents, while its 2026 figure rests mainly on net counts. expert's like-for-like 2025 figure is 269,305. The verdict does not change.
- **askamerica's record test:** 69,175 (Oct 27-Dec 22) includes some plant and reissue patents. The margin over 65,690 is far larger than that. The verdict holds.
- **askamerica's headline sentence:** it says the claims about "design patents" are "accurate", then says two claims could not be confirmed. Those two are the design claims. The sentence contradicts its own table.
- **Rating match:** `report.html` shows "My rating: 0 Pinocchios" and Honesty 100/100. `agent.md` says 0 Pinocchios. No mismatch. I found no separate engine-computed Pinocchio number in the report text.
- **Fabrication:** none found in any arm.

Open item for the orchestrator: confirm by live query that `patents.patent_grants` has no 2026 rows and no design patents, and that Q4 2025 net utility is 80,254 and the 2019 nine-week peak is 65,690.

## Ranking rationale

**1. expert.** It counted issued patents directly, through the day of publication, for every claim. It tested the "record" against every issue week from 2010 to 2026 and said the earlier years were ruled out by inference. It also checked the 20 chart values. It alone found that design patents slowed at year end (731 a week against 1,113 earlier), so the headline's "surge" is utility only. Its weak point is the missing 53-week caveat on the fiscal-year drop.

**2. everyman.** It reached the right verdict on both headline numbers from the Gazette's own numbering, and my count confirms its figures. It explained gross against net, gave the 53-week caveat, and showed that the first surge week was unusually large. It was honest that the record claim was only partly tested. It is below expert because it relied on spot checks for 2025, took the fiscal figures from the author, and could not read the chart.

**3. askamerica.** Every verdict it gave is defensible, and its record test for 2010-2025 is stronger than everyman's. But it left the design total and the design record "unsupported". The design total is in the article's headline, and both other arms confirmed it from USPTO sources. Its central figure also depends on an assumed Dec 29 issue and a third-party weekly series, though the Dec 29 Gazette was already out. It was open about both limits.

**What would change the ranking:** a confirmed design count and an observed Dec 29 figure would put askamerica level with or above everyman, because its weekly record test is better.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: the warehouse table has no 2026 grants and no design patents, so the connector could not test either headline number. The web fallback was incomplete. The call log shows a fetch of the Gazette patent page for week 51, but none for week 52 or week 01. It searched the notices pages for design numbers instead. The needed ranges are in the week 01 and week 52 pages. They sit in page script, so the fetch tool may not show them as text; I did not test that.

## Recipe check

- everyman's pattern is worth teaching: patent numbers are issued in sequence, so the first and last number of a period give a gross count, about 1% above the net count.
- `fact-check-a-news-article` covers the general process. `live-api-pull-when-headline-figure-is-stale` covers going to the agency when the table lags. Neither covers patent numbering or the withdrawn-patent basis.
- `patent-table-inventor-vs-assignee-basis-must-be-verified` is about geography and does not apply.
- A short new recipe would help once the table is filled. Process only: count `patents.patent_grants` by `patent_type` and `patent_date`; choose `withdrawn = false` or all rows, and use the same basis for both periods; count distinct issue dates in each period before comparing years; for a "record run" use a rolling sum over issue dates; check `MAX(patent_date)` first.
- A recipe alone would not fix this loss, since the rows are not there.

Cause class: (a). A same-day issue would still need a web check after the table is filled.

Proposed resolution: a — load 2026 utility grants and all design patents into `patents.patent_grants`, which now stops at 2025 and holds no design patents.

## Corpus gaps stated

- "The warehouse (patents.patent_grants) covers 2010-2025 and has no design patents."
- "Design patents about 54,400": "Unsupported (not confirmed)". Reason: "No calendar-2026 total found; FY2026 is 54,678".
- "Design patents a new record": "Unsupported (not confirmed)". Reason: "Official record for fiscal 2026 only".
- "December 29 is inferred, not observed."
- "A request to add 2026 and design-patent grants to the warehouse was sent".
- The paywalled part of the article was "unchecked". This is an access limit, not a corpus gap.
