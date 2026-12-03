The TokenPost article's claims about stablecoin, bitcoin and ethereum mentions in SEC filings are balanced and mostly accurate; 3 claims could not be confirmed.

**Rating: 1 Pinocchio.**

Article: https://www.tokenpost.com/news/investing/66137 (fetched successfully).

## Method
- Warehouse first: search_catalog and sec.mda_sections/filing_metadata. The warehouse holds only 10-K/10-Q MD&A text (no 8-Ks) and is sparse for Aug-Sep 2026 (stablecoin MD&A hits: 2 companies vs 10), so it cannot reproduce an all-filing-text count.
- Independent primary source: SEC EDGAR full-text search (forms 10-K, 10-Q, 8-K), Nov 1-Dec 1 2026 vs Aug 1-Sep 1 2026. Funds, ETFs and trusts were excluded by name match, so the counts are approximate.

## Claims
| Claim | Verdict | Evidence |
|---|---|---|
| 72 operating companies mention stablecoins, up from 61 (central) | True | 76 CIKs less 4 funds = 72; Aug: 65 less 5 = 60 |
| 22 had no stablecoin filing in the earlier period | Mostly true | 24 new CIKs, all entity types |
| SDEV, KIDZ and NAKA were among the new mentioners | True | All three appear in Nov 8-Ks and none in Aug hits |
| Bitcoin 125 (from 131), ethereum 53 | True | Bitcoin 126 (Aug 133); ethereum 54 |
| Filer leaderboard (Strive 8 digital-asset filings; Strive 9, American Bitcoin 8, Nakamoto 7 bitcoin filings) | Partially false | Internally inconsistent. Bitcoin is a subset of digital assets, yet Strive's bitcoin count (9) exceeds its digital-asset count (8). American Bitcoin and Nakamoto have bitcoin counts that would put them in the digital-asset list, and they are absent. My recount of literal "bitcoin" filings: Strive 7, Bitmine 7, Empery 6, American Bitcoin 4, Nakamoto 4. |
| 245 companies, 482 filings, 68 funds, total 313 | Unsupported | The arithmetic is consistent (245+68=313), but the "digital assets" term set is undefined, so I could not recompute it. |
| SIC and state rankings (74 other financial services; NY 47, FL 38, CA 36) | Unsupported | Not recomputed. |
| 56 digital asset treasury mentions (from 55); 49 new digital-asset companies | Unsupported | The term definitions are not reproducible. |

## Misleading-framing flags
- A "mention" is not a holding or a strategy. The editor's note discloses this.
- Two 30-day windows are not a trend. Both fall in quarterly-report season, so they are comparable.
- "Rise to 72" can be over-read as adoption.

Local report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q7/askamerica/2026-12-03/report.html