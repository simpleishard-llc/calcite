# The Juneau Empire article's claims about Alaska Senate race money, state contribution limits and the push for a constitutional amendment are somewhat biased and mostly accurate, with misleading framing; 3 claims could not be confirmed.

**Rating: 2 Pinocchios** (Washington Post 0-4 scale). Checked Dec. 24, 2026. The piece is an opinion column by Derek Cressman, an advocate for spending limits, published Dec. 23, 2026.

34 assertions: 19 true, 7 mostly true, 4 partially false, 3 unsupported, 1 opinion (not checkable).

Disclosure: this check was produced by Claude, made by Anthropic. The column names Anthropic employees as donors.

## What is materially misleading
- "It didn't have to be this way" follows the governor's race, and the argument holds for direct gifts to candidates for governor: a $500 limit would have barred gifts like the $372,000 that six Anthropic employees gave to one candidate. It does not hold for the U.S. Senate race, which is most of the money cited and which Alaska's state limits never governed. The column does not say so.
- Neither those limits nor the 2026 ballot measure caps independent spending, which was about two-thirds of the Senate money.
- It omits the 2003 increase of the $500 limit to $1,000 and the 2006 voter restoration of $500.
- The 2018 Ninth Circuit judgment it cites was vacated in 2019; the out-of-state ruling was reissued in 2021.

## Claims

### Money
| Claim | Verdict | Finding |
|---|---|---|
| $138M spent in the Senate race | Mostly true | Matches VoteLog's Nov. 3 snapshot. Later data put it above $160M. |
| $43.5M by candidates | Mostly true | Reports through Oct. 14. AskAmerica `fec.candidate_summaries` (through Nov. 23): about $57.6M. |
| $94.7M by outside groups | True | Matches VoteLog's post-primary window ($94.6M). Excludes about $11.0M of primary-period spending; whole race about $105.6M. |
| $187 per Alaskan | True | $138M / 737,270 residents (BEA 2025, warehouse). |
| Musk, Adelson, Bloomberg, Saban were major donors | True | Musk and Adelson gave to the Senate Leadership Fund, Bloomberg to Women Vote (VoteLog), Saban $250,000 to Duty and Country (warehouse FEC). All three groups spent in this race. The gifts cannot be traced to Alaska specifically. |
| More than $9M in governor primary, including Anthropic employees | True | $10M in candidate receipts a week before the primary, including self-funding (ADN). Six Anthropic employees gave $372,000 to one candidate (ADN opinion piece). |
| $1.6M from RGA | True | Anchorage Press. |
| $1.25M from DGA | True | Total from a DGA arm to Forward Frontier. |

### History and courts
| Claim | Verdict | Finding |
|---|---|---|
| "It didn't have to be this way" (central) | Partially false | Holds for direct gifts in the governor's race, not for the Senate race or independent spending. |
| 1974: $1,000 contribution limits | True | SLA 1974 ch. 76. |
| "Federal Elections and Campaign Act passed the same year" | Mostly true | It is the Federal Election Campaign Act, passed 1971, amended 1974. |
| Spending cap of 40 cents per Alaskan | Partially false | Applied only to governor and lieutenant governor. Legislative candidates had $1 per district resident divided by seats. |
| Roughly $2.80 today | Mostly true | CPI gives about $2.70. |
| Alaska Supreme Court issued guidelines in 1975 | Unsupported | The likely source is Warren v. Boucher, 543 P.2d 731 (1975), which tested whether a statute could replace a campaign finance initiative. That is not implementing guidelines. Its full text could not be retrieved. |
| Spending limits unenforceable after Buckley | True | The provision was later repealed. |
| 1996: $500 limit, corporate and labor ban | True | ACLU release, Ninth Circuit 2021. |
| Prevented carrying war chests forward | Mostly true | Limited carry-forward was allowed (1996 Attorney General review). |
| $3,000 per year out-of-state cap for House candidates | True | Attorney General review. |
| Alaska Supreme Court upheld limits in 1999 | True | It struck some timing bans. |
| Rationale: non-Alaskan dollars "could overwhelm the voices of current voters" | Unsupported | Not found in the opinion text that loaded, which may be partial; another full-text copy refused access. |
| Feb. 23, 2000 certiorari denial of a unanimous decision | Mostly true | The Court's Journal dates the denial Feb. 22. Five justices are listed and no dissent was found. |
| 2018 Ninth Circuit struck the nonresident cap | True | Later vacated and reissued. |
| ...because campaign spending was the equivalent of free speech | Partially false | The case concerned contribution limits; the ground was that the cap did not target quid pro quo corruption. |
| Courts struck contribution limits as "too low" | True | The 2021 opinion asks whether the $500 limit sets "too low a ceiling"; party limit upheld. |
| Court cited change in doctrine from Citizens United | True | It also relied on McCutcheon (2014). |
| States could no longer prevent "undue influence" of large donors | Mostly true | The quoted phrase referred to out-of-state contributors. |

### Today
| Claim | Verdict | Finding |
|---|---|---|
| 72% approved restoring contribution limits | True | 71.98% (unofficial tally). |
| Alaska still lacks spending limits and out-of-state restrictions | True | The measure sets contribution limits only. |
| Voters have "consistently demanded" them | Unsupported | Petitions have addressed these topics; no statewide vote adopting spending caps or nonresident limits was found. |
| Idaho, Oklahoma and Utah passed resolutions in 2026 | Partially false | Utah's S.J.R. 7 passed in 2025. |
| 25 states have called for an amendment | True | American Promise's count; not verified state by state. |
| Members of Congress introduced several versions | True | Warehouse `law.bills`: H.J.Res.119, 122, 191, S.J.Res.78. All in committee; they expire Jan. 3, 2027. |
| Corruption consistently a top voter concern | True | CNBC October 2026 poll: 36%, top issue. National, not Alaska-specific. |
| Delegation may be ready to support an amendment | Not checkable | A forecast. |

## Method and limits
- The warehouse was used for FEC money, population, CPI and federal bills. State law, court rulings, governor-race money and ballot results were checked against outside sources.
- A warehouse sum of independent expenditure rows runs about $109.7M and may include duplicates. A duplicate check filtering on a non-null transaction date excluded 334 undated rows worth $41.9M ($67.9M without them). Neither sum is used for grading.
- The article was read directly. Several official and news pages refused automated access (Justia, Alaska Beacon, CourtListener, parts of the Alaska legislature and Department of Law sites).

## Sources
- [Juneau Empire column](https://juneauempire.com/2026/12/23/my-turn-alaska-may-be-ready-to-get-big-money-out-of-politics)
- [VoteLog, Alaska Senate money](https://votelog.org/investigations/alaska-senate-general-money)
- [Alaska SLA 1974 ch. 76](https://www.akleg.gov/pdf/billfiles/SLAs/SLA%201974/CH%2076%20SLA%201974.pdf)
- [Alaska Attorney General opinion, 1996](https://law.alaska.gov/pdf/opinions/opinions_1996/96-019_883960048.pdf)
- [Ninth Circuit 2021](https://cdn.ca9.uscourts.gov/datastore/opinions/2021/07/30/17-35019.pdf) and [2018](https://www.scotusblog.com/wp-content/uploads/2019/08/17-35019.pdf)
- [Supreme Court Journal, OT1999](https://www.supremecourt.gov/orders/journal/jnl99.pdf)
- [State v. Alaska Civil Liberties Union](https://case-law.vlex.com/vid/state-v-alaska-civil-888706656)
- [ACLU release](https://www.aclu.org/press-releases/laska-supreme-court-issues-mixed-ruling-campaign-finance-lawsuit)
- [2026 ballot measure pamphlet](https://www.elections.alaska.gov/doc/bmp/2026/2026%20Alaska%20Primary%20BMP_ENG_web.pdf) and [Sen. Claman newsletter](https://alaskasenate.org/senator/claman/082626_alaska_matters.htm)
- [ADN governor spending](https://www.adn.com/politics/2026/08/12/candidates-in-alaskas-open-governors-race-spend-big-ahead-of-tuesdays-primary/), [ADN opinion on Anthropic donors](https://www.adn.com/opinions/2026/08/05/opinion-why-372000-from-anthropic-employees-should-give-alaskans-pause/), [Anchorage Press](https://anchoragepress.com/after-democrats-boost-jkt-national-republicans-send-1-6-million-to-alaska-for-governors-race/)
- [FEC history](https://www.fec.gov/about/mission-and-history/)
- [Idaho SJM109](https://legislature.idaho.gov/sessioninfo/2026/legislation/SJM109/), [KRMG on Oklahoma](https://krmg.com/2026/03/04/oklahoma-lawmakers-urge-congress-to-expand-state-authority-over-election-spending/), [Utah S.J.R. 7](https://le.utah.gov/Session/2025/bills/enrolled/SJR007.pdf)
- [IVN](https://ivn.us/half-of-us-states-are-now-in-revolt-over-money-in-politics-2026-04-08/), [Wikipedia: American Promise](https://en.wikipedia.org/wiki/American_Promise_(organization)), [CNBC poll](https://www.cnbc.com/2026/10/23/corruption-midterm-election-cnbc-poll-trump.html)
