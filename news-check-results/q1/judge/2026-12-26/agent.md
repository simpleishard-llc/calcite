# Judge — news q1, 2026-12-26

**Question/claim:** Fact-check of "Naturalized Citizenship Approvals Plummet Across Nearly Every State" (Stateline via Governing, https://www.governing.com/urban/naturalized-citizenship-approvals-plummet-across-nearly-every-state). Central claim: USCIS naturalization approvals fell sharply, 70% in the caption, in nearly every state.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided arm mentions "askamerica" in its answer (nor does expert's HTML report), so neither leans on askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | USCIS N-400 field-office files, ACS 2024 | USCIS files via the Internet Archive, Stateline chart data, ACS 2025 | USCIS field-office and all-forms files, chart data, ACS 2025 |
| Window | Jan–Jun, plus Jan–Sep by state | Jan–Jun; Jan–Sep national; Jul–Sep for some states | Jan–Jun and Jan–Sep by state |
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | about 24 rows and findings, plus a list of uncheckable quotes | 32 | 34 items |
| Central claim | True (476,671 → 141,156, −70.4%) | True (same) | True (same) |
| 380,000 figure | Recomputed: 379,515 | Matched to the earlier story only | Recomputed: 379,515 |
| "48 states with data" | Not flagged as wrong | False | False |
| Processing time | "Unsettled", third-party trackers | 12.1 months, USCIS | 5.7 → 12.1 months, USCIS |
| Visual | none (CSV only) | dashboard and report | dashboard and report |

askamerica engine rating: `report.html` says One Pinocchio and `agent.md` says One Pinocchio. No mismatch. At call 123 the engine refused a draft that said "Two Pinocchios" and required One, so the published grade is the engine's rule and not the arm's first judgment.

## Verification

I downloaded the USCIS files and summed the national total rows.

| Quarter | Applications | Approvals (all) | Approvals (civilian) |
|---|---|---|---|
| Jan–Mar 2025 | 265,688 | 235,345 | 231,696 |
| Apr–Jun 2025 | 251,467 | 241,326 | 236,924 |
| Jan–Mar 2026 | 140,767 | 83,459 | 81,147 |
| Apr–Jun 2026 | 145,872 | 57,697 | 54,974 |
| Jul–Sep 2026 | 159,837 | 50,483 | 46,161 |

- **Central claim:** 476,671 → 141,156 is −70.4%. Applications 517,155 → 286,639 is −44.6%. All three verdicts of "True" are supported.
- **Q3 comparison:** "about 55,000" matches civilian Q2 (54,974); "about 51,000" matches all-applicant Q3 (50,483). All three arms caught the mixed bases.
- **Q3 state file:** the Jul–Sep 2026 field-office file has rows by state. The all-forms report does not. askamerica's "partially false" states this split; everyman and expert also report the state file.
- **Processing time:** the all-forms file shows 12.1 months for non-military N-400. everyman's "Unsettled ... 9.5 months" missed this primary figure. Pending is 826,104 + 14,471 = 840,575, as all three say where they give it.
- **Court record:** USCIS's alerts confirm that Rhode Island (*Dorcas*) vacated PM-602-0192 and PM-602-0194 (order June 5, judgment June 11) and that the California order enjoined them. All three say the article's "struck down" is wrong. askamerica does not name the Rhode Island court or give its date in `agent.md`. Its claim 5 (delays caused by the hold) also does not mention the vacatur.
- **Jan–Sep state figures** (from everyman's CSV): no state is up year to date; only Vermont rose in Jul–Sep; five states are down more than 80% (CA, ID, IL, MD, MN), plus Guam. Iowa is −18.2%, New Mexico −77.3%, Washington −73.3%, Oregon −71.2%. everyman and expert are right. askamerica did not compute these. It gives Iowa's Jul–Sep change (1,140 → 558), which is correct, but never says which of the article's thresholds fail over Jan–Sep.
- **Washington Jul–Sep:** Spokane approvals are suppressed ("D"). askamerica says "at least 2,405" (Seattle 2,376 + Yakima 29), which is correct. everyman's and expert's answers give Washington's −73% without that caveat.
- **"48 states":** the chart data hold 44 states and DC. 48 is reached only by adding three territories. expert and askamerica flag it. everyman explains the 48 as including territories but does not call "states" wrong.
- **Claims graded on thin evidence:** askamerica marks Corleen Smith's quote "we are definitely seeing a decrease" as True using statewide and national counts, though it is about one organisation's own work. It marks "six months ... now more than a year" True while saying the six-month part was not verified. It grades Gelatt's opinion-based quote "mostly true". everyman is more careful here.
- **Missed claims:** everyman's answer does not grade the "advocates called it deliberate" claim or the article's own statement that fear is another factor. askamerica leaves the Gleason quotes, personal details and Morrison's remark in "Not graded".
- **Headline wording:** askamerica's title says "1 claim could not be confirmed" while its tally has 3 unsupported. The answer then has to explain the difference to the reader.

No number I checked was fabricated in any arm.

## Ranking rationale

**1. expert.** Widest claim list, state figures rolled forward to September for every threshold and exception, 380,000 recomputed, processing time from the USCIS file, the "48 states" error, the field-office artifact behind the per-capita rank, and the civics test as a competing cause. Its flat "False" on the state-breakdown claim is less careful than askamerica's split. Its 2 Pinocchios is defensible but did not affect the rank.

**2. askamerica.** Correct central verdict, the most formal claim-by-claim coverage after expert, and primary evidence for processing time, the court order and the state file. It caught the "48 states" error, the unsupported "fear" statement, the suppressed Washington office and a fingerprint re-vetting step. Its weak points: no Jan–Sep state roll-forward, although it had the files; the 380,000 checked only against the earlier story; the Rhode Island ruling barely described; several quotes graded True on weak evidence.

**3. everyman.** Short, clear and careful about what cannot be checked. It did the Jan–Sep state work and recomputed 379,515, which askamerica did not. It ranks below askamerica on claim coverage and primary evidence: it left processing time unsettled, did not confirm the administration's "screening and vetting" quote, did not flag the "48 states" wording, and skipped two claims. The gap between second and third is narrow.

**What would change the ranking:** if state-level change over the newest period were weighted above claim coverage, everyman would pass askamerica. If askamerica had run the Jan–Sep state comparison and recomputed the 380,000, it would be level with expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns worth teaching, mostly from expert and everyman:

1. **Roll thresholds forward.** When a release newer than the article's window exists, rerun every named threshold, exception, count and rank on the longer cumulative window, not only the national total or the named places. This is the main thing askamerica did not reach. `fact-check-a-news-article` covers claim extraction and trend tests; a keyword grep for newer or later release wording found no step that requires this. Broaden that recipe.
2. **Recompute a relayed difference.** When a piece repeats a difference ("N fewer") from an earlier analysis, recompute it from the source series on each population basis before grading. `fact-check-a-news-article` is the place; `compute-the-share-yourself-when-you-already-have-the-counts` is related.
3. **Court stage.** Already covered by `legal-claims-need-the-stage-and-the-effective-date-clause`. A small addition: when a policy is described as still causing an effect, say whether any court has vacated or enjoined it.

Warehouse-native method for items 1 and 2: there is no N-400 table. Fetch each quarterly file with `web_fetch`, load the state rows with `define_dataset`, then use `query` to sum by state for both windows (same quarters in each year), keep a flag for suppressed cells, and compare every state against each threshold the article names.

Cause of askamerica not being first: (b). The files needed for the state roll-forward were among those it cited. The missing N-400 table is a real gap and was reported (`report_issue`, sourcing), and it raised the effort needed, but it did not block this step. One input for the full 380,000 recomputation, Oct–Dec 2025, was not retrieved.

Proposed resolution: b — broaden `fact-check-a-news-article` so that when a newer period than the article's exists, every named threshold, exception and rank is recomputed on the cumulative window with matched periods.

## Corpus gaps stated

- "The AskAmerica warehouse has no naturalization (N-400) table." (`agent.md`)
- "AskAmerica does not hold naturalization data. A data request was sent; a new data series typically takes 24-48 hours to become available, so check back then." (`agent.md`)
- "The warehouse holds no N-400 table, so approval figures come from USCIS spreadsheets retrieved from the Internet Archive because uscis.gov refused the fetch." (`report.html`, Limits)
- Filed issue: "No USCIS N-400 naturalization data (quarterly field-office or all-forms) in the warehouse". (`calls.jsonl`, call 69)

No claim was graded "not checkable here" for a missing table.

Note for the orchestrator: the "24-48 hours" availability statement is a promise I could not verify. No open item needs a live warehouse query to settle the ranking.
