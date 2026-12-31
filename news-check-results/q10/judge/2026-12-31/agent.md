# Judge — news q10, 2026-12-31

**Question/claim:** Fact-check HousingWire, "Mortgage rates hold near 7.5% as housing affordability hits 3-year low" (Dec. 29, 2026), https://www.housingwire.com/articles/mortgage-rates-affordability-low/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither unaided arm mentions or cites askamerica.ai. Nothing was discounted.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | About 40 table rows, grouped by source | 35 | 32 ledger rows, 2 of them ungraded opinion |
| Central claim (rates near 7.5%, affordability at a 3-year low) | Accurate; "nearly" dropped, October data | Mostly true, same two caveats | Verified with caveat, same two caveats |
| Rates | HousingWire 7.46%, MBA 7.30%, Freddie Mac 7.21% (Dec 24) | Same | Same, plus MBA FHA and jumbo |
| 10-year yield | 5.04% and 4.15%, FRED | 5.04% and 4.15%, warehouse | 5.04% and 4.15%, Treasury |
| First American source | Search excerpts | Scotsman Guide article | Scotsman Guide plus search excerpts |
| Metro check | Realtor.com Nov, 4 metros, with days on market | Realtor.com Nov, 4 metros; FHFA Q3 2026 | Realtor.com Nov, 100 metros |
| Main fault found | Week's data do not show the geopolitical link; affordability fell in every market | Affordability fell in every market; causal lines not shown | Inventory growth does not track price change |
| Visual | None | Two tiles, two charts | Six-panel board |

## Verification

**Central claim.** It holds in substance. All three verdicts are supported.
- First American's own post is titled "Affordability Fell to its Lowest Level in Nearly Three Years" (seen in search results). Scotsman Guide reports the same title and the 3.4% and 1.2% figures. The data are for October.
- HousingWire's 7.46% is its own series. FRED shows Freddie Mac at 7.21% for Dec 24.

**Other figures I checked.**
- MBA Newslink: -6.0%, 7.30% from 7.32%, purchase -18%, refinance -56%, share 43.6% from 42.8%. All arms match. The release quotes Joel Kan, not Bob Broeksmit.
- Treasury daily yields: 5.04% on Dec 24 and Dec 28, 5.07% on Dec 29. Everyman and expert match. Askamerica's 4.98% (Dec 18) to 5.04% (Dec 24) also matches.
- Rebuilt affordability change: Freddie Mac October averages are 6.25% and 7.33%. My arithmetic gives +9.2%. Askamerica and expert both match.
- Freddie Mac was above 7% every week from Sept 24. Askamerica is right.
- Expert's correlations, recomputed from its saved file (n = 100): inventory change against price change 0.03; days on market against price change -0.48; change in days on market against price change -0.20. All match.
- Bernstein's remarks: the LendFriend post exists and carries the passages I sampled. It also gives the title "President and Co-Founder". Expert is right. The page prints the year as 2027, as expert says.
- Scotsman Guide quotes Fleming: "Affordability deteriorated in every market." Askamerica and everyman report this. Expert's answer and HTML report do not.
- The Natixis remark and the 1% oil fall in askamerica's answer match the page it cites.

**Faults by arm.**
- askamerica: the top line says "1 quoted claim is partially false or worse". No such claim exists. `claims.json` holds 21 true, 9 mostly true and 5 unsupported. The answer admits this and guesses that the Bass "proves" claim was counted. The HTML report prints the wrong line without the correction.
- askamerica: it grades Bernstein's quotes true without saying that it had not found the original post. It says the count of 32 metros was not confirmed; a search result for the First American post carries that count.
- askamerica: it labels HousingWire's proprietary metro values "unsupported". Everyman says "not checkable here" for both sets, and expert says so for inventory, which is a fairer label. Its text does say the Realtor.com basis differs.
- everyman: it did not find the LendFriend post or confirm Bernstein's title. It lists Houston and San Antonio price falls as only indirectly supported, though Scotsman Guide reports both.
- everyman: it does not flag that a 43.6% share cannot "prove" active borrowers while volume is down 56%. The other two do.
- expert: it misses the "every market" omission. It also calls Fleming's "price growth often cools" line not checkable, which is fair for wording.

**Engine rating against stated grade.** The report has no separate computed Pinocchio badge. Its summary says 1 Pinocchio and `agent.md` says 1 Pinocchio, so there is no mismatch in the grade. The computed scores are 97/100 for the author, 94 for Fleming, 83 for Bass and 75 for Broeksmit. The computed headline does conflict with the claim table, as described above.

**Vintage.** No stale vintage found. Freddie Mac and Treasury values are the latest before publication. The FHFA Q3 index is older than First American's October data, and askamerica says so.

**Open items for a live query.** FHFA purchase-only Q3 2026 changes (Seattle -1.5%, Houston flat, Dallas-Plano +0.2%, Fort Worth +2.4%, San Antonio +3.9%; 18 of 100 metros down), the payment-burden proxy, and the 0.97 rate correlation. I could not check these.

## Ranking rationale

1. **expert.** It has the best evidence on the article's weakest passage. It tested the inventory argument on 100 metros and separated the part that holds (time on market) from the part that does not (inventory growth). It found Bernstein's original post. It marks unretrievable quotes and proprietary values as not checkable. Its loss is the "every market" omission, which is a real miss.
2. **askamerica.** It caught the most material omission and the "proves" overreach. It read a fuller First American account than everyman did, confirmed Bass's and Bernstein's titles, and added two independent checks from the warehouse. It falls behind expert because its headline misstates its own results, its Bernstein quotes were not traced, and its metro test stops at four places.
3. **everyman.** It is honest about its limits and has the best reading of the week's yield moves. It caught the "every market" omission and the days-on-market gap. It ranks last because most First American evidence is search excerpts, Bernstein's title and post were not found, and the "proves" overreach was missed. It has no visual. The gap to askamerica is small.

**What would change the ranking.** A correct headline and a traced Bernstein post would bring askamerica level with expert, since it caught the omission expert missed. A reader who puts calibration above evidence could place everyman second.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Expert's trace of the Bernstein post.** `fact-check-quotes-studies-and-cited-documents` already covers this. Its step 2 says to look in a firm's blog or notes before treating a remark as unfound. The recipe was served in askamerica's first `find_recipe` call. The step was not applied to LendFriend.
- **Expert's wide metro test.** This is worth teaching. A causal line drawn from a few named places should be tested on every place in the same table. `fact-check-events-under-way-and-causal-claims` is the closest existing recipe and could be broadened. Warehouse method: take `housing.house_price_index` at MSA level (`hpi_type` traditional, `hpi_flavor` purchase-only, quarterly), compute the year change for every metro, join the supply measure by metro code, and report the correlation with the count of metros. A metro inventory measure must be found first through `search_catalog`; if none is loaded, use the outside file.
- **Askamerica's own rate-and-income rebuild** of the affordability change is sound, and expert reached the same result.
- **Tool fault.** The report builder's headline counted a quoted claim as "partially false or worse" when none had that verdict. The headline should count verdicts only. An "overreach" support flag may be the trigger; I did not read the source, so that is askamerica's inference and not confirmed.

Cause classification: (c). The untraced quote is a secondary cause of type (b). Fixing the headline alone may not lift askamerica to first.

Proposed resolution: c — Make the report headline count "partially false or worse" from the claim verdicts only, and refuse a headline that no graded claim supports.

## Corpus gaps stated

Askamerica never wrote "no table", "coverage gap" or "not in the warehouse", and graded nothing "not checkable here". It did state these limits:
- Claims 18 and 20 (metro list-price and inventory values): "Only HousingWire".
- Claim 19 (inventory up in all four metros): unsupported; Realtor.com differs on a different basis.
- Claim 12: "32 not confirmed".
- Claim 26 (Broeksmit): "wording not found outside the article".
- "MBA's release, First American's post and data page, and HousingWire's live rate table never loaded."
- Implied by its evidence basis: MBA weekly applications and metro list prices and inventory were searched in the catalog, then graded from outside sources only.
