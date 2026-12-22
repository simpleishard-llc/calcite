# Judge — news q5 (usmef-beef-exports-october-highest-since-march), 2026-12-21

**Question/claim:** Fact-check "Ag Matters: October Beef Exports Higher, Pork Rebounding" (951thebull.com, 2026-12-17).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim. A search of the everyman and expert files for "askamerica" found nothing, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | USMEF releases, trade press, search excerpts for Mar/Apr | USMEF releases, ERS December outlook, Census-based warehouse tables | USMEF releases, ERS, FAS, NASS, OPORMEX, transcribed audio |
| Window | Mar-Oct 2026, year-ago, year to date | same, plus Oct 2024 and Sep-to-Oct 2015-2025 | same, plus Sep-to-Oct seasonality and ex-China |
| Grade | 1 Pinocchio (mild) | 0 Pinocchios | 1 Pinocchio (low end) |
| Claims graded | 14 (12 true, 2 not checkable) | 15, all true | 12 printed, plus about 22 spoken |
| Central claim | true | true | true |
| Audio | not checkable | stated as unverified in prose | transcribed and graded |
| Visual | none | board and report | board and page |

## Verification

Central claim, checked against USMEF pages:

- October 2026 (latest export results): "October beef exports totaled 94,099 metric tons (mt), up 1% from a year ago", value $826.5M, up 9%. Pork "244,301 mt in October, down 8% from a year ago", value $653.6M, down 14%. January-October pork 2.4 million mt, down 0.6%, value $6.71B, down 3%.
- October 2025: beef 93,448 mt and $759.5M, pork 264,657 mt. So beef was +0.7% and +8.8%, pork -7.7%.
- March 2026: beef 97,731 mt and $844.7M. May 2026: beef 91,925 mt and $818.1M, pork 245,874 mt. These support "highest since March" for beef and "highest since May" for pork. April and June-September were checked only through the arms, which agree with each other.

All three verdicts on the printed numbers are supported.

- **Grade.** The difference between 0 and 1 is a judgment about omissions. All three arms report the two main ones: beef volume for January-October down 6% (896,559 mt), and October pork value down 14%. I find 1 the better grade. The piece gives the year-to-date decline for pork but not for beef, under a "beef higher" headline. askamerica calls the piece "balanced" while listing these omissions, and set `misleading_framing` to `applies:false`.
- **Rating match (askamerica).** `report.html` says "0 Pinocchios" and `agent.md` says 0. No mismatch.
- **askamerica evidence defect.** In `claims.json`, the warehouse value attached to "pork below last October" compares October 2025 with October 2024. It does not test the claim. The verdict rests correctly on ERS and is true by USMEF.
- **askamerica primary sourcing.** Year-ago figures are cited to a FarmWeek story rather than USMEF's October 2025 release. The numbers match the release.
- **expert, Guatemala.** The release does say a 13th consecutive volume record is expected. Grading Halstrom "contradicted" goes further than that supports: he may have meant value or scale, which expert concedes. The quote rests on machine transcription that I could not check.
- **expert, Taiwan.** October volume down 16% is confirmed. The growth he describes holds year to date, so "misleading" depends on reading the clip as about October only.
- **expert vintage.** It cites the October ERS outlook (ldp-m-388). askamerica used the December one (ldp-m-390).
- **everyman.** Several monthly figures come from trade press and, for March and April, search excerpts. The March figures match the USMEF release.

Open item for the orchestrator (needs a live query): askamerica's warehouse rebuild of March-September values, and its Sep-to-Oct pork rise for 2015-2025 (median 10.4%). expert's ERS series (mean +10.8%, up every year) points the same way. Neither affects the ranking.

## Ranking rationale

1. **expert.** It is the only arm that graded what Halstrom says in the two clips, which is most of the piece's attributed content. It also found that the beef year-over-year rise turns negative without China (89,979 vs 92,864 mt, -3.1%), which follows from its own figures. Its interpretive verdicts on Guatemala and Taiwan are the weak points.
2. **askamerica.** It matches everyman on the printed claims and on the main omissions. It has stronger evidence: USMEF monthly releases, the December ERS outlook, a warehouse cross-check, the seasonal pattern and a two-year base. Its weaknesses are the 0 grade with "balanced", and grading the Halstrom row "true" while the clip was unheard. The audio gap appears in prose, not as its own "not checkable" rows.
3. **everyman.** Accurate and concise, with a defensible 1 and clean "not checkable here" rows for the audio. It has thinner sourcing, no seasonal test and no independent compilation.

The second-place call is close. everyman is better on calibration and, in my view, on the grade. askamerica is better on evidence and context.

**What would change the ranking:** if calibration and the grade are weighted above evidence, everyman moves ahead of askamerica. If expert's transcript proved wrong on the quoted words, askamerica could move to first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article`. It already says an omission that changes the conclusion counts in the rating. It has no guidance on attached audio or video.
- Optional addition: when clips cannot be heard, give each a "not checkable here" row and do not grade the speaker's attribution "true".
- Optional addition, from expert: for a year-over-year change in a trade total, break it down by destination to see whether one market drives it. Warehouse method: `econ.trade_exports`, group by partner country and month for the product's HS-6 codes. That table ends at September 2026.
- What decided first place was transcribing the audio with a shell and local Whisper. askamerica tried both mp3 files with `web_fetch` and could not transcribe them.

Proposed resolution: d — expert had a shell and local transcription; no warehouse change would have altered the order.

## Corpus gaps stated

- "The warehouse's trade tables end at September 2026 (monthly value) and 2025 (agricultural quantities), so October 2026 was checked against sources outside it."

Related, not stated as gaps:

- Tool limit: "The two mp3 files could not be transcribed."
- Side defect: `describe_table` on `ag.agricultural_exports` returned "its column metadata is missing" (`calls.jsonl` seq 13). The table still answered queries.
