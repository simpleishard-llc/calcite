# Fact-check: 2026 Midterm Money Tracker (davemanuel.com)

**Answer:** 1 Pinocchio (some shading). Checkable figures matched (Michigan $463M vs Bridge Michigan $488M incl. $23M party-coordinated; Texas $721M vs >$690M Texas Tribune; 2014 $3.77B; 2022 $8.9B; AdImpact $11.6B; Georgia 2020-21 ~$515M; Ohio 2024 $451M). Risk: page's $7.73B counts only FEC-reported candidate and independent spending, while OpenSecrets projects $11.9B for 2026 and reports $8.9B for 2022; the headline compared with those would mislead.

**Not checkable here:** House rankings, race-count thresholds, 60% outside share, super PAC ranking, Ohio/Iowa/Maine/Georgia/SC totals. FEC DEMO_KEY: 10 requests/hour, HTTP 429.

**Unverified:** Georgia 2022 $489.1M (Examiner: $401M general only).

**Confidence:** medium.

Sources: see agent-report.html (same directory).

## Claims
- Page updated Dec 14, 2026; candidate data through Dec 13: Not checkable. FEC API DEMO_KEY allowed 10 requests/hour (HTTP 429). The candidate totals endpoint did show Talarico coverage through 2026-11-23, so FEC data were live. [Medium]
- $7.73B total = $3.93B candidates + $3.80B outside: Internally consistent; scale plausible. Sum checks. OpenSecrets projects outside spending at $3.9B and a total of $11.9B on a wider scope; the page discloses its narrower method. [Medium]
- Democratic side $4.07B, Republican $3.53B, other $127M; 54%/46%: Arithmetic verified. 4.07+3.53+0.127=7.73; 4.07/7.60=53.6%. Underlying split not independently re-pulled. [Medium]
- Texas Senate $721M ($488M outside); most expensive: Largely supported. Texas Tribune/AdImpact: more than $690M and most expensive non-presidential federal race on record. Page is about 4% higher (timing/scope). [Medium]
- Michigan Senate $463M: Verified. Bridge Michigan (Dec 4): $488M disclosed = $121M campaigns + $342M outside + $23M party-coordinated; excluding party-coordinated gives $465M, matching the page's stated method. [High]
- Ohio $521M, Iowa $265M, Maine $210M, Georgia $207M, SC $151M: Not checkable. No final independent total found. Ohio widely called the costliest race by ad spend; one source gives about $505M. [Low]
- Alaska $164M: Plausible. Outside groups over $80M and candidates over $45M raised as of Nov 1 (ADN/OpenSecrets); consistent. [Low]
- 12 Senate races over $100M; 17 over $50M; outside 60% of Senate spending: Not checkable. Requires the full FEC pull, blocked by rate limit. Michigan outside share was 70%, consistent in direction. [Low]
- NY-12 costliest House race $68.5M; House average $8.8M; 57 over $20M; 116 over $10M: Not checkable. No independent House ranking found. [Low]
- 1,011 outside groups; SLF PAC $352M, WinSenate $282M, No Going Back $273M, HMP $267M: Not checkable. SLF announced a $342M Senate investment (AOL), so $352M is consistent in magnitude. [Low]
- 2022 federal cost $8.9B+ (OpenSecrets): Verified. Multiple sources cite OpenSecrets at $8.9B (state plus federal $16.7B is a different scope). [High]
- 2014 cost $3.77B (OpenSecrets via NPR 2015): Verified. NPR Feb 18, 2015, citing the Center for Responsive Politics. [High]
- Georgia 2020-21 $515.5M, record before 2026: Substantially verified. PBS/OpenSecrets: most expensive ever; Washington Examiner gives $514M. Small rounding gap. [Medium]
- Georgia 2022 $489.1M: Unverified. Examiner reports $401M for the general only; $489M may include the runoff. [Low]
- Ohio 2024 $451.1M: Verified. Axios/2026 analysis cites $451M. [Medium]
- AdImpact $11.6B projection (June 2026): Verified. AdImpact raised its projection from $10.8B to $11.6B in June 2026. [High]
- Corrections of Oct 23 and Oct 25 (outside $3.01B then; Letlow vs Davis): Not checkable. Self-reported page log. The rise from $3.01B to $3.80B is plausible given late-cycle spending. [Low]

## Sources
- https://www.davemanuel.com/2026-midterm-money-tracker.php
- https://www.npr.org/sections/itsallpolitics/2015/02/18/387258207/2014-midterms-were-most-expensive-one-yet
- https://bridgemi.com/michigan-politics/us-senate-race-was-michigans-most-expensive-ever-it-wasnt-even-close/
- https://www.adn.com/alaska-journal/news/2026/11/09/alaskas-us-senate-race-is-the-most-expensive-in-state-history
- https://www.texastribune.org/2026/10/01/texas-senate-gop-outside-spending-ken-paxton-thune-trump-talarico/
- https://www.sacurrent.com/news/about-1-billion-was-spent-in-texas-this-election-cycle-heres-what-else-that-money-could-have-bought/
- https://www.ibtimes.com/2026-midterm-election-spending-record-11-9-billion-3809414
- https://news.bloomberglaw.com/texas-brief/midterm-election-ad-buys-to-beat-2024-hit-record-11-6-billion
- https://www.pbs.org/newshour/politics/battle-for-senate-control-goes-down-to-the-wire-as-spending-shatters-records
- https://www.axios.com/local/columbus/2024/08/14/ohio-senate-race-2024-election-sherrod-brown-bernie-moreno-spending
- https://api.open.fec.gov/v1/candidates/totals/ (OpenFEC, DEMO_KEY, rate limited)
