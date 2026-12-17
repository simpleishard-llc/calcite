# Judge — news q2 coloradosun-lane-filtering-sideswipe-crashes-up-86pct, 2026-12-17

**Question/claim:** Colorado Sun (Dec. 15, 2026): motorcycle sideswipe crashes rose 86% after Colorado's lane-filtering law took effect. Fact-check the article.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts were composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep for "askamerica" in the everyman and expert answers found no match. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | CDOT report (PDF), SB24-079 page, session-date search | CDOT report in full, SB24-079, warehouse FARS (transport.fatal_crash_vehicles), web | CDOT report, bill page, CDOT page, NHTSA rates, Wikipedia, Colorado Politics |
| Window | CDOT 9/14/2022-8/6/2024 vs 8/7/2024-6/30/2026 | same | same |
| Headline figures | 63 to 117 (+85.71%); 2/13 to 1/5; 246 to 236; 44 vs 143 | same, plus all-sideswipe 161 to 265 (+65%), minor injuries 11 to 24 | same, plus 24 filtering / 25 splitting / 6 unclear in the 117 |
| Pinocchio grade | 1 | 2 | 1 |
| Claims graded | 17 | 15 in claims.json (incl. 3 speaker claims) | 19 |
| Central claim verdict | Supported; scope is low-speed same-direction only | Mostly true; lede overgeneralizes a narrow metric | Verified with scope shading |
| Not checkable | 3 | 3 (CSP statement and its reason, Hinrichsen "works all over the world") | 3 |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked against the CDOT report PDF (fetched and text-extracted): "Sideswipe collisions in the same direction occurring at speeds of less than 15 mph saw a significant increase of 85.71%, jumping from 63 pre-law crashes to 117 post-law crashes." Effective date in the report: "August 7, 2024". Quote in the report: "the data illustrates a clear trade-off". All three arms match the source on these. All three flagged the Aug. 1 vs Aug. 7 error and the 22-month-23-day periods.

Other points:
- Sponsor claim ("none of the other sponsors remain"). everyman only partly checked it and gave no finding. askamerica graded it unsupported (Mabrey on the ballot, outcome unconfirmed). expert graded it likely inaccurate (Mabrey listed as re-elected, unconfirmed). I did not resolve it. expert's call is the more useful one, askamerica's is the more careful one.
- Heavy-traffic rear-end severity (177 to 184, serious injuries 25 to 32): all three caught it. everyman put it last and called it "incompletely reported".
- Narrative-coding asymmetry (123+179 pre vs 16+7 post missing): all three caught it.
- National per-capita fatality rate claim: everyman did not grade it. askamerica graded it true using FARS motorcycle occupant deaths (5,029 to 6,227) and an approximate population rise of about 6%. Those are counts, not the per-capita rate the article states. The report itself notes "counts, not rates". expert used NHTSA rates per 100M VMT (25.38 to 28.00) and noted the 2023 to 2024 fall, so "increased" holds only endpoint to endpoint. expert's evidence fits the claim better.
- FARS deaths 2015 and 2024 values appear in report.html (5,029; 6,227). Whether those match the warehouse needs a live query. Open item for the orchestrator.
- askamerica claims.json check: the engine rating in report.html is "Rating: 2 Pinocchios", and agent.md states "2 Pinocchios". No mismatch.
- askamerica said "3 claims could not be confirmed". claims.json has 4 entries marked unsupported (CSP statistic, CSP reason, sponsors, "works all over the world"). Minor mismatch in the count, not in the rating.
- Where no evidence was possible: all three left the CSP statement and the Hinrichsen interview quotes as not checkable. None penalised on that.

Primary source supports the numbers in all three arms. On grade, the article's figures are accurate with one minor date error and some omissions. Both 1 and 2 Pinocchios are defensible. 1 fits "accurate with minor errors and context missing"; 2 leans on the omissions.

## Ranking rationale

1. expert. Widest coverage (19 claims), best handling of the national-rate claim, the only arm to quantify how little of the 117 was coded as filtering (24), and a clear "what would change this" list. Notes the CDOT report is not yet on CDOT's page.
2. askamerica. Read the report in full, found the all-sideswipe figure (161 to 265) and the minor-injury rise, flagged the CSP and "works all over the world" claims as unsupported with reasons, and used the warehouse for the national claim. Weaker on the rate claim (counts used as a rate proxy). The 2 Pinocchio grade is somewhat harsh against an article whose numbers all trace to CDOT.
3. everyman. Correct central verdict and most of the same omissions found. Did not grade the national-rate claim, left the sponsor claim without a finding, and WebFetch gave summaries of the article, so quote wording is secondhand (it said so).

What would change the ranking: a Secretary of State result or a warehouse query showing FARS counts differ from askamerica's figures would lower askamerica. A canvass showing Mabrey lost would flip the sponsor claim and favor everyman and askamerica's cautious wording over expert's "likely inaccurate".

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. askamerica followed it: read the primary report, graded by claim, noted framing. expert's one edge was using a rate series (per VMT) for a rate claim rather than a count series; the recipe could say that a "rate" claim should not be graded from counts. The warehouse has no Colorado crash-type data (askamerica said "sideswipe" matches nothing), so the central claim could only be checked from the CDOT PDF in every arm. everyman and expert found nothing askamerica missed except the sponsor outcome (Mabrey) and the rate nuance; both need web or a VMT series, and expert simply had more time and a shell.

Proposed resolution: d — expert had a shell and more time; no warehouse or recipe change is clearly needed, beyond an optional note not to grade a per-capita rate claim from raw counts.

## Corpus gaps stated

- "The warehouse has no Colorado crash-type data ('sideswipe' matches nothing in the catalog). Colorado figures come from CDOT's own report."
- "Colorado crash data is not in the AskAmerica warehouse; Colorado figures were graded from CDOT's own report."
- CSP statistic and reason graded unsupported: "CSP press release returned HTTP 403; Denver7 article carries no such statement."
- Sponsors claim graded unsupported: "Denverite 403 and Ballotpedia Mabrey page had no 2026 text ... outcome unconfirmed."
- "Hinrichsen, 'we know that it works all over the world'": unsupported because the CDOT report "says limited data is available nationally and only one risk/benefit study has been published".
