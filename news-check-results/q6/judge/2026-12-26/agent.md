# Judge — news q6, 2026-12-26

**Question/claim:** Fact-check Skillings Mining Review, "Anthracite tariff: an Indonesian-owned miner is among the Pennsylvania firms set to gain" (Dec. 22, 2026), https://www.skillings.net/anthracite-coal-tariff-pennsylvania-miners/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. A grep of the everyman answer, the expert answer and the expert report finds no mention of "askamerica". Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | about 49 table rows, not numbered | 34 (33 graded, 1 not checkable) | 43 |
| Central claim (two firms nearly half, second owned by BUMA) | Company tonnages "not independently verified" | True, 46.8% | True, 46.8%; 53.0% with affiliated operators |
| Mine data used | None opened (MSHA zip unreadable) | MSHA annual via `energy.eia_coal_mines`, through 2025 | MSHA Mines and quarterly files dated Dec. 25 |
| Jan.-Sept. 2026 output and Q3 jobs | Not verified | Unsupported | Reproduced |
| Trade data | Comtrade 2020-2026 | Comtrade and Census, 2018-Sept. 2026 | Comtrade 2017-Sept. 2026, plus a docket USITC table |
| "No 2021 total" | False | False | False |
| Visual | None | Report and dashboard | Report and dashboard |

askamerica rating check: `agent.md` says 1 Pinocchio and `report.html` says "About one Pinocchio". No mismatch.

## Verification

I downloaded MSHA `Mines.zip` and `MinesProdQuarterly.zip` (files dated Dec. 25) and filtered on primary SIC "Coal (Anthracite)".

**Central claim: true.**

- 2025 total: 3,285,564 short tons.
- Reading 930,289. Atlantic Carbon 607,000, controller "PT BUMA Internasional Grup Tbk". Share of the two: 46.8%.
- Lehigh 309,873 exact. Blaschak and Keystone match at controller level (267,265 and 244,372; MSHA splits each across operator names).

This supports the verdicts of expert and askamerica. everyman left the central figures untested.

**Other numbers**

| Check | Primary source result | Arms |
|---|---|---|
| Jan.-Sept. 2026 output | 2,156,315 vs 2,412,483 a year earlier, -10.6% | expert right. askamerica "unsupported". everyman "not verified exactly" |
| Q3 anthracite employment | 1,145 vs 1,272 | expert right. Both others did not verify |
| Q3 all-coal employment | 39,130, lowest since 2000 | expert checked it independently. askamerica and everyman relied on the publisher's tracker and said so |
| 2021 imports | 443,557 t, $72,201,304 (Comtrade annual) | All three right |
| Russia in 2021 | 307,126 t | expert right; only expert reported it |
| 2025 imports | 215,327 t, CIF $42,587,608, FOB $37,342,625 | All three right |
| Atlantic Carbon share of the output fall | 132,500 of 256,168 t, 52% | expert right. everyman noted the company's share drop. askamerica missed it |
| West Spring controller | "Reading Anthracite Co; West Spring Slope Holdings LLC" | expert and askamerica right |

No fabricated headline number found in any arm.

**Faults by arm**

- everyman: graded the company table, the 2026 columns and the jobs figures as unverifiable, although the public files open and reproduce them. Its "possible problem" that Keystone merged into Reading rests on a search summary. MSHA lists Keystone's controller as Robert Burns, not Reading's controllers. everyman did label it a lead, not a finding, but put it among the main problems.
- askamerica: graded the Jan.-Sept. output and jobs claims "unsupported". Both are true. The article names MSHA as its source, so "not checkable here" was the right label. It counted West Spring with Reading (49.5%) but not Admiral Carbon (115,306 t), whose controllers include Brian R. Rich. Its industry total is a county proxy (3,279,034). In `claims.json`, the 2025 table claim (MSHA 2025 data) cites EIA Annual Coal Report 2024 table 6 as its source, which is the wrong year and publisher. The headline says "2 claims could not be confirmed", while `claims.json` has 4 unsupported and 1 not checkable. The closing "Data note" about a catalog report is product text that does not help the reader.
- askamerica: missed that Reading Anthracite asked for a tariff of at least 100%. It did not open the docket letters. Both unaided arms reported this, and it bears directly on "set to gain".
- expert: no material error found in the items checked. The 53.0% figure rests on controller fields, and it says so.

## Ranking rationale

1. **expert.** Reproduced every production and jobs figure from the agency files. Found the 2021 error with two sources. Added three findings that change how the piece reads: Russia's part in 2021, Atlantic Carbon's 52% share of the output fall, and Reading's request in the docket. Its 2 Pinocchios is a defensible call for a false statement plus a window that drops the peak year.
2. **askamerica.** Settled the central claim with correct MSHA figures and graded the 2021 error false. Its trade checks are sound and its "this decade" test is useful. It loses on the two 2026 claims it could not reach, the missing request for the tariff, and the missing breakdown of the output fall.
3. **everyman.** Good trade work and good omissions on who asked for the tariff. But the article's main point is the company production table, and everyman could not check any of it. askamerica did.

**What would change the ranking:** askamerica would tie or pass expert if it had quarterly anthracite data and had read the docket letters. everyman would pass askamerica if the central claim were not being weighted, since its omissions section is stronger.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Patterns the unaided arms or expert reached that askamerica did not:

1. When a piece says an industry total fell and names one company as central, compute each company's part of the change and the total without that company.
2. When a piece says a named firm will gain from a government action that followed a comment docket, read the comment letters of the leading firms and report who asked for what.
3. Group operators by every controller field, including shared individual names, before stating a top-two share.

`fact-check-a-news-article` covers this topic. A grep shows it already handles mix or subgroup decomposition, using `subgroup_contribution`, and reading documents behind a claim. Broaden it with items 2 and 3 as process steps: list the docket titles in `fedregister.regulations_comment_headers`, fetch the attachments of the firms the piece names, and state each request. For item 3, group `energy.eia_coal_mines` by `controller_name` and check for shared individuals across controller strings.

The main cause of the gap is data. `energy.eia_coal_mines` is built from the annual MSHA file, so it has no 2026 quarters. It also has no coal rank or primary SIC column, so anthracite has to be approximated by county. MSHA publishes both: `MinesProdQuarterly.zip` for quarters, and `PRIMARY_SIC` in `Mines.zip`, which the transformer already downloads.

Open item for the orchestrator: askamerica reported that `econ.trade_imports.cif_charges` holds the total CIF value, not the charges. Check it with a live query. Its own query at call 42 summed `value_usd + cif_charges`.

Proposed resolution: a — add the MSHA primary SIC (coal rank) column to `energy.eia_coal_mines` and load MSHA quarterly production and employment from `MinesProdQuarterly.zip`.

## Corpus gaps stated

- "MSHA quarterly file too large to fetch" (Jan.-Sept. 2026 output).
- "MSHA's quarterly file is too large to fetch and the warehouse is annual through 2025."
- "No quarterly anthracite employment source could be read; MSHA's quarterly file exceeds the size limit."
- "The warehouse has no anthracite flag. My industry total is a county-based proxy."
- "\"Primary\" means no table covered it and I checked outside sources." Rows so marked include: all-coal Q3 employment, Jan.-Sept. 2026 imports (Comtrade monthly), the proclamation terms and quotes, the investigation dates, the negotiation terms and the 43% relay.
- "S&P page refused both fetch tools" (fetch limit, not a warehouse gap).
- Headline forecast: "Not checkable (forecast)".
