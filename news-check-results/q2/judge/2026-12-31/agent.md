# Judge — news q2, 2026-12-31

**Question/claim:** Fact-check WKYT, "Kentucky on track for fewest traffic deaths since 2013" (Dec. 30, 2026): https://www.wkyt.com/2026/12/30/kentucky-track-fewest-traffic-deaths-since-2013/. Central claim: 2026 is on track for the fewest deaths since 2013 and the second-lowest total since 1975.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

A search for "askamerica" in the everyman and expert answers found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | State daily sheets, state annual reports 1975-2025 | Warehouse FARS 2008-2024, state sheets, FHWA and Kentucky tables for older years, warehouse miles driven | State daily sheets (several December dates), state finals 2005-2025, FARS files 1975-2014, 2025 press counts |
| Window | 1975 to Dec. 30, 2026 | 1975 to Dec. 30, 2026 | 1975 to Dec. 30, 2026 |
| Headline figures | 648; 638 (2013); 664 (2025) | 648; 638; 664 | 648; 638; 664 |
| Pinocchio grade | 0 | 0 | 1 |
| Claims graded | 15 rows, plus 5 quotes listed on their own | 13 | 13 rows |
| Central claim | True; second-lowest holds if no more than 15 deaths are added | True; lost if 16 more deaths are added | Supported on the current count; final not secure |
| Late-revision test | Says the number can rise; no size given | Says the same-date figures cannot measure it; no size given | Measured on three 2025 dates: up 13 to 28 |
| Visual | None (tables only) | Line chart 1975-2026; year labels overlap and cannot be read | Three-panel board: history, 2025 as reported against revised, scenarios |

## Verification

**Central claim, checked by me.** The state sheet for Dec. 30, 2026 prints 648, with 663 for the same date in 2025, 706 in 2024, and 664 as the 2025 year-end total. The 2013 sheet prints 638. The 2025 sheet dated May 29, 2026 prints 664. All three arms have these figures right. "On track for the fewest since 2013" is supported on the current count.

**How firm is it?** This is where the arms differ.

- The Manchester Enterprise reports 636 deaths for 2025 from the governor's Dec. 18, 2025 update.
- The state sheet for Dec. 18, 2026 prints 649 for the same date in 2025, and 631 for 2026.
- So the 2025 count for about that date later rose by 13. In real time, 2026 was 5 below 2025, not 18 below.
- WKYT reported 608 deaths on about Dec. 5, 2025. Expert sets that beside revised figures of 628 to 634.
- The state sheet for Dec. 8, 2026 prints 614 for 2026 and 634 for 2025, as expert says.

The 2026 total needs 15 or fewer added deaths to stay below 664. Expert's caveat is therefore real and bears on the headline. Expert also gives the evidence against it (2013 and 2014 rose by only 3 to 5 after early January) and calls it a risk, not a forecast. The 612 figure for Dec. 9 comes from a search excerpt; expert says so.

I could not open the state's own sheets from late December 2025 or early January 2026 (404 on the addresses I tried). The size of the revision from Dec. 30 is not known.

**Other figures**

- Distraction: the state release on 2024 says 22% of 707 deaths involved driver distraction. askamerica and expert use it. Everyman uses the police factor table instead: distraction 3.19%, inattention 18.66%, which matches the state report. Everyman missed the 22% figure. askamerica gives both the 22% and the 3% in `claims.json`.
- Mid-year trend: the state sheet for Oct. 23 prints 541 against 571, as everyman says. The sheet for Aug. 13 prints 412 against 391, about 5% higher. That fits askamerica's note of "6% above 2025", which matches the WUKY headline.
- Officer's name: WKYT's own Aug. 4 story has "Makenzie Gould, spokesperson for the Richmond Police Department". Everyman flags the article's "Mackenzie" as a probable misspelling. askamerica quotes the other spelling but does not call it a discrepancy. Expert does not mention it.
- 1985 low: 712 (FARS, FHWA) or 730 (Kentucky). Everyman has 715/730. All are far above 648.
- Campaign name: all three caught "and" for "or".

**askamerica engine rating.** `report.html` says 0 Pinocchios. `agent.md` says 0 Pinocchios. They match. The report's author score is 95/100.

**Evidence and grading.** No fabricated figure found. No stale vintage or wrong table found: askamerica used FARS for finished years and the state sheet for 2025 and 2026.

**Not confirmed by me**

- askamerica's miles-driven figures (37,196 million and 36,694 million for January to September) come from `transport.tvt_state_monthly`. They need a live query.
- The CDC page address returned 403 to me, so the 35% to 85% slogan figure is unchecked.

## Ranking rationale

1. **expert.** It is the only arm that tested whether the headline would survive late reports. It found that 2025 counts for December dates rose by 13 to 28, against a margin of 16. It showed evidence on both sides and set a clear condition for changing its grade. One Pinocchio is arguable, since "on track" is a hedge and no figure is false, but the reason is stated and sourced. It missed the name spelling.
2. **askamerica.** The central verdict is right and well sourced. It states the 16-death margin and warns that the state's same-date figures are revised and do not measure late reporting. That warning is sharper than everyman's. It adds miles driven, the August trend and the 22% distraction figure, and has a chart. It stops short of finding what 2025 looked like in real time, so it closes with "None of these changes the conclusion". Its chart's year labels are unreadable.
3. **everyman.** Same correct verdict, with the best detail on quotes and the name spelling. It gives a full table of annual deaths. It compares 648 with 663 and says the lead over 2025 "has narrowed" from 30 to 15, without saying that the 2025 side is a revised count. It missed the state's 22% distraction figure and has no visual.

The gap between second and third is small.

**What would change the ranking.** If the state's late-December 2025 sheets show almost no later revision, expert's extra Pinocchio would look too harsh and askamerica could move to first. If the name spelling and separate quote handling were weighted above the revision caveat, everyman could pass askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Expert's method is worth teaching: compare the current preliminary count with last year's count as it was published on about the same date, not with last year's revised same-date figure.

- `year-to-date-traffic-deaths-need-the-agency-sheet` covers the dated state sheet and says to "check the same-date figure for last year". It does not say that this figure has been revised since. Followed as written, it leads to the uneven comparison.
- `fact-check-record-rank-and-trend-claims` covers same-period comparison and preliminary parts of a report. It has no step for measuring revision size against the margin of a rank.

Broaden the first recipe with these steps:

1. Take the finished years from `transport.fatal_crashes` (SUM(fatalities) by `state_fips` and `"year"`) and find the nearest rival year. Compute the margin to the current count.
2. Treat the prior-year same-date figure on this year's sheet as revised.
3. Use `web_fetch` on the agency's prior-year dated sheet, or a dated release or news report from that week, for the count as first published.
4. Subtract to get the revision size for that date. Set it beside the margin.
5. If the revision could exceed the margin, say the rank is not secure and add the missing "preliminary" caveat as an omission. State how many dates were tested.

Two smaller points: compare a person's name with the outlet's own earlier stories and flag a different spelling; thin the year labels on a chart with about 50 points.

Cause: (b). The arm had `web_fetch` and the dated press reports were public. It tried the state's early 2026 sheets and stopped there.

Proposed resolution: b — broaden `year-to-date-traffic-deaths-need-the-agency-sheet` so a preliminary count is tested against the prior year's count as first published, with the revision size set beside the margin of the rank.

## Corpus gaps stated

- "The warehouse holds FARS for 2008-2024 only. The 2025, 2026 and 1975-2007 figures come from state and federal documents."
- 648 deaths as of Wednesday: "Primary source, not warehouse."
- Campaign awareness: "National figure; no Kentucky or Drive Sober measure found."
- Gould's title, graded "Unsupported": "The title given was not found."
- "no State Police page printing 648 was found."
- "The wording of the quotes has no independent record."
- "even one death is too many", graded "Not checkable": "Value judgment."
- "all of vehicle crash fatalities are preventable", graded "Not checkable": "Advocacy belief."
- "Let's finish up this year strong...", graded "Not checkable": "A hope about the future."
- Be careful at intersections, graded "Not checkable": "Advice."
