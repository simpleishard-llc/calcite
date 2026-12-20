# Fact-check: Nextgov, "Over 100 .gov domains lack full anti-spoofing protections, Wyden says" (Edward Graham, Dec 18, 2026)

Limits: I used WebFetch and WebSearch only. I could not read the Wyden letter PDF (WebFetch returned compressed binary). I could not run DNS lookups, so no domain's DMARC record was checked first-hand. The article text came through a summarizing fetch, not verbatim.

## Claims and verdicts
| # | Claim | Verdict | Basis |
|---|---|---|---|
| 1 | At least 102 .gov addresses at 28 agencies lack full DMARC adoption (Wyden letter, Friday Dec 18) | Attributed accurately, number not independently verified | The article links the letter. I could not read it, and no other outlet or press release turned up in search. Dec 18, 2026 is a Friday. |
| 2 | Letter addressed to Nick Andersen (acting CISA director) and Kirsten Davies (DoD CIO) | Partly verified | Andersen has been acting CISA director since Feb 2026 (SecurityWeek, CyberScoop, TechCrunch). Davies's role is consistent with CyberScoop's coverage of her nomination. Addressees not confirmed from the letter. |
| 3 | October 2017 DHS binding operational directive required civilian agencies to implement DMARC | Verified | CISA BOD 18-01, issued Oct 16, 2017. It required p=none by Jan 15, 2018 and p=reject by Oct 16, 2018. |
| 4 | FY2017 NDAA had a similar Pentagon mandate | Not checked | No source found. BOD 18-01 itself exempts some DoD and intelligence systems, which is consistent with a separate DoD mandate. |
| 5 | passport.gov and whistleblower.gov have no DMARC; dc3on.gov has a setup error; jira.protectivedns.cisa.gov takes no action | Attributed to the letter, not independently checked | Needs DNS TXT lookups for _dmarc.<domain>. I could not run them. |
| 6 | 18f.gov unreachable; GSA's 18F shut down March 2025 | Plausible, not checked | 18F's closure was widely reported in March 2025. I did not re-verify it, and I did not test the domain. |
| 7 | 90 federal civilian domains don't send required reports to CISA | Not checkable here | Letter-only figure. |
| 8 | No permanent CISA director since the Trump administration began; agency shrunk by workforce cuts | Verified in substance | Acting directors Gottumukkala then Andersen, and Plankey's nomination stalled (search results). The workforce-cut claim is consistent with coverage but I did not quantify it. |
| 9 | Trump nominated Palantir security chief Michael LoSapio; HSGAC advanced him on a party-line vote; opposition over his Jan. 6 comments | Verified | Nextgov (Nov 2026), CyberScoop, The Record and Bloomberg Government report a 7-5 party-line committee vote in early December. Tillis and Wyden holds and Jan. 6 questioning are reported. |
| 10 | Davies nominated national cyber director, also criticized over Jan. 6 remarks; Senate vote planned Friday | Partly verified | CyberScoop reports the committee approved Davies with LoSapio. Whether a floor vote was scheduled for Friday is not confirmed. No floor vote was reported as of my search. |
| 11 | Quote: sites "fail to block fake emails outright" | Not checkable here | Letter unreadable. |

## Overall rating: 1 Pinocchio (mostly accurate)
Nothing I could check was wrong. The headline claim is attributed to Wyden, and the BOD and nomination facts check out. Most of the core data (102, 28, 90, the named domains) rests on one source, the senator's own letter, and I could not verify any of it first-hand. A fact-checker with DNS access should run `_dmarc` lookups on the named domains.

## Possibly misleading or missing context
- "Lack full protections" covers a spectrum, from no DMARC record to p=none to a misconfiguration. One headline number blends those cases.
- The BOD 18-01 mandate covered civilian agencies and excluded some DoD and intelligence systems. The piece mixes civilian and defense domains, so a compliance gap is not equally a violation across all 102.
- Wyden is also one of the senators holding LoSapio's nomination (Legis1). The piece does not say the letter's author has a stake in the CISA leadership fight.
- The 2017 directive deadlines were Jan 2018 for p=none and Oct 2018 for p=reject. The article does not say the 102 are almost 8 years past that deadline.
