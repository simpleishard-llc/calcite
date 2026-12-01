# Judge — news q8, Banking Dive "Alabama's Family Savings Credit Union buys Liberty Bank" (2026-11-25), 2026-12-01

**Question/claim:** Fact-check the Banking Dive piece: Family Savings Credit Union ($1.3B assets, 21 branches, ~83,000 members, founded 1951) agrees to buy Liberty Bank ($264M assets, founded 1971, seven branches); combined $1.5B, closing Q3 2027; the deal is the 11th proposed bank acquisition by a credit union in 2026 and the third in three weeks; earlier branch deals with Merit Bank (2024) and Citizens Bank & Trust (~$63M); ICBA's Rebeca Romero Rainey says the data are clear these deals harm small businesses. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 0 |
| Liberty $264M / 1971 / 7 branches | from deal coverage; founding not checked | FDIC data in warehouse: $264.7M (2026-09-30), established 1971-05-29, 7 offices | assets and branches from coverage; 1971 not found |
| 11th deal, third in three weeks | consistent with Banking Dive's own tally | dated sequence (Nov 10, 18, 24) from Banking Dive and a Tyfone tally | same sequence from Banking Dive |
| Family Savings $1.3B / 83,000 / 21 branches / $1.5B / Q3 2027 | partly (pro forma, close date via coverage) | unsupported (only the party's own release, which loaded empty) | verified via Credit Union Daily |
| Citizens Bank & Trust ~$63M | not checkable | unsupported (al.com 403) | discrepancy: ~$50M deposits + $21M loans = $71M |
| Merit Bank "2024" | consistent | confirmed from Family Savings FAQ | agreement late 2024, close H1 2025 |
| ICBA quotes | attribution correct | verbatim against ICBA's Nov 24 release; "data are clear" unsupported advocacy | matches Credit Union Daily |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's Liberty figures come from `banking.institutions` (cert 20429) and `banking.locations`, the FDIC's own records; this is the only independent check of the bank-side numbers and the only arm to confirm the 1971 founding. The Family Savings figures exist only in the parties' press release; expert's "verified" rests on Credit Union Daily relaying that release, which shows fidelity, not independent confirmation. Askamerica graded them unsupported and stated why (no NCUA financials in the warehouse; release file empty), which matches the fact-check recipe's rule on an interested party's own figures. Expert's $63M-vs-$71M point is a real catch, though "valued at about $63M" may be a different measure from deposits plus loans, so it is unresolved rather than an error.

Claim shape: Romero Rainey's two statements are `subject_claims` with speaker; relayed company figures are `fidelity` / `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Primary-record verification of every bank-side figure, the dated deal sequence, verbatim ICBA quotes, and a correctly calibrated "unsupported" on figures sourced only to the parties.
2. expert. Broadest coverage and two small discrepancy catches (Citizens deal value, Merit timing), but its credit-union verification is secondhand relay of the same release and it missed the founding date the FDIC record holds.
3. everyman. Accurate summary from deal coverage, quotes and most company figures left unchecked.

What would change it: if the Citizens Bank & Trust value turns out to be $71M on the same basis, expert's catch outweighs askamerica's founding-date check and the top two swap.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

Nothing an unaided arm did that askamerica should copy; expert's broader relay coverage is the behavior the recipe deliberately avoids treating as confirmation. Gap filed: #1798 (NCUA Form 5300 credit-union call report financials).
