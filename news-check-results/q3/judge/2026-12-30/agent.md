# Judge — news q3, 2026-12-30

**Question/claim:** Fact-check the Washington Sun article "Just How Many Votes Did Lawmakers Skip This Congress?" (https://www.washingtonsun.com/congress/lawmaker-attendance-issues-119th-congress). Central claim: the House struggled with missing members, shown by missed-vote counts out of 745 roll calls.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither everyman nor expert mentions or cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Vote data | NOTUS tracker (the one the Sun linked) plus sampled Clerk rolls | `law.member_roll_call_votes`, full recount | All 362 Clerk files for 2025; Voteview and Congress.gov for 2026 |
| Window | Jan. 2025 to Dec. 21, 2026 | Same | Same |
| Grade | One Pinocchio | One Pinocchio | One Pinocchio |
| Claims graded | 42 | 39 (28 true, 9 mostly true, 2 partially false) | 49 (29 true, 6 mostly true, 7 needs context, 5 wrong, 2 not checkable) |
| Central claim | True | True | True |
| House counts 227, 193, 160, 146, 132, 127 | Match, via tracker | Match, recounted | Match, recounted |
| Senate total | 999, not 988 | 999, not 988 | 999, not 988 |
| "Many stopped voting altogether" | Phrase not extracted; general causes graded supported | Partially false: 2 of 434 | Needs context: 2 members |
| Early leavers (Sherrill, Swalwell) | Missed | Caught | Caught |
| Hegseth motion passed | Missed | Caught | Caught |
| Dunn's surgery and "new lease on life" | Caught | Partly: says the forecast was conditional, no surgery | Caught, named the main omission |
| Visual | None | Two-panel chart (Republicans in blue, easy to misread) | Five-panel board |

## Verification

- **Central claim.** I read Clerk XML. Roll 382 (S. 6088, Dec. 21) is 331-0 with 101 not voting. Rolls run to 383 in 2026. All three arms are right on the central claim.
- **Hegseth.** Clerk roll 317, "On Motion to Refer", passed 211-204; Wilson did not vote. askamerica and expert are right that the article's "would have referred" misstates the result.
- **Override.** Clerk roll 379 is dated Dec. 17, 415-5; Donalds did not vote. All three caught the date.
- **Senate.** The Senate menus list 659 and 340 votes, so 999. All three are right.
- **Dunn.** DCPD-202600178 has Trump saying "He would be dead by June." Johnson then describes "emergency surgery" and says "The man has a new lease on life." expert and everyman report this. askamerica is partly there: `report.html` says the line was "a forecast of what would have happened without medical care" and that the article omits this. It never says that he had surgery or that Johnson gave a better outlook.
- **Johnson quote.** expert grades it "Wrong" and a misquote. The Congressional Record does read "a serious illness of a Member or his or her family". But Johnson's own office release reads "a serious illness of a member of his or her family", the same words the article printed. The article's wording, including "You know,", matches a published official text, so "Wrong" is too harsh. expert does not cite that release. askamerica cited it and graded the quote true. everyman also graded it true.
- **askamerica miscount.** It says "Four of the ten members on the Sun's own chart are Democrats". The chart's data file has three: Wilson, Moulton and Norcross. The error is in both `agent.md` and `report.html`, in support of its party-framing point.
- **Diagnosis date.** askamerica grades "diagnosed earlier this year" true, but its evidence is that the diagnosis was disclosed in early 2026. expert says no public diagnosis date was found. everyman says the same and grades it mostly supported. Those two are better calibrated.
- **Party rates.** askamerica gives R 3.0% and D 3.5% for 2025, R 3.9% and D 2.9% for 2026. expert gives R 3.46% and D 3.18% for both years. The two sets are consistent.
- **Wilson's district.** All three caught the dropped "parts of". everyman's "reversed" overstates it.
- **Engine rating against stated grade.** `report.html` says One Pinocchio; `agent.md` says 1 Pinocchio. No mismatch.
- **Vintage.** No stale data. The warehouse table runs through the last roll call. No wrong-table pick.
- **Open item.** The warehouse party rates and the "2 of 434" count were not rerun here. They agree with expert's separate count.

## Ranking rationale

1. **expert.** It graded the most claims and recounted the votes from public records. It read the presidential document and the Congressional Record. It put the largest omission, Dunn's surgery, in front of the reader. It also caught the early leavers, the Hegseth result and the "stopped voting" overstatement. Its fault is the "misquote" verdict, which it states in its summary.
2. **askamerica.** Its recount is as strong as expert's and it handled the Johnson quote better. It falls behind on three points: it left out the surgery and the "new lease on life" remark, it miscounted the Democrats on the Sun's chart, and it graded the diagnosis date true without a date. It also skipped the article's line that the cause of Wilson's other absences is unclear. The gap to expert is small.
3. **everyman.** Its errors list is sound and it gave the Dunn context. But it took totals and rankings from the tracker the Sun linked, which it admits is not independent. It never listed the "stopped voting altogether" wording, graded "sixth" and "worst attendance" true without noting the early leavers, and missed that the Hegseth motion passed. It worked from page summaries, not the full article text.

**What would change the ranking.** If askamerica had reported the surgery context and counted the chart correctly, it would rank first, because expert's quote verdict would then be the largest error between them.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Pattern askamerica did not deliver:** expert and everyman read on past "dead by June" and reported what was said next. `fact-check-a-news-article` step 29 already asks for this: read the sentences around a short quote, then look for what the same people said that cuts against the article's framing. askamerica tried a transcript page with `find`, then relied on news stories. It reported the condition on the forecast but not the surgery.
- **Broaden step 29.** Call the connector's `web_fetch` on the full transcript with `find` set to the quoted phrase; for a president's remarks prefer the govinfo presidential document. The new part is to read to the end of that exchange and state any later outcome in the claim's inaccuracy and in `misleading_framing`.
- **Quotes with more than one official text.** Compare the speaker's own release with the Congressional Record. If they differ, say so, and do not call the quote wrong when it matches one of them.
- **Attendance rankings (askamerica's own good pattern).** From `law.member_roll_call_votes`, group by `bioguide_id` with `congress` and `chamber` filters. Count rows as the member's own denominator and `vote_cast = 'Not Voting'` as missed. Rank by count and by rate, and list members who served part of the term. No existing recipe covers this; the current text on this table covers splitting one roll by party.
- **Counts read off an article's chart.** Fetch the chart's data file and tally the rows by category before stating a count.

Cause: (b). The needed text was public and the recipe step exists, but it was not carried through.

Proposed resolution: b — Broaden step 29 of `fact-check-a-news-article`: `web_fetch` the full transcript with `find` on the quoted phrase, read to the end of that exchange, and state any later sentence that changes the meaning in the claim's inaccuracy and in `misleading_framing`.

## Corpus gaps stated

- No "no table", "coverage gap" or "not checkable here" statement about a claim.
- Nearest statement, on sourcing: "Election results and leadership titles come from news and web search, not AskAmerica."
- Web access, not corpus: "The Hill (Hunt), Nacionale (nominees) and Politico (Mace) refused automated access".
