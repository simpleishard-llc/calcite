# Judge — news q5 fortune-nyc-comptroller-ai-boom-12b-taxes-6-days-reserves, 2026-12-17

**Question/claim:** Fact-check the Fortune article (2026-12-17): NYC took in $12B more in taxes over two years on an AI-fueled Wall Street run, yet its rainy-day fund holds about six days of spending; worst case is $7.3B below baseline in FY2028 and about 190,000 jobs lost.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no match. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | amNY, Comptroller site pages; could not open the report | Comptroller report (fetched and searched), City & State, Levine testimony, May AI report, Fortune pieces | Comptroller report, ACFR, City & State, amNY |
| Vintage | Dec 2026 | Dec 15 2026 report | Dec 15 2026 report |
| Overall grade | about 1 Pinocchio | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 17 rows, 7 "not checkable/not checked" | 21 claims in claims.json (about 20 distinct verdicts) | 11 rows (some bundled) |
| Central verdict | Core figures consistent; AI attribution is framing | Figures true; the "$12B from the AI boom" framing is partially false; "first time" overstated | Figures true; framing leans to worst case |
| Headline figures | $2B fund, 190k jobs, 12% target | $86.2B, 5.7 days, $7.3B = 3.65x fund, 190k jobs, 35%, 12%, May 1 2027 | same, plus ~193k peak-to-low, ACFR $1.974B |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim: the city has about $2B in reserves, put almost none away, and the worst case is $7.3B below baseline.

- Comptroller report (fetched): fund "has remained around $2.0 billion since FY 2022"; Prolonged Downturn FY2028 taxes "$7.3 billion below baseline"; jobs down "about 193,000 ... by early 2028"; profits "$64.2 billion, up 35 percent"; bonus pool record "$61 billion"; 12% target, May 1 2027 deadline, effective FY2028. This supports all three arms on the core figures.
- WebSearch: brief downturn is the most likely scenario (about 102,000 jobs; $3.8B next-year shortfall). Both expert and everyman flagged this; askamerica noted "brief downturn rated most likely".
- Askamerica's value-add check: the $12B is total tax collections (including property tax) from FY2024 to FY2026; the report credits AI for 2026 growth only. The report page shows growth of 8.3% (FY25) and 7.4% (FY26), consistent with its derived FY2024 base of about $74.1B. I could not read the dollar totals from the visible report text; this is consistent, not confirmed. Only askamerica graded this framing as partially false. Everyman and expert treated "AI-fueled" as interpretation. Askamerica's call is the sharper one.
- "Six days": askamerica computed 5.7 days from $129.2B FY2027 spending (shown in calls). Expert computed about 6.3. Everyman did not check. Both numbers support "about six".
- $49.2B prior bonus pool: everyman cited DiNapoli's 2025 record of $49.2B (verified). Askamerica graded the claim "unsupported" after not finding it. That is a calibrated grade, but evidence existed and askamerica missed it. Open item: orchestrator may confirm with a quick search.
- "AI firms leased 6 million sq ft": askamerica graded unsupported; the others did not cover it. No evidence either way from my checks.
- Askamerica overall rating: report.html says "Rating: 2 Pinocchios"; agent.md says "2 Pinocchios". No mismatch. claims.json: 2 partially false, 2 unsupported, 3 mostly true, the rest true. 2 is defensible given the framing issue; it is a little harsh given that nearly all figures are true.
- Everyman graded "verified" on several items from secondary coverage only and left half the claims ungraded (inequality, rent hours, rankings). It never read the report, so its 1 Pinocchio rests on partial evidence. It wrongly implies the 12% target is weaker than the office's recommendation of 16% (a point I did not verify in the report).
- Expert: claim table is accurate against the report. It marks "64%" as secondary only and says the report text was not retrievable for it; askamerica verified 64% and 37% vs 22% in the report.

## Ranking rationale

1. askamerica: widest coverage (every claim group, including rent/time-cost figures, inequality, charter deadline), read the primary report, and found the one real distortion (attributing the full $12B to AI, and "for the first time"). It also stated a corpus gap honestly. Weak points: missed the $49.2B figure that everyman found, and 2 Pinocchios is a bit severe.
2. expert: read the primary report, accurate and well calibrated, good context on brief versus prolonged downturn, and the "target, not automatic deposit" point. Fewer claims, no check of the AI-attribution window, and 1 Pinocchio understates the framing problem.
3. everyman: could not open the primary report, so many claims were "not checkable". Useful catch on $49.2B and on the 16% versus 12% context. Evidence is mostly secondary.

What would change the ranking: if the $49.2B figure and 6M sq ft claim turn out to be easily sourced, askamerica loses some credit but would still lead on coverage and the framing finding. If the "$12B from AI" point were judged to be mere interpretation, expert would move level with askamerica.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Askamerica used recipe fact-check-a-news-article (served at seq 1-2 in calls.jsonl) and surface-known-dissent-on-contested-claims. Both exist in recipes.json. The windows_tested approach to the AI-attribution claim worked well. Everyman found the $49.2B DiNapoli record via secondary web search; askamerica searched once and stopped. A broadened step in fact-check-a-news-article could say: for a "prior record" or "last year's" figure, search the issuing agency of the prior year (here the State Comptroller) before grading "unsupported". Askamerica is #1, so no loss cause applies.

Proposed resolution: d — askamerica ranked first; only a small optional recipe note on searching the prior-year issuer for "last year's record" figures.

## Corpus gaps stated

- "search_catalog found no NYC city-finance table. The only reserve table, fiscal.state_general_fund_balances, is state-level NASBO data, so grading used the primary report text." (data gap: no NYC city-level fiscal table in the warehouse.)
- "2 claims could not be confirmed" ($49.2B prior bonus pool; 6 million sq ft AI leasing), graded unsupported because no source was found on the report page or via search.
