# Judge — news q5, Grist "Switching to heat pumps could save Southern U.S. households $252 a year", 2026-12-06

**Question/claim:** Fact-check the Grist article (Matt Simon, Dec 1 2026) built on the RAP/ACEEE report "The Electric Furnace Fix": 7.85M households, $252 a year, 3-year payback, 31.3 GW, about 100 gas plants.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. A grep of everyman and expert agent.md for "askamerica" found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | RAP landing page, search snippets; PDF not opened | Full RAP/ACEEE PDF via find-in-page, Maine release via search, AccuWeather partial | Full RAP/ACEEE PDF, maine.gov release |
| Vintage | Nov 2026 report | Nov 2026 report | Nov 2026 report |
| Headline figures | 7.85M, $252, 3 yr, 31.3 GW, "more than 100 peakers" (about 313 MW each) | 7,848,502 homes, $252, $562 cost, 31,265 MW = 104 x 300 MW, COP 2.56 at 15F | 7.85M, $252, 7.85M x 4.0 kW = 31.4 GW, 104 x 300 MW, $94 FL to $449 OK |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 11 rows | 8 claims | 11 rows |
| Central claim verdict | Supported as modeled estimate | Mostly true (modeled average, framing broader than source) | True but a modeled mean; state range $94 to $449 |
| Visual | none | report.html with board | agent-report.html and dashboard PNG |

## Verification

Central claim checked at the RAP page (raponline.org/knowledge-center/electric-furnace-fix-heat-pumps-south/): 7.85 million families, 14 Southern states, about $252 per household, roughly three years payback, 31.3 GW, "more than 100 gas peaker plants". This supports all three arms' headline verdict (numbers match the report, framing is the issue). I did not open the PDF; the state range ($94 FL, $449 OK), $562 incremental cost and 104 x 300 MW plants are reported identically by askamerica and expert, who both read the PDF, and everyman's 313 MW per plant is consistent with 31.3 GW / 100.

Differences:
- everyman never opened the PDF. It marked the $300-700 premium, COP, and both quotes "not checkable here", though the PDF states the premium (askamerica p.23, expert p.~28). Fair calibration given its access, but it missed the state range as primary evidence (it used a secondary $342 MS and $343 TX figure).
- askamerica caught the COP 2.56 at 15F point (system COP about 1.9 with backup), which the others missed. It graded the ice-storm claim "unsupported" after trying; reasonable.
- expert caught Maine from the primary government release, the median payback (about 2 years), and the derivation 7.85M x 4.0 kW. It did not check Norway, AccuWeather, Wired in depth and said so.
- Neither askamerica nor expert extracted the two quoted authors as claims; askamerica put no quote claim in claims.json. everyman listed both quotes. Expert noted them as report authors. Minor miss for askamerica.
- askamerica graded Maine "true" from a search summary after a 403, and said so. Slight overreach but disclosed.

Engine rating (report.html) is 1 Pinocchio; agent.md states 1 Pinocchio. No mismatch. claims.json has 8 claims, all author_claims, 4 true or mostly true central items, 1 unsupported.

## Ranking rationale

1. expert: read the primary PDF, gave the state range and median payback, verified Maine at the government source, derived the GW figure, listed misleading-by-omission points, and added a dashboard. Most coverage with primary evidence.
2. askamerica: also read the PDF, correct on every number, added the COP nuance and $562 cost. Fewer claims (8), no quote claims, Maine from a search summary, and the warehouse added nothing. Ahead of everyman on primary evidence.
3. everyman: correct direction and honest limits, but never reached the PDF, so several claims were left "not checkable" or "plausible" that the others verified.

What would change the ranking: if the expert's Maine or p.28 page cite were wrong, askamerica and expert would be close; if askamerica had graded the quotes it would tie expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` was served and followed (find_recipe seq 1). The warehouse had no table for household heating type (orchestrator confirmed no ACS B25040 and no RECS; govdata-ops #1993 filed), so no warehouse-native check was possible for the central figures. Expert's extra items (Maine at the primary release, quoted-author handling, median payback) are web patterns; the recipe could say to extract quoted report authors as subject claims and grade them against the report byline, but that is covered by the existing recipe's claim-extraction step.

Classification: (a) data gap, the missing household heating-system table (ACS B25040 / RECS); the lag behind expert is otherwise small (quote claims omitted).

Proposed resolution: a — ingest a household heating-fuel table (ACS B25040 or RECS) so electric-resistance household counts can be checked in the warehouse (govdata-ops #1993).

## Corpus gaps stated

- "AskAmerica has no table on household heating-system type, heat pump costs or winter peak by home. search_catalog returned only electricity prices and sales, utility winter peak, and heating oil/propane prices. Verification therefore rests on the primary RAP/ACEEE report."
- Ice-storm claim graded "unsupported": "no source quantifies simultaneous furnace demand" (search_catalog "Southern ice storm winter peak" returned nothing usable).
- "Not graded in depth: the Guardian, Wired, other Grist pages and AccuWeather, which loaded only partially." (fetch limitation, not a corpus gap)
