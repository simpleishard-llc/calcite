# Judge — news q9 cybersecuritydive-nemesiis-exploited-within-hours, 2026-12-12 (blind, three arms)

Rank: [[askamerica, expert], everyman]

**Article:** Cybersecurity Dive, 2026-12-09/10: attackers exploited a critical Microsoft flaw (CVE-2026-142748, "NemesIIS") within hours of disclosure; Huntress counted 3,004 servers across 2,724 organizations; CISA added it to KEV. https://www.cybersecuritydive.com/news/attackers-critical-microsoft-vulnerability-hours-disclosure/876837/

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 1, askamerica 0, expert 1 Pinocchio. All three confirm the CVSS 9.8 score, exploitation within a day of the December 8 patch, Huntress's 3,004 / 2,724 count, and all three find Huntress's earliest dated snapshot (532 servers / 465 organizations) does not match the article's "more than 400 servers across 200 organizations".

## Spot check

`cyber_vuln.kev_catalog`, queried by me: CVE-2026-142748, vendor Microsoft, product ".NET Framework", "Microsoft .NET Framework Code Injection Vulnerability", date_added 2026-12-09, described as a flaw "in the ASP.NET dynamic compilation pipeline".

## Ranking and reasons

**askamerica (tied first).** Confirms the CVE record, KEV date and the Saturday December 12 due date from the warehouse (CISA's own pages returned 403 to every arm; everyman could not confirm the deadline at all), times the "within hours" claim against NVD's 18:23 UTC publication, finds both Carmakal sentences verbatim in his LinkedIn post, and matches the OpenAI discovery account. It grades the two private quotes unsupported rather than true and lists real omissions (no patch for Server 2012/2012 R2, stolen machine keys survive patching, counts already at 3,374 by December 11). Its miss: it reports no misleading framing, although its own KEV row names the product as .NET Framework, not IIS.

**expert (tied first).** Confirms the same KEV date and due date and the patch count, and makes the one framing catch askamerica missed: the article calls it an "IIS flaw" when the vulnerable code is classic ASP.NET on .NET Framework (CWE-94), which the KEV entry above confirms. But it could not find Carmakal's comparison quote or the Shadowserver statement, read OpenAI's post only as a search summary, and left Microsoft's advice unread.

I do not break the tie: askamerica verified more of the piece from primary records and quotes; expert caught the product mislabel, which is the article's one real framing problem.

**3. everyman.** Summary-only fetch, could not confirm the CISA deadline or most quotes, though it found the 532/465 mismatch and the 2012 R2 omission.

## What would change the ranking

askamerica would be alone at the top had it read the product field in its own KEV query against the article's "IIS flaw" label.

## Corpus-gap audit

No "no table" or not-checkable-for-lack-of-data grades. CISA and NVD pages refusing fetches were covered by the warehouse. Nothing to file.

## Recipe check

Comparing the article's product/vendor label with the KEV `product` field is a small, specific check worth noting, but one instance does not justify a recipe. No resolution needed (tied first).
