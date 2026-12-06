# Judge — news q9, WUNC / NC Health News "PFAS contamination in drinking water at NC fire stations", 2026-12-06

**Question/claim:** 112 of 374 NC fire stations with on-site wells had PFAS over an enacted or proposed EPA limit (WUNC, 2026-12-04).

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. A grep for "askamerica" in the everyman and expert answers returns nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search, WaterWorld, DEQ page; Collaboratory report not found | Collaboratory PDF, DEQ release, S.L. 2026-41, NIOSH, NC DPH, EPA, NCHN; warehouse checked (ucmr_results, not applicable) | WaterWorld, NCHN, ncleg summaries; PDF not read |
| Vintage | 2025 sampling, Dec 2026 | same | same |
| Headline figures | 374 / 112 / 15 supported; 19,989 partly | 374 / 112 / 15 / 19,989 (PFOS 4,010) all verified in primary report | 374 / 112 / 15 corroborated (medium); 19,989 not seen |
| Pinocchio grade | 1 | 0 (report.html also 0) | 1 |
| Claims graded | 14 | 13 in claims.json (10 true, 3 unsupported); 7 author claims counted in the board | 11 table rows, of which about 4 corroborated |
| Central claim verdict | Supported, notes 30% vs "one-third" | True, primary report | Corroborated via secondary, medium confidence |
| Visual | none | engine report with board | PNG dashboard |

## Verification

- Central claim: I tried to read the Collaboratory initial report. The fetch returned raw PDF bytes and no text tool was available, so I could not read it myself. The figures 374 / 112 / 15 / 19,989 are cited to specific report pages in askamerica's claims.json ("Report p.5") and match the WaterWorld numbers cited by everyman and expert. All three arms agree; I treat it as supported. Open item: the orchestrator may confirm 19,989 and PFOS 4,010 in the PDF.
- everyman said 19,989 was "partly verified" and could not name the station; askamerica found both in the primary report.
- expert said the $10.2M Bernard Allen figure was "not found". askamerica cites the DEQ July 2026 release with that figure, and everyman also found it. expert's miss is a coverage failure, not a finding.
- expert said the "Firefighter Protection Act" name was not found; askamerica ties it to S.L. 2026-41 Sec. 8.28, $15M, effective July 1.
- expert's dashboard says "12 claims", 9 corroborated, 3 not found. Its text table has 11 rows, with 4 corroborated, several "Not checked", and the $10.2M "Not found". The board tally does not match the text and expert said it was not counted. Also the board labels all headline figures "corroborated by secondary sources" while the footnote says the PDF was not read.
- askamerica engine rating versus agent.md: report.html says "0 Pinocchios" and agent.md says "0 Pinocchios". No mismatch. Minor inconsistency: the one-line summary says "1 claim could not be confirmed" while claims.json has 3 unsupported (Pleasant Garden "southeastern", Scott's DEQ figures, Ferguson's Piedmont remark). The board counts 7 author claims with 1 short, plus one each for Scott and Ferguson, so 3 in total; the summary line understates it.
- Calibration: askamerica graded interview-only figures "unsupported", not false, which is right. everyman used "not checkable" for the Ferguson quote, the 52 wells and the Duke 3x finding; askamerica reached the 3x finding through the NCHN April article. everyman's flag that $3,500 is not confirmed on DEQ's page is useful.
- Missed claims: expert skipped the cancer-risk detail (NIOSH 9%/14%), 2.4M groundwater, EPA Dec 1 guidance. everyman also skipped NIOSH, 2.4M and the EPA item. askamerica caught the 2023 draft-bill (H349v0) link as a sourcing note; no other arm did. everyman caught "mixed enacted and proposed limits", the 1,000 ppt state trigger vs EPA limit, and non-random sampling; askamerica caught the enacted/proposed point and on-site-well scoping.
- Wrong-table picks: none. askamerica correctly said ucmr_results covers public systems only.

## Ranking rationale

1. askamerica: read the primary report, DEQ release, legislation, NIOSH, DPH and EPA; 13 claims including speaker-attributed groups; treated unverifiable interview figures as unsupported with stated searches; added the draft-bill sourcing note. The 0 Pinocchio grade fits: nothing checkable was wrong. The summary line undercounting unsupported claims is a small flaw.
2. everyman: sound, honest table, 14 claims, good misleading-context notes, but never reached the primary report, so several claims stay unverified, and it has no NIOSH, groundwater or EPA coverage.
3. expert: thinnest evidence, missed claims others verified ($10.2M, act name), and a dashboard tally that does not match its own text. The 1 Pinocchio grade is reasonable, but the board overstates corroboration.

What would change the ranking: if the Collaboratory PDF contradicted 19,989 or PFOS 4,010, askamerica would drop below everyman. If the "southeastern" label is a real error in the article, a note of it would favor whichever arm flagged it; askamerica flagged it as unconfirmed.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` exists and covers this method (extract claims, primary sources, speaker groups). everyman's useful pattern, noting that the 1,000 ppt figure is a state trigger and not a federal limit, is a claim-framing point already within that recipe. No new recipe warranted. askamerica is #1.

Proposed resolution: d — askamerica ranks first; no actionable cause beyond tightening the one-line summary to count all unsupported claims.

## Corpus gaps stated

- "search_catalog found only environment.ucmr_results (EPA UCMR 5, public water systems). It does not hold private fire-station wells, so every claim was graded from primary documents I fetched."
- Report line: "The warehouse (environment.ucmr_results) covers only public water systems, not private station wells."
- Three claims graded unsupported (not "not checkable here"): Pleasant Garden "southeastern" (no fetched page gives direction), Scott's DEQ figures (appear only in the article's own quotes), Ferguson's Piedmont remark ("Piedmont" not in the report text).
