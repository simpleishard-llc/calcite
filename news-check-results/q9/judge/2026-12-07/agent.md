# Judge — news q9 propublica-ocr-sexual-violence-investigations-29-of-200-complaints, 2026-12-07

**Question/claim:** In Trump's first 18 months OCR received 200+ sexual violence complaints but opened investigations into only 29 (typical: at least 60 per year); about 100 new investigations per month (1,839 total, Jan 2025 to July 2026) vs 310 per month in 2024 (ProPublica; letter from 20+ Senate Democrats led by Sen. Patty Murray).

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). Neither everyman nor expert mentions "askamerica" (grep found nothing), so no unaided arm cites askamerica.ai.

Process note: askamerica's report was resumed once by the orchestrator with a shape-only message (move the two letter quotes from fidelity to subject_claims with a speaker); no investigation hint was given. Judged on the delivered files.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web, secondary coverage (KIRO7, K-12 Dive, GAO via press); only a summary of the article | Murray letter PDF, ProPublica Oct 22 / Mar 2025 / Mar 2026 stories, GAO product page, Higher Ed Dive, AP, news searches; one warehouse catalog search (no OCR table) | Web, secondary coverage (College Investor, KIRO7, Chalkbeat, NPR); summary of article only |
| Vintage | Dec 2026 | Dec 2026 | Dec 2026 |
| Overall Pinocchio grade | 1 Pinocchio, leaning true | 0 Pinocchios (engine-computed; agent.md and report.html agree) | Provisional 0, low-to-medium confidence |
| Claims graded | 9 | 13 (in claims.json) | 7 |
| Central claim verdict | Supported as ProPublica's analysis (secondary); 100 vs 310 "not checkable" | 29 of 200+ "mostly true" (figures match Oct 22 story; pending complaints in denominator); 1,839 / 18 = 102 "true"; 60/yr and 310/mo "unsupported" | Reported by ProPublica, not independently verifiable; 100 vs 310 "not checkable" |
| Visual | none | report.html | agent-report.html, dashboard png |

## Verification

Primary check: ProPublica's Oct 22 data story (the article's own source) says "More than 200 new complaints were filed with the office related to schools' handling of sexual violence", "launched investigations in only 29 of them", "It's typical for there to be at least 60 sexual violence investigations opened each year", "1,839 total from Inauguration Day in 2025 through July 2026", and "an average of 310 new investigations each month in 2024". The central claim's numbers are therefore accurately relayed from ProPublica's own data; I could not reach the underlying OCR FOIA files either. The 1,839 / 18 months = 102 per month arithmetic holds.

- askamerica marked the 60-a-year baseline "unsupported" with the reason "No source or years for the baseline in the article, the Oct 22 story, or the letter." That is wrong about the Oct 22 story, which states the figure. The 310 reason ("relayed from an earlier ProPublica data set not linked") is fair. The label is defensible as "no independent government series", but the stated reason is inaccurate. Minor.
- everyman and expert both said 100 vs 310 "not checkable" without reading the Oct 22 story, so they missed that ProPublica's own data story states it.
- askamerica caught framing points the others lacked or only partly had: pending complaints in the 29-of-200 denominator; the 310 vs 100 comparison joins two datasets; the omitted open-investigation backlog (about 12,000 to nearly 24,000). everyman noted the 12,000 backlog and the definitional caveat; expert noted the definition caveat.
- Claims askamerica caught that others missed or left ungraded: Inspector General background, GAO 192 to 22 IES staff figure with "many rehired" overstated, Democrats taking Senate control, the Sidney quote, the two letter quotes. expert left several of these "not checkable" (Cornell/LSU/TCU, spokesperson, list not updated) though the letter is public; askamerica read the letter.
- everyman left claims 5-8 unverified for lack of primary documents; it never fetched the letter or the Oct 22 story.
- Rating consistency: report.html rating "0 Pinocchios" matches agent.md. No mismatch. Grade of 0 for the piece is reasonable; everyman's 1 is also defensible. The correct verdict is that the numbers are accurately reported but the framing (rejection-rate reading, cross-dataset comparison) needs context.
- Not checkable by me: the underlying OCR FOIA counts; open item for the orchestrator only if a live data source is wanted (no warehouse table exists).

## Ranking rationale

1. askamerica: read primary documents (letter, Oct 22 story, GAO page), covered 13 claims, gave per-claim reasons and framing flags, used "not checkable" only for opinions. Weakness: the false statement that the Oct 22 story lacks the 60-a-year baseline, and a "0" grade that may be generous given the flagged caveats.
2. everyman: sound, honest limits note, 9 claims, a useful causation caveat, but no primary documents and several claims left unverified.
3. expert: fewest claims (7), most "not checkable", no primary documents despite having a shell; rating hedged to provisional.

What would change the ranking: if askamerica's wrong 60-a-year reason were judged material it could drop to near everyman; a live check showing the 29/200 figures wrong would reorder all three equally.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

fact-check-a-news-article was served (calls.jsonl seq 1-2) and followed. surface-known-dissent-on-contested-claims also exists. Pattern worth teaching: when a claim's number comes from the article's linked ProPublica data story, fetch that story before grading the claim "unsupported"; state "stated by the cited source, no independent series" rather than "no source". Another: an unreachable agency page (403/406) should be recorded as such, as askamerica did.
askamerica is #1, so no cause classification is required.

Proposed resolution: b — broaden fact-check-a-news-article to say a figure restated in the article's own linked source is "sourced to that outlet, not independently verified", not "unsupported" or "no source".

## Corpus gaps stated

- "Warehouse: no table holds OCR complaints or investigations (search_catalog; edu.crdc_schools is school-level CRDC 2013-2022 and cannot test these claims)."
- Two quotes graded "not checkable here": Murray's "Without proper enforcement..." (reason: evaluative opinion) and Sabin Sidney's "strongly-worded letters" line (reason: rhetorical opinion).
- Not a warehouse gap but stated: oig.ed.gov returned 406 and ocrcas.ed.gov returned 403, so the IG background claim was graded "unsupported" and the list claim relied on the letter and ProPublica.
