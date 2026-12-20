# Fact-check: Nextgov, "Over 100 .gov domains lack full anti-spoofing protections, Wyden says" (2026-12-18)

**Rating: 1 Pinocchio overall** (checkable facts all hold; headline counts unverifiable).

## Step 1: Named-domain claims
- **Answer:** Confirmed. passport.gov and whistleblower.gov have no _dmarc record; dc3on.gov has 3 conflicting DMARC records (invalid, "setup error"); jira.protectivedns.cisa.gov is p=none.
- **Key Values:** dig @8.8.8.8, 2026-12-19.
- **Sources:** live DNS.
- **Confidence:** high.

## Step 2: Background claims
- **Answer:** BOD 18-01 (2017-10-16, p=reject by 2018-10-16) confirmed; Pentagon "similar mandate" not verified (BOD excludes some DoD systems). Andersen acting, LoSapio nominated, staff losses confirmed. Davies is Pentagon CIO; White House announced intent to nominate her national cyber director (and acting), so "nominated" is loose.
- **Sources:** CISA BOD 18-01; Nextgov/Defense One LoSapio; whitehouse.gov Davies release; Federal News Network.
- **Confidence:** high/medium.

## Step 3: Not checkable here
- 102 addresses/28 agencies, 90 domains not reporting to CISA, the Wyden quote: the letter was not found; the article was read via summarizing fetch.
- **Confidence:** n/a.

## Misleading-risk flag
Counts mix p=none, absent and broken records and don't say which domains send mail (passport.gov has no MX).

Board: agent-dashboard.png; report: agent-report.html.
