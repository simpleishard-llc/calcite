# Fact check: "I Mapped Where Big Tech Ran Campaign Ads"
Sarah Melotte, The Daily Yonder, Dec. 23, 2026. Checked Dec. 27, 2026.

## Rating: 2 Pinocchios (out of 4)

The race-by-race ad spending matches FEC data. But there are several real errors: a presidential post dated three months too early (it actually came after the election), one affiliate's spending overstated by about $4 million, a calendar quarter misidentified, and a candidate quote with a word dropped. The headline rural-voting comparison cannot be reproduced. It is close to 3 Pinocchios. It stays at 2 because the core spending figures hold up and the author says plainly that correlation is not causation.

## The errors that matter

**1. The Trump post is not from September. False.**
- The article says: "In a September post on Truth Social," Trump urged Big Tech to pursue Alabama, Louisiana and West Virginia, "three states where American Mission ran ads," and quotes "They have everything going, AND WANT YOUR BUSINESS, NOW!"
- That wording is in a post dated [Dec. 21, 2026, 12:12 a.m. EST](https://www.trumpstruth.org/statuses/44029). This is seven weeks after the Nov. 3 election.
- The article links to a [different post, Sept. 14](https://www.trumpstruth.org/statuses/41712). It defends AI and data centers and attacks Anthropic. It names none of the three states and does not contain the quoted words.
- Why it matters: readers would think the president had flagged these states while the ads were running.
- Source note: I read both posts through the trumpstruth.org archive, not Truth Social itself.

**2. "Think Big spent $23 million." Wrong per FEC.**
- [FEC totals](https://api.open.fec.gov/v1/committee/C00923417/totals/?cycle=2026&api_key=DEMO_KEY) through Nov. 23 show **$18.8 million** in independent expenditures, the measure the article uses for American Mission. About $8.2 million of that was spent *against* one Democrat, Alex Bores.
- Total disbursements were $24.2 million and receipts $25.0 million.
- A Campaign Legal Center page that the article links elsewhere says Think Big *raised* about $23 million. That may be the source of the mix-up (my inference).

**3. "At least 16 data center plans" halted "in the last quarter of this year." Wrong quarter.**
- The 16 figure is [Relae's count for Q3](https://relae.co/blog/community-signals-q3-2026-data-center-cancellations) (July to September), up from 7 a year earlier.
- The fourth quarter was still under way when the article ran.

**4. The Flint quote is altered.**
- The article has: "We cannot let China or Russia dominate when it comes to AI…"
- [Montana Free Press](https://montanafreepress.org/2026/10/15/aaron-flint-comes-out-swinging/) has: "We cannot let **communist** China or Russia dominate when it comes to AI…"
- The word is dropped with no ellipsis. The meaning changes little, but it is a misquote.

## Claim by claim

### Money and donors
| Claim | Verdict | Evidence |
|---|---|---|
| Leading the Future (LTF) is a pro-AI super PAC network backing both parties | True | [NBC](https://www.nbcnews.com/politics/trump-administration/white-house-irked-leading-future-new-100m-ai-super-pac-rcna239392); FEC candidate lists show both parties |
| The network spent "nearly $42 million on campaign ads" | **Not supported** | The two affiliates' FEC independent expenditures total **$35.1M**. The parent reports none of its own. Its $52.3M in disbursements includes transfers to affiliates. The linked OpenSecrets page could not be fetched, so I cannot see how it gets $42M |
| Favors a national framework over state AI laws | True | NBC: "uniform federal AI regulations" |
| Donors include Andreessen, Lonsdale, Brockman | True, with nuance | [FEC](https://api.open.fec.gov/v1/schedules/schedule_a/?committee_id=C00916114&two_year_transaction_period=2026&api_key=DEMO_KEY): a16z $50M (Andreessen is attributed $25M); Greg and Anna Brockman $25M. Lonsdale's company gave $250,000 to the American Mission affiliate, not the parent. "Andreessen" is misspelled |
| Lonsdale co-founded Palantir; Brockman co-founded OpenAI | True | NBC |
| American Mission backs Republicans and spent $16.3M | True | [FEC](https://api.open.fec.gov/v1/committee/C00916692/totals/?cycle=2026&api_key=DEMO_KEY): $16,313,398 |
| Think Big, the Democratic arm, spent $23M | **False** | $18.8M (error 2) |
| Definition of independent expenditures | True | [FEC](https://www.fec.gov/help-candidates-and-committees/candidate-taking-receipts/understanding-independent-expenditures/) |
| "Big tech-funded super PACs ran ads for dozens" of House and Senate candidates of both parties | Mostly true; label is loose | American Mission: 26 candidates; Think Big: 16 named candidates, including Bores, whom it opposed |

### Data centers and polls
| Claim | Verdict | Evidence |
|---|---|---|
| No single definition of hyperscale; typically 5,000 servers, 10,000 sq ft, or over 100 MW | Partly true | No single standard, and the server and floor-space benchmark is common. I found **no source for 100 MW** as a threshold; sources give 20 or 40 MW |
| In June the author mapped 129 rural opposition groups | True | [June 29 story](https://dailyyonder.com/we-mapped-rural-data-center-development-and-opposition-heres-what-we-found/2026/06/29/) says "about 129"; it notes some are statewide or regional groups |
| Opposition has grown since summer | Supported | Relae's Q3 data |
| 16 plans halted in the last quarter of the year | **False period** | Q3, not Q4 (error 3) |
| 70% think AI could lead to an "apocalypse" within 10 years | Partly supported, secondhand | [NPR](https://www.ideastream.org/npr-news/2026-12-20/many-americans-balk-at-ai-in-a-new-poll-timothee-chalamet-is-right-there-with-them) reports 70% believe AI could lead to a "doomsday event" within 10 years. The linked Washington Post story (blocked to me) is headlined about a major crisis within **the next year**. I could not see the question wording: the Ipsos topline I retrieved has no AI questions |
| "An equal share" think AI could threaten their lives | Supported, secondhand | NPR: 7 in 10 "worried AI could threaten their lives" |
| May Gallup poll: majorities of both parties oppose local data centers | Mostly true | [Gallup](https://news.gallup.com/poll/709772/americans-oppose-data-centers-area.aspx): published in May, fielded March 2–18. It polled **adults, not voters** |
| About 75% of Democrats and 63% of Republicans oppose | Corroborated secondhand | The Gallup page as I retrieved it gave only "strongly oppose" (56% D, 39% R). The totals appear in secondary summaries |
| Many candidates backed winning an AI race with China | Plausible, not quantified | Flint and Buckhout are examples |
| Many Democrats who flipped seats opposed data center growth | Examples exist; "many" not established | Forstag and Michigan's Will Lawrence. I found no tally |
| Tech billionaires are pushing for hyperscale centers | General characterization | Not a discrete testable fact |

### Map and analysis
| Claim | Verdict | Evidence |
|---|---|---|
| Map shows GOP vote share and data centers in states with American Mission Senate ads | Consistent | The [map code](https://github.com/sarahmelotte/American-Mission-PAC) loads county `pctRep`, state shapes and hyperscale sites. I did not view the rendered map |
| 71% of rural residents backed the candidate where the PAC ran ads, vs. 67% elsewhere | **Not checkable here** | No method is given. The published repo describes only the American Mission races, and I could not process its data files. Also, vote share measures **voters, not "rural residents"** |
| Most hyperscale centers are outside the American Mission Senate states | Not verified | I did not tally the site data |
| Data from FEC and FracTracker, a nonprofit; preliminary | True | [FracTracker](https://fractracker.org/data-centers/) is a 501(c)(3). "Preliminary" is the author's caveat |

### Races and quotes
FEC figures are from [American Mission's by-candidate filing summary](https://api.open.fec.gov/v1/schedules/schedule_e/by_candidate/?committee_id=C00916692&cycle=2026&election_full=false&per_page=100&api_key=DEMO_KEY).

| Claim | Verdict | Evidence |
|---|---|---|
| Hagerty won; about $212,000 spent | True | $212,297; [WSMV](https://www.wsmv.com/2026/11/04/hagerty-serve-second-us-senate-term-after-defeating-democrat-bradshaw/) |
| Hagerty ad: "Less government waste, more money in your pocket." | True | [Ad transcript](https://influence.citationneeded.news/2026/ai/analysis/ads/library?id=CR14558268227953098753&q=Tennesseans) |
| Same voice-over: "Tennesseans deserve to keep what they earn…" | **Not checkable here** | Not in the one transcript I retrieved (a different cut is possible) |
| Letlow is Senator-elect; $1,173,386 spent; ad stressed tax cuts | True | FEC $1,173,385.60; [WWNO](https://www.wwno.org/politics/2026-11-03/julia-letlow-narrowly-wins-louisiana-u-s-senate-seat-in-tighter-race-than-expected) |
| Letlow signed a Meta NDA shortly before buying Meta stock; disclosed over a year late | True | NDA June 29, 2024, with a Meta subsidiary; purchase October 2024 ([WWNO](https://www.wwno.org/local-regional-news/2026-08-10/rep-julia-letlow-bought-meta-stock-after-signing-an-nda-with-the-company-records-show) and follow-up coverage). Letlow says a broker traded without Letlow's knowledge and denies wrongdoing. The article omits that response |
| "A complaint alleges" a STOCK Act violation | **Unsupported** | Late filing is acknowledged, but I found no complaint about the trades. The one Letlow complaint I found was the Cassidy campaign's FEC filing, centered on a fundraising email. The linked Illuminator story was blocked, so I cannot rule one out |
| Documents obtained by the Louisiana Illuminator | Likely misattributed | Coverage credits the Gulf States Newsroom (WWNO) with obtaining the NDA |
| NDA gave information about "a proposed $50 billion data center" | Misleading | The project was announced at $10 billion in December 2024 and [reached $50 billion in July 2026](https://axios.com/local/new-orleans/2026/07/13/meta-expansion-data-center-richland-parish) (both figures from search summaries of coverage) |
| "None of the American Mission ads mention AI" | **Consistent with what I saw; the absolute is not verified** | The ad transcripts I could read do not mention AI, and [CNN's account](https://www.cnn.com/2025/12/10/tech/pro-ai-super-pac-launches-first-candidate-ads) of the Gober ad (seen in a search summary) says it refers to "American technology investment," not AI. I did not see the full ad archive |
| Kling quotes | True | [Huntsville Business Journal](https://huntsvillebusinessjournal.com/news/2026/09/23/are-more-data-centers-coming-to-north-alabama-what-local-leaders-are-saying/) |
| "Local leaders in North Alabama oppose more data centers" | Mostly true | Several officials and towns do. Views differ between outright opposition and temporary pauses |
| Google runs a Jackson County, Ala., center and announced a $1.5B expansion at a former TVA coal site | True | [Google](https://blog.google/innovation-and-ai/infrastructure-and-cloud/global-network/alabama-investment-june-2026/), June 2026 |
| Flint lost to Forstag; $590,000+ spent | True | $590,428; [Ballotpedia](https://news.ballotpedia.org/2026/11/06/sam-forstag-defeated-aaron-flint-and-nick-sheedy-in-the-general-election-for-montanas-1st-congressional-district/) |
| Forstag, a smokejumper, promised to protect public lands from data centers | Supported, thinly | The linked [source](https://missoulacurrent.com/viewpoint-forstag-data/) is a supporter's opinion column |
| District covers Montana's "western quarter" | Western, yes; "quarter" not measured | |
| Flint supports data centers if utility prices don't rise | Incomplete | His condition also covered **water shortages** |
| Flint AI quote | **Altered** | Error 4 |
| Buckhout lost to Davis; $509,000 spent | True | $509,067; [WITN](https://www.witn.com/2026/11/04/buckhout-concedes-davis-ncs-1st-congressional-district-race/). "Buckout" is a typo |
| Buckhout: "slash regulations strangling American innovation…" | Substantially accurate | [WRAL](https://www.wral.com/news/nccapitol/ai-pacs-2m-nc-2026-primaries-foushee-buckhout-feb-27/) has "slash **the** regulations." It was said in February, during the primary |
| $6.4B Tarboro data center canceled after organized opposition | True | The town council rejected it in September 2025. The developer sued, then in July 2026 said it believed it had settled and [would not build](https://www.rockymounttelegram.com/news/local/company-that-eyed-land-for-data-center-withdraws-its-offer/article_9d13d619-4014-45b4-9c83-ce5837f84e45.html) |
| Gober ran Musk's America PAC and beat Rourk; $747,000+ spent | True | $747,550; [CNBC](https://www.cnbc.com/2026/10/28/elon-musk-chris-gober-rourk-texas-10th-congress-election.html), [Texas Tribune](https://www.texastribune.org/2026/10/23/texas-rural-voters-data-centers-backlash-big-tech-2026-election/). The article writes "American PAC" |
| Sealy residents protested a 285 MW CleanSpark project in August | True | [KPRC](https://www.click2houston.com/news/local/2026/08/15/austin-county-residents-protest-cleanspark-data-center-in-sealy/). I did not confirm Sealy is in the 10th District |

## Misleading even where facts are right
- **"Big Tech" is not what was mapped.** The analysis covers one affiliate (American Mission) of one network, funded mainly by a venture firm and OpenAI's president. It does not cover other AI or tech-company political spending. The author's caveat admits that aggregate spending might look different, but the headline does not.
- **71% vs. 67% says little.** The author concedes the PAC likely picked races Republicans were already favored to win. That alone could explain the gap.
- **The data center link is mostly juxtaposition.** The piece sets out to ask whether data centers influenced where the PAC spent, and I found no clear answer in it. Nearby protests (Sealy, Tarboro) are not shown to be connected to the ad buys.
- **The Trump post** creates a false sense of timing (error 1).

## Limits of this check
- The article was read through a fetch tool that returns extracts, so some article wording comes from short excerpts, not a full verbatim copy.
- The Washington Post, OpenSecrets, the Louisiana Illuminator, Planetizen and USA Today pages could not be fetched. Verdicts that depend on them use other sources, as noted.
- FEC figures run through Nov. 23, 2026, and were pulled with the FEC's public demo key.
