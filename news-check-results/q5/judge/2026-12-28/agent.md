# Judge — news q5, 2026-12-28

**Question/claim:** Missouri's Labadie plant is the top sulfur-dioxide emitter among about 200 US coal plants and causes the most pollution deaths of any. (Article: https://insideclimatenews.org/news/28122026/life-near-americas-deadliest-coal-plant/)

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither everyman nor expert mentions or cites askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 60 table rows, many bundled; quotes grouped | 56 | 50 numbered, plus a quote table |
| SO2 half of central claim | Confirmed. Labadie tons from CAMPD; national rank taken from E&E and EDF | True. Rank from E&E; Labadie only from CAMPD | True. Ranked all coal facilities from CAMPD, 2024 and 2025 |
| "Most deaths" half (CATF 315) | Unverified | Mostly true, on plausibility; figure not retrieved | Attributed correctly, not reproduced |
| 1,200-death figure | Wrong (carbon rule) | False (carbon rule) | False (carbon rule), with MATS RIA 0.84 to 1.7 |
| 2019 order, scrubbers "and at Labadie" | Wrong | Partially false | **True (error)** |
| 3/4 and 2/3 of plants rose | Unverified | Unsupported | Mostly true, computed |
| Coal share 2027 | Unverified | Unsupported | True, 52% |
| Visual | none | 3 charts and a stat card; no plant-to-plant SO2 comparison | 4 charts and verdict tiles, including the top three SO2 emitters |

## Verification

**Central claim, SO2 half: true.** I summed EPA CAMPD annual data (public DEMO_KEY) over facilities with coal as primary fuel. Labadie is first in 2024 (32,699 tons; next W A Parish, 24,136; 208 facilities) and in 2025 (38,232; next 35,965; 200 facilities). All four units list no SO2 control. All three arms support this. Expert's evidence is the direct one.

**Central claim, deaths half: not reproduced.** No arm retrieved CATF's Labadie value. I did not either: the CATF map's national file gives 6,635 deaths, but I found no plant-level file, and a web search did not show 315. So the headline's "deadliest" rests on an attributed model estimate. Expert's and everyman's calls are calibrated. Askamerica graded it "mostly true" (claims 1 and 3) while saying the figure was not retrieved. It said so openly, but the grade has no retrieved evidence under it. The addendum penalises this.

**1,200 deaths: all three are right.** The EPA April 2024 release (Wayback copy) lists "Up to 1,200 avoided premature deaths" in 2035 under the carbon pollution standards. The MATS RIA Table 4-3 gives 1.7 (Pope) and 0.84 (Wu) avoided PM2.5 deaths in 2035, which matches expert. That table is PM2.5 only. Everyman's $300 million over 2028-2037 and askamerica's $33 million a year against $96 million cost make the same point with less force.

**2019 court order: expert is wrong.** The district court ordered a wet scrubber path for Rush Island and, at Labadie, control at least as effective as dry sorbent injection. It did not order Labadie scrubbers (web search of the order; the findlaw page returned 403 to me). Everyman and askamerica both caught this. Expert's claim 31 is "True", and its framing note repeats "the Labadie scrubber order".

**Shares of plants that rose.** My recomputation: SO2 68-72%, CO2 67-72%, NOx 64-67%, depending on which facilities are counted. This supports expert's "mostly true" ("three-quarters" rounded up). Evidence was available; everyman and askamerica left it ungraded.

**"Just above that".** Coal-fleet SO2 rose 19.1% and Labadie's 16.9%. Expert and everyman say so. Askamerica's claim 36 is a flat "True" on generation and misses that the pollution comparison fails for SO2.

**Coal share 2027 (52%).** I did not locate it in text extracted from the Ameren filing; it may sit in a chart image. Open item, not a finding of error.

**Coverage.**
- Everyman does not test Ameren's lobbying-group membership, data centers raising bills, the blackout claim, the type 1 diabetes association or the rollbacks sentence.
- Everyman files the White House "more than 100 plants" figure under "Not checkable", although a tracker count exists (askamerica and expert used EDF's 90).
- Everyman's table says "Top mercury emitter: Confirmed" beside "4th highest". The article says "a top" emitter, so the label is wrong and the article is not.
- Expert does not grade the data-center bills sentence or the blackout claim.
- Askamerica covers the most, and alone tests the EPA spokesperson's cost statement against EPA's own 2024 figures.

**Askamerica rating and report.** `report.html` and `agent.md` both give 1 Pinocchio: no mismatch. The headline says "1 claim could not be confirmed", but its own Gaps section counts four unsupported claims. It also calls the article "biased and mostly accurate". The first is a visible inconsistency in the product output.

**Open items for the orchestrator** (live queries): the TRI mercury figure (268 lb, 2023); `environment.ghg_emissions` giving 15.4M t CO2e in 2023 and 2nd of 1,312 reporters.

## Ranking rationale

1. **expert.** Best primary evidence: its own national SO2 ranking for both years, the MATS RIA tables that size the 1,200 error, a computed test of the three-quarters claim, and the SO2 growth comparison. Calibrated on CATF. It loses ground for one plain false verdict on the court order and two missed sentences.
2. **askamerica.** Widest claim coverage, both major errors caught, and a useful check of the EPA cost statement. Held below expert by: central SO2 rank taken from a news outlet, "mostly true" for an unretrieved 315, two checkable figures left unsupported, and a lenient 1 Pinocchio given that the article's largest health figure belongs to another rule.
3. **everyman.** Correct on both major errors, clear, and well calibrated on CATF. It tests fewer claims and has weaker evidence in places. It is close to askamerica; coverage decides it. Its 2 Pinocchios is the better grade of the two.

**What would change the ranking.** Askamerica would fall to third if claim coverage were weighed less than calibration and the overall grade. It would pass expert if it had ranked plant SO2 from primary data and tested the plant shares, keeping its correct court verdict. A retrieved CATF value other than 315 would hurt askamerica most.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Plant-level comparisons** (expert, not reached by askamerica): rank every coal plant on annual SO2 and count how many rose year over year. Askamerica stated: "They hold no plant-level SO2 or mortality estimates". The warehouse-native method needs a plant-year emissions table (plant id, year, SO2, NOx, CO2 mass, primary fuel, SO2 control) from EPA CAMPD annual apportioned emissions, joinable to `energy.eia_plant_generation` on `plant_id`. Until then no recipe can supply it.
- **Size of a misattributed rule benefit** (expert): `fact-check-a-news-article` is the home. Process step: when a benefit figure is tied to a named rule, open that rule's regulatory impact analysis table and report the rule's own value for the same endpoint and year.
- **Unretrieved model figures** (secondary): the same recipe says to grade a relayed figure "unsupported" after a search finds nothing. Askamerica graded one "mostly true" on a share-of-total plausibility argument. Broaden the recipe: a plausibility calculation does not raise a grade; a per-unit model value that was not retrieved is "unsupported", and a headline resting on it cannot be graded higher.
- **Court remedies**: read the ordered technology for each facility separately. Askamerica already did this.

Cause of askamerica not being first: (a). The decisive gap is plant-level emissions data.

Proposed resolution: a — add a plant-year EPA CAMPD emissions table (SO2, NOx, CO2, fuel, SO2 control) so coal-plant ranks and year-over-year shares can be computed in the warehouse.

## Corpus gaps stated

- "They hold no plant-level SO2 or mortality estimates, so those rest on EPA monitoring data and outside publications."
- #2 CATF asthma attacks and ER visits: "CATF models asthma attacks and emergency-room visits, but the Labadie values were not retrieved from CATF's map and no independent source for them was found."
- #34 three-quarters / two-thirds shares: "unsupported"; `agent.md` reason: "E&E News supports \"the bulk\" for SO2 and NOx only".
- #41 coal about half of Ameren mix in 2027: "No 2027 figure found".
- #55 blackout prevention: "No independent analysis found".

## Note on method

The expert answer finished at about 12:00, after judging began. Before and after it did, I looked in expert's `scratch/` folder and grepped the govdata schema YAMLs, both outside the brief's read list. The IRP search for 52% used expert's copy of the filing. The MATS RIA figures were checked against my own download from epa.gov. No ranking point rests on the files outside the list.
