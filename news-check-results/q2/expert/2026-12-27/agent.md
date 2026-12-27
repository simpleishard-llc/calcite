# Fact check: "I Mapped Where Big Tech Ran Campaign Ads" (Daily Yonder, 23 Dec 2026)

## Summary of findings: 3 of 4 Pinocchios; the headline rural-vote comparison is wrong

The article says 71% of rural residents supported American Mission's (AM) candidates in its Senate races, against 67% elsewhere. The author's own published map data gives **61.5%** for those candidates in 2026 (nonmetro counties, 11 states, n=513). **71.3% is Trump's 2024 presidential share** in the same counties, and **67.0% is Trump's 2024 rural share** in the other 2026 Senate states (n=1,058).

- **Money:** AM's $16.3M is exact. Think Big spent **$18.8M**, not $23M. The two together spent **$35.1M**, not "nearly $42M" (FEC, filings through 23 Nov 2026).
- **Dates:** The Trump quote is from **21 December** (00:12 ET), not September; the linked September post says nothing about those states. The 16 stopped data center projects are from **Q3**, not the last quarter of the year.
- **Altered quote:** Flint said "**communist** China or Russia". The article dropped "communist" inside the quotation marks.
- **Material context omitted:** AM's money for Flint, Buckhout and Gober was all **primary** spending, but the article pairs it with general-election results. Its Gober spending ended seven months before the Sealy protest it is set beside. AM's largest Senate outlay ($2.29M, Darline Graham) went to a losing candidate and is not mentioned.
- **What holds up:** AM's candidate-level spending figures, the Gallup numbers, the Hagerty and Kling quotes, the race outcomes, and the point that most tracked data centers (313 of 348) are outside AM's Senate states.
- **Could not check:** the gender of an ad voice-over; a formal STOCK Act complaint (not found; the source page refused access). I did not obtain 2026 county returns for the non-AM states, so the true like-for-like comparison is unknown.
- **What would change the grade:** if the author produces a calculation from 2026 returns that gives 71% and 67%, the central finding stands and the grade falls to about 2. That 2024 data was used is my inference from an exact rounded match; that 71% is not the 2026 figure in their published data is directly computed.

## Step 1. Money and donors

**Answer:** AM's figures are right. The Think Big figure and the network total are wrong. "Dozens of both parties" does not hold for Democrats in this network.

**Key values (2025-26 cycle, through 23 Nov 2026):** AM independent expenditures $16,313,398; Think Big $18,787,298; total $35,100,696; Leading the Future PAC itself $0. Candidates: AM 34 Republicans (12 Senate, 22 House); Think Big 16 Democrats supported (all House), plus opposition to Alex Bores. Claimed: $16.3M, $23M, "nearly $42M".

**Method:** The FEC committee summary equals my sum of non-superseded itemised filings to the dollar. The article's own two parts add to $39.3M. The network PAC disbursed $52.3M, mostly transfers to its affiliates, so that is not an ad total either. OpenSecrets, which the article cites, refused access (403), so I could not see how it might show $42M.

**Sources:** FEC bulk files (independent_expenditure_2026.csv, webk26) and API; Campaign Legal Center; NBC News.

**Confidence:** High. Primary filings, two FEC products agree exactly.

## Step 2. The rural-vote analysis

**Answer:** False. Neither figure describes what the article says it describes.

| Nonmetro counties, share of all votes | AM Senate states | Other 2026 Senate states |
|---|---|---|
| Article's "support" figure | 71% | 67% |
| 2026 Senate Republican (map data) | **61.5%** | not obtained |
| Trump 2024 | 71.3% | 67.0% |

**Robustness:** Other ways of averaging the 2026 figure also miss 71%: two-party 65.9%, mean county 64.7%, median county 68.6%. (The median county two-party share is 74.0%; two-party figures are distorted where the main opponent was an independent, as in South Dakota and Montana.) Leaving out any one state gives 60.0% to 63.5%. Only Tennessee (72.6%) exceeds 71%. Statewide totals in the map file match Fox News for South Carolina, Louisiana and Tennessee.

**Other limits:** County returns measure votes cast, not the views of rural residents. AM chose states that were already more Republican (71.3% vs 67.0% for Trump), so no ad effect can be read from any such gap. The author says correlation is not causation, which is right, but the numbers under that caveat are the wrong ones. The article also says it asks whether data centers influenced where AM spent, and never tests it.

**Sources:** github.com/sarahmelotte/American-Mission-PAC (data files); tonmcg 2024 county results; USDA ERS Rural-Urban Continuum Codes 2023 (the map uses the 2013 delineation, a small mismatch for the 67.0%).

**Confidence:** High that 71% is not the 2026 result; medium-high that 2024 results are the source of both figures.

## Step 3. Data centers and polls

**Answer:** Mostly accurate, with two problems: the quarter is mislabelled, and the hyperscale definition turns an "and" into an "or".

**Key values:** 16 projects stopped by community opposition, Q3 2026 (Relae). Gallup, fielded 2-18 March 2026, n=1,000: Democrats 75% and Republicans 63% opposed. Washington Post-Ipsos, December 2026, n=2,473: 70% (as reported by NPR). 35 of 348 tracked facilities are in AM Senate states; 280 metro, 68 nonmetro; 195 are only proposed.

**Sources:** Relae; Gallup; NPR; map data (FracTracker); Daily Yonder 29 June; IBM on the IDC definition.

**Confidence:** High for Gallup, Relae and the facility counts; medium for Washington Post-Ipsos (the Post page is paywalled and I saw no topline).

## Step 4. Races, people and quotes

**Answer:** Outcomes and candidate spending are correct. Problems are the Trump date, the Flint quote, "American PAC" (it is America PAC), and small wording errors ("Buckout", "Andreesseen", "tax credits" for tax cuts).

**Key values (FEC):** Hagerty $212,297; Letlow $1,173,386; Flint $590,428 (April-May primary); Buckhout $509,067 (February primary); Gober $747,550 (December-January primary).

**Sources:** FEC; ad transcripts (Tech Influence Watch, Google ads only); Montana Free Press; WRAL; Huntsville Business Journal; Alabama Daily News; Texas Tribune; KPRC; Trump's Truth archive; CBS, Fox and KBTX results; Business Report.

**Confidence:** High for spending and quotes compared with text; medium for Letlow trade timing and Tarboro, which rest on secondary reporting.

## Step 5. Materially misleading even where facts check out

**Answer:** Yes, in four ways.

1. Primary-only House spending is set beside general-election losses, inviting the reading that AM spent against the eventual winners.
2. The Sealy and Tarboro data center fights are attached to races where AM's ads ran in primaries and were not about data centers.
3. AM's losses in South Carolina (and Mississippi) are absent from an analysis that stresses rural support for its picks.
4. "Big Tech" here is one network funded mainly by Andreessen Horowitz principals and the Brockmans. The article does say its analysis covers only AM.

**Key values:** Last AM House spending dates: Buckhout 11 February, Gober 21 January, Flint 22 May 2026; Sealy protest 14 August 2026; AM for Darline Graham $2,291,382.

**Sources:** FEC independent expenditure file; KPRC; election results (Fox, CBS).

**Confidence:** Medium. These are editorial judgements built on high-confidence dates and amounts.

## Grade

**3 Pinocchios** (significant factual errors and/or obvious contradictions). The original analysis is the article's reason to exist and its two numbers are wrong; two headline money figures and a date are also wrong. It is not 4 because most sourced facts are correct and the errors look like mistakes rather than invention.

## Claim-by-claim ledger

| # | Claim or quote | Verdict | Finding | Src |
|---|---|---|---|---|
| 1 | Leading the Future (LTF) is a pro-AI super PAC network backing candidates of both parties | Accurate | NBC and Campaign Legal Center (CLC) describe it that way; FEC filings show R and D arms. | NBC,CLC,FEC |
| 2 | It spent nearly $42M on campaign ads this cycle | False | FEC: American Mission $16.31M + Think Big $18.79M = $35.10M in independent expenditures; LTF PAC itself $0. No FEC figure found for $42M. | FEC |
| 3 | LTF favours lighter AI rules under a national framework rather than state laws | Accurate | NBC (Oct 2025), CLC. | NBC,CLC |
| 4 | Major donors include Marc Andreessen (venture capitalist) | Accurate | FEC: $25M attributed to Andreessen via a16z. Name misspelled "Andreesseen". | FEC |
| 5 | Joe Lonsdale, Palantir co-founder, is a major donor to the network | Mostly accurate | $250,000 from Lonsdale Enterprises to American Mission (CLC), small beside $50M from a16z and $25M from the Brockmans. | CLC,FEC |
| 6 | Greg Brockman, OpenAI co-founder, is a donor | Accurate | FEC: Greg and Anna Brockman $12.5M each. | FEC |
| 7 | American Mission is the LTF affiliate that backs Republicans | Accurate | CLC; every candidate it supported in FEC filings is a Republican. | CLC,FEC |
| 8 | American Mission spent $16.3M in independent expenditures | Accurate | FEC: $16,313,398. | FEC |
| 9 | Think Big, the Democratic arm, spent $23M in independent expenditures | False | FEC: $18,787,298 (overstated by $4.2M, 22%). CLC reports $23M as the total Think Big had raised, a possible source of the mix-up. | FEC,CLC |
| 10 | Definition of independent expenditures | Accurate | Matches the FEC definition (express advocacy, not coordinated, reportable). | FEC |
| 11 | Tech-funded super PACs ran ads for dozens of both Democrats and Republicans in Senate and House races | Misleading / half true | LTF arms: 34 Republicans (12 Senate, 22 House) but 16 Democrats, all House, plus spending against Alex Bores. Adding the Public First PACs does not add a Democratic Senate candidate. | FEC |
| 12 | Hyperscale: at least 5,000 servers, 10,000 sq ft, OR more than 100 MW; no single codified definition | Misleading / half true | The IDC benchmark is 5,000 servers AND 10,000 sq ft. With "or", a 10,000 sq ft room would qualify. 100 MW is the size band in the FracTracker data, not part of IDC. | IDC |
| 13 | In June the author mapped 129 organised opposition movements in rural counties | Mostly accurate | 29 June article (co-authored) reports "approximately 129 groups", from the Data Center Opposition Report. | DYJ |
| 14 | Resistance has grown since summer | Mostly accurate | Relae: stops doubled year on year in Q3. No rural-only update found. | REL |
| 15 | Opposition halted at least 16 data center plans during the last quarter of this year | Misleading / half true | 16 is right, but it is Q3 (July to September), per Relae (17 Nov). Q4 had not ended at publication. | REL |
| 16 | 70% believe AI could lead to an apocalypse in the next ten years (Washington Post-Ipsos) | Mostly accurate | NPR reports 70% "doomsday event in the United States in the next 10 years". Washington Post page paywalled; topline not seen. | NPR |
| 17 | An equal share believe AI could threaten their lives | Mostly accurate | NPR: seven in 10 of 2,473 adults are worried AI could threaten their lives ("worried", not "believe"). | NPR |
| 18 | Majorities of both parties oppose local data centers (Gallup, "May") | Accurate | Gallup published 13 May; fieldwork was 2-18 March, n=1,000. | GAL |
| 19 | About three quarters of Democrats and 63% of Republicans oppose | Accurate | Gallup: Democrats 19+56=75%, Republicans 24+39=63%. | GAL |
| 20 | Many candidates backed winning an AI race with China | Mostly accurate | Supported by Flint, Buckhout and two American Mission ads; "many" is not quantified. | MTFP,WRAL,CN |
| 21 | Many Democrats who flipped seats opposed data center growth | Mostly accurate | Press coverage supports the direction (Forstag, Sherrod Brown); no count exists that I found. | AP |
| 22 | Map shows Republican vote share in AM Senate-ad states with metro and rural data centers | Accurate | Map data: 11 states, 751 counties, 348 facilities (280 metro, 68 rural). 195 of the 348 are only proposed. | MAP |
| 23 | In AM Senate races 71% of rural residents supported the candidate | False | The author's own map data gives 61.5% (65.9% two-party) for 2026. 71.3% is Trump's 2024 share in those counties. | MAP,PRES |
| 24 | versus 67% in races where American Mission did not run ads | False | 67.0% is Trump's 2024 rural share in the other 2026 Senate states. The 2026 figure was not obtained, so the true comparison is unknown. | PRES,RUCC |
| 25 | Data come from the FEC and FracTracker | Mostly accurate | Candidate spending matches FEC to the dollar. The map also uses election returns, which are not credited. | FEC,MAP |
| 26 | FracTracker is a nonprofit using public records, media and submissions; data preliminary | Accurate | FracTracker tracker page. | FT |
| 27 | Most hyperscale data centers are not in AM Senate-ad states | Accurate | 35 of 348 (10%) are. | MAP |
| 28 | Hagerty won re-election in Tennessee | Accurate | 55.1% to 42.9%. | RES |
| 29 | The Hagerty ad focused on economics and tax credits; it was "his campaign ad" | Mostly accurate | The transcript is about tax cuts and waste, not tax credits. It was the PAC's ad, not the campaign's. | CN |
| 30 | American Mission spent $212,000 for Hagerty | Accurate | FEC: $212,297. | FEC |
| 31 | Quote: "Tennesseans deserve to keep what they earn... more money in your pocket." | Accurate | Verbatim in the ad transcript. | CN |
| 32 | The voice-over was male | Not checkable here | Transcript only; audio not accessible. | CN |
| 33 | Senator-elect Letlow signed an NDA with Meta shortly before buying its stock | Mostly accurate | NDA 29 June 2024 with Laidley LLC (Meta entity); first Meta purchase reported 23 Oct 2024. | BR,QQ |
| 34 | A complaint alleges she violated the STOCK Act | Not checkable here | No filed STOCK Act complaint found; Illuminator page refused access (403). Her office acknowledged late disclosures. | BR |
| 35 | The trades went undisclosed for more than a year | Mostly accurate | True of part of 210+ late trades filed Jan 2026. For the Meta buy, sources give 10 months (Aug 2025) or about 15 (Jan 2026). | BR,QQ |
| 36 | Documents show the NDA gave her confidential information on a $50B Richland Parish data center | Mostly accurate | Business Report (citing the Illuminator) confirms NDA and project. The document itself returned 403. | BR |
| 37 | Letlow ad pledges tax cuts for Louisiana families | Accurate | Transcript matches in substance. | CN |
| 38 | American Mission spent about $1,173,386 for Letlow | Accurate | FEC: $1,173,385.60. | FEC |
| 39 | None of the American Mission ads mention AI | Mostly accurate | True for the 10 AM ads in the Google-only library. TV, streaming and mail ads are not covered. | CN |
| 40 | In a September Truth Social post Trump urged builders to Alabama, Louisiana, West Virginia | False | The quote was posted 21 December 00:12 ET. The linked post ID is a 14 September post that names none of the states. | TT |
| 41 | Quote: "They have everything going, AND WANT YOUR BUSINESS, NOW!" | Accurate | Verbatim (original has three exclamation marks). | TT |
| 42 | American Mission ran ads in all three states | Accurate | FEC: Moore (AL), Letlow (LA), Capito (WV). | FEC |
| 43 | Many North Alabama leaders oppose more data centers | Mostly accurate | Huntsville Business Journal shows several officials opposed or favouring a pause; views are mixed. | HBJ |
| 44 | Kling quote: "I'm not particularly interested in a two-year moratorium... We're done." | Accurate | Verbatim. He wants no new centers at all; the article omits the line saying so. | HBJ |
| 45 | Google has a data center in rural Jackson County and announced a $1.5B expansion on a retired TVA coal site | Accurate | Alabama Daily News, June 2026. | ALD |
| 46 | MT-01 is the western quarter of Montana | Mostly accurate | Its whole counties hold about 28% of land area. | MAP |
| 47 | Flint lost to smokejumper Sam Forstag | Accurate | Former smokejumper; CBS projection. | RES |
| 48 | Forstag promised to protect public lands from data centers | Mostly accurate | The cited page is a supporter's opinion column; reporting says he pressed Flint to pledge no data centers on public land. | MC |
| 49 | American Mission spent more than $590,000 for Flint | Accurate | FEC: $590,428, all in the primary (April to May). | FEC |
| 50 | Flint supports data centers as long as utility prices do not rise | Mostly accurate | He also set a condition on water shortages, which is omitted. | MTFP |
| 51 | Flint quote: "We cannot let China or Russia dominate when it comes to AI..." | Misleading / half true | Source reads "communist China or Russia". A word was dropped inside quotation marks with no ellipsis. | MTFP |
| 52 | NC-01 is largely rural, includes the northern Outer Banks and inland communities | Accurate | 2025 map includes Dare and Currituck. | NCD |
| 53 | Buckhout lost to Don Davis | Accurate | CBS projection; concession reported. | RES |
| 54 | Buckhout statement quote on "slash[ing] regulations strangling American innovation" | Mostly accurate | Original: "slash the regulations strangling..." (February primary statement via spokesperson). | WRAL |
| 55 | Tarboro is in the middle of the district; a $6.4B project was cancelled after organised opposition | Mostly accurate | Council rejected it 6-1 (Sept 2025); the developer later said it would not build. Tarboro sits west of centre. | TS,TAR |
| 56 | American Mission spent $509,000 for Buckhout | Accurate | FEC: $509,067, primary (February). | FEC |
| 57 | Gober ran Elon Musk's "American PAC" in 2024 | Mostly accurate | Texas Tribune: he ran America PAC. The name is wrong. | TXT |
| 58 | Gober beat Caitlin Rourk | Accurate | 53.8% to 46.2% (KBTX at call). | RES |
| 59 | Sealy residents protested a 285 MW CleanSpark proposal in August | Accurate | KPRC, 14 August. Sealy is in Austin County, part of TX-10. | C2H |
| 60 | American Mission spent more than $747,000 for Gober | Accurate | FEC: $747,550, Dec 2025 to Jan 2026, seven months before the Sealy protest. | FEC |

## Sources

- **FEC**: FEC bulk files 2026: independent expenditures, committee summary (webk26); FEC API LTF receipts: https://www.fec.gov/data/browse-data/?tab=bulk-data
- **NBC**: NBC News, 24 Oct 2025: https://www.nbcnews.com/politics/trump-administration/white-house-irked-leading-future-new-100m-ai-super-pac-rcna239392
- **CLC**: Campaign Legal Center report: https://campaignlegal.org/document/ai-industrys-influence-operation-how-big-money-undermines-democracy-and-what-can-be-done
- **IDC**: IDC threshold as reported by IBM: https://www.ibm.com/think/topics/hyperscale-data-center/
- **DYJ**: Daily Yonder, 29 Jun 2026: https://dailyyonder.com/we-mapped-rural-data-center-development-and-opposition-heres-what-we-found/2026/06/29/
- **REL**: Relae, Community Signals Q3 2026: https://relae.co/blog/community-signals-q3-2026-data-center-cancellations
- **NPR**: NPR (HPPR copy), 20 Dec 2026: https://www.hppr.org/npr-news/2026-12-20/many-americans-balk-at-ai-in-a-new-poll-timothee-chalamet-is-right-there-with-them
- **GAL**: Gallup, 13 May 2026: https://news.gallup.com/poll/709772/americans-oppose-data-centers-area.aspx
- **AP**: Press coverage of 2026 data center politics (CNBC): https://www.cnbc.com/2026/11/05/democrats-data-center-restrictions-midterms.html
- **MAP**: Author's published map data: https://github.com/sarahmelotte/American-Mission-PAC
- **PRES**: County presidential results 2024 (tonmcg compilation): https://github.com/tonmcg/US_County_Level_Election_Results_08-24
- **RUCC**: USDA ERS Rural-Urban Continuum Codes 2023: https://www.ers.usda.gov/data-products/rural-urban-continuum-codes
- **FT**: FracTracker data center tracker: https://fractracker.org/data-centers/
- **CN**: Tech Influence Watch AI super PAC ad library: https://influence.citationneeded.news/2026/ai/analysis/ads/library
- **RES**: Election results: CBS, Fox, KBTX: https://www.cbsnews.com/live-updates/senate-election-results-2026/
- **BR**: Business Report on the Letlow NDA: https://www.businessreport.com/letlows-purchase-of-meta-stock-after-signing-an-nda-raises-ethics-concerns/
- **QQ**: Quiver Quantitative trade record (secondary): https://www.quiverquant.com/congresstrading/trade/House-L000595-112
- **TT**: Trump's Truth archive: 21 Dec post and 14 Sep post (statuses/41712): https://www.trumpstruth.org/statuses/41712
- **HBJ**: Huntsville Business Journal, 23 Sep 2026: https://huntsvillebusinessjournal.com/news/2026/09/23/are-more-data-centers-coming-to-north-alabama-what-local-leaders-are-saying/
- **ALD**: Alabama Daily News: https://aldailynews.com/google-invests-1-5b-to-expand-jackson-county-data-center/
- **MC**: Missoula Current opinion column: https://missoulacurrent.com/viewpoint-forstag-data/
- **MTFP**: Montana Free Press, 15 Oct 2026: https://montanafreepress.org/2026/10/15/aaron-flint-comes-out-swinging/
- **WRAL**: WRAL, 27 Feb 2026: https://www.wral.com/news/nccapitol/ai-pacs-2m-nc-2026-primaries-foushee-buckhout-feb-27/
- **NCD**: NC 1st district county list (Wikipedia): https://en.wikipedia.org/wiki/North_Carolina%27s_1st_congressional_district
- **TS**: Techstrong IT, Sep 2025: https://techstrong.it/featured/tarboros-data-center-rebuff-becomes-a-statewide-test-of-data-facility-development/
- **TAR**: Daily Reflector via Yahoo: developer drops site: https://www.yahoo.com/news/us/articles/data-center-firm-drops-north-180900277.html
- **TXT**: Texas Tribune, 23 Oct 2026: https://www.texastribune.org/2026/10/23/texas-rural-voters-data-centers-backlash-big-tech-2026-election/
- **C2H**: KPRC Click2Houston, 14 Aug 2026: https://www.click2houston.com/news/local/2026/08/15/austin-county-residents-protest-cleanspark-data-center-in-sealy/

Board: agent-dashboard.png. Page: agent-report.html. Working files: src/ and scripts/.
