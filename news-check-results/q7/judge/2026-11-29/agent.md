# Judge — news q7, InForum / Duluth News Tribune "Minnesota sees latest first snow on record" (2026-11-25), 2026-11-29

**Question/claim:** Fact-check the article: Duluth's Nov. 22 snow was the first measurable snow anywhere in Minnesota this season, the latest statewide first snow on record (previous record Nov. 10, 1953, Babbitt); it was Duluth's fifth-latest first snow; snow has fallen as early as Sept. 18 in Duluth; Climate Central warming figures (fall +5.7 F, winter about +6 F since 1970); quotes from Kenny Blumenfeld (State Climatology Office) and Cory Rothstein (NWS), including the El Niño attribution. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Minnesota DNR Climate Journal "Record-Late First Snows"; NWS Duluth; Climate Central | Warehouse `weather.ghcnd_daily`, `weather.climate_area_monthly`; RCC-ACIS StnData (Duluth 1949-2025); NWS Duluth; Climate Central; DNT | NWS normals pages only |
| Overall grade | 1 | 0 | 2 (provisional, low confidence) |
| Statewide record Nov. 22 | verified (DNR) | true: warehouse shows latest statewide first snow 2010-2025 was Oct. 31; pre-2010 rests on the office's statement | not confirmed |
| Prior record Nov. 10, 1953 | verified (DNR); Babbitt not named | unsupported | not confirmed |
| Duluth fifth-latest | not checkable | true: ACIS shows exactly four years (1963, 1964, 1999, 2004) with no snow through Nov. 21 | not confirmed |
| Fall +5.7 F | page now says 5.6 F | mostly true, page now 5.6 F | not checkable |
| "Rival warmest fall" | n/a | unsupported: Sept-Oct tied 3rd warmest since 1895; November not published | n/a |
| El Niño as main driver | not checkable | unsupported | not checkable |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Askamerica's Duluth fifth-latest check is a direct count from station data (ACIS StnData, 1949-2025): four earlier-than-Nov. 22-free seasons, so Nov. 22 ranks fifth. The article's own "latest was Nov. 26, 2004" sits inside that set. No other arm tested this claim.

Everyman found the DNR State Climatology Office's own Climate Journal entry confirming the statewide record and the Nov. 10, 1953 prior date. Askamerica did not find that page and graded the prior record unsupported. That is askamerica's clearest miss: the primary source existed and an unaided arm reached it.

The warehouse could not test the 2026 event itself: `weather.ghcnd_daily` has no 2026 rows on the eval stack. Already tracked as open #1494 (comment added). `climate_area_monthly` gave askamerica the Sept-Oct statewide ranking, which it used to grade the "rival warmest fall" quote unsupported pending November; that is a careful use of the data.

Expert reached almost nothing beyond NWS normals and graded 2 Pinocchios on "unverified, none contradicted". A higher Pinocchio count for claims it could not check is a miscalibration: unverified is not misleading.

Shape: Rothstein and Blumenfeld statements are `subject_claims` with speakers; the Climate Central figure is `fidelity`. Compliant.

## Ranking rationale

1. askamerica. Tested the most claims with data (Duluth ranking from station records, statewide pattern 2010-2025, Sept-Oct ranking), caught the 5.7/5.6 update, and graded unverifiable quotes unsupported. Missed the DNR page that confirms the prior record.
2. everyman. Found the primary statewide source and confirmed the central record and the 1953 date, plus the 5.6 update. Left the Duluth ranking unchecked. If confirming the central claim from the primary office is weighted above askamerica's independent Duluth count, everyman ties askamerica.
3. expert. Thin evidence and a grade that penalises the article for the checker's own access limits.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Teachable item, sourced from everyman: for a state climate record, the state climatology office's own publication (here the Minnesota DNR Climate Journal) is the primary source and should be searched for before grading the prior record unsupported. Single instance; the existing `fact-check-a-news-article` recipe already asks for the primary source. No change today. Data gap is tracked (#1494). Askamerica is #1, so no loss resolution applies.
