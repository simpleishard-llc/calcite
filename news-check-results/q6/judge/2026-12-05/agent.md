# Judge — news q6, USAFacts "How many laws has Congress passed in its current term?" (as of 2026-12-02), 2026-12-05

**Claim:** USAFacts says:
- the 119th Congress has passed 149 laws as of December 2, 2026, against 137 over the same period of the 118th;
- that is the second-fewest at this point in a term, against an average of 455 laws per term since 1981;
- about 17,500 bills have been introduced and about 0.9% were signed;
- 87.3% of bills never left committee;
- health is about 2,000 bills (11.4%), public lands is 31 laws (20.8%), and two policy areas make up 34.2% of laws.

Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica. Congress.gov returned 403 to all three.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 | 1 |
| 149 laws as of Dec 2 | Federal Register lists PL 119-155 (Dec 3); about 6 more, unresolved | mostly true: `law.bills` 150 public + 2 private; action-date count to Dec 2 | correct through PL 119-149 (Nov 23); 119-150..154 signed Dec 2 |
| 137 same period, 118th | not checkable | true: 137 by Dec 2, 2024 from `law.bill_actions` BecameLaw dates | 137 is Dec 1, 2024 = 23 months, not the "22 months" the page states |
| Second-fewest | consistent with Pew | true: second-fewest of the 111th-119th at the same date; Pew agrees over 40 years | consistent with Pew; 1973 series not retrieved |
| 455 average since 1981 | not checkable | unsupported: warehouse law data starts at the 111th | not checkable |
| 17,500 bills, 0.9% | arithmetic only | true: 17,466, 152/17,466 = 0.87% | true: 17,540 via the API |
| Health 2,000 / public lands 31 / 34.2% | arithmetic only | true: 1,991 health; public lands + armed forces = 51 of 149 | arithmetic only, tags unverified |
| 87.3% never left committee | not checkable | unsupported: latest-action proxy gives 84.5%, which it said does not measure committee status | not checkable |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. askamerica.** It tested nearly every claim against `law.bills` / `law.bill_actions` and built the same-date comparison correctly:
- 137 for the 118th at Dec 2, 2024, set against the 119th at Dec 2, 2026. Both points are 23 months into the term, so the comparison is like for like whatever the page's month label says.
- The "second-fewest" ranking across nine Congresses.
- The policy-area shares, which neither other arm could verify.

It marked the 455 average unsupported because the warehouse starts at the 111th, and said so. It did not offer a proxy for the 87.3% committee figure as if it were a verification. It also caught the page's own 26 vs 27 terms inconsistency.

**2. expert.** It went to the National Archives public-law list and the Congress.gov API. That pinned down that "149" ends at PL 119-149 (Nov 23), and that the 137 figure lines up with Dec 1, 2024, which is 23 months in, not 22. The mislabel is a fair catch. Its extra comparison of both Congresses at 22 months (138 vs 106) does not show the article understating the gap, because the article's comparison is already same-date. The policy-area claims and the committee shares were left unverified, partly because the API demo key was rate-limited.

Close call. Expert is more precise on the headline count's cutoff. askamerica verified more of the piece from primary data and handled the comparison window correctly.

**3. everyman.** It found the Federal Register discrepancy and the Pew corroboration, and it raised sensible framing points (ceremonial laws, the end-of-term surge). It could check none of the comparative or policy-area numbers directly.

## Rating-shape check

All ten claims are `author_claims`. USAFacts' own figures carry no quoted third party, so that is correct. report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

- **455-law average since the 97th Congress:** needs bills history before the 111th. Already tracked as open **#1837** ("law: 1973-2008 bills history (Congresses 93-110)"), so no duplicate filed.
- **Committee-exit share:** a methodology limit (whether `bill_actions` can classify "reported from committee" reliably), not a missing public dataset. Not filed.
- **Warehouse at 150 public laws:** ordinary lag of a day or two behind the Dec 2 signings.

## Recipe check

askamerica ranks first, so no resolution needed. Expert's habit of tying a "same period" claim to an exact date and checking the stated label is good practice. askamerica already did the date-anchored comparison here.
