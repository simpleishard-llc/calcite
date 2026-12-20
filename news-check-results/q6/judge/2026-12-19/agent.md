# Judge — news q6 — nextgov-wyden-102-gov-domains-lack-anti-spoofing, 2026-12-19

**Question/claim:** Nextgov (Dec 18, 2026): "Over 100 .gov domains lack full anti-spoofing protections, Wyden says." Central claim: at least 102 .gov addresses at 28 agencies lack full DMARC, per a Wyden letter.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (fingerprint markers present); askamerica used the fixed news-check dispatch prompt. A grep of the everyman and expert answers (and expert's report) for "askamerica" found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search/fetch only; letter unreadable; no DNS | Wyden letter PDF read in full, Nextgov and CyberScoop pages, web; warehouse searched (no DMARC table) | Live DNS (`dig @8.8.8.8`, 2026-12-19), BOD 18-01, news; letter not found |
| Vintage | Dec 2026 | Letter snapshot Dec 14, 2026; fact-check Dec 19 | DNS Dec 19, 2026 |
| Claims graded | 11 | 11 (9 author claims, 2 source-audit) | 16 |
| Central claim (102 / 28) | "Attributed accurately, number not independently verified" | True (matches letter; 28 is the reporter's tally of Appendix A, plus DoD in Appendix B) | "Not checkable" |
| Pinocchio grade | 1 | 1 | 1 |
| Notable findings | Caveat on mixed civilian/DoD scope; Wyden's LoSapio hold; NDAA claim "not checked" | Found the NDAA error: letter cites Section 1645 of the FY2019 NDAA, article says FY2017; Friday Davies vote unsupported; quotes matched verbatim | First-hand DNS: passport.gov and whistleblower.gov no `_dmarc`; dc3on.gov three conflicting records; jira.protectivedns.cisa.gov p=none; "nominated" for Davies is loose; NDAA claim "not verified" |
| Visual | none | report.html with claim table | dashboard PNG + report |

## Verification

- **Central claim.** I tried the Wyden PDF with WebFetch. It returned raw compressed PDF bytes, and my own text extraction failed (font-encoded streams). A web search found no copy of the letter or a 102 / Section 1645 match. I could not confirm the 102 figure or the Section 1645 citation myself. Open item for the orchestrator: read the letter PDF and confirm "at least 102", "at least 90", and "Section 1645 ... Fiscal Year 2019".
- What I can say: askamerica's logged calls show it fetched the PDF (seq 4) and its `claims.json` quotes the letter text for each claim (e.g. "at least 102 civilian and defense .gov addresses"; "at least 90 federal civilian .gov addresses still fail to send these reports"). The expert's live DNS results independently fit the letter's named-domain examples, which makes the letter's other content credible. The central verdict "true as attributed" is the one supported by the evidence available. Everyman and expert both left it unverified, which is honest but less complete.
- **NDAA claim.** Only askamerica checked it against a primary document and graded it mostly false (FY2017 vs FY2019). Everyman and expert said "not checked / not verified". If the letter says FY2019 §1645, askamerica caught a real error that the others missed.
- **Named domains.** Everyman: attributed, not checked. Askamerica: verbatim in the letter, not re-queried in DNS. Expert: confirmed in DNS. Expert has the best first-hand evidence here.
- **Quote "fail to block fake emails outright".** Askamerica: verbatim in letter. Everyman: not checkable. Expert: "consistent with DNS; quote not seen".
- **Friday Davies floor vote.** Askamerica: unsupported, with reason (CyberScoop carried no date). Everyman: not confirmed. Expert did not list it as a separate claim. Calibrated in all arms where addressed.
- **Askamerica rating vs agent.md.** The engine report states "Rating: 1 Pinocchio"; `agent.md` states "1 Pinocchio". No mismatch. Claim totals: `claims.json` has 11 entries; report shows 9 author claims graded (7 true, 1 mostly false, 1 unsupported) plus 2 source-audit true. Report line "Honesty 91/100".
- **Stale vintages / wrong table:** none. No warehouse table applies.
- Askamerica graded no claim true or false without evidence. Expert's "Davies nominated is loose" refinement is a fair point askamerica graded as plain true (CyberScoop: committee approved Davies); minor.

## Ranking rationale

1. **askamerica.** It read the primary document, graded the central claim with evidence, caught the one factual error in the piece, matched quotes verbatim, and kept "unsupported" to the one claim with no source. It covered the article's context claims (18F, National Design Studio, TrumpRx, midterms). It did not run DNS (no shell), and its "context omitted" note is thinner than the others on mixed p=none/absent records.
2. **expert.** Only arm with first-hand DNS evidence for the named domains and a good framing flag (counts mix p=none, absent and broken records; passport.gov has no MX). It could not find the letter, so the headline counts and quote were left unverified, and it missed the NDAA year error.
3. **everyman.** Reasonable caveats and a correct 1 Pinocchio, but nothing first-hand: no letter, no DNS. Several claims were "plausible, not checked".

What would change the ranking: if the letter does not say FY2019 §1645 or does not say 102, askamerica's lead shrinks and expert (live DNS, honest about gaps) would rank first. If the letter confirms them, the order holds.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Recipe `fact-check-a-news-article` was served (calls.jsonl seq 2) and followed: the primary document (the letter) was read first.
- Pattern worth noting from expert: live DNS TXT checks for DNS-checkable claims. Askamerica has no shell and no DNS tool, so this is not reachable through the connector. The warehouse has no DMARC or .gov DNS dataset (search_catalog "dmarc" returned nothing).
- Pattern from everyman: a conflict-of-interest note (Wyden holds a LoSapio nomination). Askamerica did not raise it. Small, and covered by `surface-known-dissent-on-contested-claims` in spirit.

Proposed resolution: d — askamerica is #1; the expert's live-DNS edge needs a shell, not a recipe change.

## Corpus gaps stated

- "search_catalog found no table for DMARC or .gov email-authentication status. It reports that 'dmarc' matches nothing in the catalog." (claims.json: "'dmarc' matches no table; graded on the letter.")
- "Warehouse has no DMARC/.gov DNS table." (report subtitle)
- Friday Senate floor vote on Davies: graded "unsupported", reason: "CyberScoop (read) and searches carry no Friday floor-vote date; Senate floor schedule not found."
- "Not done: I did not re-query live DNS for the listed domains."

## Orchestrator note (open item checked)

Read the Wyden letter PDF through the engine's own fetch (6 pages): it says "at least 90 federal civilian .gov addresses still fail to send these reports to CISA", carries "102" on page 1, and states "Section 1645 of the National Defense Authorization Act For Fiscal Year 2019 requires the Department of Defense to implement the same protections". askamerica's central verdict and its NDAA-year catch stand; the ranking stands.
