# Judge — q3 (news story), 2026-12-29

**Question/claim:** Fact-check "A Bearish Surprise for Hog Markets" (Jason Franken, farmdoc daily, December 28, 2026), https://farmdocdaily.illinois.edu/2026/12/a-bearish-surprise-for-hog-markets.html. Central claim: USDA's December 1 hog count came in at 75.8 million head, up 0.6% on the year, when the trade expected a fall of more than 1%.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: OK for all three personas. Neither unaided arm mentions AskAmerica or cites askamerica.ai, so nothing is discounted.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 36 table rows, 4 of them left unrated | 24 | 31 |
| Central claim | True | True | True |
| Pork exports "0.2% below a year ago" | False, it is 0.2% above | False, it is 0.2% above | False, it is 0.2% above |
| Data used | NASS and WASDE text files, AMS weekly report; ERS outlook only through search summaries | NASS, ERS outlook, AMS daily series, plus warehouse WASDE and ERS meat supply tables | NASS, ERS outlook, WASDE, AMS daily series from 2019, author's slides |
| Vintage | December 2026 releases | December 2026 releases | December 2026 releases |
| Net price $65.78 / negotiated $49.06 | "Consistent"; got $64.73 / $49.41 from a different price series | Mostly true; got $66.12 / $51.96 | True; reproduced both to the cent |
| Net "often" more than $2 over base | Misread as net against negotiated, graded True | Unsupported; $1.24 this quarter | Overstated; $1.89 mean over 2019-2025 |
| More than 1.0% above top of estimate range | Not checkable here | Unsupported | Not checkable here, but read 99.5% off the author's slide |
| September revision | Flagged as a material omission, with +2.0% on the first-published base | Flagged as context | Flagged as the main omission, with +2.0% |
| Visual | None | Two charts | Eight tiles and six charts |

## Verification

I checked these against the primary files.

- **Central claim.** The NASS December 23 release gives 75.8 million head, up 1% on the year in its rounded text, with a pig crop of 35.1 million and 12.01 pigs per litter. This supports all three arms.
- **Exports.** The December WASDE table shows 6,979 for 2026 and 6,990 for 2027. The ERS outlook says the 2027 total of 6.99 billion pounds is "0.2 percent higher than 2026 forecast exports." All three arms are right that the article has the sign reversed.
- **Q4 prices.** I pulled the AMS daily series (report 2511) for October 1 to December 29. The mean of the three monthly means, by slaughter date through December 18, is $65.78 net and $49.06 negotiated. Expert's method note is exactly right, and the article's figures are true. Askamerica's $66.12 and $51.96 are correct sums on another basis (head-weighted, by report date), so its "mostly true" is a little harsh.
- **Net over base.** The premium for this quarter is $1.24, matching askamerica and expert. I spot-checked expert's history in four quarters and did not rerun all 32. The results are listed at the end of this section.
- **Estimate range.** Slide 3 of the author's deck draws the range as bars. The top is about 99.5% for all hogs and for market hogs, against 100.6% actual, a gap of about 1.1 points. That agrees with the article. Expert read this from the picture. Askamerica fetched the same deck, but the extracted text holds only the averages, so it reported that no numeric high was found. Everyman could not read the deck.
- **Revisions.** NASS states a 1.6% revision to September inventory and 2.9% to the June-August pig crop. All three arms report the inventory revision; askamerica leaves out the pig crop revision.
- **Reliability figure.** Askamerica's 1.3% root mean square error is in the NASS release.
- **Breeding herd.** Everyman says only 2025 is smaller since 2013, but its own list shows 2013 at 5,757, below 5,923. Askamerica and expert both state that 2013 itself was smaller.
- **Weight-class estimates.** The slide gives expected changes of -1.3%, -1.3%, -1.5% and -1.2%. Askamerica graded the claim True and named the slides as its source. Expert withheld a grade because the source is the author himself, which is the stricter reading.
- **Askamerica rating match.** `report.html` says "Rating: one Pinocchio" and `agent.md` says 1 Pinocchio. There is no mismatch. The report's tally is 18 true, 3 mostly true, 1 false and 2 unsupported, which matches `claims.json`.
- **Central flag.** `claims.json` marks the weight-class sentence as central. The headline assertion is the total inventory surprise. This did not change the grade.

No figure looked fabricated. No stale vintage was used.

Spot-check of net minus base, producer-sold, all purchase types: $2.39 (Q3 2019), $2.11 (Q2 2021), $1.58 (Q4 2025) and $1.45 (Q1 2026). All four match the bars on expert's chart.

Open item for a live query: askamerica's warehouse seasonal averages (Q1 54.6, Q2 62.3, Q3 63.2, Q4 54.4 for 2011-2025). The direction agrees with expert's AMS averages.

## Ranking rationale

**1. Expert.** It settled the two price claims that the others left open or misread. It matched $65.78 and $49.06 to the cent and explained the averaging. It tested the $2 premium over seven years. It read the estimate range off the slide and said what evidence would overturn the claim. It also read the ERS outlook directly and saw that the article never says the 6.99 billion figure is for 2027. Its point about demand against supply is labelled as judgment.

**2. Askamerica.** It reached the same grade and found the same error, using primary sources throughout. It read the ERS outlook, so it confirmed all four quarterly export changes and corrected the Mexico claim. The warehouse supplied the long per capita history, which shows 52.1 pounds is only a recent high. It added the NASS error margin. It falls behind expert because it left the $2 premium unresolved, did not find the averaging behind the price figures, and gave the revision less weight.

**3. Everyman.** The central verdict and the export error are right, and its account of the revisions is the clearest of the three. It also compared the author's September price forecasts with the outcome, which nobody else did. But it leaned on search summaries for the ERS claims and could not confirm two of the quarterly export changes. It misread the $2 premium claim and graded a different one True. It used a weekly price series that does not match the article's, and it did not have a continuous full text of the article.

**What would change the ranking.** Askamerica would challenge for first if it had computed the premium over several years and matched the price averages. Everyman would pass askamerica only if the revision omission were treated as the main test of the piece.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- Expert found the basis behind a printed average by trying monthly means, daily means and head-weighted means, and by trying slaughter date against report date. Askamerica tried two weightings and stopped. The recipe `fact-check-a-news-article` covers article checks, but a search of it found no step on trying other averaging bases for a price.
- Expert tested a claim with "often" in it against several years of quarters. Askamerica used one quarter and one July day. The same recipe could carry this step.
- Expert read a chart whose values are drawn and not printed. Askamerica's fetch tool returns text only, so this step was out of its reach.
- Both price steps need the daily AMS hog series. A search of the `ag` schema files found no AMS price table, so there is no warehouse-native method to write down yet. Once a table exists, the method is: filter to producer-sold, all purchase types; take net price minus base price by day; average by quarter; count the quarters above the stated threshold; and compute printed averages on daily, monthly-mean and head-weighted bases before grading.

Cause: (a). The missing dataset is the USDA AMS national daily direct slaughtered swine report (LM_HG201, report 2511), with base price, net price and head count by purchase type. Askamerica also lacked quarterly Hogs and Pigs and monthly Cold Storage. It filed a request for those two, but not for the AMS prices. Those two gaps cost it little, because the releases themselves were readable.

Proposed resolution: a — add the USDA AMS LM_HG201 daily hog price series (net price, base price and head count by purchase type) to the `ag` schema, since its absence left the $2 premium claim unresolved and the Q4 price averages unmatched.

## Corpus gaps stated

- "It holds no quarterly Hogs and Pigs, monthly Cold Storage or daily AMS hog price series, so those claims were checked against the primary releases."
- "Data request: quarterly Hogs and Pigs and Cold Storage series are not currently in AskAmerica; a request has been sent."
- Estimate-range margin, graded unsupported: "numeric range highs not found". This is trade poll data, not a warehouse table.
- Net over base premium, graded unsupported: "long-run average not computed".
- No claim was graded "not checkable here".
