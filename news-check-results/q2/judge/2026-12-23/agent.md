# Judge — news q2 CT Mirror, Connecticut's warm first half of December, 2026-12-23

**Question/claim:** Fact-check https://ctmirror.org/2026/12/18/this-december-has-been-one-of-the-warmest-on-record/

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. Neither everyman's nor expert's answer mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 19 plus 7 quote rows | 25 (claims.json and table) | 29 |
| Central claim (one of the warmest) | True so far | True | True so far |
| "Nearly 10 above normal" | Exaggerated, +8.4/+7.6 | Mostly true (+10.2/+9.4 long record; +8.4/+7.6 normals) | Overstated, +8.4/+7.6 |
| Typical 33/37 | Misleading | True | False |
| WMO "strong" | Wrong | Mostly true | False |
| Drought explanation | Not supported | Graded twice: mostly true and mostly false | Unsupported |
| Data | ACIS, drought monitor, WMO, NWS | weather.threadex_daily, drought_monitor_weekly, ghcnd_daily, climate_normals_monthly, web | ACIS, NCEI daily and monthly normals, ONI, drought monitor, article charts |
| Vintage/window | Dec 1-16; through Dec 22 | Dec 1-16; through Dec 20; March/November on 1981-2010 normals | Dec 1-16; through Dec 22; ONI 1950-2025 |
| Visual | Two CSV files, no image | Dashboard: baseline bars, two top-8 charts | Dashboard: baseline, 14 stations, full records, drought, ONI, claim table |

## Verification

**Central claim.** I pulled ACIS station data (BDLthr, BDRthr). Dec 1-16, 2026 is 43.03F, 3rd of 122 years (2015 44.06, 1998 43.13), and 46.59F, 2nd of 79 (2015 47.84). All three arms match this.

**Normals.** NCEI 1991-2020 daily normals for Dec 1-16 are 34.60F (Bradley) and 38.96F (Bridgeport). Departures are +8.4 and +7.6. "Nearly 10" is overstated against normal. This supports everyman and expert over askamerica's "mostly true".

**Source of 33/37.** The long-record Dec 1-16 means are 32.8 and 37.2. The article's own first-16-days Bradley chart data (78 years, 1949-2026) averages 33.00. This supports the long-record explanation in everyman and askamerica. Expert states in its summary and dashboard that 33/37 are full-December normals. Step 2 calls this an inference, and the chart data points the other way. That is an overclaim. askamerica's "True" for 33/37 as "typically" is too lenient: these are not normals for the period, and its own note says so.

**WMO category.** The Dec 3 release says it is the strongest since 1950 and that "There is nothing higher in WMO classifications than 'very strong'". The article says "strong". everyman and expert are right. askamerica quotes "very strong" and still grades "mostly true".

**Charts.**
- The daily-maximum chart now says "Dec. 8 hit 69 degrees". Its data shows 69 on Dec 7 and 50 on Dec 8. Only expert caught this. It is a real error in the piece.
- everyman says the daily chart data stops at Dec 13. That is true of the `/2` dataset file. The `/2` embed redirects to `/6`, whose data runs through Dec 16. A reader today sees the full data, so the suggested correction is moot. I cannot tell when `/6` was published.
- askamerica did not check either chart. Its claims.json has no chart claim.

**Other points.**
- askamerica and the article page agree the piece writes "National Ocean and Atmospheric Administration". The string is in the page HTML. The other two arms missed it.
- askamerica and expert report the June-July drought. everyman shows 0% for December but does not give the summer history.
- "Almost two weeks": all three find about three weeks at publication. askamerica and expert both note that the quote date is not given.
- Loconto's title: expert says confirmed, everyman says not checkable, askamerica did not grade it. I did not check it.
- "Calling it abnormal" opinion: expert gives it its own row (not checkable); everyman marks it as opinion.
- Jan 26, 1928: the article assigns it to Bradley. everyman says "Wrong station", expert "Date true, place wrong", askamerica "Mostly true" while noting it is not from today's airport. This is another soft grade. I did not check everyman's airport-era alternative (Jan 18, 2007).
- Drought: all three arms report 0% for Dec 1, 8 and 15 from the Drought Monitor. I did not pull it again.

**askamerica claims.json and report.** The engine rating in report.html is 1 Pinocchio, the same as agent.md. No mismatch. The computed headline reads "claims ... are biased and accurate, with misleading framing", and agent.md uses it as the title. It is hard to understand. It appears to come from three "mostly true" grades counted as errors with a lean (ClaimScoring.verdictClause). The Loconto drought sentence is split into two claims with near-opposite verdicts, one on "had drought" and one on the causal link. The split is defensible, but "we've had some drought conditions" graded mostly true reads oddly against 0% in December.

**Side items.** `describe_table weather.threadex_daily` returned an error about missing column metadata (calls.jsonl seq 8). Queries still worked. askamerica's March/November comparison used 1981-2010 normals from `weather.climate_normals_monthly`; it disclosed this and the verdict does not change. Both are open items for the orchestrator.

## Ranking rationale

1. **expert.** Widest coverage. Correct on the normals and WMO, and in line with the others on drought. The only arm to find the chart date error. Tests the El Nino link and marks it as not demonstrated. Faults: the full-December baseline explanation is stated too firmly, and the layout is hard to scan.
2. **everyman.** Correct verdicts on the three points that matter: "nearly 10", 33/37 and WMO. Good calibration on the quotes. Faults: the chart-staleness finding does not hold for readers, it missed the Dec 8 label and the summer drought, and its snow coverage check is thin.
3. **askamerica.** The numbers are right and match the other arms. Its snow station count and drought history are useful. It loses on verdicts: it grades "nearly 10" mostly true, 33/37 true and WMO "strong" mostly true, against its own evidence each time. It lands at 1 Pinocchio. It also skipped the charts.

**What would change the ranking.** askamerica would pass everyman if it had graded the to-date baseline and the WMO category on its own evidence, even without the chart check. It would contend for first if it had also found the Dec 8 label.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: lenient grading, not data. askamerica had the 34.6/39.0 normals and the "very strong" wording and did not let them set the verdicts. The served fact-check recipe already requires a to-date figure to be graded against the to-date normal. It also did not read the article's embedded charts.

## Recipe check

- **Already covered.** Recipe `fact-check-a-news-article`, item 8, says a partial-period figure set beside a normal must be tested against the same partial period. It was served (calls.jsonl seq 1 and 51) and askamerica computed the figure but graded softly. The same recipe covers same-span ranking.
- **Worth teaching (from expert).** Read every embedded chart: title, subtitle, annotations and data file, using the current published version. Grade each chart label as its own claim against `weather.threadex_daily`. For Datawrapper, follow the redirect to the latest version before reading `dataset.csv` (everyman's mistake).
- **Worth teaching.** When the piece names a category from a linked release and the release gives a higher or different one, the claim is not "mostly true".
- **Embedded charts in the tool.** McpServer.java strips `iframe` from fetched pages (near line 16787), so web_fetch likely hides chart embeds. Surfacing their captions and data links would help.
- **Also from expert.** A multi-station check of the departure (`weather.ghcnd_daily` with `weather.climate_normals_monthly`, or threadex where available) helps when a piece says "Connecticut". Monthly normals cannot give a Dec 1-16 baseline, so the daily NCEI normals fetch is still needed.

Cause class: the pattern exists but was not applied at grading time, at grading time. McpServer.java already requires `inaccuracy` on non-true grades, but my grep found no re-grade check. A guardrail at the point of use fits better than more recipe text.

Proposed resolution: c — in McpServer.java, have preview_report ask for a re-grade when a claim marked true or mostly true has its own evidence showing a different same-span normal, category or station.

## Corpus gaps stated

none
