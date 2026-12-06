# Judge — news q6, Epoch Times "Capital gains tax rule keeps 638,000 homes off the market each year: analysis" (NAR), 2026-12-06

**Question/claim:** Fact-check the article: the 1997 capital gains exclusion keeps 638,000 homes off the market each year (central claim), plus the NAR exposure figures, the 291% price growth, H.R. 1340 and the Anne Russell anecdote.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided arm mentions or cites askamerica.ai (grep of both agent.md files found no match).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (NAR pages by snippet, Freddie Mac, Brookings) | Warehouse (FHFA HPI, ACS tenure) plus H.R. 1340 text, Brookings, TPC, NAR PDF | Web: Cornell 26 USC 121, Panetta release, NAR pages |
| Vintage | Freddie Mac 7.21% on Dec 3, 2026 | FHFA through 2026Q3; ACS 2024 5-year | NAR 2026 report, NAR pages |
| Overall grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 10 rows (about 17 figures grouped) | 10 claims (5 unsupported) | 19 claims (5 verified, 3 partly, 9 unverified, 2 not checkable) |
| Central verdict | 638,000 is an NAR advocacy projection stated as fact; partially checkable | Unsupported, headline states a trade-group projection as fact | NAR estimate, no method found; modeled "could unlock" framed as fact |
| Key extras | Caught 19.3M vs 9.3M/9.6M conflict; omitted $46.4B cost; Brookings dissent | Warehouse HPI +265% vs 291%; ACS 85.1M vs 86.6M; step-up in basis on Russell quote; TPC/Brookings 95% owe no tax | NAR pages say 29M/20M vs article 37.6M/12.9M; NAR says about 3.5x since 1997 vs 291%; cost-basis caveat |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim. A web search shows the 638,000 figure (638,102 in several reports) is an NAR-commissioned projection (Andrew Hanson study) of the extra sales if the exclusion were doubled. It is not a measured current effect. HousingWire and other outlets report it as NAR's projection. All three arms reach this verdict. Everyman found the NAR attribution; askamerica and expert said they could not find the primary source. All three correctly call the headline framing misleading.
- Grade. The headline states a lobbying group's projection as fact and the exposure numbers are unverified or contested. That fits 2 Pinocchios better than 1. Askamerica's 1 Pinocchio is lenient against its own finding of "5 claims could not be confirmed" and one-sided framing.
- 9.6M vs 9.3M. Search results say NAR reports 9.3M reduced. The article says 9.6M. Everyman flagged this. Askamerica graded the pair "unsupported" and missed the discrepancy. Expert did not flag it.
- 37.6M/12.9M. Search results confirm NAR gave 37.6M (43%) and 12.9M (15%). Expert called these in conflict with NAR pages at 29M/20M. Those older figures likely use a different base, so expert's "conflict" is overstated. Askamerica's arithmetic check (37.6/86.6 = 43.4%, 12.9/86.6 = 14.9%) is sound.
- 291% price growth. Askamerica used the FHFA all-transactions index (197.87 to 723.22, +265% from 1997Q1) and graded the claim "partially false." That is a single index choice. The article's base is probably an NAR median-price or other series. Expert reports NAR's own 2026 report says about 3.5x (about 250%). Neither number reproduces 291%, but the "partially false" label rests on an unconfirmed series match. Open item for the orchestrator: check FHFA purchase-only and NAR median price series for 1997 to 2026 against 291%.
- 86.6M homes vs ACS 85.1M: plausible, within 2%. I did not re-query it. Open item: live query of census.acs_housing_tenure.
- claims.json versus report.html: engine rating "1 Pinocchio" in report.html and in agent.md. No mismatch. The grade itself is lenient (see above).
- Overreach check. Everyman marked the 291% and state figures "not checkable here" although FHFA series are public. Askamerica's claim-level "unsupported" grades for NAR figures are calibrated: it fetched the NAR May 2026 PDF and news page and recorded that the figures were absent. Expert's "Partly" for Trump/Congress proposals says "not checked," which is not a grade.

## Ranking rationale

1. expert: widest coverage (19 claims), cites primary law and the bill sponsor, correct 2 Pinocchios, notes the cost-basis caveat and contested lock-in evidence. Weakness: the 29M/20M "conflict" is shaky and the 291% was left unreconciled.
2. askamerica: only arm with warehouse evidence (FHFA index, ACS), H.R. 1340 text, a useful step-up-in-basis correction of the Russell quote, and Brookings/TPC dissent. Correct central verdict and well-calibrated "unsupported" use. Weaknesses: 1 Pinocchio is too lenient, missed the 9.3M/9.6M discrepancy, and the 291% "partially false" rests on one index choice.
3. everyman: correct 2 Pinocchios and the best catch (9.3M vs 9.6M, $46.4B omitted cost), but it left the 291% and many figures as "not checkable" without trying public series, and several rows rest on search snippets. Thinnest primary-source evidence.

What would change the ranking: if a live query shows the 291% matches a warehouse series (for example FHFA purchase-only or a median price series), askamerica's "partially false" is wrong and it drops below everyman. If the 291% is reproduced by none, askamerica moves closer to expert.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- Everyman caught a figure conflict between the article and a second source (9.3M vs 9.6M); askamerica did not. Expert's 3.5x NAR cross-check on the price claim is a pattern askamerica did not use: compare an article's growth figure across several index series before grading it.
- Existing recipe `fact-check-a-news-article` covers the overall workflow. `the-unit-of-aggregation-is-a-choice-that-changes-the-answer` and `disclose-modeling-assumptions-and-baseline-vintage-behind-headline-risk-figures` partly cover series choice and modeling assumptions. A broadened note is warranted: for "prices grew X% over N years" claims, test housing.house_price_index across hpi_type (traditional vs purchase-only) and flavor, and the ACS median home value series, before grading, and say which series the source most likely used. Also grade lobbying-group projections as "projection stated as fact," and set the overall Pinocchio at 2 when the headline presents a projection as fact.
- Cause classification: (b) reachable pattern not used (series sweep and discrepancy search for second-source figures).

Proposed resolution: b — broaden `fact-check-a-news-article` to sweep all warehouse price series for growth claims, cross-check count figures against a second published version, and rate a headline that states a projection as fact at 2 Pinocchios.

## Corpus gaps stated

- 37.6M / 12.9M exposure: "NAR primary not found"; "NAR May 2026 PDF and news page fetched; neither contains the figure."
- 638,000 projection: "NAR projection, no independent source"; "NAR pages fetched did not contain the figure."
- State appreciation figures: "Dollar appreciation by state not in warehouse (FHFA gives indexes only); NAR primary not found."
- $94,716 / $328,629: "NAR modeled figures; no independent source."
- 19.3M / 9.6M / $33,903: "Internally consistent (28.9M = 19.3M + 9.6M); NAR primary not found."
- Anne Russell home value: "Personal anecdote; no public property record located; warehouse has only county-level values."

## Orchestrator verification (live query, after judging)

The open item on the 291% claim was checked against `housing.house_price_index` for the USA, 1997 Q1/Jan to 2026 Q3/Sep:
- all-transactions (quarterly): 197.87 to 723.22, +266%. This is the series askamerica used.
- expanded-data (quarterly): 120.38 to 430.11, +257%.
- purchase-only (quarterly): 116.38 to 442.19, +280%.
- purchase-only (monthly, Jan 1997 to Sep 2026): 116.55 to 448.99, +285%.

No warehouse series reproduces 291%. The purchase-only index is the closest, within about 2% on the price ratio, and askamerica did not report it. A purchase-only basis would support "mostly true" rather than "partially false". The ranking stands: askamerica's grade on this claim is too harsh, but everyman left the claim unchecked. This is the first time the index-variant pattern has appeared, so no recipe is written.
