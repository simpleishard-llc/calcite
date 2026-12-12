The Cybersecurity Dive article's claims about the NemesIIS Microsoft vulnerability, Huntress exploitation counts and the CISA deadline are balanced and accurate.

Rating: 0 Pinocchios. No materially misleading framing.

Article: https://www.cybersecuritydive.com/news/attackers-critical-microsoft-vulnerability-hours-disclosure/876837/ (fetched in full; this score describes this article only).

**Checked against the warehouse**
- CVE-2026-142748: NVD (cyber_vuln.vulnerabilities) shows CVSS 9.8 CRITICAL, CWE-94 code injection, published 2026-12-08. True.
- CISA KEV (cyber_vuln.kev_catalog): date_added 2026-12-09 (Wednesday), due 2026-12-12 (Saturday). True.
- Exploitation under 24 hours after disclosure: NVD published Dec 8 18:23Z. Huntress and Mandiant report exploitation from Dec 9. True. Carmakal's post also calls it an IIS and ASP.NET flaw, so the "IIS" label is fine.
- "More than 1,300 additional vulnerabilities Tuesday": about 1,329 CVEs per outlet tallies (range 1,323 to 1,541). True.

**Checked against independent primary sources**
- Huntress 3,004 servers across 2,724 organizations by Thursday: matches Huntress Update #4 (Dec 10, 14:34 UTC). True.
- Carmakal quotes: both sentences appear verbatim in his LinkedIn post (read via the connector). The cluster of ASP.NET secret theft is also in the post. True.
- OpenAI says Adam Kues of Searchlight Cyber found the flaw using Codex and Daybreak models: matches OpenAI's Dec 8 post. True.

**Unsupported (not false)**
- "More than 400 servers across 200 organizations" on Wednesday: Huntress's page has since been revised. Its dated updates show 532 servers and 465 organizations at Wednesday noon ET, and no 200-organization figure appears.
- Ben Bernstein quote and Microsoft spokesperson statement: both were given directly to the outlet and no published copy exists. Microsoft's guidance as relayed by Huntress and Carmakal does say to patch and restart.

**Omissions and context (not materially misleading)**
- Windows Server 2012 and 2012 R2 have no patch, and about 8% of Huntress-observed victims ran 2012 R2.
- Patching does not remove stolen machine keys or webshells.
- Counts moved quickly: Huntress reached 3,374 servers by Dec 11. The subhead's "hundreds of organizations" understates the article's own body.

**Access limits**
- CISA pages returned 403, and the NVD and MSRC pages returned empty bodies. The KEV facts came from the warehouse table and Security Affairs.

Report page (local, works only while the engine process runs): http://127.0.0.1:49783/a/35ab42ebad9e21cb9b888c507f4ef3a6.html (report_id 20261212-075918-the-cybersecurity-dive-article-s-claims)
