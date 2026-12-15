# Fact-check: SecurityWeek, "Critical Vite Vulnerability Exploited Before CVE Publication" (Ionut Arghire, 2026-12-14)

Method: WebFetch of the article, the GitHub advisory, the NVD API record, the Unit 42 text report, Patrick Garrity's LinkedIn post, plus a web search. The article text came back as a summary, not verbatim, so claims are taken from that summary.

## Claims

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | CVE-2026-140097, CVSS 9.1, improper output encoding/escaping | Verified | GitHub advisory: CVSS 4.0 9.1, CWE-116. NVD primary score is 9.8 (CVSS 3.1), which the piece does not mention. |
| 2 | Can lead to unauthenticated RCE | Verified | NVD description and advisory. |
| 3 | Affected: 4.0.0-6.4.5, 7.0.0-7.3.7, 8.0.0-8.1.6, 8.2.0-8.2.4, 8.3.0-8.3.6 | Verified | Matches advisory exactly. |
| 4 | Patched in 6.4.6, 7.3.8, 8.1.7, 8.2.5, 8.3.7, and vite-plus 1.5.1 | Verified | Advisory and NVD. |
| 5 | Patches released November 9 | Unverified / minor discrepancy | The advisory shows publication on Nov 10. One search result said Nov 9, another Nov 10. This could be a timezone or release-versus-advisory difference. I could not check npm publish times. |
| 6 | Only dev servers exposed to the network are at risk (including via proxies or port forwarding) | Verified | Advisory: only apps using `--host` or `server.host`. Unit 42 also describes reverse-proxied servers. |
| 7 | Attacker injects an import that adds an outside file to the server.fs allowlist, giving file disclosure and code execution | Verified | NVD description and advisory. |
| 8 | VulnCheck: exploitation began less than 24 hours after the CVE was issued | Verified | Garrity's post says exploitation began Dec 1, and the CVE was published Nov 30. |
| 9 | Attackers targeted AI and cloud credentials, deployed a backdoor, an SSH key, and Docker-based privilege escalation | Verified | Garrity's post. |
| 10 | Over 700 IP addresses | Verified | The post says "Iran and 700+ other source IPs". |
| 11 | Unit 42 saw file reads, restriction bypass and command execution ending in a Havoc Demon implant | Verified | Unit 42 report dated 2026-12-10. |
| 12 | CVE published Nov 30 | Verified | NVD published 2026-11-30. |
| 13 | CISA KEV added Dec 11, three-day deadline under BOD 26-04 | Verified | NVD CISA fields: added 12-11, due 12-14; BOD 26-04 named. |
| 14 | Advice: patch, and rotate keys, cloud credentials and source code | Recommendation, not a checkable fact | |

## Headline problem

"Exploited before CVE publication" is not supported by the sources. Exploitation began Dec 1, after the Nov 30 CVE publication. The patch and GitHub advisory had been public since about Nov 9-10, three weeks earlier. The body of the article says "less than 24 hours after the CVE was issued", which contradicts the headline. The headline may refer to a delay in the CVE record after the advisory, but the sources do not show exploitation before any public disclosure.

## Other flags

- The VulnCheck source is a LinkedIn post, not a formal report.
- The post mentions VulnCheck's own KEV listing on Dec 1. The article's KEV framing refers to CISA's later listing.
- Unit 42's report gives no first-observed dates, so the article cannot use it to date the activity.

## Rating: 1 Pinocchio (minor shortcoming)

The body is accurate and traceable to primary sources. The headline misstates the timeline, and the Nov 9 patch date is not confirmed. Nothing was graded "not checkable" except the Nov 9 date and the advice item.
