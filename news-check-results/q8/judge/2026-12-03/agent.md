# Judge — news q8, AP via WRAL "Storm brought mud, water rescues and a closed border crossing in Southern California and Mexico" (2026-12-02, updated 12-03), 2026-12-03

**Question/claim:** Fact-check AP's storm report: Long Beach received 4.06 inches on Dec. 1, breaking the December daily record (1974) and the all-time one-day record; Thousand Oaks recorded just over 10 inches (NWS), more than half its annual normal; at least three deaths; I-710 closed by flooding; Tijuana one dead, two missing. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three ran fresh today from composed prompts (everyman and expert carry both fingerprint markers); askamerica ran the production news-check prompt verbatim on the engine-dev jar. The WRAL page was updated overnight (new headline, same URL); askamerica fetched the updated text directly, expert worked from the same version, everyman could not load WRAL and checked a summary of an earlier AP version via ABC News.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 (claims accuracy); fidelity unscored | 1 |
| Long Beach 4.06 in | supported (secondary) | ACIS threaded series: 4.06 on 2026-12-01 | supported (secondary station table) |
| All-time one-day record | not addressed | ACIS period-of-record max is 4.06 on 2026-12-01; prior max 3.97 (2017-01-22); series from 1958 | medium-low, one secondary source |
| December record from 1974 | not addressed | 3.17 in, 1974-12-04 | not addressed (cites a 0.22 in date record) |
| Thousand Oaks just over 10 in | WPC 10.37 (secondary) | unsupported (no independent source) | NWS 10.11 / WPC 10.37 (press summaries) |
| Casualties, I-710, Tijuana | partly / not checkable | unsupported | not checkable |
| Visual | none | report.html, dashboard.png | agent-dashboard.png, agent-report.html |

## Verification

I read the raw ACIS results in askamerica's transcript: `StnData` for `LGBthr` with a period-of-record max reduction returns `[["4.06","2026-12-01"]]`, and the daily pull for Nov. 29 to Dec. 3 returns 0.21, 4.06, 0.03. So the all-time claim holds for the threaded Long Beach record. Its warehouse step is also consistent: `weather.ghcnd_daily` has no December 2026 rows, and its 2010-2025 max for Long Beach is 3.97, matching ACIS's prior record. Expert's "prior date record 0.22 in (1998)" and everyman's identical figure are a record for the calendar date Dec. 1, a different and much weaker comparison than the article's December and all-time claims.

Claim shape: the first delivery used a single rating although the Thousand Oaks figure is attributed to the National Weather Service and the Tijuana toll to officials. I resumed the same agent; the re-published claims.json carries `fidelity` (Thousand Oaks) and `subject_claims` with speaker "Tijuana officials", and the report shows both halves. Compliant after the fix.

## Ranking rationale

1. **askamerica** — the only persona to test the article's two record claims as written (December record and all-time), from the primary threaded station record, and to tie the warehouse's own maximum to the prior record. It left Thousand Oaks unsupported where the others found press summaries of the NWS figure, and it said plainly that the casualty figures rest on AP alone.
2. **expert** — confirmed both rainfall totals, Thousand Oaks better than askamerica, but checked Long Beach against a date record rather than the claims made, and rated the all-time claim low confidence.
3. **everyman** — checked an earlier version of the story via a summary, with the same date-record comparison and most other claims not checkable.

What would change it: a primary NWS storm-total product for Thousand Oaks would lift expert's half of the comparison, but not enough to offset askamerica's direct test of the central claim.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing new. The decisive move, querying ACIS threaded records for a city record claim when GHCN-D lags, is what askamerica already did, and the long-record gap is tracked in #1866 (ThreadEx) and the ghcnd 2025-2026 rewrite in #1494. Expert's Thousand Oaks figure came from press summaries of NWS preliminary totals, which are not a dataset to source.
