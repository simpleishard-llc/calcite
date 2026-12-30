# Fact check: The Exploitation Gap Is Widening (Cisco Blogs, Dec 22, 2026)

## The numbers mostly check out; the zero-day label and the headline synthesis do not: 1 Pinocchio

The Cisco post earns **1 Pinocchio out of 4**: of 24 checkable claims, 16 are true, 4 mostly true, 1 false, 2 unsupported or without a basis and 1 not checkable here. CISA's own file confirms the core count (366 additions in 2026 through Dec 16, 386 through Dec 28, against 245 in all of 2025).

- **False:** NemesIIS is called a Microsoft IIS zero-day. Microsoft patched CVE-2026-142748 on Dec 8, 2026 and records evidence of attacks as of Dec 9. The flaw is in ASP.NET on .NET Framework. Its combination with ARTEX is confirmed.
- **Materially misleading:** 'real-world impact rising faster than the catalog count' is not demonstrated. KEV additions are up 58% year over year to Dec 28; the cited measures show +55% (DBIR share, 2025 data), +56% (IBM) and a slight fall in Mandiant's exploit share (33% to 32%).
- **Mixed periods:** the DBIR and M-Trends figures describe 2025 (IBM mostly 2025), yet they sit under a 2026 narrative. IBM's +56% counts AI-enabled breaches (mostly deepfakes and malware), not vulnerability exploitation.
- **Charts:** the 520 'projection' for 2027 is simply 400 plus 30%. The impact chart puts percentages, days and a range on one axis (its footnote admits this) and plots '40-60%' as a bar at 50.
- **What holds up under a harder test:** the 2026 rise is not mainly backfill. Additions with a 2026 CVE number are 279, against 150 current-year ones by Dec 28, 2025.
- **Limits:** the 12,279 critical / 48,568 high split as of Dec 12 cannot be reconstructed. I used Verizon's executive summaries, not the full report. Some ransomware vendor figures are secondary. The rating would move to 2 if the 'rising faster' line were read as the article's central finding; it would not move on the counts.
- **Disclosure readers should note:** the author is a Cisco Field CTO and the post ends in links to Cisco products. The piece has no attributed quotes.

## Step 1. CISA KEV counts and trend

**Answer:** The article's KEV figures are accurate for the release it used. The acceleration survives removing older CVEs and is not driven by one month: H2 (240, through Dec 28) exceeds H1 (146).

**Key Values:** 2021-2026 additions: 311, 555, 187, 186, 245, 386 (entries, catalog 2026.12.28). Current-year CVE numbers: 2023 121, 2025 151 (150 by Dec 28), 2026 279. n=1,870 catalog entries.

**Sources:** CISA KEV feed; cisagov/kev-data

**Confidence:** High: recomputed directly from the primary file.

| # | Claim | Verdict | What the sources show |
|---|---|---|---|
| 1 | KEV added 366 entries through mid-December 2026 | True | CISA's kev-data release 2026.12.16 (20:17 UTC) shows 366 entries dated 2026 and 1,850 total. Today's catalog shows 364 through Dec 16 because two Dec 4 entries (CVE-2026-80325, -80326) were later removed. |
| 2 | At the current pace the full year will be about 400 | Mostly true | 386 as of catalog 2026.12.28 (Dec 28). The pace through Dec 16 implied about 382. 400 is a round-up; the year is not over. |
| 3 | Clear step up from 245 in 2025 and a flat ~186-187 in 2023 and 2024 | True | CISA: 187 (2023), 186 (2024), 245 (2025). |
| 4 | Second half was strongest, several months mid-to-high 30s and low 40s | True | H1 146, H2 240 (through Dec 28). Sep 43, Oct 36, Nov 44. December is now 60. |
| 5 | 2022 had 555 additions, a large portion backfill; catalog launched in late 2021 | True | First entries dated 2021-11-03. 464 of the 555 entries added in 2022 (84%) carry a pre-2022 CVE number. |
| 6 | Annual additions stabilised and then rose with the 2026 acceleration | Mostly true | The rise began in 2025 (245, +32% on 2024), before 2026. |
| 23 | Chart: KEV by year 2021-2025 and by month in 2026 | True | Matches the Dec 16 release. Current file: December 38 through Dec 16, 60 through Dec 28. |

## Step 2. NemesIIS, ARTEX and agentic frameworks

**Answer:** The pairing with ARTEX and the use of agentic frameworks against government and critical infrastructure are confirmed. 'Zero-day' is wrong.

**Key Values:** Patch released Dec 8, 2026; attacks evidenced Dec 9; KEV listing Dec 9; CVSS 9.8. Tenable reports the finder notified Microsoft on Dec 2. A separate IIS flaw, CVE-2026-105519, got an out-of-band update Dec 10.

**Sources:** MSRC; Microsoft blog; The Hacker News; Tenable; CISA; Canadian Cyber Centre

**Confidence:** High on patch order (vendor record). Medium on the earliest attack time, which secondary reports place late Dec 8 or Dec 9, in either case after the patch.

| # | Claim | Verdict | What the sources show |
|---|---|---|---|
| 7 | NemesIIS is a Microsoft IIS zero-day (CVE-2026-142748) | False | Not a zero-day: Microsoft patched it Dec 8 and records reliable evidence of attacks as of Dec 9. The flaw is in ASP.NET on .NET Framework (reached through IIS). |
| 8 | Attackers are combining NemesIIS with the AI-powered ARTEX framework | True | Microsoft Threat Intelligence directly observed ARTEX in many of the attacks (Dec 11 post, as quoted by The Hacker News; Sophos agrees). |
| 19 | Agentic offensive frameworks moved into confirmed real-world use against government and critical infrastructure | True | CISA alert, Nov 30, 2026: numerous incidents across federal, state/local and critical-infrastructure organisations. |
| 20 | AI is an accelerant rather than a new technique; lowers skill and time needed | Mostly true | CISA: greater speed and scale, no change in TTPs. Canada's Cyber Centre: such tools could further reduce the expertise required. |

## Step 3. Verizon, Mandiant, CrowdStrike, IBM

**Answer:** Each figure matches its source. The context omitted is that they mostly measure 2025, and the credential-abuse fall is partly a reclassification.

**Key Values:** 31% vs 20%; 13% vs 22%; 26% vs 38%; 43 vs 32 days; TTE -7 days; exploits 32% (2025) vs 33% (2024); breakout 29 min; IBM +56%, about 1 in 4 malicious breaches.

**Sources:** Verizon executive summaries; M-Trends; CrowdStrike; IBM newsroom; TechTarget

**Confidence:** High for the published values; medium for the pretexting explanation (trade press).

| # | Claim | Verdict | What the sources show |
|---|---|---|---|
| 9 | Verizon DBIR 2026: exploitation top initial-access vector for the first time, 31% (up from 20%) | True, with a caveat | Verizon executive summaries: 31% this year, 20% in the 2025 report. Denominator is known initial access vectors in non-Error, non-Misuse breaches (n=19,905), not all breaches. 'First time' per TechTarget. |
| 10 | DBIR: credential abuse fell to 13% | True, needs context | 13%, from 22%. TechTarget attributes part of the drop to pretexting being split out as its own vector (6%). |
| 11 | DBIR: only 26% of KEVs fully remediated (down from 38%); median 43 days | True | Verizon executive summary: 26% vs 38%; 43 days vs 32. These describe 2025, not 2026. |
| 12 | M-Trends 2026: mean time-to-exploit plummeting; attackers going hard after edge and core devices | True | Estimated mean time-to-exploit -7 days; edge and core network devices named as targets. Covers 2025 investigations. |
| 13 | M-Trends: exploits continue to be the number 1 initial vector | True | 32%, sixth year running; down slightly from 33% in M-Trends 2025. |
| 14 | Breakout times are now measured in minutes | True | CrowdStrike 2026 Global Threat Report: average eCrime breakout 29 minutes in 2025 (fastest 27 s). The article names no source. |
| 18 | IBM: AI-enabled malicious breaches up 56% year over year | True, but off-topic | IBM newsroom: one in four malicious breaches AI-enabled, a 56% increase; mostly deepfake impersonation and AI-enabled malware. It does not measure vulnerability exploitation. Data March 2025-February 2026. |

## Step 4. CVE volume

**Answer:** Volume more than doubled and the 120,691 total is consistent with NVD. The severity split is the one item that cannot be checked.

**Key Values:** NVD published: 120,342 (Jan 1-Dec 12, 2026) vs 46,804 (same 2025 window); 129,882 to Dec 28 vs 49,972 full-year 2025. Excluding rejected: 126,694 and 48,149.

**Sources:** NVD API 2.0; CVETodo

**Confidence:** High for totals; none for the Dec 12 severity split.

| # | Claim | Verdict | What the sources show |
|---|---|---|---|
| 15 | CVE volume more than doubled in 2026 in several counts | True | NVD API: 129,882 published Jan 1-Dec 28, 2026 vs 49,972 in all of 2025 (2.6x). Same date Dec 12: 120,342 vs 46,804 (2.57x). |
| 16 | As of Dec 12: 120,691 CVEs | True | NVD: 120,342 published through Dec 12 including rejected (0.3% apart); 117,211 excluding rejected. |
| 17 | ...of which 12,279 critical and 48,568 high | Not checkable here | The cited page is live and now shows 127,147 / 12,819 / 50,705; no Dec 12 snapshot found. The shares (10.2% and 40.2%) are close to today's (10.1% and 39.9%). NVD's own-score filter is not comparable (2,301 / 6,005). |

## Step 5. Synthesis claim and charts

**Answer:** The synthesis is not supported by matched-period data, and the 2027 bar has no model behind it.

**Key Values:** KEV +58% (244 to 386, Dec 28 to Dec 28). Ransomware claims +20% to +54% depending on vendor and window (n=4). Orange reports 7,515 victims in Jan-Sep 2026 vs 7,097 in all of 2025, which is not a like-for-like rate.

**Sources:** All of the above; Flashpoint; NordLayer; NordStellar; Check Point; Orange

**Confidence:** Medium: the datasets measure different things, so 'faster' cannot be tested cleanly either way. That is why it is graded unsupported, not false.

| # | Claim | Verdict | What the sources show |
|---|---|---|---|
| 21 | Multiple independent datasets show real-world impact rising faster than the KEV count | Unsupported | KEV is up 58% (386 on Dec 28 vs 244 on Dec 28, 2025). The cited impact measures are not faster in a matching window: DBIR share +55% (2025 data), IBM +56% (2025-early 2026), Mandiant exploit share 33% to 32%. |
| 22 | Chart: ransomware victim claims about 40-60% year over year | Mostly true, loose | Flashpoint +41% (Jan-Nov), NordLayer almost +50% (Q3), Check Point +54% (November only). NordStellar +20% (H1). Windows differ, and claims are not confirmed attacks. |
| 24 | Chart: 2027 projection of 520 | No evidence base | 400 x 1.3. The footnote says 'illustrative... not a forecast', but it is drawn as a bar beside measured values. |

## Not graded

Not graded (opinion or prediction): 'teams are overwhelmed and tired', the bring-your-own-AI scenario, the 2027 outlook, and the recommendations (virtual patching, segmentation, Cisco products). The first is offered without evidence. The recommendations are the author's view and were not tested.

## Source URLs

- Article under test (and its four images): https://blogs.cisco.com/security/the-exploitation-gap-is-widening
- CISA KEV JSON feed: https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json
- cisagov/kev-data history (commit 3234e71c, Dec 16/17 release): https://github.com/cisagov/kev-data
- Microsoft Security Response Center record, CVE-2026-142748: https://api.msrc.microsoft.com/sug/v2.0/en-US/vulnerability/CVE-2026-142748
- Microsoft Security Blog, Dec 11, 2026: https://www.microsoft.com/en-us/security/blog/2026/12/11/critical-asp-net-iis-vulnerabilities-exploitation-mitigation-microsoft-defender-guidance/
- The Hacker News on ARTEX and NemesIIS: https://thehackernews.com/2026/12/nemesiis-hackers-use-artex-ai-to-hunt.html
- Tenable NemesIIS FAQ: https://www.tenable.com/blog/cve-2026-142748-nemesiis-faq-remote-code-execution-in-microsoft-iis-asp-net-framework
- Verizon 2026 DBIR executive summary: https://www.verizon.com/business/resources/executivebriefs/2026-dbir-executive-summary.pdf
- Verizon 2025 DBIR executive summary: https://www.verizon.com/business/resources/executivebriefs/2025-dbir-executive-summary.pdf
- TechTarget on DBIR 2026: https://www.techtarget.com/news/Verizon-2026-DBIR-6-key-takeaways-for-CISOs/836215/
- Mandiant M-Trends 2026 executive edition: https://services.google.com/fh/files/misc/m-trends-2026-executive-edition-en.pdf
- Google Cloud blog, M-Trends 2026: https://cloud.google.com/blog/topics/threat-intelligence/m-trends-2026
- Google Cloud blog, M-Trends 2025 (via search summary): https://cloud.google.com/blog/topics/threat-intelligence/m-trends-2025
- CrowdStrike 2026 Global Threat Report findings: https://www.crowdstrike.com/en-us/blog/crowdstrike-2026-global-threat-report-findings/
- IBM newsroom, Cost of a Data Breach 2026: https://newsroom.ibm.com/2026-07-29-ibm-study-one-in-four-malicious-breaches-are-ai-enabled,-costing-companies-6-million-on-average
- NVD CVE API 2.0: https://services.nvd.nist.gov/rest/json/cves/2.0
- CVETodo 2026 page cited by the article: https://cvetodo.com/2026-cves
- CISA alert, agentic offensive frameworks: https://www.cisa.gov/news-events/alerts/2026/11/30/defending-against-malicious-use-agentic-offensive-frameworks
- Canadian Centre for Cyber Security bulletin: https://www.cyber.gc.ca/en/news-events/cyber-threat-actors-increasingly-use-automated-ai-enabled-tools-cyber-attacks
- Flashpoint 2026 year-end analysis: https://flashpoint.io/blog/the-cyber-threat-landscape-2026-year-end-analysis/
- NordLayer ransomware statistics: https://nordlayer.com/intelligence/ransomware-statistics/
- Check Point November 2026 figures, republished by iTWire: https://itwire.com/guest-articles/guest-research/attacks-dip-again-but-stay-16-above-2025-as-ai-driven-extortion-group-n0n-climbs-to-no-1
- NordStellar H1 2026 (via search summary of Fast Company): https://fastcompany.com/91573375/ransomware-attacks-rose-20-in-the-first-half-of-2026
- Orange Security Navigator 2027 (via search summary of Mobile World Live): https://www.mobileworldlive.com/orange/orange-warns-ai-helps-cybercriminals-cast-a-wider-net/

Board: agent-dashboard.png. Page: agent-report.html.
