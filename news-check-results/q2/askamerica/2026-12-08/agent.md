**The Fortune article's claims about Jensen Huang's Nvidia shareholdings, SEC filings and Senate testimony are biased and mostly accurate.**

**Rating: 1 Pinocchio.** The regrouping of claims did not change the rating.

Article: Fortune, Dec. 2, 2026, "Jensen Huang holds $52.5 million less in Nvidia stock than he did in September. His filings don't explain why."

**Change in this version:** the three claims about Huang's own Senate testimony are now graded as subject claims with Huang as speaker. They were previously grouped as fidelity claims. Verdicts are unchanged. Because the session restarted, I re-fetched the article, the SEC forms and the testimony, and re-ran the warehouse query before resubmitting.

**What checks out**
- Direct shares: the Sept. 18 Form 4 shows 70,100,666. The Dec. 2 Form 3 shows 69,754,918. The difference is 345,748, matching the article. The warehouse table sec.insider_transactions confirms the Form 4 row.
- Withholding: 45,728 shares at $212.17 (Form 4, code F, tax on RSU vesting). Correct.
- Value: 345,748 x $151.72 = $52.46M. The Dec. 2 close comes from one secondary news site, because the warehouse holds no NVDA prices.
- Total stake: the Form 3 lines sum to 811,175,412 shares, worth $123.07B. The September total of 811,521,160 shares at $212.17 is $172.18B. Both match Fortune.
- Price drop: 28.5%, and Fortune says "about 28%". The share-count change explains about $52M of the roughly $49B decline, so "most of the decline comes from share price" holds.
- Holdings structure: three trusts and six LLCs, with identical share counts in September and December.
- Form 144 dated Oct. 29, 2025: the date is correct. I did not confirm it is the most recent.
- Testimony quotes: the "Fleet Intelligence" quote, the "never provided sensitive or confidential information" quote and the chief security officer pledge all match the Senate prepared statement. The hearing was set for Thursday Dec. 3.
- The Tuesday session with the House committees and Teter's Wednesday interview are confirmed by the House Foreign Affairs release and Fortune's companion article.

**Weaknesses and misleading framing**
1. The Form 3 is an initial statement. Its "Date of Event Requiring Statement" is 11/22/2026, one day before the board reinstated Huang on Nov. 23. The piece mentions his resignation and return but never ties them to the filing gap. A new Form 3 after leaving and returning as an officer, and no Form 4 for any trades while he was out of office, would explain why "his filings don't say". This is my inference, not a confirmed explanation. Fortune alleges no wrongdoing, but the headline implies an unexplained loss.
2. The missing shares are 0.04% of his holdings and about 0.1% of the roughly $49B decline in his stake.
3. The Form 3 remarks correct earlier Forms 4 that misidentified who owns the LLCs. "Did not change" is true for share counts only.
4. Some details attributed to the testimony are not in it. The testimony says he was "unfaithful" and is "deeply sorry". It does not name Alice Huang as one of the affairs, call her "former", or mention an apology to employees.
5. The 11-hour length is Fortune's own figure. The committee release does not confirm it.
6. The resignation and reinstatement is single-sourced on my side, to a weak Network World timeline page.

**Limits of this check**
- The warehouse does not hold the Dec. 2 Form 3 or any NVDA prices, so I read the Form 3 from EDGAR. The $151.72 close rests on one news site.
- The query tool flagged shares_transacted, price_per_share and shares_owned_after as out of domain. I checked each value against the Form 4 and they match, so I treat the flag as a false alarm.
- "No other ownership reports" was checked only against the warehouse, not the EDGAR filing index.

Report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q2/askamerica/2026-12-08/report.html

Sources: [SEC Form 3](https://www.sec.gov/Archives/edgar/data/1197649/000119764926000015/xslF345X06/wk-form3_1796262602.xml), [SEC Form 4](https://www.sec.gov/Archives/edgar/data/1045810/000119764926000012/xslF345X06/wk-form4_1789765856.xml), [SEC Form 144](https://www.sec.gov/Archives/edgar/data/1197649/000192109425001301/xsl144X01/primary_doc.xml), [Huang testimony](https://www.banking.senate.gov/imo/media/doc/huang_testimony_12-3-26.pdf), [Senate Banking hearing page](https://www.banking.senate.gov/hearings/protecting-americas-ai-advantage-oversight-of-us-export-controls), [House Foreign Affairs release](https://foreignaffairs.house.gov/news/press-releases/top-five-takeaways-from-jensen-huang-s-transcribed-interview-with-the-house-foreign-affairs-committee), [Fortune companion article](https://fortune.com/2026/12/02/government-warn-nvidia-jensen-huang-hearings-testimony-congress/), [Network World timeline](https://www.networkworld.com/article/3562856/__trashed-11.html), [heygotrade NVDA Dec 2](https://www.heygotrade.com/en/news/nvidia-nvda-stock-news-december-3-2026/)