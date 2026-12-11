# Judge — news q6 washex-faa-lost-271-controllers-shutdown, 2026-12-11

**Question/claim:** Washington Examiner (2026-12-10): FAA lost 271 of about 11,000 certified controllers during the 43-day 2025 shutdown, per FOIA records.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web summary of the article, AvWeb, Fortune, NPR | Warehouse transport.atc_facility_staffing, plus web (Fox5, WJLA, E&E News) | Web, FAA Workforce Plans 2025-2028 and 2026-2028 (search summaries), AvWeb, CNN |
| Vintage/window | 2025 coverage | Table snapshot as_of 2024-09-21 (10,730 CPCs); web for 2025-26 events | FY25 and FY26 plan figures (10,694 and 11,027 CPCs) |
| Headline figures | 271 not checkable; trainee loss 400-500 (Bedford); Duffy 15-20 a day | 271 unsupported; 684 projected CPC departures a year, about 81 in 43 days, so about 190 excess; 11,000 base matches 10,730 | 271 not checkable; 271 is 2.5% of workforce; FY25 total losses 1,460; shortage 1,536 |
| Overall Pinocchio grade | 2 (provisional, low confidence) | 2 (provisional) | 2 (provisional) |
| Claims graded | 5 (plus quotes noted as unseen) | 5 | 5 (plus rest of article not checkable) |
| Verdict on central claim | Not checkable here | Unsupported (no independent source) | Not checkable here |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim, checked by web search. The Examiner story exists and was syndicated (Newsmax, Yahoo and others). The syndicated summaries carry the same single FOIA source: 271 of about 11,000, from a request by a controller's spouse. They add detail the arms could not read behind the paywall: 131 terminated, 75 resigned, 39 early retirements, 10 disability retirements, and a 2018-19 shutdown comparison of 155. No agency table or independent outlet confirms the figure. So "not checkable / unsupported by independent evidence, but the Examiner did report it" is the right verdict. All three arms land there. None graded the claim true or false without evidence.

Other claims:
- 11,000 base: askamerica 10,730 (warehouse CPC on board); expert 10,694 and 11,027 (FAA plans). Both support "about 11,000". Everyman left it unverified.
- End date: askamerica and expert both say the shutdown ended Nov. 12, so the article's Nov. 11 is off by one day. Everyman accepted Oct 1 to Nov 11 without checking.
- Possible new shutdown: askamerica verified the Dec. 11, 2026 funding deadline (WJLA). Everyman left it unverified. Expert did not list it.
- Shortage: all three support it.
- Baseline: askamerica (684 a year, about 81 over 43 days) and expert (1,460 FY25 total losses) both gave a baseline. Askamerica's is tied to the same period length.

askamerica claims.json versus report.html versus agent.md: the engine rating in report.html is "2 Pinocchios (provisional)". agent.md states 2 Pinocchios (provisional). No mismatch. One framing flaw: the title line of both agent.md and report.html says the claims "are accurate, with misleading framing", while claim 1 (central) is graded unsupported. The headline reads kinder than the claim table.

Askamerica did not claim the paywalled body; it said only the lede was readable and the body was not graded. That is the correct handling.

Open item for the orchestrator: askamerica's 684 projected CPC departures a year (SUM of projected_attrition_yr1 at as_of 2024-09-21) needs a live query to confirm. The 2024 vintage is older than the 2025-26 plans expert used.

## Ranking rationale

1. askamerica. Covered five claims, including the funding deadline and the one-day end-date error. Used the warehouse for the 11,000 base and a per-period attrition baseline, which turns "271" into roughly 190 above normal. Cited the Duffy and Bedford figures. Stated the paywall limit. Weakness: the headline wording is softer than its own claim table, and the warehouse snapshot is from 2024.
2. expert. Correct verdict, good baseline from the FAA workforce plans (full-year losses 1,460, shortage 1,536), caught the end-date error. Thinner: it skipped the funding-deadline claim, and its FAA plan figures come from search summaries, not the documents.
3. everyman. Correct central verdict and good caveats on "lost", but it left the end date, the 11,000 base and the funding deadline unverified, and gave no baseline number beyond the 2.5% share.

What would change the ranking: if the live query shows the 684 figure is wrong, expert would move to first. If expert's plan figures were shown to be misread, askamerica's lead would widen.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe: `fact-check-a-news-article` (recipes.json line 1506) covers the extract-every-claim method. The "central claim is one study's estimate" recipe near line 1033 is also related. Askamerica did the right thing here. Expert's use of the FAA Workforce Plan multi-year CPC figures (FY25 end 10,694, FY26 end 11,027, target 12,563) is a pattern askamerica did not use. If the warehouse holds only one snapshot (as_of 2024-09-21), a refreshed or multi-year load of transport.atc_facility_staffing would let askamerica test the 11,000 base and the shortage with a time series. Askamerica is #1, so no cause class applies beyond a minor data-vintage note.

Proposed resolution: d — askamerica ranked first; the only follow-up is an optional refresh of transport.atc_facility_staffing beyond the 2024-09-21 snapshot.

## Corpus gaps stated

- "The catalog has no FOIA table." (claim 2, provenance of the FOIA request)
- "Warehouse: no table carries shutdown-period controller separations." (claim 1 context)
- Claim 1 graded "Unsupported": "no independent source was found" (a web finding, not a warehouse gap).
- Claim 2 graded "Unsupported": "no public FOIA log was found."
- Body of the article and any quotes: "not graded" because of the paywall.
