# Fact-check: Cybersecurity Dive, "Attackers pounce on critical Microsoft vulnerability within hours of disclosure" (David Jones, Dec 9, 2026; updated Dec 10)

Method: WebFetch of the article (the tool returned a summary, not verbatim text, so quote wording is as relayed), then checks against Huntress, CISA, and secondary coverage. Microsoft's MSRC page rendered no content.

## Claims

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | Code-injection flaw in IIS/.NET, "NemesIIS", CVE-2026-142748 | Supported (nuance) | Huntress, CISA KEV entry (Microsoft .NET Framework, Code Injection). Flaw is in ASP.NET on .NET Framework under IIS, not IIS itself. |
| 2 | Severity 9.8 | Supported | Huntress states CVSS 9.8. NVD/MSRC pages not readable here. |
| 3 | Lets attackers run code with the app's permissions | Plausible, not independently confirmed | Huntress and others describe pre-auth RCE. The "same permissions as the application" wording was not found. |
| 4 | Exploited less than 24 hours after disclosure | Supported | Fix and PoC Dec 8; Huntress first saw exploitation Dec 9 (its Update #7 says Dec 8). Searchlight's write-up was Dec 9. |
| 5 | Huntress Wednesday: 400+ servers / 200 orgs | Partly supported | Huntress's first logged update (Dec 9, 16:37 UTC) says 532+ servers / ~465 orgs. Other coverage says ~400 servers. The "200 organizations" figure does not match anything found. |
| 6 | Huntress Thursday: 3,004 servers / 2,724 orgs | Supported | Huntress Update #4, Dec 10 14:34 UTC, matches exactly. Later updates reached 3,374+ servers (Dec 11). |
| 7 | Bernstein quote "treat NemesIIS as an immediate priority, not a reason to panic" | Not checkable here | Not in the Huntress post. No outlet carrying it was found. Bernstein is a real Huntress adviser manager. |
| 8 | Google researchers saw ASP.NET secrets theft; Carmakal is Mandiant Consulting CTO | Partly supported | Machine-key theft is well documented (Sophos, Elastic, Help Net). The Carmakal title and the secrets-theft attribution were not confirmed. |
| 9 | Carmakal: "We expect broad and opportunistic exploitation by a variety of threat actors" | Not verified | BleepingComputer quotes Carmakal on mass exploitation being easier than recent high-profile bugs. The exact first sentence was not found. |
| 10 | Shadowserver "large scale exploitation attempts"; watchTowr saw in-the-wild exploitation | Not checkable here | Plausible; no primary page reached. |
| 11 | CISA added to KEV Wednesday | Supported (date nuance) | CISA alert dated 2026/12/09 lists CVE-2026-142748. Some outlets say Dec 8. |
| 12 | Federal agencies must mitigate by Saturday | Not checkable here | The CISA alert page shows no due date. Saturday would be Dec 12. |
| 13 | Patch released Tuesday with 1,300+ other vulnerabilities | Supported | Dec 8 was Patch Tuesday. SecurityWeek, The Register and others report about 1,300 fixes; counts range from 1,323 to 1,541. Note "other" is slightly off, since the total includes this CVE. |
| 14 | Microsoft spokesperson quote on Exchange/SharePoint/.NET, "restart affected servers promptly" | Not checkable here | No source found. |
| 15 | OpenAI: Adam Kues of Searchlight Cyber found it, aided by Codex and Daybreak models | Supported (partly) | Huntress: Kues of Searchlight reported it to Microsoft Dec 2. Secondary sources cite OpenAI's Daybreak models. The "Codex" detail was not confirmed. |

## Overall rating: 1 Pinocchio (mostly accurate)

The core facts check out: flaw identity, CVSS, the 3,004 / 2,724 figure, the KEV listing, Patch Tuesday context, discoverer. The problems are one numeric mismatch (claim 5) and several quotes and a deadline I could not confirm.

## Possibly misleading, even where facts hold

- Headline "within hours" versus body "less than 24 hours." Bitdefender and CSO say roughly four hours to a day, so "hours" is defensible, but a public PoC existed the same day as the patch (VulnCheck, Dec 8).
- The Wednesday count is stale and understates what Huntress had logged by that evening (1,579+ servers by 21:00 UTC Dec 9). The article was updated with Thursday's figure, so this is minor.
- Counts are Huntress's own telemetry (its customer base), not the global total of exploited servers. Readers may take them as the whole population.
- Patching does not remove the risk for already-compromised servers, since stolen machine keys survive patches (Sophos, Elastic). Reported Windows Server 2012/2012 R2 also lack a fix. The summary I received did not show this prominently.
- Huntress also tracks separate flaws (CVE-2026-105519, a native IIS bug with an out-of-band update on Dec 10, and CVE-2026-145705 "IIS2Bleed"). Readers could confuse these with NemesIIS.

Limits: MSRC and NVD pages were unreadable; the article text was seen only through a summarizing tool.
