# Judge — news q10 mississippi-today-teacher-vacancies-halved (Mississippi Today, 2026-12-17), 2026-12-20

**Question/claim:** Mississippi Today (Devna Bose, 2026-12-17) says fewer than 2,000 teaching positions are vacant, about half of last year (1,650 teacher, 2,925 all staff vs nearly 7,000), and credits the pay raise and Teacher Residency funding. It also cites 648 vacancies in the 2nd Congressional District and nearly a fifth in special education. Fact-check it and grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both start with 123456789 and end with 987654321 (OK). Grep of the everyman and expert answers for "askamerica": no hits. askamerica ran the product's own news prompt (no fingerprint applies).

Article access: mississippitoday.org returned 403 to all arms. askamerica alone read the full text, through the 2026-12-19 Wayback capture (calls.jsonl seq 3). expert saw the search summary and syndicated copies (Tippah News, NewsBreak, News USA Today); its Wayback attempt failed. everyman saw a search summary only. mdek12.org returned 403 to all arms. All three used press copies of the MDE release.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article read | search summary | full text (Wayback) | summary + syndicated copies |
| Data used | WXXV, WJTV, Mississippi Monitor copies of MDE release | WXXV, SuperTalk, WTWZ, MS Today Dec 7, DeSoto County News, Cornell/Magnolia Tribune; search_catalog x3 (no hit) | WXXV, WJTV/Yahoo, Tippah News, News USA Today, NewsBreak |
| Headline figures | 3,815 to 1,650.5 (-56.7%); 6,907 to 2,925.5 | same; prior year 2.3x current | same; district drops sum 2,164.5 = 3,815 - 1,650.5 |
| Claims graded | 7 (1 not checkable) | 11 (6 true, 3 mostly true, 2 unsupported) | 6 groups (1 not checkable) |
| 648 / District 2 | not covered | unsupported (not in any source read) | "reported by two outlets", "most" unverified, medium |
| Special ed ~1/5 | not covered | unsupported (MDE PDF 403) | not checkable here |
| Overall Pinocchio | 0, provisional | 0 | 0, provisional |
| Visual | none | report.html: claims table; board SVG is 584 chars, no chart content | agent-dashboard.png: 5 tiles, before/after bars, district-drop bars; agent-report.html |

## Verification

Central figure: I fetched the WXXV copy of the MDE release (wxxv25.com, "57% decline"). It states teacher vacancies fell "from 3,815 in 2025-26 to 1,650.5 as of Nov. 17", all staff "from 6,907 in 2025-26 to 2,925.5", survey Aug 12 to Nov 17, 2026, and district teacher-vacancy decreases D1 307, D2 751.5, D3 457, D4 649. All three arms report these values correctly. The release quotes Evans: "...is paying off". It has no special-education share and no 648 figure. mdek12.org and the Wayback capture were not reachable from my side (Wayback blocked to my fetcher), so I did not read the MDE PDF or the article directly.

648 and one-fifth: the Tippah News syndicated copy (Dec 18, credits Mississippi Today) contains "The largest number, 648, was in the 2nd Congressional District" and "nearly one-fifth of remaining vacancies were in special education". That confirms the article says both. No arm verified either against MDE. askamerica graded both "unsupported" with the 403 named; correct calibration. expert's "reported by two outlets" for 648 rests on copies of the article itself, which is circular, though it labels "most" unverified and confidence medium. everyman did not cover either claim.

- Penalties: everyman graded the MDE release's Evans quote ("...is paying off") without confirming the article uses it, and said so. The Tippah copy has no "paying off" (only a paraphrase of Evans on retirees); askamerica's full-text read gives "It was a hit". expert's 648 tile is labelled "MDE-derived, secondary", but 648 is not in the MDE release copy I read; it comes from copies of the article, so the label misstates its source. expert cites NEA average $53,704 and askamerica about $55,000, both without opening the NEA table; both say so. I did not check either.
- Coverage only askamerica has: "twice as many" understates a 2.3x ratio; five-year (not one-year) basis of the salary-satisfaction items; $2,000 raise vs $5,000/$6,000 proposals; outdated 2024-25 PDF link in the article; COVID-funded roles noted in the article body.
- Coverage only expert has: Van Cleve attribution and science-of-reading licensure; position cuts after federal relief ended as an alternative cause.

## Ranking rationale

1. askamerica. Only arm that read the article, so its claim list is the most complete (11 claims, verbatim). Values match the release. Verdicts are proportionate: the causal "strategies are working" is "mostly true" with the reason, and 648 and special ed are "unsupported" because the MDE PDF was blocked. Weakness: no chart; the report board is effectively empty.
2. expert. Same correct central values, an internal sum check, and the best visual. It missed claims it could not see (raise history, survey basis, link). Its 648 confidence leans on article copies.
3. everyman. Correct central values and sound framing flags (survey self-report, attribution, scope confusion), but it covers only the search summary, misses 648 and special ed, and has no visual.

What would change the ranking: if the MDE PDF shows D2 at 648 and special ed near 20%, expert's medium-confidence acceptance would be vindicated, but askamerica's "unsupported" would still be the calibrated call on the evidence it had. A real chart in askamerica's report would remove its only clear deficit.

## Severity invariant

No defect. askamerica ranked #1, above everyman.

## Recipe check

askamerica is #1, so no loss to resolve. Served recipes: `fact-check-a-news-article`, `surface-known-dissent-on-contested-claims`. Warehouse gaps it hit, both real and checkable: no teacher-vacancy table (search_catalog "Mississippi teacher vacancies educator shortage survey" returned no match; govdata-ops #2276 filed today) and no teacher-salary-by-state table (econ.state_wages is industry-level; #1849 open). Neither cost it rank here because the press copies of the release carried the central figures. Visual note: the engine produced a near-empty board SVG for a claims-only report; the expert's before/after bars were available from the same numbers.

## Corpus gaps stated

- everyman: article text unreadable (403, syndicated copies too); equity-gap material and other quotes not checkable; mdek12.org not opened.
- askamerica: "The AskAmerica warehouse has no teacher-vacancy table"; QCEW pay table is industry-level and cannot test teacher pay rank; MDE PDF and talentacquisition page 403 (special ed, 648); NEA table not fetched; Evans spoken wording only in the article.
- expert: article 403 and Internet Archive offline; MDE detail files blocked (special ed not checkable); other districts' levels not seen ("most" unverified); NEA table not opened; quotes seen second-hand.
