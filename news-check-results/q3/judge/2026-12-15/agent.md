# Judge — news q3, Hechinger Report "At colleges, the holidays are dropout time for hundreds of thousands of students, especially freshmen", 2026-12-15

**Question/claim:** Fact-check the Hechinger Report piece (Jon Marcus, Dec 14, 2026): "1 in 7 freshmen won't come back." Central claim: about 1 in 7 fall 2024 first-years (about 372,000) left by the end of the first semester, and nearly 1 in 4 were gone by the next fall.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design. Grep for "askamerica" in the everyman and expert answers (agent.md, and expert agent-report.html) returned no hits. Neither unaided arm cites askamerica.ai.

Orchestrator facts used: askamerica first delivered a single-shape rating, was resumed, and re-delivered the split shape (6 fidelity, 8 author claims); the final files on disk were judged. The flat 0.335 Tennessee State retention value in edu.college_scorecard is a real warehouse defect (govdata-ops #1508). The warehouse has no per-year IPEDS retention table (filed as govdata-ops #2145); the expert arm used IPEDS retention directly.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only. WebFetch gave a summary of the article, not the text (stated as a limitation). NSC, Genio, Gallup searches | Warehouse queried; it has no NSC persistence table. NSC, Genio, Gallup, TSU search snippets | Web plus shell. NSC press release and blog, Genio (two editions), Urban Institute IPEDS API for TSU, WICHE, IIE |
| Vintage | NSC June 2026; Genio Sept 2025 | NSC fall 2024 cohort; Genio $4.85B / $10.72B; Gallup 2024 | NSC June 2026; Genio 2026 ($10.31B / $4.67B) and older edition; IPEDS cohorts F18-F23 |
| Headline figures | 86% to spring (about 14%); 77.1% to fall (about 23%) | 85.8% to spring, 14.2%, about 372k; 77.1% to fall, 22.9% | 14.2% (372,000 / 2.62M); 22.9% by fall; retention at starting institution 83.2% / 69.1% |
| Overall Pinocchio grade | 1 | 1 (engine report.html also says 1; matches agent.md) | 1 |
| Claims graded | 9 rows (about 4 supported or partly, 5 not checkable or not checked) | 14 records: 6 fidelity, 8 author claims; 8 author claims graded, 0 not gradable | 30 items: 9 verified, 7 imprecise, 3 misleading framing, 11 not checkable |
| Central claim verdict | Supported (rough) | Mostly true, with a framing note (NSC counts all beginning students, not departures at the holidays) | Verified, high confidence |
| Visual | None | Engine report.html (honesty 75, bias +30) and dashboard.png | agent-report.html with agent-dashboard.png |

## Verification

Central claim. I fetched the NSC blog post on the June 2026 persistence report. It gives about 2.62 million fall 2024 entrants, nearly 86% enrolled in spring 2025, 83.2% retained at the same institution, more than 77% persisting to fall 2025, and 69.1% retained at the starting institution. 14.2% of 2.62M is about 372,000. This supports all three arms: "1 in 7" and "nearly 1 in 4" are right (22.9% is about 1 in 4.4). Askamerica and expert both add the right caveat that NSC data cannot isolate winter-break departures.

Number checks (commas and percent signs stripped). Askamerica "85.8" vs NSC "nearly 86": consistent. Askamerica "77.1" vs everyman "77.1" vs NSC "more than 77": consistent. Genio "$4.85B" and "$10.72B" appear in both everyman ($10.72B) and askamerica; expert found the newer 2026 edition ($10.31B / $4.67B) and said "approaching $11 billion" matches the older edition. That is the sharpest cost check of the three; I did not re-fetch Genio.

Other claims.
- Transfer share ("13 percent of undergraduates"): askamerica graded it mostly false (NSC: 13% of non-freshmen undergraduates). Expert reached the same point (13.1% of continuing and returning undergraduates) and also noted the aside misleads because NSC persistence counts transfers as persisting. Everyman did not check it.
- Tennessee State. Askamerica graded "49% true" from a search snippet of TSU's own persistence update (PDF returned 404, "document not read") and graded the 21% / 13% as mostly true from the same snippet. The snippet-based grade is thinner than "true" implies. Its point that 49% was an outlier against 17% leaving in 2022 and 2023 is useful but rests on the same snippet. Expert used IPEDS fall-to-fall non-retention (F18-F23: 36, 35, 47, 38, 40, 67%) and left 21% and 13% as not checkable, saying IPEDS is not directly comparable to the term-to-term figures. Everyman marked all of it not checkable.
- Gallup reasons: askamerica found that Gallup 2024 puts work conflicts (81%) second after cost (87%), not stress; this is a concrete contradiction of the article. Expert found the 87% cost figure and different stress and mental health shares but called the ranking not checkable. Everyman said only "partly confirmed".
- "Less than 60 percent likely to return in five years": askamerica "unsupported" after checking the cited Gallup page and release; expert "not reproducible"; everyman "not confirmed". All three agree.
- Context claims (WICHE peak, international enrollment drop, DEI cuts): only expert checked them (WICHE and IIE verified).
- Everyman's article text came from a summary, and it listed a different headline ("heading home for winter break. 1 in 7 freshmen won't come back"). It states this limitation honestly, but its claim list is shorter and it marked claims 7 and 8 "not individually checked" or "anecdotal".

Askamerica rating check. claims.json holds 14 records. report.html shows "Rating: 1 Pinocchio", honesty 75, bias +30, "8 claims graded, 0 not gradable, 6 fell short". agent.md states 1 Pinocchio, honesty 75, bias 30. No mismatch.

Askamerica warehouse use. It ran a warehouse query and found edu.college_scorecard carries a flat 0.335 retention for Tennessee State in every year 2018-2026 (a real defect, #1508), and said it cannot test the claims. That was handled correctly: it did not use the value as evidence.

Calibration. Askamerica graded the TSU 49% "true" and 21% / 13% "mostly true" without reading TSU's document. That is a gradable-where-evidence-was-thin call. Expert avoided it. Everyman over-used "not checkable here" (Tennessee State, Gallup shares) where a search for NSC, Gallup and Genio would have helped.

## Ranking rationale

1. expert. Widest coverage (30 items, with quotes and interviews listed as not checkable), primary-source numbers for every national claim, caught the Genio edition mismatch, used IPEDS for TSU and said plainly why it could not test 21% and 13%. Did not grade unreadable claims. Weakness: left the Gallup reason ranking as not checkable when askamerica showed it contradicted.
2. askamerica. Correct central verdict, structured claim records with sources, caught the transfer denominator, caught the Gallup ranking contradiction, and the engine rating matches the stated grade. Weaknesses: TSU grades rest on a search snippet of an unreadable PDF; it did not check the context claims; no per-year retention data in the warehouse.
3. everyman. Correct central verdict and honest about its limitation, but built from an article summary, missed the transfer error, did not check the Genio edition or the Gallup ranking, and passed several claims as "not checkable" or "not individually checked."

What would change the ranking: if TSU's persistence PDF confirmed the 17%, 17%, 49%, 21%, 13% series, askamerica's TSU grades would stand and it would close to the expert on precision. If the expert's Genio 2026 figures proved to be the edition Hechinger used, expert's edge would grow.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Existing recipe: `fact-check-a-news-article` covers extracting every claim and testing at the article's grain. Nothing the unaided arms did was missing from it in method. The patterns the expert used that askamerica did not reach:
- Checking context claims (WICHE graduate peak, IIE international enrollment). The warehouse has education tables that could cover some of this; the recipe could remind the checker to extract and test background trend claims, not only the headline ones.
- Using IPEDS first-time full-time retention by cohort for a named institution. The warehouse has no per-year table for it (#2145), so this is a data gap, not a recipe gap.
- Comparing vendor-report editions (Genio 2026 vs earlier) before grading a vendor figure. This is a web method; a recipe note to compare editions is cheap.

Askamerica is not #1. Cause: the missing per-year IPEDS retention table meant it could not test the TSU claim in the warehouse and fell back to a search snippet; the retention table it did find (edu.college_scorecard) is defective.

Proposed resolution: a — no per-year IPEDS retention table in the warehouse (govdata-ops #2145) and a flat repeated retention value in edu.college_scorecard (#1508) left the Tennessee State claims untestable at the warehouse.

## Corpus gaps stated

- "No warehouse table holds NSC persistence by term." (askamerica method notes)
- "edu.college_scorecard carries a flat 0.335 retention value for Tennessee State in every year 2018-2026, which cannot test these claims."
- Tennessee State 49%: "Matches the snippet of TSU's own series; document not read." The PDFs returned 404.
- "Interview quotes have no published source and were not graded."
- Gallup five-year return: "unsupported," "no five-year figure found" in the cited page or release.
- Caregiving and lost-interest shares: "appear in neither Gallup release I found."
- The Washington Post link is a homepage and returned a redirect.
- Source-audit note: "the relay of Tennessee State's 49% ... (true, but the document was not read)."
