# Judge — news q4 axios-chicago-illinois-congress-experience-loss (Axios Chicago, 2026-12-14), 2026-12-20

**Question/claim:** Fact-check the Axios Chicago piece "Illinois loses nearly 134 years of congressional experience" (https://www.axios.com/local/chicago/2026/12/14/illinois-congress-delegation-retirements-durbin-davis). Central claim: six departing Illinois lawmakers carry nearly 134 combined years of service.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: verify_fingerprint passed (OK) for everyman and expert; askamerica ran the product's own news prompt (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no hits, so no unaided arm cites askamerica.ai.

Note: askamerica's answer is a rerun made after a recipe change today (fact-check-a-news-article gained a Wayback-snapshot fallback for 403 pages; it was served per calls.jsonl, seq 3). The three answer files are judged as they are now.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article text | Not read (403). Search digest only. | Read via Wayback capture of 2026-12-18 | Read via Wayback capture 20261218054322 |
| Data used | Web, general knowledge, own arithmetic | officials.members, officials.committee_membership, AP results (Fox), Davis bio, Durbin floor statement | Web (CBS, Axios, Wikipedia, davis.house.gov, Kiplinger, NPR) |
| Vintage | Current | Current (119th Congress, term start years) | Current |
| Headline figure | 133.75 years; 6 of 19 = 31.6% | 133.7 years; 6 of 19 = 31.6% | 133.75 years; 6 of 19 = 31.6% |
| Overall grade | 1 Pinocchio, low confidence | 0 Pinocchios | 0 Pinocchios |
| Claims graded | 9 | 15 (claims.json) | about 14 grouped lines |
| Central verdict | True, with a stated reading limit | True | True |
| Not checkable | 1 (Davis/Durbin quote) | 4 quote-type items, plus 1 "unsupported" | 5 groups of interview items |
| Visual | None | dashboard.png (Axios vs warehouse years) | agent-dashboard.png |

## Verification

- Central claim: tenures 44 (Durbin, House 1983), 30 (Davis, 1997), 28 (Schakowsky, 1999), about 13.7 (Kelly, April 2013), 10 (Krishnamoorthi, 2017), 8 (García, 2019). Sum 133.7 to 133.75. "Nearly 134" holds. All three arms reach the same sum and the same verdict.
- My own primary-source check was blocked: WebFetch could not reach web.archive.org, and axios.com returned 403 to the arms. I confirmed the arithmetic from the start years the arms cite. Askamerica's start years come from a logged warehouse query (calls.jsonl seq 10); I could not re-run it. Open item for the orchestrator: confirm officials.members terms_json start years for the six members. Kelly's April 2013 start is general knowledge in all three arms.
- "Nearly a third": 6 of 19 = 31.6%. Same in all arms; askamerica backed it with a count query (seq 11).
- Five of nine Chicago districts: askamerica used AP results (IL-2, 4, 7, 8, 9 new; IL-1, 3, 5, 6 return) and said the nine-district count is the article's own. Expert enumerated districts touching Chicago via Wikipedia and rated it medium. Everyman rated it "plausible", unverified. Expert did the most on this claim.
- Davis "more than 46 years": askamerica and expert both note it is true but understated (about 47 to 48 from 1979). Everyman did not reach it.
- Durbin Pentagon-smoke recollection: askamerica found it in Durbin's Sept. 11, 2024 floor statement and graded it true. Expert called it a private interview and "not checkable". Askamerica went further here.
- Expert checked Lozano 1983 only from memory and said so. Askamerica did not list the Lozano claim.
- Askamerica graded "[Davis] has known García since García was a teenager" as unsupported, with the reason that no public source carries it. Expert put it in "not checkable". Both are calibrated.
- Everyman's central-claim rating of 1 Pinocchio rests on not reading the article. It did not extract attributed quotes. It marked several claims true or likely true from general knowledge (Judiciary seat, Ways and Means) without a fetched source.
- askamerica claims.json vs report.html vs agent.md: report.html summary says "0 Pinocchios"; agent.md says 0 Pinocchios. No mismatch. The engine report carries no separate Pinocchio line; treated as engine behaviour.

## Ranking rationale

1. askamerica: read the article text, graded 15 claims, used warehouse tables for the tenure and committee claims, and traced the Pentagon quote to a primary public text. Quote-type items are marked "not checkable here" with a reason, and the doc states this is a limit of the check. Verdict on the central claim is correct.
2. expert: same verdict and same grade, read the article, better district enumeration, and it flagged the "retirements" framing and a headline typo. It missed the Durbin floor-statement source and did not use primary tables for tenure (Kiplinger/NPR/web only).
3. everyman: could not read the article, so it covered fewer claims, skipped the quotes, and graded 1 Pinocchio with low confidence. The grade is off from the other two because it lacked the text. It stated the limit openly, which is the right behaviour.

What would change the ranking: if the warehouse start years are wrong for any of the six, askamerica's primary-data edge drops and expert moves up. If the Wayback capture differs from the live article, all arms are affected equally.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Recipe `fact-check-a-news-article` exists and covers this, including the new Wayback fallback, which was used (seq 3) and worked.
- Expert's district enumeration (all nine Chicago-touching districts) is a pattern askamerica did not use. A broadened recipe could say: when an article gives a district count, enumerate districts from the warehouse (officials.members district plus a geography source) instead of marking the count "the article's own". That is a minor gap.
- Askamerica is #1, so no cause classification is needed beyond the note above.

Proposed resolution: d — askamerica ranked first; optionally add a district-enumeration step to fact-check-a-news-article.

## Corpus gaps stated

- "Durbin's whip post is not in the table (general knowledge)." (officials.committee_membership has no leadership-post data.)
- Three quotes graded "not checkable here": García "really being taken aback that this could happen in our time"; Kelly "But they'll learn."; Davis "I don't ever want to get to the basement and act like we're in the penthouse." Reason: interview remarks and opinions, no public text traced; "a limit of the check and not evidence against them".
- Axios's Davis exit interview returned 403, so the "known García since a teenager" claim was graded unsupported.
- "The nine-district Chicago count is the article's own and was not independently enumerated."
- Kelly's April 2013 start "is from general knowledge", not from the warehouse.
