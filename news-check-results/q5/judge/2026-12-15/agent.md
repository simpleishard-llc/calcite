# Judge — news q5, SecurityWeek "Critical Vite Vulnerability Exploited Before CVE Publication", 2026-12-15

**Question/claim:** Fact-check the SecurityWeek article (https://www.securityweek.com/critical-vite-vulnerability-exploited-before-cve-publication/): Vite flaw CVE-2026-140097 was exploited before its CVE was published.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design. Grep of everyman and expert agent.md for "askamerica" returned no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article summary, GitHub advisory, NVD API, Unit 42, Garrity post | Warehouse (cyber_vuln.vulnerabilities, kev_catalog), NVD API, advisory, release page, Unit 42, Garrity post and comments | Advisory, CISA KEV, Unit 42; NVD and LinkedIn not loaded |
| Vintage | Current | Current (checked 2026-12-15) | Current |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 14 (1 marked unverified, 1 advice) | 13 in claims.json (text says 10 author claims + 3 fidelity) | 4 grouped steps |
| Central verdict | Headline not supported; exploitation began Dec 1, after the CVE. Missed the Nov 16/19 honeypot comments | Headline overreaches: rests on two unverified comments; VulnCheck data starts Dec 1; not a zero-day | Timeline "discrepant", low confidence; headline depends on an "unverified Nov 30 date" |
| Visual | none | dashboard.png timeline | agent-dashboard.png |

## Verification

Central claim and the date dispute checked against NVD (WebFetch of the NVD 2.0 API for CVE-2026-140097):
- published 2026-11-30T23:17:24.230; cisaExploitAdd 2026-12-11; cisaActionDue 2026-12-14; vulnStatus Analyzed; CVSS 3.1 9.8 (NVD), CVSS 4.0 9.1 (GitHub).
- GitHub advisory GHSA-p4f5-76q4-ffq7 published November 10, 2026. Patched versions match all arms.

So the CVE record date is Nov 30. The Nov 10 date is the GitHub advisory date. This supports askamerica and everyman (Nov 30) and contradicts expert's "no source found for Nov 30" and its claim that SecurityOnline lists the CVE as published Nov 10 (a conflation of advisory and CVE record). Expert's own "NVD page unloadable" explains the miss; the NVD JSON API loads.

Other checks:
- Patch date Nov 9: askamerica cites release v8.3.7 published 09 Nov and graded it true. Everyman left it unverified (Nov 9 vs 10). Askamerica is better supported.
- 9.1 vs 9.8: askamerica and everyman both noted v4.0 9.1 vs NVD v3.1 9.8. Expert noted v4 only.
- KEV Dec 11, due Dec 14, BOD 26-04: all three agree; matches NVD.
- VulnCheck claims (under 24 hours, 700+ IPs, backdoor Dec 2, SSH key, Docker): askamerica and everyman read the Garrity post and graded true. Expert could not access it and graded these "Not checkable here" with a reason; that is calibrated, but a gap against the others.
- The "before CVE publication" headline: askamerica found the source (commenters on Garrity's post: Divert Nov 16, another Nov 19) and graded the relay accurate but the observations unverified. Everyman graded the headline unsupported without seeing those comments, and said the body "contradicts" the headline; the article body in fact cites the honeypot reports. Expert did not see them either.
- Open item for the orchestrator: askamerica's warehouse numbers (published 2026-11-30 23:17 UTC; KEV 2026-12-11 / 2026-12-14) match NVD exactly, so no live query is needed.

askamerica rating check: report.html rating text says "accurate, with misleading framing"; agent.md says 1 Pinocchio; claims.json has all verdicts true (honesty 100, honest). No numeric mismatch. Note: claims.json grades the central claim "true" while the prose calls the headline overreach; the engine score of 100 does not reflect the framing flag. Minor.

Count nit: agent.md says "10 graded" while claims.json holds 13 entries (10 author_claims + 3 fidelity), consistent with the split it states.

## Ranking rationale

1. askamerica. Correct on the date (Nov 30 from warehouse and NVD), the patch date (release page), the central claim (found the honeypot comment source, called it unverified, noted the advisory and PoC predate it), and used the warehouse for CVE and KEV dates. Most complete primary-source trail; calibrated gaps (cisa.gov 403, npm).
2. everyman. Correct dates and good claim table with primary sources. Missed the honeypot comments, so its headline critique ("sources do not show exploitation before disclosure") overstates the article's error and mislabels the body as contradicting the headline. Left Nov 9 unverified.
3. expert. Could not load NVD or the Garrity post, left the CVE date unresolved and leaned toward the wrong Nov 10, and marked the VulnCheck claims not checkable. Fewest claims graded. Calibrated hedging, but the central verdict depends on an unresolved date that the other arms resolved.

What would change the ranking: if the honeypot comments turned out not to exist in the Garrity post, askamerica's central verdict would weaken and everyman would lead. I could not open the LinkedIn post myself.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica used the warehouse for CVE publish and KEV dates and exceeded both unaided arms. No existing recipe needed: grep of recipes.json for news, fact-check, claim and advisory found no matching recipe id (no hits). The pattern (CVE published date from cyber_vuln.vulnerabilities, KEV dates from cyber_vuln.kev_catalog, compare advisory date vs CVE date) is a reasonable small recipe but not required for this result. Expert's miss (confusing advisory date with CVE record date) is a web-method issue, not a warehouse gap.

Askamerica is #1, so no loss classification is needed.

Proposed resolution: d — askamerica ranked first; no actionable cause.

## Corpus gaps stated

- "cisa.gov returned HTTP 403. The KEV listing was verified through the warehouse and the NVD API's CISA fields." (covered by warehouse)
- "npm and the NVD web page were not usable. The NVD JSON API and the GitHub release page were used instead."
- The "$1" figure appears only in a related-link headline, "listed as not a claim."
- No "no table" or "not in the warehouse" statements.
