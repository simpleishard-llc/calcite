# Judge — news q7, Fox Business "Progressive Democrat disclosed more stock trades than any other member of Congress" (2026-11-30), 2026-12-04

**Question/claim:** Fact-check Fox Business's report that Rep. Ro Khanna disclosed 4,787 stock trades since Jan. 3, 2025, the most in Congress and more than half of the 8,716 House Democratic trades (Republicans 6,273), per a Georgetown class report. It also covers his wife's trust selling $1,000-$15,000 of Nvidia twice, his Meet the Press denial, and his $1,700 refund-check proposal for costs "driven by the war in Iran." Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| 4,787, most in Congress | supported by secondary reporting | true: read the original Georgetown report (Oct 23) and the Capitol Markets tally it drew on | true via Newsweek/ABC; report itself not found |
| Party arithmetic | consistent | 54.9%, 58.1%, and 6,273 = 14,989 - 8,716 | 54.9%; 6,273 not checkable |
| Warehouse | — | `law.member_stock_transactions` has no Khanna or McCaul rows (paper/scanned PTRs) | — |
| $1,700 refund check | not found | true | true (announced Nov 16) |
| "Driven by the war in Iran" | not graded | unsupported causal claim; EIA gasoline $2.91 to $4.48 Feb-May 2026 fits the timing | not graded |
| Other findings | trusts are independently managed | "$15,0000" typo; Capitol Markets unnamed; the Senate half of the report (about 90% Republican) omitted | counts are not dollars; Quiver's 40,000+ on a different basis |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

The warehouse finding holds up. A direct count of `law.member_stock_transactions` gives about 90-105 filers a year from 2015 through 2026 (96 in 2025, 104 in 2026). Coverage is normal overall, but Khanna has no rows. That gap is already tracked: govdata-ops #1734 (no rows for Khanna; his PTRs are scanned) was closed in favour of #1743 (a PTR filing index plus an OCR pilot for scanned filings), which is open and awaiting approval. No duplicate filed. Askamerica correctly said the empty result is a coverage gap, not evidence of no trading, and went to the primary report instead.

The McCaul figures differ (askamerica 1,683 from Capitol Markets' Dec 4 tally; expert 1,447 from October-dated coverage). Both are disclosed with their dates, and the difference is a vintage difference, not an error.

Claim shape: Fox's own assertions are `author_claims`, the report's figures relayed by Fox are `fidelity` audits, and Khanna's quote is `subject_claims` with speaker. Compliant. Engine rating (0) matches the summary.

## Ranking rationale

1. **askamerica** — the only arm to reach the original report and its underlying data source. It checked all of the arithmetic, graded the one causal claim as unsupported with a relevant EIA series, and found the omitted Senate half, which bears directly on the piece's partisan framing.
2. **expert** — confirmed the main figures from secondary coverage and gave good context on counts versus dollars, but never found the report.
3. **everyman** — a similar but thinner check from summaries, and missed the refund-check proposal.

What would change it: little. Askamerica's 0 against expert's 1 is a judgment call on framing, but its sourcing is clearly stronger.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

Nothing new. Askamerica already treated an empty warehouse result as a coverage question, not a finding.
