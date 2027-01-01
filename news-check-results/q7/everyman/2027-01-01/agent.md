# Fact check: Steven Rattner, "The Year 2026, in 10 Charts"

Source: [Rattner's Substack](https://stevenrattner.substack.com/p/the-year-2026-in-10-charts-new-york) (a New York Times Opinion piece, posted late December 2026). Checked January 1, 2027.

## Verdict: Two Pinocchios

Most of the numbers hold up. The main problem is the wealth chart: its headline comparison is contradicted by the Federal Reserve data that was current when the piece ran. Several other figures are mislabeled, mix different measures, or were out of date.

**Limits of this check**
- I could not view the chart images, so this covers the article text only. Labels, footnotes and plotted values are unchecked.
- Web pages reached me through a summarizing fetch tool, so the article quotes and source figures are as that tool returned them.
- Some sources are secondary, and they are marked below.

## The serious problems

### 1. Top 1% vs. bottom 90%: false on current data
The piece says the top 1%'s share "moved meaningfully above the portion held by the bottom 90 percent."

Federal Reserve Distributional Financial Accounts, Q3 2026 (updated December 18):

| Group | Share of net worth |
|---|---|
| Top 1% | [29.0%](https://fred.stlouisfed.org/series/WFRBST01134) |
| Next 9% | [38.6%](https://fred.stlouisfed.org/data/WFRBSN09161.txt) |
| 50th to 90th percentile | [29.9%](https://fred.stlouisfed.org/data/WFRBSN40188.txt) |
| Bottom 50% | [2.5%](https://fred.stlouisfed.org/data/WFRBSB50215.txt) |
| **Bottom 90% (29.9 + 2.5)** | **32.4%** |

The top 1% is **3.4 points below** the bottom 90%, not above it. Q2 also shows it below (29.1% vs. 32.2%).

The likely explanation is an older release. Figures circulating from it put Q2 at [32.5% vs. 31.1%](https://en.wikipedia.org/wiki/Wealth_inequality_in_the_United_States). The December release is the first to use the 2025 household survey and revised top-end shares down ([third-party summary of the Fed data](https://raw.githubusercontent.com/datasets/us-wealth-distribution/main/README.md)). This needs a correction.

The 1989 figures (23% and 39%) are correct. The long-run concentration trend also survives: the top 1% rose from about 23% to 29%, and the bottom 90% fell from 39% to 32%.

### 2. Profits and workers' share: two different yardsticks
- **Profits:** "largest share of national income since at least 1929." My calculation for Q3 is $4,910bn / $27,743bn = **17.7%** ([profits](https://fred.stlouisfed.org/data/CPROFIT.txt), [national income](https://fred.stlouisfed.org/data/NICUR.txt)). This is consistent with a record, though I did not scan every earlier year.
- **Workers:** "just under 50 percent, their lowest since 1929." This is true of **gross domestic income**: $16,452bn / $33,254bn = **49.5%** ([pay](https://fred.stlouisfed.org/data/COE.txt), [GDI](https://fred.stlouisfed.org/data/GDI.txt)). The [1929 figure was also 49.5%](https://fred.stlouisfed.org/data/A4002E1A156NBEA.txt).
- **The catch:** as a share of **national income**, the measure used for profits, workers got about **59%**.

A reader would think profits and pay are shares of the same pie. They are not. The 1970 peak is correct (58.4% of GDI).

### 3. "Average premium ... rose 58 percent": mislabeled
The 58% is the rise in the average **net payment after tax credits**, from $113 to $178 a month, based on plan selections ([KFF](https://www.kff.org/affordable-care-act/what-we-know-so-far-about-2026-aca-marketplace-enrollment-premiums-and-deductibles/)). It is not the premium itself. The lost subsidies and the switch to cheaper plans are correctly described.

### 4. Trump Media "slump by 76 percent": out of date
The stock closed 2025 at $13.24. Market reports show it [down 83% on December 23](https://247wallst.com/investing/2026/12/23/donald-trump-disclosed-a-42-stake-in-trump-media-today-its-sliding-6-toward-2-as-djt-extends-an-83-plunge-this-year/) and [87% on December 30](https://247wallst.com/investing/2026/12/30/trump-media-stock-is-sliding-8-today-and-has-lost-87-this-year-could-djt-become-a-sub-1-stock-in-2027/). The 76% probably reflects an earlier date, and it understates the fall.

### 5. Each AI company "soaring past" Walmart: depends on the OpenAI valuation
- Walmart ended 2026 at about [$976bn](https://www.fool.com/research/largest-companies-by-market-cap/), JPMorgan at about $811–819bn.
- OpenAI is private. Its last confirmed valuation was [$852bn](https://tech-insider.org/openai-cuts-funding-target-10-billion-1-25-trillion-valuation-2026/), **below Walmart**.
- The claim holds only at the reported $1.25tn round, which was only partly closed (secondary reporting).
- SpaceX (about $2tn) and Anthropic (about $1.9–2tn) clear all three companies easily.
- The $4.9tn total matches those two plus OpenAI at $852bn. Year-end sources vary, so I can't tell which figures the author used.

## Claim by claim

### Politics
| Claim | Finding |
|---|---|
| New war; Iran war began in February and constricted oil | **True** |
| Trump's approval "historically low" | **Mostly true.** [Record lows for this presidency in several polls](https://www.spokesman.com/stories/2026/dec/16/trump-approval-rating-slides-to-record-low-in-new-/). From background knowledge, not checked today: some past presidents polled lower |
| Biggest Democratic wave since post-Watergate | **True** for Democratic waves: 45 seats. Republicans gained more in 2010 (background knowledge) |
| About 96% of counties moved toward Democrats vs. Harris | **Mostly true.** An [independent tally gets 96%](https://www.callthemap.com/results/analysis) (2,990 of 3,112), but uses each county's top race, not the House race |
| Swing of about 15 points | **True** (15.0-point state average in the same tally) |
| Largest shifts among young, suburban, Latino, independent voters | **Supported** by exit polls: [under-30s D+11 to D+47, Latinos D+5 to D+27](https://www.nbcnews.com/politics/2026-elections/exit-polls) (preliminary, via search summary); [suburban up 24 points](https://www.cfr.org/articles/2026-election-by-the-numbers) |
| Huge swing in heavily Hispanic South Texas | **True.** Starr County went from R+16 to D+56 |
| Swing exceeded most forecasters' projections | **True** on what I found, for example [241 projected House seats](https://votes.decisiondeskhq.com/forecast/2026) vs. 260 won. I did not get the Cook or Sabato final forecasts |
| 45 House seats gained; largest majority since 1991 | **True.** [260–175](https://en.wikipedia.org/wiki/2026_United_States_House_of_Representatives_elections) |
| Senate flipped with nine gains, including Texas, Mississippi, South Carolina, Kansas | **True.** [56–44, counting two independents](https://en.wikipedia.org/wiki/2026_United_States_Senate_elections) |
| Governorships in 30 states, first majority in 16 years | **True.** [Up from 24](https://en.wikipedia.org/wiki/2026_United_States_gubernatorial_elections) |
| Full control of 22 state governments | **True** per [trackers](https://www.multistate.us/resources/state-trifectas-2026-state-election-results) |
| Quote: message was "costs, corruption and chaos," per Chuck Schumer | **Accurate.** Schumer used those words in an AP interview (seen via search summary); official materials usually say "costs, chaos, corruption" |

### Economy and health
| Claim | Finding |
|---|---|
| Gas $2.78 in January, $4.50 in mid-May | **True.** [EIA weekly](https://www.eia.gov/dnav/pet/hist/LeafHandler.ashx?n=PET&s=EMM_EPMR_PTE_NUS_DPG&f=W): $2.779 (Jan. 12, the year's low), $4.49 (May 18) |
| Inflation peaked at 4.2% in May | **True.** [BLS](https://www.bls.gov/news.release/archives/cpi_06102026.htm) |
| Beef and other food rose sharply | **True for beef** (up 12.9% year on year in May) |
| Consumer sentiment hit an all-time low | **True.** [Michigan index 44.8 in May](https://finance.yahoo.com/economy/articles/u-consumer-sentiment-hits-time-145555111.html) |
| Only 19.2 million signed up for paid plans, fewest since 2023 | **Mostly true, loosely worded.** [19.2 million is February *paid* enrollment](https://www.kff.org/affordable-care-act/how-has-aca-marketplace-enrollment-changed-across-states-in-2026/); sign-ups were 23.1 million. 2023 was [15.7 million](https://cms.gov/files/document/early-2024-and-full-year-2023-effectuated-enrollment-report.pdf). KFF estimates the 2026 average nearer 17.5 million |
| Some switched to lower-quality plans, others dropped coverage | **True.** Bronze rose from 30% to 40% of selections |
| Employer family contributions up about 9% | **True.** [$7,471](https://www.kff.org/health-costs/2026-employer-health-benefits-survey/) |
| Causes of labor's decline (globalization, unions, tax cuts and so on) | **Analysis**, not a checkable fact |
| Rising stocks drove concentration; wealthy own more than half of stocks | **Ownership true** ([top 1% alone: 46.8%](https://fred.stlouisfed.org/data/WFRBST01122.txt), so the top 10% clearly exceeds half). The causal point is plausible; I did not test it |
| Less affluent mostly hold homes, which rose more slowly than stocks | **Not verified** |

### Trump family finances
| Claim | Finding |
|---|---|
| $Trump and $Melania collapsed | **True in direction.** [Trump-linked crypto fell 75–95%](https://www.briefs.co/news/trump-family-crypto-holdings-lose-nearly-4-billion-year/); I found no December Melania price |
| WLFI tokens are "not a currency," as useful as a pet rock | **Opinion** |
| Bad Bitcoin bet helped sink Trump Media | **Plausible**, not separately tested |
| Investors lost an estimated $5.6 billion | **Matches [CNBC's estimate](https://cryptonews.net/news/finance/33908268/)** (via a republisher). These are **paper** losses, which "cost" does not make clear |
| Net worth $6.1bn, down from $6.8bn | **Matches the [Bloomberg index](https://www.billionaires.africa/2026/12/10/president-donald-trumps-family-fortune-falls-to-6-1-billion-lowest-this-year/)** as of Dec. 8 (secondary). The $6.8bn is a January 2026 estimate |
| Roughly doubled since late 2023 | **True.** [About $3.1bn in November 2023](https://finance.yahoo.com/news/bloomberg-says-properties-helped-trump-180303078.html) |

### AI
| Claim | Finding |
|---|---|
| AI concern crosses party lines | **Broadly true**, though [Pew finds Democrats more worried about jobs](https://www.pewresearch.org/short-reads/2026/09/16/democrats-are-now-more-worried-than-republicans-about-ai-and-its-impact-on-jobs/) |
| Data centers the only project more opposed than welcomed | **Not verified.** I could not identify the poll behind the chart. Other polls do show data centers [least favored](https://itif.org/publications/2026/08/26/data-centers-are-americans-least-favored-form-of-development/) |
| Polled worse than power plants | **Supported** by [Gallup: 71% vs. 53% (nuclear)](https://the-decoder.com/americans-would-rather-live-next-to-a-nuclear-plant-than-an-ai-data-center-gallup-poll-finds/) |
| Voters evenly split in August 2025 | **True** in [Heatmap's polling](https://heatmap.news/politics/americans-oppose-data-centers-poll) (about 43% vs. 42%) |
| Productivity in AI-exposed sectors up 6.8% (from 3.6%); rest 0.3% (from 1.9%) | **Not verified.** The [Dallas Fed article](https://www.dallasfed.org/research/economics/2026/0707) identifies the three sectors but reports **3.7% vs. 1.7%** a year since early 2024. That is a different period, so it neither confirms nor refutes the claim. The piece credits the Fed with picking the sectors, not with these numbers |
| AI has the most productivity potential since the internet; evidence mostly anecdotal | **Opinion** |
| Anthropic run rate $81bn at end of October | **True**, per [reporting on its SEC filing](https://247wallst.com/investing/2026/11/11/anthropic-says-its-revenue-run-rate-jumped-to-an-81-billion-run-rate/). Actual revenue for the first nine months was $33.2bn |
| Exceeded most investors' expectations; fastest scaling in the author's 40-year career | **Opinion or personal experience** |
| Three firms worth about $120bn in late 2021 | **Not verified.** I found no 2021 sources. It is plausible from background knowledge (SpaceX was about $100bn) |

Also not checked: the general framing about housing, saving and health costs, the characterization of Trump's aims, and the author and researcher credits.

## Misleading even where the facts are right
- **The price story stops at the spring peak.** The May figures are accurate, but by publication gas was about [$3.32](https://unitedstatestribune.com/business/regular-gasoline-averages-3-318-a-gallon-eia-says-diesel-falls/), inflation [3.7%](https://opb.org/article/2026/12/10/inflation-november) (November), and sentiment had recovered to [56.4](https://www.advisorperspectives.com/dshort/updates/2026/12/18/consumer-sentiment-university-michigan-december-2026-final-report). The piece's wording ("peaked," "mid-May") is not false, but a year-end review should say prices eased. Inflation was still high.
- **Paid premiums are presented as premiums** (item 3).
- **Two income measures sit side by side** as if they were one (item 2).

## Suggested corrections
1. Redo the wealth chart with the December 18 Fed data, and drop "meaningfully above."
2. Say workers' share is of gross domestic income.
3. Say "average premium payment after subsidies."
4. Update the Trump Media decline and give its date.
5. State which OpenAI valuation is used.
