# Judge — news q2, 2026-12-28

**Question/claim:** Newsweek via Yahoo: about 7,800 flu deaths so far this season, six times more than the same week last year; headline asks whether RFK Jr. is to blame. (https://www.yahoo.com/news/us/articles/flu-death-six-times-higher-191936500.html)

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A search of the everyman and expert answers (and the expert report) for "askamerica" finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 1 Pinocchio |
| Claims graded | about 36 table rows plus items not checkable | 44 listed, 42 graded, 2 opinions not checkable | 44 listed, a few not checkable |
| Central claim | Arithmetic true, misleading | Mostly true | True by CDC week, context missing |
| Data | CDC FluView, NHSN, FluVaxView, CDC COVID burden | CDC FluView, warehouse NCHS deaths and RESP-NET, FluVaxView; COVID burden from a Times reprint | CDC FluView (nine weekly pages), NHSN, FluVaxView, CDC COVID burden |
| Vintage | 2026 week 49; 2025 weeks 49, 50, week 1; 2026 week 20 | 2026 week 49; RESP-NET to Dec 19 | 2026 weeks 47-49; 2025-26 weeks 49 to 1 |
| Ratios given | 6.5x, 4.1x, 0.84x (onset-aligned) | 6.5x, 4.1x, NCHS 6.2x and 4.4x | 6.5x, 4.1x |
| Visual | none | two-panel chart | six-panel board with stat tiles |

## Verification

**Central claim, checked against CDC FluView.**
- 2026 week 49 (ending Dec 12): "at least 10,000,000 illnesses, 140,000 hospitalizations, and 7,800 deaths".
- 2025 week 49 (ending Dec 6): "2,900,000 illnesses, 30,000 hospitalizations, and 1,200 deaths".
- 2025 week 50 (ending Dec 13): "4,600,000 illnesses, 49,000 hospitalizations, and 1,900 deaths".

So 6.5x by week number is correct and 4.1x by nearest date is correct. All three arms report both. The article says "same point" and "same week period". The primary source supports "the number is right on CDC's week basis". The dispute is over how much the framing misleads. One or two Pinocchios are both defensible.

**Article text, checked directly.** The article names the January 2026 schedule change but never says flu vaccine was part of it. It omits CDC's "low" severity rating. It gives no total for last season. It reports Kennedy's voice suspicion with no note that no link is shown. All four omissions claimed by arms are real.

**Other checks.**
- Everyman's onset alignment: week 49 of 2026 and week 1 of last season (ending Jan 10) each report the sixth straight week above baseline, and week 1 gives 9,300 deaths. The numbers hold. The ratio 0.84 rests on a five-week shift, a holiday week, different baselines and preliminary estimates. Everyman says so lower down, but its lede states "this year's estimated deaths are lower" in bold, which is firmer than the evidence.
- Last season reached 24,000 deaths (2026 week 20 page). Everyman is right. Expert's "21,000 or more through Feb 28" is an earlier point and is labelled as such.
- NHSN, week ending Dec 12: flu 6.08, COVID 2.75. Matches everyman and expert.
- askamerica's RESP-NET values match data.cdc.gov kvib-3txy: flu weekly 6.1 estimated and 5.5 observed, COVID 2.8 and 2.5, cumulative 36 vs 13 (Dec 12/13) and 40 vs 21 (Dec 19/20). The FluView week 49 page printed 32.9 cumulative; the gap fits later revision. No wrong-table fault. The article's figure can be matched in both NHSN and RESP-NET.
- The Times reprint gives "1,900 at the same time last year". askamerica and expert's source list use this reprint; only askamerica points out that the Times used the 4x basis.
- Open item for the orchestrator: askamerica's NCHS death-certificate counts (2,916 vs 474 and 670, `health.cdc_covid_deaths_weekly_state`, `influenza_deaths`) need a live query. They do not change the verdict.

**claims.json and report.html.** The report shows 2 Pinocchios, the same as agent.md. No mismatch. The report headline reads "somewhat biased and accurate ... 1 claim could not be confirmed"; this is awkward wording, and the one item is the causal claim graded unsupported.

**Coverage.**
- askamerica misses, in agent.md and in the report: flu vaccine's removal from the universal childhood recommendation, which both other arms caught; last season's final or later total, which both others give. Its claim on the January change is graded true with no note of the omission.
- askamerica's voice-suspicion note (no proven link) is in claims.json but not in agent.md.
- askamerica grades "Former CDC officials" mostly true because one is named. This is minor.
- Schaffner's quoted words cannot be verified. Everyman and expert say so. askamerica grades the substance only.
- No arm graded an impossible claim true or false in a way that changes the result.

## Ranking rationale

1. **expert.** Most complete and best sourced. It explains that week 49 is the tenth surveillance week in both seasons, shows the calendar-date ratio as a sensitivity test, gives the later surge, catches the flu-schedule omission and the voice caveat, adds England effectiveness data, and states what a causal test would need. Weak points: it misses that the "contributed to the outbreak" link goes to a COVID story with no mention of Kennedy, which the other two arms caught; 1 Pinocchio is lenient for a headline that asks an unsupported causal question (it says Two is arguable), and the answer is long.
2. **everyman.** Correct central verdict and the sharpest story context: flu-schedule omission, 24,000 last season, Kennedy was in office last season too, the misdirected link, and the court stay on the new ACIP members. CDC primary data for the figures. Weak points: several policy items rest on search excerpts or syndicated copies (the flu-schedule point and the Houry quotes among them), as it says itself; the onset-aligned 0.84x is stated too firmly in the lede; no chart.
3. **askamerica.** The central treatment is measured and well supported, with a second series (death certificates) and a multi-season hospitalization view. It alone reports CDC's week 49 caveat that an early start does not necessarily mean a more severe season, and that the article omits it (line confirmed on the CDC page). It also caught the misdirected link. It is short and clear. It drops two pieces of context that change how a reader judges the headline and the policy question: what the January schedule change did to flu shots, and how large last season became. It also took COVID deaths from a reprint when the CDC data was available to the other arms.

**What would change the ranking.** askamerica would pass everyman if it had reported the flu-schedule omission and last season's later total. Its two-series check and calmer headline verdict would then be ahead of everyman's overstated lede.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: missing context, not wrong data. askamerica fetched a Georgetown summary of the court order and the CDC child schedule page. The Georgetown page, checked directly, does not list the vaccines the January memo moved, and askamerica did not fetch the CDC release or memo that does. It also did not fetch last season's later or final burden estimate. It searched for last season's same-week values and earlier years, but not forward.

## Recipe check

`fact-check-a-news-article` already requires grading omissions, running same-span comparisons, and using RESP-NET for respiratory claims. askamerica followed the last two. Two patterns reached by everyman and expert are not spelled out:

- For an in-season cumulative estimate compared with "this time last year": also web_fetch the same agency's later weekly pages and season-final estimate for the prior season, and report where that season ended. Compare by week number, by nearest week-ending date, and by weeks since the indicator first crossed its baseline. Label the last as a rough alignment (holiday weeks, baseline changes, preliminary estimates), not a ratio to grade on. Warehouse side: for deaths, `health.cdc_covid_deaths_weekly_state` (`influenza_deaths`, `jurisdiction='United States'`) run through the end of the prior season; for hospitalizations, `health.cdc_resp_net_rates` cumulative and weekly rates through the prior season's last week.
- When a piece names a policy change without saying what it covered: web_fetch the agency's release or decision memo, list the items that bear on the story's subject, and add an omission claim if the subject is among them and the piece does not say so.

Both should broaden that recipe. No new recipe is needed.

Proposed resolution: b — broaden `fact-check-a-news-article` to require the prior season's later and final totals for to-date comparisons, and the on-topic contents of any policy change the piece names.

## Corpus gaps stated

None. A search of claims.json, the tag-stripped report and the report call's coverage and footnote fields finds no missing table, coverage gap or "not in the warehouse" claim. (The report's verdict legend mentions freshness gaps; no claim carries that verdict.) Related limits it noted, verbatim: "The latest 2026 death-certificate weeks are incomplete." and "the CDC COVID burden figures did not render" (a web page fetch, not a warehouse gap). Its two "not checkable here" grades are opinions (Houry on getting flu shots; Schwartz's commitment statement).
