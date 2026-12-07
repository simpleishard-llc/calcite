**The Texas Tribune article's claims about the TXP data center tax study, local abatements and state data center policy are balanced and mostly accurate; 3 claims could not be confirmed.**

**Rating: 1 Pinocchio.**

Article: https://www.texastribune.org/2026/12/01/texas-data-center-property-tax-revenue-abatements/ (Paul Cobler, Dec. 1, 2026). Report page: http://127.0.0.1:55301/a/4f9c69b8f32b9c48bcb527b4eb1518ca.html (report_id 20261207-075017-the-texas-tribune-article-s-claims-about).

## Method
The warehouse has no table for data center tax revenue or abatements, so claims were graded from primary documents. `fiscal.govt_finance_by_unit` (item T01) gives only context: Texas local property tax of about $65B in 2024. The TXP/Texans for Economic Liberty study (Google Drive) would not load, so its figures are graded unsupported, not false. A KERA/HPPR syndication repeats the Tribune text and is not an independent source.

## Claim results
- **Central claim, $2.1B in 2027 and $5.1B in 2028 (TXP study): unsupported.** It is a commissioned projection I could not read. The piece is internally consistent: 3.9 + 1.2 = 5.1, and 5.1 + 5.2 = 10.3.
- **School districts $3.9B, other local entities $1.2B, queue scenario $5.2B / $10.3B: unsupported.** The study was unavailable.
- **22% of the commercial and industrial tax base in 2028: unsupported.** No table carries it.
- **Up to $2.75B abated in 2028, "70%": mostly true.** 2.75 / (2.75 + 1.2) = 69.6%, but that holds for the city and county share only. Against all local revenue (5.1 + 2.75) it is about 35%.
- **The 2025 study found "nearly $1.6 billion in local property taxes" in 2024: partially false.** The Mangum Economics report (Feb 2025) says the $1.6B is total local revenue, including sales and operational-purchase taxes. Its Table 2 property tax lines are $784.9M non-school plus $240.7M school kept locally, about $1.03B. This is the one verifiable error.
- **The 2025 study was commissioned by the Data Center Coalition: mostly true.** The PDF names its client as "Texas Data Center Impact". The Tribune's April story says the Coalition's Dan Diorio cited a study commissioned by his association.
- **Tribune found at least 53 agreements worth more than $1B: true.** Matches the Tribune's Nov. 17 analysis (53 agreements, 34 data centers).
- **$3.2B sales tax exemption over two years: true.** From the comptroller, per the Tribune's April 8 story.
- **Schools cannot offer abatements: true.** Tex. Tax Code 312.002(f) and the Comptroller's Chapter 312 page.
- **Abbott's September permit pause, since lifted: true.** The claim that he ordered data centers to pay the full cost of grid infrastructure is mostly true. The Nov. 4 story says regulators are still working out that process.
- **Hinojosa's moratorium call: true.**
- **"Bipartisan coalition" intent to strip the sales tax break: mostly true.** The sourcing says lawmakers are "considering" repeal or limits, which is softer than "intent to strip".
- **Hockenyos quote: not checkable.** It is a value judgment. The "billions" it refers to are the unverified projections above.

## Misleading framing
- The 2024 baseline is mislabeled (all local taxes presented as property taxes). That makes the 2024 to 2028 contrast apples to oranges.
- The 70% abatement rate is easy to over-read as a share of all data center local revenue.
- Both studies come from industry-aligned commissioners, which the piece partly discloses. It does not note that school revenue is partly recaptured by the state (Mangum Table 2).
- The $5.1B is a build-out projection modeled from electricity usage, not collected revenue.

Sources: Mangum Economics PDF (read in full); Tribune stories of Nov. 17, Apr. 8, Nov. 4 and Nov. 17 (TCEQ); HPPR/KERA syndication; Texas Comptroller Chapter 312 page; warehouse `fiscal.govt_finance_by_unit`. The Google Drive study, the Baker Institute page (HTTP 403), and the Mangum host root (HTTP 400) did not load.