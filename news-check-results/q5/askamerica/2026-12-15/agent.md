# The SecurityWeek article's claims about the Vite CVE-2026-140097 exploitation, patch timeline and CISA KEV listing are accurate, with misleading framing.

**Rating: 1 Pinocchio.** Article: https://www.securityweek.com/critical-vite-vulnerability-exploited-before-cve-publication/

Report page (local, served by the engine): http://127.0.0.1:52125/a/d979e7cd0039c760f0727652fdd43b5b.html
Saved copy: /Users/kennethstott/.askamerica/reports/20261215-124128-the-securityweek-article-s-claims-about.html

## Result
Author's claims: 10 graded, all true (honesty 100, honest). Source audit (not scored): 3 of 3 true. The four related SecurityWeek links were fetched. They cover other stories and support no claim here.

## Checks
- **Warehouse (cyber_vuln.kev_catalog):** CVE-2026-140097 (Vite) was added to KEV on 2026-12-11 with a due date of 2026-12-14, which is three days. This matches the article.
- **Warehouse (cyber_vuln.vulnerabilities):** the CVE was published 2026-11-30 at 23:17 UTC. This matches.
- **NVD API:** the 9.1 figure is the CVSS v4.0 score from GitHub. NVD's own v3.1 score is 9.8, and the article does not name the version. NVD cites BOD 26-04.
- **GitHub advisory and release page:** the affected versions and patched versions match exactly. Release v8.3.7 was published 09 Nov, and the advisory 10 Nov. The flaw only matters when the dev server is explicitly exposed to the network.
- **VulnCheck (Garrity LinkedIn post):** the quote and the 700+ source IPs match. Exploitation began Dec 1, under 24 hours after the CVE, and the backdoor appeared Dec 2.
- **Unit42 note dated 2026-12-10:** it matches the described chain, from exposed servers through file read and command execution to a Rust loader and a Havoc Demon implant.
- **NVD quote:** it matches except that the article prints "allowlist" where NVD prints "allow list".

## Misleading framing
The headline says the flaw was exploited before CVE publication. That rests on two unverified LinkedIn comments: a honeypot sighting on Nov 19 and one by Divert on Nov 16. VulnCheck's own data starts Dec 1, after the CVE. The sightings also came after the public advisory and its proof-of-concept, so this was not a zero-day. The article's body does say they came a week after the advisory. This is a mild headline overreach, not a falsehood.

## Gaps
- cisa.gov returned HTTP 403. The KEV listing was verified through the warehouse and the NVD API's CISA fields.
- npm and the NVD web page were not usable. The NVD JSON API and the GitHub release page were used instead.
- The "$1" figure in the article appears only in a related-link headline ("Near $1 Million"). I listed it as not a claim.
