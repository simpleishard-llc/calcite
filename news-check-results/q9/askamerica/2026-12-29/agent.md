# The Cisco Blogs article's claims about KEV growth, breach-report findings and the NemesIIS flaw are mostly accurate, with misleading framing.

**Rating: 1 Pinocchio** (Washington Post 0-4 scale).

Article under review: https://blogs.cisco.com/security/the-exploitation-gap-is-widening (Jason Maynard, December 22, 2026). Checked December 29, 2026. The article has no direct quotations.

Local report page: http://127.0.0.1:52220/a/a0ada91362eea9f581e50d3d97686b3f.html (report_id `20261229-113931-the-cisco-blogs-article-s-claims-about-k`)

The honesty and bias scores are on the report page.

## Summary

Most numbers check out. There is one clear error, the "zero-day" label on NemesIIS. The line that datasets show impact rising faster than the KEV count goes further than its evidence.

## Error

**"Microsoft IIS zero-day" (CVE-2026-142748) - partially false.** Microsoft patched it December 8 and had detected no exploitation; exploitation was first reported December 9. It is a .NET Framework (ASP.NET) flaw reachable through IIS. Cisco Talos shows the two flaws exploited at patch release were others (Exchange and Azure API Management). Attackers have used ARTEX against NemesIIS, so that part holds.

## Overreach and misleading framing

- **"Multiple independent datasets show the real-world impact rising faster than the catalog count alone" - mostly true, but overreaching.** Over matched periods, KEV additions rose 42% in Verizon's window (177 to 252) against a 55% rise in its exploitation share, and 26% in IBM's window (197 to 249) against a 56% rise in its AI-driven share. Mandiant's exploit share slipped from 33% to 32%. IBM's measure is not about exploitation, and shares are being compared with counts.
- **Data years.** The breach reports mostly predate the 2026 KEV surge: Verizon November 2024 to October 2025, Mandiant calendar 2025, IBM March 2025 to February 2026. The article does not say so.
- **Credential abuse at 13%** is partly a method change. Verizon says it would have been 16% without the new pretexting category.
- **Omitted context.** KEV additions as a share of published CVEs fell from about 0.49% to 0.30%.

## Claim by claim

Checked against the AskAmerica warehouse (cyber_vuln.kev_catalog through December 23; cyber_vuln.vulnerabilities through December 27):

| Claim | Verdict | Evidence |
|---|---|---|
| "The Exploitation Gap Is Widening" (headline) | Mostly true | Supported, but remediation data ends October 2025 |
| 366 KEV additions through mid-December | True | 364 by Dec 16, 367 by Dec 17 |
| Full year around 400 | Mostly true | 383 by Dec 23; likely about 390 |
| 245 in 2025 | True | 245 |
| Flat 186-187 in 2023 and 2024 | True | 187 and 186 |
| Second half strongest, several months mid-30s to low 40s | Mostly true | Jul-Dec: 26, 31, 43, 36, 44, 57 (Dec through the 23rd) |
| 555 additions in 2022 | True | 555 |
| Much of 2022 was backfill | True | 412 of 555 had CVE IDs from 2020 or earlier |
| Catalog launched late 2021 | True | First entries November 3, 2021 |
| Stabilized, then rose with 2026 | Mostly true | The rise began in 2025 (+32%) |
| CVE volume more than doubled | True | 120,342 vs 46,804 through Dec 12 |
| 120,691 CVEs, 12,279 critical, 48,568 high | Mostly true | 120,342 / 12,146 / 47,530 |

Checked against primary sources, because the warehouse does not hold these measures:

| Claim | Verdict | Evidence |
|---|---|---|
| Verizon: exploitation top vector for first time, 31% from 20% | True | Verizon report; Help Net Security for "first time" |
| Credential abuse 13% | True | Verizon report |
| 26% of KEVs fully remediated, from 38% | True | Verizon report |
| Median 43 days to patch | True | Verizon report (from 32) |
| Mandiant: time-to-exploit plummeting | True | -7 days, per a Google Cloud post citing M-Trends 2026 |
| Edge and core devices targeted | True | M-Trends executive edition |
| Exploits the number 1 initial vector | True | 32% (33% the year before) |
| Breakout times in minutes | True | CrowdStrike: 29 minutes average in 2025 |
| IBM: AI-enabled malicious breaches up 56% | True | A rise in the share of malicious attacks (IBM page and report PDF) |
| Agentic frameworks in confirmed use against government and critical infrastructure | True | Cisco Talos |
| They lower the skill and time required | True | Talos assessment, not a measured effect |
| AI is an accelerant, not a new technique | Not checkable | Opinion |
| Containment window shorter than response processes were built for | Not checkable | Opinion |

## Not graded, and limits

- 2027 predictions, the "bring your own AI" speculation, the acronyms and the reader comment on them.
- Opinion lines ("a high KEV number by itself does not equal industry impact", "teams are just overwhelmed and tired"), defensive advice and product links.
- The four chart images in the article could not be read.
- The cited cvetodo page is live (now 127,289); its December 12 snapshot could not be retrieved.
