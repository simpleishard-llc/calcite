# Judge — news q9 freebeacon-qatar-lobbyists-donations-around-meetings, 2026-12-10

**Question/claim:** Lobbyists paid by Qatar (Moran Global Strategies, $80,000/month under FARA; Rubin Turnbull) gave $164,900 to federal candidates in May-November 2026, including donations on days they met or spoke with Democratic lawmakers.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). Grep of the everyman and expert agent.md for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web snippets; FARA 2023 Exhibit AB; Yahoo/OpenSecrets. No FEC or current FARA statement | FARA 7255 supplemental statement of 11/30/2026 (read directly); warehouse fec.individual_contributions and fec.committees; Miami Herald, GMU, CRS | FARA 7255 (older statement, six months to 2026-04-30), FARA 6944, FEC API (rate-limited) |
| Vintage | 2023 filing | Current (May-Oct 2026 filing) | Stale statement for the money; FEC partial |
| Overall Pinocchio grade | 2 | 0 (engine and agent.md agree) | 2 |
| Claims graded | 11 | 20 in claims.json (18 graded; 3 unsupported, 1 not checkable) | 17 (6 verified, 2 partly, 7 not checkable, 2 misleading) |
| Central-claim verdict | Plausible but unconfirmed; insinuation exceeds evidence | Mostly true: timing overlaps real, about 9 of about 65 contacts, framing misleads | Not checkable for timing; fee verified; framing misleading |
| Visual | none | dashboard.png plus report.html | dashboard png plus html |

## Verification

Article text (fetched today). It says Qatar "pays $80,000 per month". It says lobbyists tied to the Rubin Turnbull contract gave $164,900 to federal, state and local candidates between May and November 2026, mostly in Florida. It says Moran gave $1,000 on Oct 9 to the El-Sayed/Van Hollen Victory Fund, as did McMillen. It says a Moran Global lobbyist met El-Sayed in person on Oct 12. It lists same-day gifts to Larson, Smith, Garcia, Lieu, Subramanyam and Coons. It says Durrer gave McCollum $2,500 the day after an Oct 13 meeting. It does not claim Qatar directed or reimbursed any gift. "Neither Moran Global nor Rubin Turnbull responded."

Note the article's $164,900 covers federal, state and local office; the task's central claim says "federal candidates". askamerica quoted the article correctly ("federal, state, and local").

I could not fetch the FARA PDF here. I spot-checked nothing beyond the article. What I can say:
- askamerica read the current FARA statement (filed 11/30/2026) and matched the article's dates (Oct 12 El-Sayed, Oct 13 McCollum, Oct 14 Durrer $2,500, Lieu 9/16, nine same-day pairs). It recomputed $164,900 from the 100 itemized entries. Those are the primary-source checks that bear on the central claim. The filing's contents are open items for the orchestrator to confirm (I could not open it).
- expert used an older statement (six months ending 2026-04-30). It reports "$80,000/month ... $640,000 subtotal". Six months at $80,000 is $480,000, so the $640,000 figure does not match its own rate (askamerica reports $480,000 over six months). Minor internal inconsistency. It could not reach the current statement, so it graded the dates, the total and six gift claims "not checkable here". These were checkable (askamerica checked them).
- expert says Moran gave $1,000 on 2026-10-08 to a different committee. Plausible and a useful partial cross-check; askamerica says Moran's Oct 9 gift is in the filing and found no McMillen warehouse rows. These two differ on the committee/date and I cannot settle it. Open item.
- everyman said $80,000/month "not confirmed" and graded claims 3 to 6 not checkable. It worked from a summary of the article only.

Which arm the evidence supports: the central claim (gifts around meetings) is partly true: same-day overlaps exist but are a minority of contacts, and the article shows no Qatari direction. askamerica's "mostly true, framing misleads" fits this. Expert and everyman reach the same framing conclusion but without evidence on the timing.

askamerica engine rating vs agent.md: report.html says "Overall rating: 0 Pinocchios from the claim scores"; agent.md says 0 Pinocchios. No mismatch. Calibration note: 0 Pinocchios sits oddly beside "very biased", three unsupported claims and a central claim graded "mostly true" with an admitted misleading lede. A grade of 1 would be easier to defend. This is a mild calibration concern in the engine's score-to-Pinocchio map, not a factual error.

Massoglia regroup: in claims.json the quote is now group `subject_claims` with speaker "Anna Massoglia", verdict unsupported. The regroup is correct. The quote appears in the article text, so askamerica's "appears to come from a private interview; no published copy found" is consistent. Everyman and expert both graded it not checkable.

Claims the arms missed: expert and everyman both missed the extra Moran gifts the piece omits ($2,000 on 10/14, $1,000 on 9/23), the Republican same-day pair (Womack 6/3), the Keating pair, and the ~65-contact base rate. They also missed the Gilbert/Rubin/Turnbull/Carmona FEC rows. Claims askamerica graded where evidence was thin: "Doha letter of intent" and "GMU mediating" were graded mostly true with differences; reasoned from the outlet's own prior story and Miami Herald. Acceptable.

## Ranking rationale

1. askamerica: current FARA statement, FEC warehouse rows, date-by-date matching, recomputed total, base-rate finding that the article omits, Massoglia handled as a subject claim, honest unverified list (McMillen, fundraiser, Donalds link). Weakness: 0 Pinocchios grade is generous.
2. expert: correct framing verdict and a clear "what would change the grade". But it used a stale FARA statement, hit an FEC rate limit (reported, not bypassed, which is right), and left seven claims not checkable that were checkable. Its $640,000 subtotal conflicts with $80,000 x 6.
3. everyman: worked from an article summary, 2023 filing, no FEC, nearly all claims not checkable. Its caveats are honest and its framing critique is sound.

What would change the ranking: if the orchestrator finds the FARA 11/30/2026 statement does not contain the dates askamerica reports, askamerica drops below expert. If McMillen's Oct 9 gift is confirmed in FEC data, expert's partial check gains weight.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. askamerica used it correctly: warehouse FEC first, then FARA directly. Two patterns are worth adding to that recipe or a sibling. First, for "X gave around meetings with Y" claims, compute the base rate of all contacts against same-day gifts, and include out-of-party and omitted gifts (askamerica did this). Second, when FEC bulk data lags (the warehouse fund data runs to 2026-09-30), say so per claim and do not grade later-dated gifts. Expert's use of the FEC employer field to link McMillen to Moran Global is a reachable pattern: the warehouse fec.individual_contributions has an employer column, so a recipe can say to match lobbying-firm staff by employer. askamerica did not need it here but a recipe note is cheap. No FARA table exists in the warehouse; askamerica read PDFs directly via web, which worked.

askamerica is #1, so no cause classification is required beyond the note.

Proposed resolution: d — no actionable cause for rank; optionally add the base-rate and employer-match notes to `fact-check-a-news-article`.

## Corpus gaps stated

- "no FARA table is in the warehouse, so the FARA filings were read directly."
- McMillen's $1,000 on Oct 9: "not in the filing; no warehouse rows (fund data loaded through 2026-09-30); FEC receipt pages are empty shells."
- Maryland fundraiser and invitation inference: "no independent record found."
- $60,000 to "A Stronger Florida": confirmed in the filing, but "no source ties the PAC to Donalds."
- Massoglia quote: "appears to come from a private interview; no published copy found."
- "Hamas-friendly" label: graded "not checkable here" (a characterization; CRS confirms the Hamas political office but not the label).
- Not loadable: FEC receipt pages, Muck Rack, abdulforsenate.com (403), AJC copy (404).
