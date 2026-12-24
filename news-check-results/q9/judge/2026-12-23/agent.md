# Judge — news q9 Roll Call, the end of Trump judicial confirmations, 2026-12-23

**Question/claim:** Fact-check https://rollcall.com/2026/12/22/end-era-trump-judicial-confirmations

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim. A grep of the everyman and expert answers for "askamerica" found nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | CRS R45622, U.S. Courts list, Congressional Record PDFs, releases; Wikipedia for president totals | FJC warehouse table, roll-call table, nominations table, releases, Record, Wikipedia | FJC export, Senate roll-call XML, congress.gov API, Record, releases |
| Window | divided government 1977-2020 (CRS) | confirmations by Congress, 99th-119th | 1987-2026, plus first two years of each term |
| Headline figures | 64/14; 310+3; Obama 327; Biden 234; 20 | same; 34.7%; 76.7 days | same; 34.7%; 78 days; Obama 305 at six years |
| Overall grade | 1 Pinocchio | 1 Pinocchio (agent.md) | 1 Pinocchio |
| Claims graded | 29 table rows plus 6 "not checkable" bullets | 30 entries in claims.json | 32 rows |
| Central claim (last nominees confirmed, dry spell possible) | True | True | True |
| "Few get through in divided government" | Overstated | Partially false | Overbroad |
| Van Hollen quote | Misplaced | Mostly true | Misleading |
| Visual | none | 2 charts and 1 stat card; no grade, no mark of which Congresses were divided | board with verdict, 4 charts, problem table |

## Verification

**Central claim.** Senate roll call 338 (senate.gov XML) reads Dec. 20, 2:50 a.m., Gregory Todd Butler, 5th Circuit, confirmed 51-47. All three arms are right. The "dry spell" part is a forecast. All three treat it as possible, not proven.

**Totals.** I downloaded the FJC export. Per-court appointment counts are Trump 238 district + 68 appeals, Obama 268 + 55, Biden 187 + 45. With the trade court (labelled "Other" in the export) these give the 310, 327 and 234 that all three report (the trade-court counts of 4, 4 and 2 are taken from the arms' answers).

**Divided government.** FJC district plus appeals by Congress: 100th 83, 101st 70, 102nd 119, 104th 73, 105th 99, 106th 72, 110th 68, 114th 20. This supports all three arms: the article's wording fits 2015-16 and not divided government generally. askamerica's series matches within one judge. Only expert also reports the House-only divided Congresses (116th, 118th) as a separate test.

**Van Hollen.** The Dec. 19 Record (S6771) says "so many of the nominees that were confirmed in this Senate ... more corruption and more doing the bidding of the President of the United States at the expense of the American people." The article applies this to judicial nominees, with an "upholding the law" contrast. The passage is about nominees already confirmed and goes on to the administration's record. everyman and expert call this misplaced. Just before the quote he contrasts the nominees' oath to uphold the Constitution with carrying out the President's demands, which partly supports the article's contrast, and askamerica says so in claims.json. It names the same problem but grades it "mostly true", which is lenient.

**Thune "petty politics".** The Dec. 8 Record passage is about confirming batches of nominees and says Democrats dragged out "every single nominee". He turns to judges afterwards. everyman flags it as a fault but says it was about civilian nominees; "every single nominee" would include judges, so askamerica's "nominees generally" is the closer reading. askamerica notes "nominees generally, mainly civilian" but grades it true and leaves it out of its faults. expert grades it plain True and misses the point.

**Democrats' stance.** The Yahoo piece reports that Schumer "has vowed that Democrats will prevent 'MAGA justices' from getting confirmed to any of the courts" and has stopped short of refusing a Supreme Court pick. everyman and expert report a Schumer warning. askamerica requested that URL (calls.jsonl seq 52), then graded "have not said outright" true on the Whitehouse release alone and did not report the warning. Its Limits section does disclose that the verdict is not based on a review of every Democrat's statements.

**askamerica citations that do not support their claim.** These are provenance errors. The numbers themselves are right, from the warehouse table.
- Obama 327 / Biden 234 cites the Dec. 19 Congressional Record. The full issue contains no "234", and its only "327" is a diabetes cost figure.
- "Just 20" for Obama 2015-16 cites the same Record. A search of it for "just 20" found nothing, and its Obama mentions do not give the count.
- 310 lower-court judges (and 64/14) cites Grassley's Dec. 2 release. The release says "300"; it has no 310, 327 or 234, and it predates the final confirmations.
- "More than four dozen expired" cites the Wikipedia page "Divided government in the United States". The page has no occurrence of "nomination", "returned" or "expired". The Obama slowdown claim cites the same page, which at most supports the Senate changing hands, not the slowdown.

A reader who follows these links will not find the figures. The report presents them as "Independent evidence" / "Checked against".

**Other askamerica points.**
- Its active-bench SQL filters on court type 'U.S. Court of International Trade', but the export labels that court "Other", so the filter matches nothing. "293 of 845 lower-court judges" is district plus appeals only. With the trade court it is 296 of 854, as expert says. The "with the Supreme Court" figure of 296 of 854 is district, appeals and Supreme Court, again without the trade court. The share (34.7%) does not change.
- It rates Fragoso's filibuster account "unsupported" and lists it as a fault. This is a causal reading of history from an interview. Delays rising in 1995-2000 does not refute that later filibusters added to the path, and askamerica's own reason says the data cannot settle the cause. The other two arms left it uncheckable. This is over-grading.
- It grades "expired in 2017 when Trump's first term began" true. The nominations were returned Jan. 3 and the term began Jan. 20. expert and everyman both note this (minor).
- Engine rating: report.html shows no Pinocchio grade, only per-party scores (author "Honesty 96/100"). The "1 Pinocchio" in agent.md has no counterpart in the report. The dashboard shows no rating either.
- agent.md ends with a 127.0.0.1 link that only works on the run machine.

**Other arms.**
- everyman's president totals rest on Wikipedia, a secondary source (it says so). It did not test the "fastest pace" figure. It says it could not extract the whole article in one pass.
- expert's pace comparison shows Bush 41 at 77 days against 78 now on the first-two-years window. It discloses this on its board. Its Cruz and Welch side sources were search excerpts, which it says.

No headline number in any arm is fabricated. No stale vintage or wrong-table pick was found.

## Ranking rationale

1. **expert.** Correct figures from official files. Widest ledger. It adds the equal-tenure comparison (Obama 305 at six years), the first-two-years volume and speed comparison, the House-only divided Congresses, the Grassley venue problem and the Jan. 3 date slip. Its miss is the context of "petty politics".
2. **everyman.** Strongest on quotes in context: it raises both the Thune and Van Hollen problems (the Thune point somewhat overstated), plus the missing Schumer statements. It used CRS for divided government and stated its limits plainly. It is weaker than expert on data depth and leans on Wikipedia for totals.
3. **askamerica.** A close call with everyman, since askamerica has the stronger primary data on totals and pace. The counts, the by-Congress series and the pace calculation are good, and it computed more than everyman did. It falls below everyman because several of its "independent" citations do not contain the figures, it softens the Van Hollen fault, it keeps "petty politics" out of the faults, it omits the Schumer warning after requesting a page that carries it, and it lists an interview opinion as a fault.

**What would change the ranking.** askamerica would move above everyman if each cited URL carried the figure it is attached to (or the claim cited only the warehouse table), and if it reported the two quote-context problems and the Schumer warning. everyman would pass expert if expert's miss on "petty politics" were weighed above its data depth.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Cause: sources are attached to claims without checking that the page contains the figure, and quote context was under-graded. It did not skip web search (76 fetches in calls.jsonl) and the warehouse numbers are sound.

## Recipe check

- `fact-check-a-news-article` covers who issued a statement and whether quoted words exist. A grep of it for "surrounding", "passage", "said about", "refers to" and "out of context" found nothing, so it has no step on what a quote was said about. A broadening is warranted: for each quoted fragment, `web_fetch` with find on the phrase, read the surrounding passage, and state the object the speaker meant. If the article attaches the words to a different object, grade no higher than "partially false". everyman did this for Thune and Van Hollen.
- Equal-tenure comparison (expert): when a piece compares presidents' totals over different spans, count from `officials.federal_judges` (stack the six appointment column groups; include court type 'Other' for the trade court) at the same number of days from inauguration.
- Divided government: split opposed-Senate Congresses from House-only ones (expert). Same table.
- Source attachment is better enforced by the tool than by a recipe: at `deliver_report` / `preview_report`, for each claim with a numeric value and a listed source URL, check the fetched text of that URL for the number (commas stripped). Warn or refuse when it is absent, or show the source as background instead of "Independent evidence".

Proposed resolution: c — add a guardrail at report build time that rejects a claim's cited URL when the fetched page does not contain the claimed figure.

## Corpus gaps stated

No "no table", "coverage gap" or "not in the warehouse" statement. Limits and "not checkable here" items:
- "congress.gov refused the fetch (403), so the Butler vote rests on the warehouse roll call."
- Fragoso, "good run... done for the foreseeable future": "A personal judgment and a forecast; no evidence can test it today."
- Fragoso, rulings for decades: "A forecast about rulings decades ahead that no present evidence can test."
- Fragoso, political mandate: "Figurative speech and a belief about political mandates that no evidence can test."
- Cruz: "A stated worry about future events that no evidence can test."
- Welch: "Figurative judgment of nominee quality, not a claim of fact that evidence can test."
- Whitehouse, "quality of the nominee": "A statement of his own intentions that no evidence can test today."
- Schatz: "A statement of personal intention that no evidence can test."
- Grassley venue: "the venue is unconfirmed, not disproved."

Open items: none need a live warehouse query.
