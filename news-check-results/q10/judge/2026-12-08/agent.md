# Judge — news q10 cnbc-ai-job-market-exposed-occupations, 2026-12-08

**Question/claim:** Fact-check the CNBC article of 2026-12-05 (https://www.cnbc.com/2026/12/05/ai-job-market-hiring-workplace-changes.html). Central claim: AI has not caused widespread U.S. job losses; payrolls fell but unemployment is down.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers (123456789 at the start, 987654321 at the end); askamerica received the product's own news-check prompt verbatim. Process note: askamerica's subagent was resumed once with a shape-only message (regroup McDermott and EY statements as subject_claims with speaker); verdicts unchanged. A grep of everyman and expert files for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web snippets (BLS, NY Fed, press) | Warehouse econ.fred_indicators plus Gallup, NSC, EY, CNBC pages | Web (BLS, AJC claims, Indeed GitHub tracker, Fortune) |
| Vintage | Nov 2026 | Nov 2026, claims week ending Nov 28 | Nov 2026 |
| Overall grade | 1 Pinocchio | 0 Pinocchios | 2 Pinocchios (provisional) |
| Claims graded | 12 (7 not checked) | 12 claims; 4 unsupported | about 12 in 6 table rows; 8 not checkable |
| Central claim verdict | Not stated as such; macro figures verified | Supported (payrolls +760k y/y, unemployment down) | "Checkable macro claims accurate"; "not killing jobs" leans on one noisy month |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, report |

Verified true by arm: payrolls -6,000 and 4.0% (all three); claims 181,000 lowest since 1969 (askamerica, expert); year-ago 4.5% (askamerica only); Gallup 88%, NSC -12.4%, Gallup/Lumina one in six, EY $100M (askamerica only); Indeed 7.2-7.3% (expert only); McDermott "mid-30s" March 2026 (all three).

## Verification

Central claim, checked at BLS (empsit.nr0): November 2026 payrolls -6,000 ("essentially unchanged"), unemployment 4.0%, a year earlier 4.5%. This matches askamerica's warehouse values (4.0% vs 4.5%, PAYEMS 159,215k to 159,209k) and supports its verdict that there are no widespread AI job losses in the aggregate data. Everyman and expert report the same BLS figures. Everyman's "4.1% prior month" is also consistent with BLS. Neither unaided arm checked the year-ago half-point comparison.

askamerica claims.json versus report.html: engine rating "0 Pinocchios" (report.html) equals the grade in agent.md. No mismatch. Minor defects in claims.json: the `measure` field on the central claim and on the Gallup/Lumina claim reads "recent college graduate unemployment rate", which is wrong for those claims. The "unexpected" part of the payroll claim was not checked, and askamerica says so.

Calibration: askamerica graded four headline figures (Evercore, Moody's, Stanford/ADP, Indeed) "unsupported", not false, with searches listed. That is calibrated. It missed the Indeed 7.2% figure that expert found (Indeed page returned 301; the GitHub tracker was reachable). Expert's 2 Pinocchios looks harsh given its own verified macro claims; askamerica's 0 is a little generous with four unsupported headline numbers, but the grade is explained. Everyman's item 4 reads "PARTLY VERIFIED" and then "UNVERIFIED", and it marked six claims "NOT CHECKED" with no attempt (Indeed, ADP/Stanford, NSC, Gallup, EY, Richardson), though several were checkable. It also admitted it read the CNBC page only through a summarizer.

Open item for the orchestrator: none needed for the warehouse numbers; they match BLS.

## Ranking rationale

1. askamerica: correct central verdict backed by warehouse data and by BLS; most claims graded with primary sources (Gallup, NSC, EY, CNBC March story); year-ago comparison tested; clear "unsupported" use. Weakness: missed Indeed.
2. expert: correct macro figures, found the Indeed figure and the holiday-week claims caveat, good misleading-framing flags. It covered fewer claims and left Gallup, NSC and EY unchecked although primary pages existed.
3. everyman: correct on the main BLS figures and McDermott, but left most secondary claims unchecked and muddled the Evercore verdict. Rated 1 Pinocchio without evidence for half the claims.

What would change the ranking: if the Indeed 7%+ figure or the Moody's/Evercore notes were shown to contradict the article, expert's lower grade would look better. A wrong warehouse value would drop askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method; askamerica followed it. Expert's Indeed Hiring Lab GitHub tracker route (a primary CSV) was not reached by askamerica after the hiringlab.org 301. The warehouse has no table for Indeed AI-posting share, Evercore, Moody's or Stanford canaries (search_catalog unmatched terms: indeed, evercore, moody, canaries). A recipe note to try the hiring-lab GitHub repository when hiringlab.org fails is warranted, and a sourcing look at an Indeed postings table.

Proposed resolution: a — Indeed AI-postings share (and the other three headline figures) have no warehouse table; add a sourcing issue, plus a one-line recipe hint about the hiring-lab GitHub tracker.

## Corpus gaps stated

- Evercore 49%/32%: "search_catalog found no table (unmatched term: evercore)"; note paywalled.
- Moody's 800,000: "search_catalog found no table (unmatched term: moody)"; research subscription-only.
- ADP/Stanford -0.8%/+0.3%: "search_catalog found no table (unmatched term: canaries)"; figures sit in charts and zips.
- Indeed AI postings above 7%: "search_catalog found no table (unmatched term: indeed)"; hiringlab.org returned HTTP 301.
- NSC enrollment: "the warehouse IPEDS table ends at fall 2023" (graded from the NSC page instead).
- "Unexpected" payroll consensus: "not independently checked".
