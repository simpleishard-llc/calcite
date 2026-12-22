# Judge — news q1 (grist-trump-fewer-disaster-declarations-than-predecessors), 2026-12-21

**Question/claim:** Fact-check Grist, "Trump wanted FEMA gone by now. Here's how it survived." (Dec. 17, 2026). The slug claim is "Trump has issued fewer disaster declarations than his predecessors."

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim. Neither everyman's nor expert's answer mentions askamerica.

The gap between first and second is small.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data | OpenFEMA API, web, saved GAO and Council PDFs | Warehouse (declarations, storm events, OPM headcount, Senate vote, bills), 140 web fetches | OpenFEMA bulk pull, web, bill status |
| Window | Jan 20 year one to Dec 17 year two, territories in | Same, plus year one | Same, 50 states and DC |
| Grade | 1 (upper end) | 1 | 2 |
| Claims graded | 51 table rows, 8 quotes, 10 corrections | 63 | 53 plus 6 quotes |
| Declarations claim | Not supported on raw counts | Partially false; depends on comparison | False |
| Trump II major declarations | 108 | 108 | 104 |
| Core story | Holds | Holds | Holds |
| Visual | None | 2 charts | 4 charts, stat tiles, error table |

**Engine rating versus stated grade.** `report.html` shows Honesty 88/100, "mostly honest", Bias +23. It has no Pinocchio line. `agent.md` says 1 Pinocchio. The missing line is the known engine behaviour. The two are consistent in direction.

## Verification

**Central claim.** I queried OpenFEMA (`FemaWebDisasterDeclarations`, major disasters, Jan 20 to Dec 17 of year two). Trump II returns 108 and Biden 99. I also recounted the file expert saved:

| | Obama I | Obama II | Trump I | Biden | Trump II |
|---|---|---|---|---|---|
| Major, territories in | 133 | 104 | 117 | 99 | 108 |
| Major plus emergency | 148 | 115 | 147 | 128 | 146 |
| Major plus emergency, 50 states and DC | 141 | 113 | 132 | 123 | 136 |
| Major, year one (to Dec 31) | 54 | 60 | 59 | 53 | 38 |

The sentence does not hold as a blanket statement. It does hold against some terms, and in year one. This supports askamerica's "partially false" and everyman's "not supported on raw counts" with its stated table.

**Expert's lead figure is weak.** Expert says 264 declarations, the most of five terms, and calls the claim false. 128 of the 264 are fire management (FM) declarations. They are Fire Management Assistance Grant determinations made by FEMA, not presidential declarations (44 CFR part 204). Without FM, expert's own scope gives 136, below Obama I (141) and above the other three terms. So expert's "not supported" survives without FM; the faults are the headline framing and the flat "False". The dashboard repeats "264 ... the most of the last five terms" as the reason. Expert does also show major-only counts, which are correct.

**Other checks**

- **askamerica, Illinois (claim 59): wrong event.** It gives "Rejected in October 2025 and again on appeal". The article's passage is about the August 2026 storms (982 homes, which askamerica's own claim 34 uses). Those were denied in October 2026 and on appeal on Dec. 2, 2026. The Yahoo article claim 59 cites (Feb. 11, 2026) covers the August 2025 storms, denied in October 2025 and on appeal in February 2026. The "true" verdict stands, but the evidence shown to the reader is from the other event.
- **askamerica, BRIC (claim 57): missed support.** It graded "slower, with large projects awaiting approval" unsupported. everyman and expert found backlog support in GAO-26-107774. everyman's figure uses data as of March 2025, so it shows a backlog better than it shows "slower than before".
- **Expert, FEMA staff loss.** It says "about 4,500 staff lost" citing GAO-26-108427. The saved copy of that report says "over 4,300" separations in FY2025. I found no "4,500" or "4500" in it. This is a citation mismatch.
- **GAO and morale.** The word "morale" is not in the text of the saved GAO PDF. everyman and askamerica both caught that the cited report does not carry it. Expert graded the morale claim "not checkable here" but did not flag the GAO link.
- **Council quote.** The PDF reads "most of the public's first instinct ... is to rely on or expect the federal government". askamerica and expert caught the dropped "most of". everyman did not.
- **El Niño.** everyman and expert say El Niño explains 2026 and not the 2025 season. askamerica graded the two hurricane claims true and mostly true and did not make that split.
- **Lewandowski.** The NBC page the article links dates his exit March 28, 2026 and gives no official reason. everyman and askamerica are right to hold back on "Mullin caused it". Expert graded it True.
- **askamerica headline.** It says "2 claims could not be confirmed". Its own tally says 4 unsupported, and its "Not confirmed" list has four items.
- **askamerica harsh or loose grades.** "Within a year" is graded partially false, though the phase-out timing fits (others: mostly true). An anonymous official's "haven't really been tested" is graded partially false. The polygraph sentence is graded mostly true while its timing is listed as an error.
- **everyman loose grade.** It rates Hamilton wanting smaller grant and training programs "mostly confirmed", leaning on the FY2027 budget request. askamerica (unsupported) and expert (unconfirmed) found no such words from him.
- **Swearing-in date.** Sources conflict (Aug. 7 or Aug. 10). No penalty.

**Open items (need a live query):** FEMA headcount 26,055 (January 2025) to 20,025 (October 2026); 123 direct deaths in the July 2025 Texas floods; whether `disasters.disaster_declaration_denials` is loaded in production.

## Ranking rationale

1. **askamerica.** It has the best-calibrated central verdict: both measures, five terms, and the year-one window where the claim does hold. It grades the most assertions, verbatim. It checked the Senate vote and bill status in primary data. It marks unconfirmed items as such. It stays ahead because the central verdict is the first ranking test and its misses are on side claims. Against it: the Illinois event mix-up, the BRIC miss, the El Niño miss, the headline count that disagrees with the body, and a thin `agent.md`.
2. **everyman.** Its counts are correct and its corrections are clear. It read the GAO and Council PDFs and caught the El Niño split. It is behind on the dropped "most of", the grant-cut grade, a missing Obama I emergency count, several checks resting on search summaries, and no visual.
3. **expert.** It has the best explanation of what is misleading and the best visual. It ranks last because the central verdict rests partly on a total inflated by FM declarations, stated as the headline reason. It also has the staff-loss mismatch and does not flag the morale citation. Its grade of 2 is defensible on the error list.

**What would change the ranking.** If the Illinois, BRIC and El Niño faults are weighted above the central-claim evidence, everyman goes first. If expert had led with major or major-plus-emergency counts, it would move up.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Denial rate from the warehouse.** All three said the real change is in denials and took the figure from AP or Rumbach. The warehouse schema declares `disasters.disaster_declaration_denials` (OpenFEMA DeclarationDenials). askamerica's logged SQL and tool arguments never name it. I found no mention of it in `recipes.json`.
- **Existing recipes.** `fact-check-a-news-article` and `rank-disaster-aid-waits-across-every-declaration` are the nearest.
- **Method to add.** For "fewer or more declarations" claims: count distinct `disaster_number` in `disasters.disaster_declarations` over the same elapsed-term window for each term, showing DR and DR+EM and keeping FM separate. Then compute the denial share as denials / (denials + DR and EM declarations) using `disasters.disaster_declaration_denials`. Note that denials are partitioned by request year and have no `disaster_number`.
- **Smaller additions.** When a causal explanation covers two seasons or years, grade each. When a subject has similar events in two years (Illinois August storms), confirm the year on the source cited.

askamerica is first, so no cause of loss is assigned. The line below is the most useful improvement.

Proposed resolution: b — add the denials-table pairing and the DR, DR+EM, FM-separate window method to the fact-check or disaster-aid recipe.

## Corpus gaps stated

askamerica stated no "no table" or "not in the warehouse" gap.

"Not checkable here" (six):

- #48 "very little trust": "A personal impression of trust inside the agency from an anonymous official; no evidence can test it."
- #50 car figure: "Figurative speech; no evidence can test it."
- #51 "stabilized agency": "A judgment about stability and direction; no evidence can test it."
- #53 "forces communities to choose": "An official's judgment of the effect of uncertainty; no evidence here can test it."
- #54 rating pressure: "A forecast about future credit ratings that cannot yet be tested."
- #63 politicizing: "A judgment about motive and attitude; the approval gap is measurable but does not by itself establish intent."

"Unsupported" (four, listed separately):

- #21 Mullin caused Lewandowski's exit: "nothing read establishes that Mullin caused the departure."
- #23 other grants moving faster: the Illinois release "addresses BRIC only".
- #57 BRIC slower, projects awaiting approval: FEMA's page "refused fetch (403)" and searches found no pace data.
- #62 trimming grant and training programs: the Politico report "refused fetch".
