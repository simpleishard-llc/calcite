# Judge — news q7, 2026-12-31

**Question/claim:** Fact-check HousingWire, "NYC's homebuilding boom is real. So far, it's mostly on paper" (Dec. 30, 2026). https://www.housingwire.com/articles/nycs-homebuilding-boom-is-real-so-far-its-mostly-on-paper/ Central claim: 2026 filings hit about 56,900 homes, the most in at least a decade, and permits rose 76% to 46,200, while completions fell 26% to 32,900.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither everyman nor expert mentions or cites askamerica.ai (grep: no hits).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio |
| Claims graded | About 40 table rows, plus the Bliss quotes | 40: 33 true, 3 mostly true, 3 unsupported, 1 opinion | 48 ledger rows |
| Central claim | Direction holds; levels consistent, not reproduced | Filings true; permits mostly true; completions unsupported | Filings true; direction of permits and completions true; levels not reproduced |
| Filings 2026 | 52,150 (new buildings only) | 56,975 net | 56,975 net, or 58,493 positive-net |
| Filings 2025 | 51,873 (City Planning) | 54,647 | 54,647 |
| Permits | City Planning: 25,243 in 2025; 26,317 in 1H 2026 | Census Jan-Oct +77%; DOB 41,808, +82% | Census Jan-Nov +73%; DOB 42,813, +72% |
| Completions | City Planning 1H: 18,564 vs 25,940, -28% | No 2026 figure given | New-building certificates -29%; estimate about 32,600 |
| Exactly 99 homes | 120 and 14 | 122 and 16 (exact) | 122 and 16 (exact) |
| Upper East Side 228 | Not reproduced (169) | Reproduced; 149 net | Reproduced; 149 net |
| Data used | DOB NOW, City Planning Housing Database, Rent Guidelines Board | DOB NOW, BIS, Census via the warehouse, Rent Guidelines Board, city target report | DOB NOW, BIS, certificates of occupancy, City Planning, Census, Rent Guidelines Board |
| Visual | None | Four-panel board, clear | Six-panel board plus tiles, dense but readable |

## Verification

I queried the public sources directly.

**Filings.** DOB NOW, initial filings, not withdrawn: 2026 is 51,969 (new building) + 1,521 (new building keeping existing elements) + 3,485 (net alterations) = 56,975. The same sum for 2025 is 54,647. Both match askamerica and expert exactly. The article's 56,900 is supported. Everyman's 52,150 is a narrower count, and it said so.

**Most in at least a decade.** The City Planning Housing Database shows no year from 2015 to 2025 above 51,873. 2014 was 55,743. The claim holds. Everyman's figures match. Expert's 2014 value (64,850) comes from a different splice of DOB systems and is labelled that way.

**Permits.** Census county files, five boroughs:
- January to October: 24,743 vs 13,974, +77%. Matches askamerica.
- January to November: 26,979 vs 15,588, +73%. Matches expert.

The November file is public. Askamerica asked the warehouse for months 10, 11 and 12 and got 22 rows, which fits three months for each of 2019-2025 plus October 2026 only. So the warehouse table appears to be one month behind Census. The conclusion does not change. No arm reproduced 46,200, and all three said so.

**Completions (the decisive check).** City Planning Housing Database, version 26Q2.1, net units:
- 2023: 30,183. 2024: 37,428. 2025: 43,654.
- January to June: 25,940 in 2025, 18,564 in 2026. That is -28%.
- By completion year, 2026 so far is 18,798.

So official data do show a fall of about the size the article reports. The full-year 32,900 cannot be confirmed yet. This supports everyman and expert: direction confirmed, level consistent but not final.

Askamerica wrote "no official 2026 count was found" and graded the claim unsupported. A half-year official count exists on the same open-data portal it was already querying. Its caution about the 32,900 level is fair. Its statement about what exists is wrong.

**A dropped query.** `calls.jsonl` shows askamerica did query the certificate-of-occupancy dataset (`pkdm-hqz6`, call 57), limited to "Initial" filings. I reran that query. It returns 8,187 units for 2026 and 19,534 for 2025, far below the Rent Guidelines Board's 38,691, so the filter is too narrow to use. Dropping the result was right. Not telling the reader that a check was tried and failed was not.

**Is 32,900 low?** It is above every year from 2010 to 2023 in the City Planning series. Everyman and expert both told the reader this. Askamerica did not.

**Bliss's title.** City & State's note says Bliss "served as executive director for economic development in the Adams administration." Askamerica is right. Expert listed the title as unconfirmed and offered chief of staff as the documented title. That is a miss, and it is in expert's summary. Everyman did not test the title.

**Engine rating vs stated grade.** `report.html` states no Pinocchio number. It computes honesty scores: author 98/100 ("honest"), Bliss 94/100, Wu 100/100 (too few claims). `agent.md` says 0 Pinocchios. These agree in direction, so there is no mismatch. The counts in `claims.json` (33, 3, 3, 1) match `agent.md`. One internal strain: the title calls the completions figures accurate, while the text lists the 2026 completions claim as unconfirmed. `claims.json` also does not mark that claim central, though the report says half the headline rests on it.

**Grades given without evidence.** None is serious. Askamerica graded Bliss's view that Mamdani has not reversed course as true on thin evidence. All three left the 2027 forecast ungraded or unverifiable.

No figure in any arm looks invented.

## Ranking rationale

**1. expert.** It is the only arm that tested all three headline numbers against 2026 data. It matched filings, the 99-unit counts and the Upper East Side count, and gave a same-direction check on completions. It also gave the most useful context: filings were already high in 2025, about 30% of permitted units in its rebuild are alterations despite the "ground-up" lede, and 32,900 is still a high level. It was open that it tried several counting bases. Its faults are the Bliss title and an estimated completion level that stacks two sources.

**2. askamerica.** It has the best match on filings, 99-unit buildings and the Upper East Side, tied with expert. It read the city target report directly (75,015 of 347,665, 21.6%), confirmed the Bliss title, and showed that most of the filing jump came in 2025. It flagged its same-outlet sources. It falls behind expert because it left the completions half of the headline untested and told the reader no official count was found.

**3. everyman.** It handled completions better than askamerica, using the right City Planning table, and its context on the level is good. It ranks third because it did not rebuild the headline filings total on a matching basis, missed two buildings in each 99-unit count, and could not reproduce 228. It took the 22% and 13,515 targets from a secondary site. It also never told the reader plainly that filings rose only about 4% from 2025. It has no visual.

Second and third are close. Askamerica verified more claims exactly; everyman verified the more important missing one.

**What would change the ranking.** If the completions claim were weighted above all others, everyman would pass askamerica. If askamerica had used the City Planning half-year data, it would compete with expert for first.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Everyman and expert both found the City Planning Housing Database and compared the same half-year in 2025 and 2026. Askamerica did not reach it. This is the pattern most worth teaching. Expert's check of whether a "ground-up" total includes alterations is a second one.

Existing recipes cover part of this:
- `fact-check-claims-resting-on-a-named-public-series`, step 4, says to go to the claim's own geography when the warehouse lacks it.
- `fact-check-record-rank-and-trend-claims`, steps 1 and 3, say to compare the same partial period.

Neither says what to do when a private firm's full-year local figure has no official full-year counterpart. Broaden `fact-check-claims-resting-on-a-named-public-series` with these steps:
1. Use `housing.building_permits_monthly` (`basis = 'ytd'`, the same `survey_month` in each year, the city's county FIPS codes) for permits only. It covers new construction and holds no completions.
2. For completions or filings, search the city's open-data catalog with `web_fetch` for the planning agency's project-level housing table, not only the buildings department's certificate table. For New York City this is the City Planning Housing Database (`br6q-ssj3`; `compltyear`, `datecomplt`, `permityear`, `classanet`).
3. Read the table's version for its cutoff. Compare the same months in each year. Grade direction and level separately.
4. Check any rebuilt total against a published prior year before use. If a filter gives a total far below it, drop the result and say the check failed.
5. Set the level against the full series, not only the prior year.
6. Do not write "no official count" until the planning agency's table has been checked.

The warehouse also has no city-level completions table. That is a real gap, but it did not cause this loss, because the engine's own `web_fetch` can query the public table.

Proposed resolution: b — broaden `fact-check-claims-resting-on-a-named-public-series` so a local completions or filings claim is tested on the city planning agency's project-level table for the same partial year before it is graded unsupported.

## Corpus gaps stated

- "Only the permit claim is covered by an AskAmerica warehouse table (Census Building Permits Survey). Everything else was checked against city datasets, agency reports and other published sources."
- Completions, 32,900: "no official 2026 count was found." Graded unsupported. Reason given: not on Latent's site, by search or in official data.
- 20% of filed homes fall away: "no table tracks project attrition" (`claims.json`). Graded unsupported.
- Three-year lead time: "nothing found measures a three-year lead time." Graded unsupported.
- "We are potentially stunting the pipeline": not checkable here. Reason given: a forward-looking judgment.
- Data notice: "The warehouse's annual and monthly NYC permit tables disagree for 2022 and 2023." Askamerica filed a defect report naming `housing.housing_permits_by_county` and `housing.building_permits_monthly`.

Open item for the orchestrator (needs a live query): confirm that 2022 and 2023 disagreement, and confirm that the November 2026 permit file (public at Census as `co2611y.txt`) is not yet loaded in `housing.building_permits_monthly`.
