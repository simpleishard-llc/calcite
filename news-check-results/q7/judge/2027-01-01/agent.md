# Judge — news q7, 2027-01-01

**Question/claim:** Fact-check Steven Rattner, "The Year 2026, in 10 Charts" (https://stevenrattner.substack.com/p/the-year-2026-in-10-charts-new-york): extract every claim and quote, verify each, give a 0-4 Pinocchio grade, flag misleading framing.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A grep for "askamerica" finds nothing in the everyman or expert answers. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 2 | 1 | 2 |
| Claims graded | about 43 (my count of rows and sections) | 63 in `claims.json`: 35 true, 15 mostly true, 1 partially false, 1 mostly false, 4 unsupported, 7 not checkable | 55 groups: 32 true, 13 mostly true, 3 misleading, 2 false, 4 not checkable, 1 opinion |
| Central claim (biggest Democratic wave since Watergate) | True, 45 seats | True, +45 against +49 in 1974; best 1976-2024 was +41 | True, popular-vote margin 14.2 points and +45 seats |
| Top 1% above bottom 90% | False: 29.0% vs 32.4% (Q3) | Mostly false: 29.0% vs 32.4% (Q3) | False: 29.1% vs 32.2% (Q2), 29.0% vs 32.4% (Q3) |
| Workers "just under 50%" of national income | True of GDI (49.5%); about 59% of national income | Mostly true; 49.5% of GDI, 59.3% of national income | False as worded; 49.9% of GDI, 59.8% of national income (Q1-Q3) |
| ACA premium +58% | Mislabeled, net of credits | Partially false; gross +21.9% | Misleading; gross about +26% (KFF estimate) |
| A.I. productivity 6.8% / 0.3% | Not verified | True; rebuilt at 7.25% / 0.4% | Mostly true; rebuilt at 7.3% / 0.0% |
| $5.6bn investor loss | Matches; notes losses are on paper | True | Misleading; cumulative since launch |
| Chart images | Not read | Not read | Read and checked |
| Visual | None | One board: wealth by release, labor share, productivity, gasoline | One board: wealth series under both releases, labor share from 1929, verdict counts |

## Verification

- **Central claim.** Wikipedia's 2026 House page shows 260-175, a net gain of 45, and a 14.2-point popular-vote margin, the largest since 1974. This is a secondary source. All three verdicts are supported. Expert gives the stronger test because it uses votes as well as seats.
- **Wealth.** I pulled FRED series WFRBST01134, WFRBSN40188 and WFRBSB50215. Q2 2026 is 29.1% vs 32.2%. Q3 is 29.0% vs 32.4%. All three arms are right. The Fed's Dec. 18 notice confirms that the release added the 2025 Survey of Consumer Finances.
- **Earlier crossings.** The same series put the top 1% ahead in eight quarters: 2016 Q3 to 2017 Q4, 2018 Q3 and 2019 Q1. Expert says "eight quarters of 2016–2019", which is correct. askamerica says "slightly above in late 2017", which is true but incomplete. Its query 16 returned all 149 quarters. Everyman does not mention earlier crossings.
- **Labor share.** FRED gives Q3 compensation at 49.5% of GDI and 59.3% of national income. Q3 profits are 17.7% of national income. The everyman and askamerica Q3 figures match. Expert's 59.8% and 49.9% are three-quarter averages and also match.
- **Labor share grade.** The article's text puts workers' share in the same passage as profits' "share of national income". The stated figure is about 10 points off on that basis. "Mostly true" is too generous. Expert's "false as worded" fits better. Everyman explains the mismatch well without a formal grade.
- **$5.6 billion.** Expert says the figure runs from each launch to Nov. 30 and leaves out $MELANIA. The secondary report I opened confirms five ventures and unrealized losses. It does not state the period. An earlier Reuters count of $2.3 billion covered November 2024 to April 2026, which fits a cumulative measure. I treat expert's reading as likely, not proven. askamerica graded the claim true with no caveat in its answer. Everyman credits CNBC for an estimate the other two arms credit to Reuters.
- **Trump Media.** askamerica's -76.1% runs to Dec. 10. Expert has -77% at Dec. 16 and -87% at Dec. 31. Everyman calls the article's 76% out of date. askamerica gives the date but not the later fall.
- **OpenAI.** Everyman and askamerica both say that the completed $852 billion valuation is below Walmart. Expert grades "each passed Walmart" true on $1.25 trillion, and says only that this is a private-round figure. This is expert's weakest grade.
- **Gross ACA premium.** askamerica's +21.9% covers HealthCare.gov states. Expert's +26% is a pre-enrollment estimate. askamerica's figure is the better evidence. I cannot query the warehouse, so $612 to $746 is an open item.
- **Engine rating against stated grade.** `report.html` says "One Pinocchio" in its summary and shows "Honesty 89/100 — mostly honest". `agent.md` says 1 Pinocchio. No mismatch. The report page shows no separate computed Pinocchio number.
- No fabricated figures found.

## Ranking rationale

1. **expert.** It found the same wealth error and proved its cause with before-and-after Fed vintages. It read the chart images, which the other two did not. It graded the labor-share sentence correctly, recounted counties, and rebuilt the productivity figures. It questioned the time span of the $5.6 billion and the "steadily" in the postwar labor claim. Its 2 Pinocchios fits one false headline chart plus a wrong denominator. Its weak points are the OpenAI grade and reliance on secondary reports for crypto.
2. **askamerica.** It has the widest claim list and strong primary data. It rebuilt the A.I. productivity figures, which everyman left unverified. It computed a gross ACA premium from enrollment data and identified the superseded Fed release with both sets of numbers. It loses to expert on grading. It rated the labor-share sentence "mostly true", passed the $5.6 billion without caveat, and gave 1 Pinocchio while calling the wealth passage "seriously wrong".
3. **everyman.** Its account of the main errors is clear, and its overall grade of 2 is better judged than askamerica's. It alone says that prices eased after May, which is a useful framing point. It left productivity, the 2021 valuation, the data-center poll and the home-price claim unverified. It did not scan earlier years for the profits record. It relies more on secondary pages and has no visual.

What would change the ranking: if the overall grade outweighed evidence and coverage, everyman would pass askamerica. If the $5.6 billion proved to be a 2026-only loss, expert's lead would shrink but hold.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Wrong denominator.** Expert graded a share claim against the denominator the article named. askamerica had both shares and still wrote "mostly true". `fact-check-a-news-article` tells the arm to recompute a share, but the passages I found set no grade for a wrong denominator. Broaden it: when a share matches only a different denominator, grade the sentence on the one it names. Use `econ.national_accounts`, tables T11000 (gross domestic income) and T11200 (national income), same period, compensation and profits on both bases.
- **Cumulative totals.** For a loss or gain described as this year's, find the start date, end date and list of items in the source before grading. Put any mismatch in `inaccuracy`.
- **Crossing claims.** For "moved above" claims, scan every quarter in `econ.household_wealth_distribution` (distribution = 'wealth_percentile', item = 'net_worth'). Sum the two top groups and the two bottom groups. List all periods where the order flips, not one example.
- **After the peak.** Everyman gave the latest value beside each peak. For a year-end review, report the latest value from `energy.eia_retail_gasoline_prices` and `econ.fred_indicators` next to the peak.
- **Overall grade.** A false claim that carries one of the piece's own charts should weigh more than its share of the claim count.

Cause: (b). The needed figures were already in hand, and the gap was in how they were graded.

Proposed resolution: b — broaden `fact-check-a-news-article` so a share claim is graded on the denominator it names, and a total is checked for its time span before it is graded true.

## Corpus gaps stated

- `econ.union_membership`: "The union membership table failed to query, so union figures come from the BLS release. A defect report was sent." The logged error is "Could not guess Iceberg table version". Needs a live check.
- Housing: "housing not measured" (in the row on high costs and hard-to-find housing).
- Finance hours: "Finance hours are proxied by financial activities (includes real estate)".
- ACA premiums: "drops two Alaska county-equivalents with suppressed values (2026), with no effect on the figure".
- House seats: "warehouse runs 2-3 seats high" (`officials.election_seats_won`). Needs a live check as a possible defect.
- Chart images: "Its ten chart images could not be read as data, so only claims in the text were checked."
- Unsupported (4): union decline and tighter cost management ("the causal link is not established"); business tax cuts ("Measure is pretax; no study found"); investor expectations ("No expectation benchmark found"); $120bn in late 2021 ("no 2021 OpenAI figure found").
- Not checkable here (7): all marked as opinion, such as "Not testable", "Interpretive", "Figurative" and "Personal experience". None cites a missing table.
