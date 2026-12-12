# Fact-check: Cybersecurity Dive, NemesIIS (CVE-2026-142748)
**Rating: 1 Pinocchio (mostly accurate).** 16 claims: 11 confirmed, 2 partly verified, 2 not checkable, 1 misleading label.
- Confirmed: exploitation within hours of the Dec 8 patch; CVSS 9.8; Huntress 3,004 servers/2,724 orgs (Dec 10 14:34 UTC); CISA KEV added Dec 9, due Dec 12 (Saturday); 1,300+ patches (1,329); Kues/Searchlight/Codex/Daybreak; watchTowr; Google machine-key theft (via Carmakal).
- Misleading: "IIS flaw". It is in ASP.NET on the .NET Framework (CWE-94); IIS only hosts it. Huntress counts reached 3,374/3,051 by Dec 11.
- Partly: "400/200 Wednesday" (Huntress had 532/465 Dec 9 16:37 UTC); Exchange/SharePoint advice wording not read.
- Not checkable: Carmakal "easier than recent flaws"; Shadowserver statement. Neither found.
Confidence medium-high. See agent-report.html for the table and sources.
