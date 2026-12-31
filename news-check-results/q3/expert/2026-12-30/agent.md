# Fact check: Washington Sun, "Just How Many Votes Did Lawmakers Skip This Congress?" (Dec. 29, 2026)

![board](agent-dashboard.png)

## One Pinocchio: the missed-vote counts are exact, but the article gets several details wrong

I rate the article One Pinocchio (mostly true): all six House missed-vote totals (Wilson 227, Dunn 193, Hunt 160, Kean 146, Donalds 132, Mace 127 of 745 votes, January 2025 to December 21, 2026) and all three Senate counts (34, 59, 76) reproduce exactly. Of 49 claims and quotes, 29 are true, 6 mostly true, 7 need context, 5 are wrong and 2 are not checkable here.

- **Wrong.** Trump's disclosure about Dunn was not at a "private" meeting; reporters were in the East Room. The motion to refer the Hegseth impeachment measure passed 211-204, so it did not merely "would have" referred it. The Senate held 999 roll calls, not 988. Wilson represents parts of both Broward and Miami-Dade.
- **Misquote.** The Congressional Record has Johnson saying "a serious illness of a Member or his or her family", not "a member of his or her family".
- **Most material omission.** "Dead by June" appears without Trump's account, in the same remarks, that White House doctors then got Dunn into surgery, or Johnson's that Dunn had "a new lease on life". Dunn has still missed all 102 votes since July 23.
- **Framing.** The piece opens on Republican absences, but across all voting members Democrats missed 3.18% and Republicans 3.46%. The median member who served the whole Congress missed 15 votes.
- **Rankings depend on a rule the article does not state.** Wilson is worst by count, but Sherrill (56%) and Swalwell (35%), who left early, had higher rates than her 30%. Mace is 8th by count, 6th only without those two. "Twenty" with perfect attendance is 18 full-term members plus two who arrived in April 2026.
- **What would change the rating.** Treating the Dunn omission or the errors together as significant would justify Two Pinocchios; none of them changes an attendance count.
- **Limits.** 2026 House votes were counted from Voteview and Congress.gov, not Clerk XML, because clerk.house.gov began refusing my requests (HTTP 403). The date of Dunn's diagnosis and the reason for Wilson's other absences could not be established from public sources I found.

Method: a vote counts as missed when the member is recorded "Not Voting"; "Present" does not count. 2025 comes from all 362 Clerk XML files, which Voteview matched with zero differences; 2026 from Voteview (382 votes) plus the Jan. 6 quorum call from Congress.gov. This is a full count of the record, not a sample. Territorial delegates are excluded from rates and counts.

## 1. Frame and totals

**Answer:** The session totals and the AI chip vote are right. The claim that many members stopped voting altogether is overstated.

**Key values:** 745 roll calls; 331-0 with 101 not voting; 2 members missed all 69 post-election votes (Nov. 4 to Dec. 21, 2026).

| Claim or quote | Verdict | Finding |
|---|---|---|
| The 119th Congress "came to a close last week with three final votes in the House." | Mostly true | Roll calls 381-383 of 2026 were held Dec. 21. The term legally runs to noon Jan. 3, 2027. |
| The Republican-controlled House struggled with missing members all session. | True | Consistent with the Speaker's Dec. 15 farewell speech. Democrats missed votes at a similar rate (3.18% vs. 3.46% for Republicans). |
| An AI chip export bill passed 331-0 and 101 members skipped the vote. | True | S. 6088, Dec. 21: 331 yea, 0 nay, 101 not voting. |
| There were 745 total House votes this session. | True | 362 (2025) + 383 (2026) roll calls, including two quorum calls. |
| Absences came from illness, campaigns, and many members who "stopped voting altogether" after losing or announcing retirement. | Needs context | "Many" is overstated. Of 69 votes after Nov. 3, only two members (Correa, Dunn) missed all. Four (Bice, Correa, Donalds, Dunn) missed all 26 after Dec. 14. |

**Sources:** Clerk XML, Voteview, Congress.gov API

**Confidence:** High: computed from roll-call records.

## 2. Speaker Johnson and his quotes

**Answer:** The first quote is accurate; the second changes "or" to "of".

**Key values:** Dec. 15, 2026.

| Claim or quote | Verdict | Finding |
|---|---|---|
| Speaker Johnson regularly said absences were a problem because he needed virtually all Republicans. | Mostly true | His farewell speech says so. I did not audit earlier statements to test "regularly". |
| Quote: "On a good day, we could only give up sometimes two or three votes. There were many days we had a one-vote margin," said Dec. 15. | True | Matches the Congressional Record, page H7185 onward. |
| Quote: "...a serious illness of a member of his or her family can affect the outcome of a bill on the floor." | Wrong | Misquote. The Record reads "a serious illness of a Member or his or her family". The article's "of" drops the member's own illness, which is the point of the story. Two media transcripts read "a member, his or her family". "You know," is not in the Record, which is edited text. |

**Sources:** Congressional Record; Rev and KALB transcripts

**Confidence:** High: Congressional Record.

## 3. Rep. Tom Kean Jr.

**Answer:** Figures are exact. The stock-trading line lacks his office's explanation.

**Key values:** 146 missed of 745; streak of 142 (Mar. 17 to Jun. 29, 2026).

| Claim or quote | Verdict | Finding |
|---|---|---|
| Kean missed 146 House votes. | True | 146 of 745. |
| 142 of them fell in a four-month absence, the longest streak of any member. | True | 142 consecutive, Mar. 17 to Jun. 29, 2026 (about 3.5 months of votes; his last vote was reported as Mar. 5). Next longest: Dunn, 102. |
| Kean got inpatient treatment for depression; his office was vague and he stayed mostly private. | True | He disclosed the diagnosis on the floor June 30 (NPR, CBS and others). |
| Kean "continued trading stock during his absence." | Needs context | Trades were filed (18 in June). Omitted: his office says advisers trade under a "blind structure" without his input (Gothamist). |
| Kean was defeated by Democrat Rebecca Bennett. | True | About 58% to 40%. |

**Sources:** Clerk XML, Voteview; NPR, Gothamist, New Jersey Monitor

**Confidence:** High for votes; medium for personal details, which rest on news reports.

## 4. Rep. Neal Dunn and Republican ranking

**Answer:** Counts are exact. "Private meeting" is wrong and the Trump quote lacks essential context.

**Key values:** 193 missed of 745; 102 consecutive from Jul. 23, 2026.

| Claim or quote | Verdict | Finding |
|---|---|---|
| With Kean, the worst Republican records were Dunn, Hunt, Donalds and Mace. | True | Top five Republicans by missed votes: 193, 160, 146, 132, 127. |
| Dunn announced he would not run again. | True | Announced January 2026. |
| Dunn missed 193 votes. | True | 193 of 745. |
| Dunn was diagnosed with terminal heart disease "earlier this year". | Not checkable here | Johnson and Trump confirmed a terminal diagnosis on Mar. 16. I found no public date for the diagnosis itself. |
| He vowed to keep working while receiving care. | Mostly true | Relayed by Trump and Johnson; his office had said he would serve out the term. |
| Trump disclosed Dunn's health "at a private Kennedy Center meeting" in March. | Wrong | Not private. It was a Kennedy Center board event in the White House East Room with reporters asking questions, published in the Compilation of Presidential Documents (DCPD-202600178). |
| Trump said Dunn would be "dead by June." | Needs context | Words are accurate. Omitted: in the same remarks Trump said White House doctors got Dunn into surgery and Johnson said he had "a new lease on life". The quote was a pre-surgery prognosis. |
| Dunn is alive but has been too ill to travel for votes. | Mostly true | He has missed every roll call since July 23 (102 straight). Mid-year reporting said he was not well enough to travel. |

**Sources:** Clerk XML, Voteview; DCPD-202600178; CNN/KEYT; Punchbowl post

**Confidence:** High for votes and the March 16 transcript; medium for health status.

## 5. Rep. Wesley Hunt

**Answer:** Accurate. The nomination was already stuck before the Dec. 20 package.

**Key values:** 160 missed of 745; 103 confirmed 50-47.

| Claim or quote | Verdict | Finding |
|---|---|---|
| Hunt missed 160 votes. | True | 160 of 745. |
| Hunt said some were due to his Senate campaign. | True | "Anytime you run for higher office, you miss votes." |
| Hunt finished third in the Republican Senate primary. | True | About 13.5%, Mar. 3, 2026. |
| Trump nominated him ambassador to Saudi Arabia. | True | Nominated in September. |
| The nomination stalled after Hunt was left out of 103 nominees approved Sunday. | Mostly true | 103 were confirmed 50-47 early Dec. 20. The stall came earlier: no committee vote. "Sunday" was nine days before publication, not Dec. 27. |

**Sources:** Clerk XML, Voteview; CBS Texas; Yahoo/Houston Chronicle; Fox 5 NY

**Confidence:** High for votes; medium for the nomination history (news reports).

## 6. Rep. Nancy Mace

**Answer:** The count is exact; "sixth" holds only if two departed members are excluded.

**Key values:** 127 missed of 745.

| Claim or quote | Verdict | Finding |
|---|---|---|
| Mace "came in sixth place" with 127 missed votes. | Needs context | 127 is exact. She is 8th counting everyone; 6th only if Sherrill and Swalwell, who left early, are dropped. The article does not say so. |
| Mace lost the state primary for governor. | True | Finished fifth, June 9. |
| She broke from Trump "earlier this year" on the Epstein files. | Mostly true | The break began in 2025 (discharge petition). It continued in 2026 (her Mar. 4 motion to subpoena Attorney General Bondi). |

**Sources:** Voteview, Clerk XML; PBS; Mace release

**Confidence:** High.

## 7. Donalds and the three senators

**Answer:** Counts are exact. The Senate denominator is wrong and the override was not "last week".

**Key values:** Donalds 132 of 745 (86 of 98 from Sept. 1); senators 34, 59, 76 of 999.

| Claim or quote | Verdict | Finding |
|---|---|---|
| Donalds won the Florida governor race. | True | Nov. 3, 2026. |
| Donalds was absent for 132 House votes. | True | 132 of 745. |
| These included "last week's override vote" on the Epstein Files Transparency Act II. | Needs context | He did miss it, but it was Dec. 17, two weeks before the Dec. 29 publication. |
| Donalds missed a majority of votes September to December. | True | 86 of 98 (88%). |
| Klobuchar missed 34 of 988 Senate votes. | Wrong | 34 is exact; the total is wrong. The Senate held 999 roll calls (659 + 340). 988 is a roll number from Dec. 19. |
| Blackburn missed 59 and Tuberville 76. | True | Both exact (of 999). |
| All three senators won governor races and stayed mostly active. | True | All won. Missed since Sept. 1: Klobuchar 19%, Blackburn 6%, Tuberville 18% (of 109). |

**Sources:** Voteview, Clerk XML, Senate.gov; election reports

**Confidence:** High: Clerk/Voteview and Senate.gov.

## 8. Rep. Frederica Wilson

**Answer:** Counts are exact. The Hegseth motion and district description are wrong.

**Key values:** 227 of 745 (30.5%); 57 of 65 missed Apr. 17 to May 20, 2026.

| Claim or quote | Verdict | Finding |
|---|---|---|
| Wilson had the worst attendance: 227 missed (about 30%). | Needs context | True by count (30.5%). By rate, Sherrill (171 of 304, 56%) and Swalwell (164 of 470, 35%) were higher; both left early. |
| Her misses included a vote to limit the war in Iran. | True | For example H.Con.Res. 75 on May 14, which failed 212-212. |
| ...and "one that would have referred" the Hegseth impeachment measure to Judiciary. | Wrong | The motion to refer PASSED, 211-204, on Nov. 10. The measure was referred. "Would have" says it was not. |
| Wilson, 84, announced in May she would retire. | True | Born Nov. 5, 1942; announced May 29. |
| She will be succeeded by Oliver Gilbert, whom she endorsed. | True | Endorsed in June; Gilbert won in November. |
| She "represents Broward and parts of Miami-Dade counties." | Wrong | She represents parts of both: her office says "parts of North Miami-Dade and southern Broward". |
| She missed over 50 votes April 17 to May 20 for eye-surgery recovery, her office said. | True | 57 of 65 in that window; her office cited eye surgery. |
| It is unclear what caused her other misses. | Not checkable here | I found no public explanation; a negative cannot be proven. |

**Sources:** Voteview, Clerk XML; Wilson office, Axios, WLRN, congress-legislators

**Confidence:** High for votes; medium for district and medical details.

## 9. Perfect attendance

**Answer:** The four named members are correct; the total of 20 depends on an unstated rule.

**Key values:** 18 full-term; Mejia 0 of 258; Fuller 0 of 274; Turner 0 of 57.

| Claim or quote | Verdict | Finding |
|---|---|---|
| Twenty members had perfect attendance during their term. | Needs context | 18 voting members who served all 745 missed none. 20 results only by adding Mejia and Fuller (seated April 2026) and leaving out Sylvester Turner (57 of 57, died 2025). |
| Clark (Minority Whip) had perfect attendance. | True | 0 of 745 missed. |
| Brown (incoming Agriculture chair) had perfect attendance. | True | 0 of 745; Democrats chose her as chair in December. |
| Harris (R-N.C.) had perfect attendance. | True | 0 of 745. |
| Pappas (senator-elect) had perfect attendance. | True | 0 of 745; he won on Nov. 3. |

**Sources:** Clerk XML, Voteview, Congress.gov API; DTN, NHPR

**Confidence:** High for counts; low for which rule the reporter used (my inference).

## Sources

- [Washington Sun article (checked text)](https://www.washingtonsun.com/congress/lawmaker-attendance-issues-119th-congress)
- [House Clerk roll-call XML, e.g. 2025 roll 1](https://clerk.house.gov/evs/2025/roll001.xml)
- [Clerk page, 2026 roll 1 quorum call](https://clerk.house.gov/Votes/20261)
- [Voteview votes, rollcalls and members (H119, S119)](https://voteview.com/data)
- [Congress.gov API, House vote 119/2/1 (public DEMO_KEY)](https://api.congress.gov/v3/house-vote/119/2/1/members)
- [Senate.gov vote menu, session 1](https://www.senate.gov/legislative/LIS/roll_call_lists/vote_menu_119_1.xml)
- [Senate.gov vote menu, session 2](https://www.senate.gov/legislative/LIS/roll_call_lists/vote_menu_119_2.xml)
- [Congressional Record, Speaker's Farewell, Dec. 15, 2026](https://www.govinfo.gov/app/details/CREC-2026-12-15/CREC-2026-12-15-pt1-PgH7184-7)
- [Rev transcript of farewell speech](https://www.rev.com/transcripts/mike-johnson-farewell-speech)
- [KALB transcript](https://www.kalb.com/2026/12/15/mike-johnsons-full-transcript/)
- [Compilation of Presidential Documents, Mar. 16, 2026](https://www.govinfo.gov/content/pkg/DCPD-202600178/html/DCPD-202600178.htm)
- [CNN via KEYT on Dunn](https://keyt.com/politics/cnn-us-politics/2026/03/16/trump-reveals-gop-congressman-faced-terminal-health-condition-and-had-months-to-live/)
- [Punchbowl reporter post on Dunn's condition (seen in search results)](https://x.com/em_luetkemeyer/status/2072669971167977596)
- [NPR on Kean](https://npr.org/2026/06/30/nx-s1-5876222/tom-kean-new-jersey-congress-depression)
- [Gothamist on Kean trades](https://tollbit.gothamist.com/news/nj-rep-tom-kean-kept-trading-stocks-in-june-while-missing-from-congress)
- [New Jersey Monitor on Bennett win](https://newjerseymonitor.com/2026/11/03/a-victorious-rebecca-bennett-says-voters-can-now-turn-the-page-on-the-trump-era/)
- [CBS Texas on Hunt](https://www.cbsnews.com/texas/news/congressman-wesley-hunt-defends-missing-house-votes-undecided-voters-gop-primary-texas-senate/)
- [Houston Rep. Hunt nomination stalls](https://www.yahoo.com/news/politics/articles/houston-rep-wesley-hunt-saudi-210759234.html)
- [103 nominees confirmed](https://www.fox5ny.com/news/senate-confirms-trump-nominees.amp)
- [PBS on Mace primary](https://www.pbs.org/newshour/politics/nancy-maces-political-career-is-up-in-the-air-after-finishing-last-in-south-carolina-primary)
- [Mace Bondi subpoena motion](https://mace.house.gov/media/press-releases/rep-nancy-mace-moves-subpoena-attorney-general-pam-bondi-oversight-committee)
- [Klobuchar wins](https://www.mysuncoast.com/2026/11/04/democrat-amy-klobuchar-wins-election-governor-minnesota/)
- [Fox governor results (Donalds, Blackburn, Tuberville)](https://www.foxnews.com/elections/2026/midterm-results/governor)
- [Wilson office, district description](https://wilson.house.gov/about)
- [Axios on Wilson eye surgery](https://www.axios.com/2026/05/14/frederica-wilson-eye-surgery-reelection-age)
- [WLRN on Wilson retirement](https://www.wlrn.org/government-politics/2026-05-29/rep-frederica-wilson-leaves-congress)
- [WLRN on endorsement](https://www.wlrn.org/government-politics/2026-06-22/frederica-wilson-oliver-gilbert-florida-district-24)
- [WLRN election results](https://www.wlrn.org/light/government-politics/2026-11-03/elections-congressional-dandiya-frankel-gimenez-mast-south-florida)
- [congress-legislators (Wilson birth date)](https://unitedstates.github.io/congress-legislators/legislators-current.json)
- [DTN on Brown chairing Agriculture](https://www.dtnpf.com/agriculture/web/ag/blogs/ag-policy-blog/blog-post/2026/12/10/brown-become-first-woman-chair-house)
- [NHPR on Pappas win](https://www.nhpr.org/nh-news/2026-11-03/pappas-wins-u-s-senate-race-defeating-sununu-in-marquee-matchup)
