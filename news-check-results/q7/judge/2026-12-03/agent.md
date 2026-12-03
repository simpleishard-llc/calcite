# Judge — news q7, TokenPost "Companies mentioning stablecoins in US filings rise to 72" (Enna Lee, 2026-12-01), 2026-12-03

**Question/claim:** Fact-check TokenPost's count that 72 US-listed operating companies mentioned stablecoins in SEC filings (10-K/10-Q/8-K) from Nov 1 to Dec 1 2026, up from 61 in Aug 1 to Sep 1. The piece also gives 22 new mentioners, bitcoin 125 (from 131), ethereum 53, 245 digital-asset companies, a filer leaderboard, and SIC and state splits. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three ran fresh today. Everyman (morning run) and expert used composed prompts with both fingerprint markers. Askamerica ran the production news-check prompt verbatim on the engine-dev jar.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | not assigned ("at most 1") | 1 | 1 |
| 72 vs 61 stablecoin companies | not checkable (EDGAR FTS 403) | 76 CIKs less 4 funds = 72; Aug 65 less 5 = 60 | 76 vs 65 raw CIKs; funds not removed |
| 22 new mentioners | not checked | 24 | not checked |
| SDEV, KIDZ, NAKA new | SDEV exists; others not found | all three in Nov 8-Ks, none in Aug | not checked |
| Bitcoin 125, ethereum 53 | not checked | 126 and 54 after fund exclusion | 169 and 85 raw; not compared |
| Leaderboard | not checked | internally inconsistent (Strive 9 bitcoin > 8 digital-asset) | Strive not top; American Bitcoin 12 on a four-term union |
| State ranking | not checked | not checked | NY leads; CA 53 > FL 41, so the order does not reproduce |
| Visual | none | report.html | agent-dashboard.png, agent-report.html |

## Verification

The raw EDGAR full-text-search counts agree between the two personas that reached EDGAR. For "stablecoin", forms 10-K/10-Q/8-K, both got 76 distinct CIKs for Nov 1 to Dec 1 and 65 for Aug 1 to Sep 1. The source is the transcript tool results (askamerica's curl totals of 97 and 86 hits; expert's `total 97 ... ciks 76` and `total 86 ... ciks 65`). Askamerica's further step, dropping fund, ETF and trust names by regex, is what turns 76/65 into 72/60. That makes its comparison to the article's operating-company figure like-for-like, which expert's raw count is not. Its leaderboard objection is sound on the article's own numbers: a company cannot have more bitcoin filings than digital-asset filings if bitcoin is one of the digital-asset terms.

The warehouse could not answer this, and that is a real defect. Askamerica's `sec.mda_sections` query returned 2 companies vs 10 (stablecoin) and 2 vs 25 (bitcoin) for Aug vs Nov. I reproduced the cause: `sec.filing_metadata` holds 141 10-K/10-Q accessions for Aug 2026 against 4,155 for Aug 2025, and 160 vs 4,399 for May. Filed as #1876.

Claim shape: all eight graded claims are the outlet's own counts (`author_claims`), with no named third party. A single rating is correct. Compliant.

Tooling note: `askamerica-news-desktop`'s tool allowlist includes `Bash`, and this run used it for curl/python against EDGAR. A real Desktop user has a Python sandbox rather than a shell, so the EDGAR recount slightly overstates what the Desktop client could do unaided. Its `web_fetch` connector tool reached the same endpoint, so the conclusion stands. The allowlist itself is a playbook matter, not changed here.

## Ranking rationale

1. **askamerica**: reproduced the headline on a like-for-like basis (operating companies only), checked the new-mentioner claim and the three named tickers, and found the one real error, the self-contradicting leaderboard. It left the SIC and state splits unsupported and said why.
2. **expert**: reached EDGAR and confirmed the direction and the +11. It is the only persona to test the state ranking, and it found the order does not reproduce. It did not remove funds, so its bitcoin and ethereum checks are not comparable, and it left three claims unchecked.
3. **everyman**: was blocked by a 403 on EDGAR full-text search, confirmed only that SDEV exists, and declined to assign a grade.

What would change it: expert would overtake askamerica if its state-ranking finding held under fund exclusion (it may: TokenPost's FL 38 vs CA 36 is close) and askamerica's leaderboard objection turned out to rest on a different term set. Neither is shown.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing to teach. The warehouse cannot do an all-forms full-text count (no 8-K text), and the fallback to EDGAR FTS is already what askamerica did. Expert's state-ranking check is the one step askamerica skipped, but it is the same EDGAR query grouped by `biz_states`, not a warehouse method. The corpus gap is #1876 (2026 10-Q seasons nearly missing in filing_metadata and mda_sections).
