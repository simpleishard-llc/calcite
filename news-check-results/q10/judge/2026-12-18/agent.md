# Judge — news q10 streetsblog-cr-cuts-one-third-federal-transportation-funding, 2026-12-18

**Question/claim:** Fact-check the Streetsblog USA article "Congress cuts one-third of federal transportation funding, but Dems say they'll fix it when they're in the driver's seat" (2026-12-16). Central claim: the Dec. stopgap cuts one-third of federal transportation funding by omitting IIJA Division J advance appropriations.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (askamerica-news-desktop, no compose_prompt fingerprint by design); everyman and expert prompts composed by compose_prompt.py today with fingerprints. A grep of the everyman and expert answers for "askamerica" returned no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search, trade press (TT News, Holland & Knight, Construction Dive) | Warehouse roll-call tables and CR table, plus primary documents (T4America, Senate Commerce releases and state reports, NHTSA via search) | Web search, trade press, Senate Commerce WA report, BLS release |
| Vintage | Dec 2026 | Dec 2026; Senate roll 305, House roll 355 | Dec 2026 |
| Headline figures | $36.8B real, "one-third" unclear, base not stated | $36.8B/yr real; sources say about 30%, not one-third | $36.8B/yr; "one-third" is advocacy framing; about $10.8B is formula money |
| Overall grade | 2 Pinocchios | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 12 (5 "not checkable here") | 15 in claims.json | about 9 rows (4 "not checkable here") |
| Central claim verdict | Partly supported; "cut" is loose wording for a lapse | Mostly false on the one-third figure; $36.8B itself real | Core omission true; one-third is loose framing |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked by web search. Sources agree that the Dec. stopgap omits $36.8B per year of Division J advance appropriations, signed Dec 12, Senate vote 82-14, running to March 19, 2027 (TT News, AFTI, Traffic Technology Today). Cantwell says states saw "more than 30 percent" cut (AASHTO Journal). So the dollar figure is real, and the fraction in the sources is "about 30 percent" of state funding. "One-third" is a rounding up. The article's "cut" describes a lapse of advance appropriations. This supports all three arms on the core fact. On the magnitude, it fits expert's "loose framing" and everyman's "partly supported" best. askamerica's "mostly false" is harsher than the 30% versus 33% gap warrants, but it is backed by quoted sources and it scopes the claim correctly (non-highway only, prospective).

Cross-arm checks:
- Senators' joint statement. askamerica read the Senate Commerce release and found it. expert confirmed it. everyman wrote "I found no such joint statement" and graded it not checkable. everyman missed a claim the others caught.
- Markey voted no, Larsen voted yes. askamerica checked both against law.member_roll_call_votes (Senate roll 305 and 303; House roll 355) and graded them. These were logged queries, listed in claims.json. The warehouse numbers can't be rerun here; open item for the orchestrator: confirm Markey Nay on roll 305 and Larsen Yea on House roll 355. everyman and expert called both not checkable.
- Davis quote and attribution. Only askamerica read the T4America text. It found the quote matches, and that "$36.8 billion" and "nearly one-third" are not in Davis's statement. This is a real misattribution finding that neither other arm reached.
- WA $274M. askamerica: $273.9M in the Senate Commerce state report. expert: $273.9M. Both match. everyman: not checkable.
- 16.5% of household budget. expert: BLS 2025 release, 16.5%. My search of BLS (cesan 2025) confirms transportation is 16.5% of 2025 household spending. askamerica graded this "unsupported" after reading the wrong BTS page. This is an askamerica miss, and expert's catch is correct.
- Safe Streets causal claim. askamerica graded it unsupported (no source ties SS4A to the decline). expert listed it as not checkable. everyman did not list it. askamerica's grading is the best calibrated.
- Murray quote. askamerica stated it was unconfirmed after 403s and a missing phrase on a copy. Calibrated.
- askamerica rating check: report.html says "Rating: 2 Pinocchios". agent.md says "2 Pinocchios." No mismatch.
- askamerica agent.md opens with "biased and partly false". The word "biased" is not backed by a claims.json verdict; minor overreach.
- expert says "Reports name 14 no votes (10 Democrats, 4 Republicans) without listing Markey" and "House passed 344-74/77 on Dec 9". askamerica's warehouse shows House roll 355 at 376-43 on Dec 11. These are different votes (the Dec 9 count is likely the earlier House action); I did not resolve it. Not a ranking factor.

No stale vintage or wrong-table pick found. The warehouse has no division-level funding table; askamerica said so.

## Ranking rationale

1. askamerica. Widest coverage (15 claims, including the fidelity checks on quotes), the only arm to read the T4America and Senate releases in full, the only arm to verify the Markey, Larsen and five-senator votes from roll calls, and the only one to catch the Davis misattribution. It stated its limits (403s, no Division J table) and did not grade where evidence was absent. Weaknesses: "mostly false" on the central claim is a bit severe, the 16.5% claim was wrongly graded unsupported, and "biased" is unsupported.
2. expert. Correct and calibrated central verdict (core true, one-third framing). It confirmed the senators' statement, WA figure, 16.5% (correct) and the midterm result. It left votes and quotes unchecked and read the article only through a summarizing fetch. Its 1 Pinocchio is defensible but light given that the misattributed quote was missed. Short.
3. everyman. Sound central reading and good context (82-14 bipartisan vote, lapse versus cut). But it missed the joint statement that exists, checked no votes, and marked 5 of 12 claims not checkable.

What would change the ranking: if the warehouse roll-call values for Markey or Larsen turn out wrong, askamerica's vote checks lose weight, and expert would move up. If the Davis misattribution proves wrong on a reread of the T4America page, askamerica's lead narrows.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` (recipes.json, line ~1539) covers claim extraction and testing. A grep for the quote-fidelity pattern found its attributed-statement rule ("REQUIRED for every statement the piece attributes to an agency, office or official"). askamerica followed that pattern and got the misattribution.

One pattern from expert that askamerica did not reach: the BLS Consumer Expenditure release for the household-budget share. askamerica went to BTS and got a page without the figure. The warehouse method: look for a BLS consumer-expenditure table through search_catalog (labor or economy schemas) before turning to web pages, and when a web page lacks the figure, try the primary BLS release named by the claim's year. askamerica is #1, so this is a small refinement, not a loss cause.

Proposed resolution: d — askamerica ranks first; the 16.5% miss is a one-off page choice, covered by the existing fact-check recipe.

## Corpus gaps stated

- "No warehouse table holds the Division J funding share. That figure is graded from primary documents, not from warehouse data." (stated in askamerica agent.md Limits)
- Source limits, not warehouse gaps: Railway Age, Bipartisan Policy Center and the DOT release returned 403.
- 16.5% household budget graded unsupported: "The BTS page loaded without the figure." (a page-read failure; BLS 2025 shows 16.5%)
- Murray quote graded unsupported: "Railway Age returned 403 and a JD Supra copy lacked the phrase."
