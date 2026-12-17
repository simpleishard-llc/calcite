# The Florida Phoenix article's claims about midterm megadonors, crypto and dark money (article text not read) are mostly accurate, with misleading framing; 1 claim could not be confirmed.

**Rating: 1 Pinocchio.**

Report: http://127.0.0.1:64713/a/a444b33e41d63cffaa9916ba8827d65e.html (report_id 20261217-122101-the-florida-phoenix-article-s-claims-abo)

## What was and was not read
- The Florida Phoenix page returned HTTP 403, as did its /amp/ copy. The article's own wording and any quotes in it were NOT read, so quote fidelity is ungraded.
- The URL marks it a republication ("repub"). I graded the claims in the matching Brennan Center report, "Big Changes to Makeup of the Biggest Midterm Donors" (read in full). No page carrying the exact Phoenix headline loaded, so this is the likely source, not a confirmed copy.

## Warehouse checks (fec.individual_contributions, 2026 partition)
| Claim (Brennan) | Warehouse | Grade |
|---|---|---|
| Musk $483M with United States of America Inc. | $359.0M (Musk) + $6.1M (USA Inc) = about $365M; gap of about $118M unreconciled | mostly true |
| Uihlein couple $147M, second to Musk | about $137.6M across name variants | mostly true |
| Adelson $67M | $67.6M | true |
| Bloomberg $61M through Oct 14 | about $52.1M in individual rows; much of his giving goes via a group | mostly true |

## Claims the warehouse cannot test (Brennan's own donor matching)
- Top 40 donors gave more than $2.4B through mid-October: mostly true. No donor-matched table exists. Al Jazeera's top-50 figure is $2.77B, consistent in scale. Central claim.
- Dark money $699M, 13 times 2014, 29% of top-40 giving: mostly true. $699M/$2.4B = 29.1%. A second Brennan version prints 27%.
- Crypto 13% of top-40 giving, $304M: true against the corrected report ($304M/$2.4B = 12.7%). Other coverage prints 14%.
- Top 40 totals more than 50% above the $1.6B for the whole 2022 cycle: true (2.4/1.6 = 1.50, borderline).
- GOP-loyal donors give more than 3 times Democratic-loyal donors: mostly true. It depends on Brennan's party coding. FEC totals for Musk and Uihlein against Bloomberg and Soros point the same way.
- Labor has fallen off the top 40 list: unsupported. Only Brennan's own sector coding states it. search_catalog found no donor-level sector table.

## Misleading framing (flagged)
- Brennan's published versions differ (crypto 13% vs 14%, dark money 29% vs 27%, after a coding-error correction). If the Phoenix version carries the older figures, it is stale.
- The top-40 totals come from LLM-assisted donor matching, not an FEC-published count. Presenting them as FEC totals would overstate precision.
- Direction is right on every theme: more money, more crypto, more dark money.

## Not done
- Quotes in the Phoenix piece were not checked.
- Soros's $102M via a company and a nonprofit was not checked, because only individual-entity rows were queried.
- Brennan's methodology (LLM-assisted matching, thresholds, FEC processed plus raw OpenFEC data) was not independently replicated.
