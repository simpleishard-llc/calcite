**The TechTarget article's claims about the Quest breach, 2026 healthcare breach sizes and ransomware trends are mostly accurate, with misleading framing.**

**Rating: 1 Pinocchio.** The figures match their sources. The problems are what the article leaves out.

## Materially misleading

1. **Worldwide ransomware data presented without saying so.** Comparitech's +14% (360 to 410), +3% for providers and +35% for businesses are worldwide, and 333 of the 410 attacks are unconfirmed. On the same page, US provider attacks fell by more than 7% and US business attacks rose 11% (71 to 79). The US total (225) looks about flat; that is my derivation.
2. **"Biggest healthcare data breaches in 2026" omits the second-largest.** Aesto (9,540,683 on the HHS portal) is missing. So is Unlimited Technology Systems (3,803,750), which is larger than the listed CareCloud (3,756,469). The article does not claim the list is complete.

## Claims

Warehouse means AskAmerica `health.hhs_ocr_breaches` (rows through Nov. 25, 2026).

| Claim | Verdict | Checked against |
|---|---|---|
| Quest notifying 2.45M; SEC filing Dec. 18 | True | Quest 8-K (not in warehouse) |
| Access Oct. 12; found Oct. 21; remediated Oct. 23 | True | Quest notice page |
| Data types exposed | True | 8-K and notice |
| Latest in a series of multimillion-person breaches | True | Warehouse: 15 breaches of 2M or more |
| Ransomware +14% in H1 2026 | True, but worldwide | Comparitech |
| Providers up just over 3% | True, but worldwide (US down) | Comparitech |
| Healthcare businesses +35% | True, but worldwide | Comparitech |
| 699 breaches Jan.-Oct. (HIPAA Journal) | True | HIPAA Journal (read with my own fetch tool; connector got 403); warehouse 700 |
| DentaQuest largest of 2026 | True | Warehouse |
| DentaQuest more than 29M (Iowa notice) | True | Iowa filing; the HHS portal still shows the earlier 15M |
| ShinyHunters claimed it | True | Security Affairs |
| DentaQuest is a Massachusetts dental/vision administrator | True (inside the claim above) | Iowa filing |
| iRhythm 8.2M; names, addresses, serial numbers | True | Warehouse 8,179,772; company release |
| iRhythm SEC filing: social engineering | True | 8-K |
| Lumexa, April, 5.8M | Mostly true | Count matches; documents were taken March 31 to April 9 |
| Lumexa letter data types | True | California notice |
| Marathon 5.7M, AdaptHealth 4.1M, CareCloud 3.8M | True | Warehouse |
| Biggest breaches of 2026 (section) | Mostly true, incomplete | Warehouse |
| Many experts expect AI to speed attacks in 2027 | True that experts say so (a forecast) | AHA advisers in Chief Healthcare Executive |
| MultiCare: 18 hospitals, 300+ clinics | True | 13 plus Samaritan's 5; local and trade reporting (MultiCare's own site returned 403) |

## Attributed quotes (Jason Elrod)

The three quotes are opinions from a private interview, so they are not gradable:
- "Attackers are increasingly able to move at machine speed..." He voiced a similar view to ISMG in June 2026.
- "I've been pushing a concept I call the 'Minimum Viable Hospital'..." The term was already in use by November 2025.
- "We can't expect modern security and resilience from technology environments that were never designed to support them..."

His stated 2027 priority and security advice are also interview remarks, not graded. General commentary lines (CISOs face challenging environments) were not graded.

## Limits

- Quest is not yet in the warehouse HHS table, and the SEC cyber table covers Item 1.05 filings only (Quest used Item 8.01).
- None of the sources read attributes a listed breach to AI.

Report page (local): http://127.0.0.1:65245/a/f77d76e4fa529963ad226d9dc59f6726.html. Report id: `20261225-073019-the-techtarget-article-s-claims-about-th`.

## Sources
- [TechTarget article](https://techtarget.com/news/quest-breach-highlights-healthcare-cyber-risks-heading-into-2027/886669)
- [Quest 8-K](https://www.sec.gov/Archives/edgar/data/0001022079/000094787126001111/ss7181133_8k.htm)
- [Quest notice](https://www.questdiagnostics.com/links/quanum-notice)
- [Comparitech H1 2026](https://www.comparitech.com/news/healthcare-ransomware-roundup-h1-2026-stats-on-attacks-ransoms-and-data-breaches/)
- [HIPAA Journal, October 2026](https://www.hipaajournal.com/october-2026-healthcare-data-breach-report/)
- [Iowa AG DentaQuest filing](https://www.iowaattorneygeneral.gov/media/cms/10272026_DentaQuest_LLC_Supplementa_20256FF3C4474.pdf)
- [DentaQuest notice](https://www.dentaquest.com/en/notice-of-data-breach)
- [Security Affairs on ShinyHunters](https://securityaffairs.com/193274/cyber-crime/dentaquest-breach-shinyhunters-publish-data-impacting-2-6m-people.html)
- [iRhythm release](https://finviz.com/news/398417/irhythm-provides-update-on-cybersecurity-incident-previously-disclosed-in-june-2026)
- [iRhythm 8-K](https://www.sec.gov/Archives/edgar/data/1388658/000138865826000055/irtc-20260610.htm)
- [Lumexa notice](https://oag.ca.gov/system/files/Lumexa%20-%20California%20Notification.pdf)
- [Marathon notice](https://oag.ca.gov/system/files/Marathon_California%20Notification.pdf)
- [AdaptHealth, MedTech Dive](https://www.medtechdive.com/news/adapthealth-discloses-patient-data-was-stolen-in-cyberattack/824590)
- [Aesto notice](https://oag.ca.gov/system/files/Everside%20-%20California%20Notification_Redacted.pdf)
- [Healthcare Dive, 5 biggest breaches](https://www.healthcaredive.com/news/5-biggest-healthcare-data-breaches-in-2026/886695/)
- [MultiCare and Samaritan merger](https://finance.yahoo.com/healthcare/articles/multicare-samaritan-complete-merger-153912997.html)
- [MultiCare size, local report](https://www.yahoo.com/news/articles/tacoma-based-health-giant-expanding-212520237.html)
- [Chief Healthcare Executive 2027 outlook](https://www.chiefhealthcareexecutive.com/view/hospitals-and-cybersecurity-what-to-watch-in-2027)
- [ISMG interview with Elrod](https://www.bankinfosecurity.com/ai-exploit-risks-pushing-healthcare-security-shift-a-31914)
- [HealthTech on Minimum Viable Hospital](https://healthtechmagazine.net/article/2025/11/minimum-viable-hospital-protect-patient-care-and-build-cyber-resilience)
