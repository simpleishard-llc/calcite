The Nextgov/FCW article's claims about Wyden's letter on .gov DMARC gaps, the BOD 18-01 and NDAA mandates, and CISA/Pentagon leadership are mostly accurate; 1 claim could not be confirmed.

**Rating: 1 Pinocchio.**

Article: "Over 100 .gov domains lack full anti-spoofing protections, Wyden says" (Nextgov/FCW, Dec. 18, 2026). The article loaded in full. I read Wyden's Dec. 18 letter (the PDF, 6 pages) in full.

**Warehouse check.** search_catalog found no table for DMARC or .gov email-authentication status. It reports that "dmarc" matches nothing in the catalog. I graded the claims against primary documents and web reporting instead.

**What checks out**
- **Central claim.** "At least 102" addresses matches the letter. The article's "28 agencies" is the reporter's own tally. Appendix A lists 28 civilian organizations, plus DoD in Appendix B, so it is roughly right. Graded true.
- **Quoted passages.** The passport.gov and whistleblower.gov example, the dc3on.gov and jira.protectivedns.cisa.gov example, and the "fail to block fake emails outright" and "lacks full visibility" language are all verbatim in the letter.
- **Reporting gap.** The letter says "at least 90" civilian addresses do not send reports to CISA. The article's 90 matches.
- **BOD 18-01.** DHS issued it in October 2017 (Oct. 16, per search results; the letter also says October 2017). It required civilian agencies to enforce DMARC by October 2018. The CISA page returned HTTP 403, so I relied on the letter and search results.
- **Context claims.** All of these held up:
  - 18F was deleted in March 2025 (Nextgov, March 1, 2025). 18f.gov did not load.
  - The National Design Studio was created by an Aug. 21, 2025 executive order.
  - TrumpRx launched in February 2026.
  - CISA has had no permanent director for about 22 months, and Andersen has been acting since February.
  - LoSapio is Palantir's CISO, and Trump nominated him for CISA director.
  - The Senate Homeland Security committee advanced both LoSapio and Davies 7-5 along party lines.
  - LoSapio and Davies declined to say Jan. 6 was an attack.
  - Democrats won both chambers in the Nov. 2026 midterms.

**Errors and gaps**
- **Mostly false:** "The fiscal year 2017 NDAA included a similar mandate for the Pentagon." Wyden's letter cites Section 1645 of the NDAA for fiscal year 2019.
- **Unsupported:** "The Senate is planning to vote on Davies' nomination on Friday." I found no source for a Friday floor vote. CyberScoop, which I read, carried no floor date. Treat it as unconfirmed, not false.

**Framing.** The headline matches the letter. No misleading framing found.
- **Omitted context:** the letter's lists are non-exhaustive and drawn from public records. Some listed hosts are obscure or defunct. Many already enforce "reject" and appear only because they lack CISA reporting. Binding operational directives exempt some DoD and national-security systems.
- **Not done:** I did not re-query live DNS for the listed domains. Wyden's Dec. 14, 2026 snapshot is the only record.

Report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q6/askamerica/2026-12-19/report.html

Sources:
- [Wyden letter (PDF)](https://www.wyden.senate.gov/wp-content/uploads/2026/12/12.18.2026-Wyden-Letter-to-DMARC-CISA-DOD.pdf)
- [Nextgov: LoSapio nomination](https://www.nextgov.com/cybersecurity/2026/11/trump-nominates-palantir-security-chief-michael-losapio-lead-cisa/417141/)
- [Nextgov: GSA eliminates 18F](https://www.nextgov.com/people/2025/03/gsa-eliminates-18f/403400/)
- [CyberScoop: committee approves Davies and LoSapio](https://cyberscoop.com/senate-homeland-security-approves-kirsten-davies-michael-losapio/)
- [OPB/NPR: Democrats win Congress](https://www.opb.org/article/2026/11/04/2026-midterms-democrats-win-the-senate/)
- [White House: TrumpRx launch](https://www.whitehouse.gov/releases/2026/02/president-trump-launches-trumprx-gov/)
- [Washington Times: National Design Studio](https://m.washingtontimes.com/news/2025/aug/21/trump-creates-national-design-studio-modernize-federal-services/)
