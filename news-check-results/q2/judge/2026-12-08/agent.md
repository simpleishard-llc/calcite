# Judge — news q2 fortune-huang-nvidia-shares-form3-vs-form4, 2026-12-08

**Question/claim:** Fortune (2026-12-02): "Jensen Huang holds $52.5 million less in Nvidia stock than he did in September. His filings don't explain why." Central claim: Huang holds 345,748 fewer direct shares (70,100,666 on the Sept 18 Form 4, 69,754,918 on the Dec 2 Form 3), and the filings do not say why.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. Grep of the everyman and expert answers and prompts for "askamerica" and "askamerica.ai" found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Press reports of the filings; did not open EDGAR; article seen only as a summary | SEC Form 3, Form 4, Form 144 read from EDGAR; Senate testimony PDF; House release; Fortune companion piece; warehouse sec.insider_transactions (Form 4 row) | EDGAR filings by accession number; CNBC, Roll Call, The Hill; one secondary price source |
| Vintage/window | Sept 18 to Dec 2, 2026 | Same | Same |
| Headline figures | 345,748 shares; $52.46M; $123.1B vs $172.2B; 28.5% | Same, plus 811,175,412 total, 0.04% of holdings, 45,728 withheld at $212.17 | Same, plus 741,420,494 indirect shares |
| Pinocchio grade | 0 | 1 | 1 |
| Claims graded | 12 | 17 (after regrouping) | about 12 (five steps) |
| Central verdict | Supported, headline accurate, no sale shown | "mostly true", framing leans toward the thesis (Form 3 event date 11/22 not mentioned) | Correct; open question is real; Form 3 is an initial statement, likely a status reset |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim, checked with WebSearch. Search results (news and data sites that quote EDGAR) confirm: Sept 18 Form 4 shows 70,100,666 direct shares after 45,728 withheld on Sept 16; Dec 2 Form 3 shows 69,754,918 as of Nov 22; gap 345,748, about $52.5M; no Form 4 between the two dates; the Form 3 also corrects earlier Forms 4 on LLC membership. I did not open EDGAR itself. The numbers support all three arms on the arithmetic. They support the askamerica and expert verdicts best, because both read the Form 3 event date and the LLC correction, which everyman did not.

Number match across arms (commas stripped):
- 70100666, 69754918, 345748: identical in all three.
- 345748 x 151.72 = 52,456,887 = $52.46M: identical in all three.
- 811175412 x 151.72 = $123.07B; 811521160 x 212.17 = $172.18B: askamerica and expert give both sides exactly; everyman gives 811.2M and $123.1B and "about $212".
- $151.72 close: all three rest on secondary sites (everyman: Gotrade and a recap; askamerica and expert: heygotrade). Orchestrator live check: sec.stock_prices holds 'NVDA.US' with a 2026-12-02 close of 151.72. The figure is correct.
- Disputed details, not resolvable by me: expert says the apology and Alice Huang's affair are confirmed from news reports; askamerica says the Senate testimony itself does not name Alice Huang, call her "former", or mention an apology to employees. These are different sources (news versus the prepared statement), so both can hold. Expert also says Fortune's "submitted then withdrew" resignation is unsupported (CNBC: resigned Nov 12, reinstated Nov 23). askamerica graded the same claim "mostly true" on one weak timeline page. Open item for the orchestrator only if the resignation wording matters.

Penalties:
- everyman graded 0 Pinocchio while saying the article text was never seen verbatim and EDGAR was never opened; it graded the Form 144 and 11-hour claims as "not checked" (calibrated) but still passed the trust/LLC counts on press reports. It missed the Form 3 event-date point as a cause and the LLC correction. Its caveats do mention reinstatement, which is good.
- askamerica said "the warehouse holds no NVDA prices". That is wrong: it queried ticker = 'NVDA' (bare), got zero rows, and did not try 'NVDA.US'. It states this as a limit and filed govdata-ops #2031. The price claim still came out true.
- askamerica did not hit a claim the others caught. Expert caught the 11 versus nearly 12 hours detail from CNBC and Roll Call; askamerica said the committee release does not confirm 11 hours. Both flag it as minor.

askamerica claims.json versus agent.md: engine report.html says "Rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch. claims.json holds 17 claims (verdicts: true and mostly true only, one central claim marked "mostly true", headline marked "overreach"). Subject_claims group with speaker Huang is present for the three testimony claims, as the resumed message asked. The report.html note says the Pinocchio rating is the analyst's judgment and that the warehouse lacks the Dec 2 Form 3 and NVDA prices.

## Ranking rationale

1. askamerica. Read the primary forms and the testimony PDF directly, graded 17 claims including the quote claims, used the warehouse Form 4 row to confirm the September side, gave a calibrated limits section, and found the framing issue (Form 3 event date one day before reinstatement) plus the LLC correction and the 0.04% scale. Its 1 Pinocchio matches the evidence. Weakness: the wrong "no NVDA prices" statement.
2. expert. Primary EDGAR work with accession numbers, exact sums, same framing finding, caught the 11-versus-12-hour difference and the resignation wording. Fewer claims, no testimony-text check (relied on news), and medium confidence on the congressional claims.
3. everyman. Arithmetic right, but no primary source read, article seen as a summary only, and a 0 grade rests on press reports. It is honest about those limits. Coverage and evidence are thinner than the other two.

What would change the ranking: if the Senate testimony does name Alice Huang or mention an apology to employees, askamerica's weakness item 4 is wrong and it would lose some of its edge over expert, though likely stay first on primary-source coverage. If a Form 4 or other filing between Sept 18 and Dec 2 exists, all three lose on the "no other reports" claim.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Patterns right: askamerica followed the fact-check-a-news-article recipe (served on seq 1 and 2 in calls.jsonl), read the primary forms, and recomputed the sums. Expert did the same by hand.
- Pattern missed: ticker form in sec.stock_prices. The warehouse stores 'NVDA.US'; askamerica queried 'NVDA' and concluded the data was absent. A recipe or tool hint should say to look up the exact ticker with a LIKE 'NVDA%' probe or SELECT DISTINCT ticker before declaring a price series missing. Existing recipes already mention suffixed tickers (for example SPY.US, ITA.US in a stock_prices recipe), but the fact-check-a-news-article recipe does not point to them.
- askamerica is #1, so no loss classification is needed. The one defect is the false corpus-gap statement, which is a reachable-pattern miss.

Proposed resolution: b — broaden fact-check-a-news-article (or the stock_prices guidance) to say tickers carry a .US suffix and to run SELECT DISTINCT ticker ... LIKE 'NVDA%' before stating no price data exists.

## Corpus gaps stated

- "The warehouse does not hold the Dec. 2 Form 3 or any NVDA prices, so I read the Form 3 from EDGAR." Reason given: Form 3 not ingested; no NVDA rows. The Form 3 part is plausible (claims.json: "Form 3 of Dec 2 not yet ingested"). The NVDA part is wrong: sec.stock_prices holds 'NVDA.US' through 2026-12-02 (orchestrator check); askamerica queried the bare ticker. Filed as govdata-ops #2031.
- "The Dec. 2 close comes from one secondary news site, because the warehouse holds no NVDA prices." Same cause.
- "'No other ownership reports' was checked only against the warehouse, not the EDGAR filing index." Stated as a limit, not a corpus gap; the warehouse check was weak because the Form 3 is not loaded.
- "The query tool flagged shares_transacted, price_per_share and shares_owned_after as out of domain. I checked each value against the Form 4 and they match, so I treat the flag as a false alarm." Diagnostic note, verified against the primary form.
