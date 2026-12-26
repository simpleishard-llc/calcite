# Judge — news q10 (Canary Media: Trump keeps Minnesota coal plant open), 2026-12-25

**Question/claim:** Fact-check Jeff St. John's 21 December 2026 article on the DOE order keeping Sherco Unit 1 available, including its statement that NERC found the region at "normal risk" this winter and for most of the next five years.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided answer (everyman, expert) mentions askamerica or cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 35 rows | 31 (claims.json) | 41 rows, one of them opinion |
| Central news (DOE order) | True; availability, not running | Mostly true; same point | True; same point |
| NERC "this winter" | False as a rating ("Other Reliability Risks") | "Broadly right" | Mostly true; names the "Other Reliability Risks" label |
| NERC "five years" | Misleading | Partially false | False |
| $720 million | Not checkable here | Unsupported (unconfirmed) | Misleading (counter rebuilt from an archive copy) |
| Data used | Web, NERC and DOE PDFs | Web plus EIA-860, EIA-923, U.S. Code | Web, PDFs, EIA and EPA APIs |
| Vintage | DOE orders, WRA 2026-27, LTRA 2025 | EIA through Oct 2026; same NERC set | EIA through Oct 2026, EPA through Sep 2026 |
| Visual | None found | Report page with chart, dashboard | Dashboard and report page |

## Verification

Checked by me from the primary PDFs.

- **Five years.** NERC 2025 LTRA, PDF p.15: "MISO (Normal Risk 2026| Elevated Risk 2027| High Risk 2028– )". The April 2026 sensitivity case gives elevated in 2027 and normal in 2028-2030 "with the on-time addition of all ERAS projects", and says two battery projects (650 MW) counted in it have withdrawn. All three arms report this correctly. It supports expert's "False" most directly. "Partially false" and "Misleading" are defensible, since the linked sensitivity case does show mostly normal years.
- **This winter.** WRA 2026-27, Table 6 (report p.13): MRO-MISO as a whole is coloured "Other Reliability Risks", and "Normal" is the prior year's rating. Figure 1 (report p.3) shows northern MISO, which includes Minnesota, as "Normal Risk", with "Localized Transmission Constraints" hatched only in the south. Key finding 3 (report p.4) places the at-risk load pockets "in the south part of MISO". The article speaks of "the upper Midwest region served by the facility", so its winter statement is substantially right. expert's "Mostly true", with the label disclosed, is the best call. askamerica's "Winter part is broadly right" holds, and its report notes the southern load pockets, but it never names the MISO-wide category. everyman's "False as a rating" goes too far: it reads the area-wide label and not the map.
- **DOE order.** "take all measures necessary to ensure that Sherco Unit 1 is available to operate", with economic dispatch only in needed hours; Unit 1 765 MW, Unit 3 938 MW. All three match. The order cites NERC's high-risk finding, as askamerica and expert say.
- **everyman, TVA.** everyman says the Cumberland order delays a Unit 1 retirement "set for end-2026". That was the 2023 schedule (Unit 1 end-2026, Unit 2 end-2028). The TVA board reversed it in February 2026, and the order speaks of a plant "previously slated for retirement by December 31, 2028". everyman used a superseded date when it questioned the count of seven.
- **everyman error, battery.** everyman says the 600 MW battery is "proposed; I found no final approval". The Minnesota PUC bulletin dated 26 May 2026 approves its site permit. askamerica is right. expert writes "June 2026", a month late.
- **$720 million.** I could not load Sierra Club's page (redirect loop) or the archive copy. The latest figure my search returned was "over $546 million" (September). everyman says "Not checkable here". askamerica says "unconfirmed, not shown false" and gives $552 million (14 September) and more than $600 million (mid-November), which is better evidence. Its label, "unsupported", is awkward, since the engine defines it as "no evidence offered and none found" and the article names and links the estimate. expert's "Misleading" rests on a rebuild of the counter that I could not check (open item).
- **askamerica warehouse figures** (Centralia zero January-October, Schahfer coal zero or negative March-October) agree with expert's EIA API pull. No live query is needed to settle the ranking.
- **Rating match.** agent.md and report.html both say 1 Pinocchio, so there is no mismatch. The log shows a preview that said "Two Pinocchios" was refused because the engine computed 1 (calls.jsonl seq 63). The arm had declared the framing finding with `central_claim: false`, which sets a floor of 1; `true` sets 2.
- **Headline.** The engine headline calls the article's claims "very biased and mostly accurate". Most of the errors behind that are one-unit-versus-plant wording and similar. It reads much harsher than the 1 Pinocchio beside it.

## Ranking rationale

1. **expert.** Right central verdict, both NERC documents read, the winter label disclosed and weighed against the map, availability point made, and the only arm to trace the $720 million to a counter. Widest coverage. Weak point: the $720 million rebuild is unverified here.
2. **askamerica.** Five-year finding set out clearly in a year-by-year table, winter graded correctly for the region, battery approval right, warehouse checks on Centralia and Schahfer sound, and lower cost figures supplied for the $720 million. Its weak points are the 1 Pinocchio grade, the unnamed winter category, and some generous or odd grades: "true" for the conflict-with-earlier-determinations claim while confirming only Sherco, and "mostly true" for Mulhern's "safe to close" quote while its stated fault concerns later NERC risk.
3. **everyman.** Reads the primary NERC tables and grades 2. It over-grades the winter statement, calls the approved battery only proposed, and uses a superseded TVA date.

The gap between second and third is narrow. everyman's grade is closer to what I would give. askamerica has the better winter call and fewer factual slips.

**What would change the ranking:** everyman would pass askamerica if the overall grade were weighted above the claim-level errors. askamerica would draw level with expert with a 2 Pinocchio grade and the winter category named.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- `fact-check-a-news-article` (served to the arm) covers reading the named document, conditions on a figure and official-versus-relayed estimates. The arm followed it on the sensitivity case. I found no line in it on ratings shown by colour.
- Secondary, process only: when a piece quotes a categorical rating from an agency report, name the category printed for that area and period, then check the report's map and area notes for the sub-region the piece means. Rating tables may mark the category by cell colour, so extracted text carries no value.
- From expert, lower priority: when an advocacy total is a running web counter, look for its method (rates and start dates) before grading.
- The warehouse has no NERC assessment table that the arm found. That did not change the ranking, since the arm read the PDFs.

Cause class: (c), guardrail at the point of use. What separates askamerica from expert is mainly the grade. The arm wrote "Two Pinocchios", and the preview was refused (seq 63) because its `central_claim: false` set a floor of 1. The `central_claim` text in McpServer.java says "the central claim or the headline that states it". It does not say how to treat a failure in the piece's own rebuttal of the action it reports. A sentence at that parameter would settle it: state whether an omission that guts the piece's main counter-evidence counts as central.

Open items: (1) the Sierra Club counter total near 21 December; (2) a maintainer decision on the scoring definition. The recipe says to mark the headline assertion central, so `false` follows the current rule.

Proposed resolution: c — define at the `misleading_framing` parameter whether a flaw in the piece's main rebuttal counts as `central_claim`, after the maintainer decides which way.

## Corpus gaps stated

- "$720 million": "The only page found carrying $720 million is a reprint of this same article, which is not independent evidence." (`why_not`; the warehouse search was "ratepayer cost of DOE 202(c) must-run orders coal plants", with no table cited.)
- Sherco unit split: "Sherco is plant-level: EIA-923 does not split Unit 1 from Unit 3."
- Two claims graded "not checkable here" as opinion, not as warehouse gaps: "Dirty and expensive is an evaluative characterisation used loosely, a judgement no single test settles"; "A judgement of how thoughtful a transition was, which no evidence can rank."
- No "no table" or "not in the warehouse" statement found.
