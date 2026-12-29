# Fact check: "The Exploitation Gap Is Widening — What 2027 Likely Holds"

Source: https://blogs.cisco.com/security/the-exploitation-gap-is-widening (Jason Maynard, Field CTO, Cybersecurity, Cisco; dated December 22, 2026). Checked December 29, 2026.

## Verdict: One Pinocchio (on the 0-4 scale)

Most numbers hold up. One descriptive claim is wrong ("zero-day"). The framing runs ahead of the evidence: figures from different periods and measuring different things are presented as one 2026 trend.

## Claim by claim

| # | Claim in the piece | Finding | Grade |
|---|---|---|---|
| 1 | CISA's KEV catalog added 366 entries through mid-December 2026 | NVD's KEV date filter gives 344 through Dec 15 (102 + 99 + 143 across three windows). CISA's alert page shows 22 more added Dec 16, giving 366. By the Dec 22 publication date the count was 381, and it is 388 through Dec 29. | True as of Dec 16 |
| 2 | On pace for "around 400" for the year | 388 with a few days left. | Reasonable |
| 3 | 2025 had 245 | NVD: 88 + 78 + 78 + 1 = 245. | True |
| 4 | 2023 and 2024 were flat at about 186-187 | 2023: NVD 54 + 67 + 66 + 0 = 187. 2024: 186 from secondary sources and the year-end totals (1,239 at end-2024); my NVD query was rate-limited. | True |
| 5 | Several second-half months in the "mid-to-high 30s and low 40s" | NVD by month: Jul 26, Aug 31, Sep 43, Oct 36, Nov 44, Dec 62 (to Dec 29). Only Sep-Nov fit the description; December is far above it. The second half was the strongest (242 of 388). | Mostly true |
| 6 | 2022 had 555 additions, much of it backfill after the late-2021 launch | 555 matches the secondary source found and the cumulative totals (my NVD query for 2022 was rate-limited). The catalog did launch in November 2021; "much of it backfill" is a fair reading that I did not quantify. | True (555 confirmed from secondary data only) |
| 7 | Annual additions fell, stabilized, then rose with the 2026 acceleration | The rise began in 2025 (245, about 30% above 2024), not in 2026. | Mostly true |
| 8 | "Multiple independent datasets show the real-world impact rising faster than the catalog count alone" | Not shown. KEV additions are up about 58% on 2025 (388 vs 245). The Verizon figures cover an earlier period (about Nov 2024 to Oct 2025). IBM measures AI-enabled breaches, not exploitation. None of these is comparable to the 2026 KEV growth rate. | Unsupported |
| 9 | Verizon DBIR 2026: exploitation is the top initial-access vector for the first time, 31%, up from 20% | Verizon's announcement confirms 31% and "first time in 19 years" (the report's history). The 2025 DBIR figure was 20%. | True |
| 10 | "Credential abuse fell to 13%" | 13% is reported (2025: 22%). Descope notes part of the drop is a method change (pretexting is now counted separately); it estimates 16% on the old basis. | True, context missing |
| 11 | Only 26% of KEVs fully remediated, down from 38% | Help Net Security confirms 26% vs 38%, for 2025, and describes the population as critical KEV vulnerabilities. Tenable states it without the "critical" qualifier. I did not open the DBIR PDF. | True, but it is 2025 data |
| 12 | Median time to fully patch rose to 43 days | Confirmed by Help Net Security and Tenable (up from 32). | True |
| 13 | M-Trends 2026: mean time-to-exploit continues to plummet | Mandiant: an estimated -7 days for 2025; Help Net reports about -1 day for 2024. | True |
| 14 | "Exploits continue to be the number 1 initial vector" | Mandiant: 32% of intrusions, sixth year running. The sentence is not presented as a quotation in the article. | True |
| 15 | Breakout times are now measured in minutes (no source given) | CrowdStrike's 2026 report: average eCrime breakout of 29 minutes in 2025. | True |
| 16 | CVE volume more than doubled in 2026 "in several counts" | Trackers show about 126,000-127,000 CVEs for 2026 against about 48,000 for all of 2025. Talos reported +105% year on year through Q3. | True |
| 17 | As of Dec 12: 120,691 CVEs, 12,279 critical, 48,568 high | NVD, excluding rejected records, gives 117,211 published Jan 1 to Dec 12, about 3% lower. The cited page (cvetodo.com) now shows 127,147 / 12,819 / 50,705, which is consistent with an earlier snapshot. It shows no as-of date, so the Dec 12 figures cannot be reproduced exactly. | Broadly consistent |
| 18 | IBM: AI-enabled malicious breaches up 56% year over year | IBM release of July 29, 2026: "One in four malicious breaches were AI-enabled – a 56% increase over last year." | True |
| 19 | Attackers are combining the NemesIIS IIS "zero-day" (CVE-2026-142748) with the ARTEX AI framework | The combination is confirmed (Talos; Microsoft as reported). "Zero-day" is not supported: Microsoft disclosed and patched it on Dec 8, and Talos and Qualys (as reported) describe exploitation beginning afterwards, within hours to a day. NVD shows publication Dec 8, KEV addition Dec 9, CVSS 9.8. | Partly wrong |
| 20 | Agentic offensive frameworks are in confirmed real-world use against government and critical infrastructure | CISA's Nov 30 alert reports "numerous incidents" at federal civilian agencies, state and local governments and critical infrastructure organizations, and names ARTEX among the frameworks. The article cites no source. | True |
| 21 | AI lowers the skill and time needed to exploit known flaws at scale | The author's analysis. CISA's alert supports the direction (faster, larger-scale intrusions); it is not quantified. | Opinion |
| 22 | Predictions for 2027 and "bring your own AI offensive tool kit" | Forecasts. | Not rated |
| 23 | Virtual patching, runtime shielding and ML signatures will be critical; restricting campus, workload and app access limits lateral movement | Recommendations. Cisco's Live Protect page confirms it is a runtime compensating control that supplements patching. It says broader portfolio coverage is "coming soon". I did not check the SnortML, Secure Workload, Isovalent or Talos links. | Opinion / product promotion |
| 24 | Charts (four images, no captions or alt text) | I could not read the image contents with the tools available. | Not checkable here |

The only quotation attributed to a person beyond the article text is the author's own reader comment renaming his acronym; there are no third-party quotes to verify.

## Materially misleading, even where the facts check out

1. **Old remediation data set beside new attack data.** The 26% and 43-day figures, and the 31% exploitation share, describe roughly 2025. They cannot show how defenders coped with the 2026 surge, so they do not demonstrate that the gap widened during 2026.
2. **CVE surge without the counter-finding from Cisco's own researchers.** Cisco Talos's October 15 report, titled "Discovery ≠ Exploitation," found CVEs up 105% but KEV additions up only 37% (through Q3). The article reports the doubling in CVEs but not that exploited-vulnerability listings grew far more slowly.
3. **A catalog count is not an attack count.** KEV additions record what CISA listed. The article warns about this for 2022 backfill but then reads 2026 growth as operational tempo.
4. **Vendor content.** The author works for Cisco and the piece ends by pointing to Cisco products (SnortML, Live Protect, Secure Workload, Isovalent, Talos). The blog's "key takeaways" box is labeled AI-generated and editor-reviewed.

## Limits of this check

- NVD counts were taken through a summarizing fetch tool, window by window, from NVD's `hasKev` filter rather than by downloading and counting CISA's file.
- Several items rest on secondary coverage (DBIR remediation figures, CrowdStrike breakout time, 2024 and 2022 KEV totals). Those are access limits on the primary documents in this session, not evidence against the claims.

## Main sources

- NVD API: https://services.nvd.nist.gov/rest/json/cves/2.0 (KEV-date and publication-date filters)
- CISA KEV feed: https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json
- CISA Dec 16 alert: https://www.cisa.gov/news-events/alerts/2026/12/16/cisa-adds-22-known-exploited-vulnerabilities-catalog
- CISA AOF alert: https://www.cisa.gov/news-events/alerts/2026/11/30/defending-against-malicious-use-agentic-offensive-frameworks
- Verizon: https://www.verizon.com/about/news/breach-industry-wide-dbir-finds
- Help Net Security on DBIR: https://www.helpnetsecurity.com/2026/05/25/lessons-from-verizon-dbir-2026-findings/
- Tenable on DBIR: https://www.tenable.com/blog/key-findings-from-the-verizon-dbir-2026
- Descope on DBIR: https://www.descope.com/blog/post/verizon-dbir-2026
- Mandiant: https://cloud.google.com/blog/topics/threat-intelligence/m-trends-2026
- CrowdStrike: https://www.crowdstrike.com/en-us/press-releases/2026-crowdstrike-global-threat-report/
- IBM release: https://newsroom.ibm.com/2026-07-29-ibm-study-one-in-four-malicious-breaches-are-ai-enabled,-costing-companies-6-million-on-average
- Talos on NemesIIS: https://blog.talosintelligence.com/cve-2026-142748-nemesiis-exploitation/
- Talos Q3 Vulnerability Pulse: https://blog.talosintelligence.com/the-q3-vulnerability-pulse-discovery-exploitation/
- cvetodo: https://cvetodo.com/2026-cves
- Cisco Live Protect: https://www.cisco.com/site/us/en/about/trust-center/live-protect.html
