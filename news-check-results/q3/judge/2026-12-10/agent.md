# Judge — news q3 trucknews-cvsa-eld-tampering-crash-rate, 2026-12-10

**Question/claim:** Carriers cited for ELD tampering have a 56% higher crash rate than other carriers (CVSA / North Dakota State University study), with higher out-of-service rates. Fact-check the trucknews.com article.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" finds no match, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article read | Client WebFetch summary | No. Engine fetch 403 (page and /amp/); graded the headline only | Client WebFetch summary |
| Data used | Trade press (FreightWaves, FleetOwner, TT News, The Trucker, Truckinginfo); CVSA report not opened | Trade press plus the full CVSA 5-page PDF; warehouse searched, no ELD table | Trade press; CVSA primary got 403 |
| Window | Study released Dec 2, 2026; Roadcheck May 12-14, 2026 | Same | Same |
| Headline figures | 55.7%; 10.22 vs 6.48; OOS 7.31/3.42 and 26.23/20.41 | Same, plus IRR 1.557, CI 1.287-1.882, p<.0001; fatal p=.075 | Same, plus injury/fatal 3.31 vs 2.32 |
| Overall grade | 1 Pinocchio | "1 Pinocchio, provisional" in agent.md; engine report states no rating ("too few to rate") | 2 Pinocchios |
| Claims graded | 10 | 1 (the headline) | about 8 listed, plus misleading-risk list |
| Central verdict | Supported (55.7%); association only | Mostly true | Accurate figures; causation sentence flagged |
| Visual | none | report.html with verdict key, no board | agent-report.html and agent-dashboard.png |

## Verification

Article text: I could not read it. A direct fetch returns 403 (also with a crawler user agent), and the Wayback Machine has no snapshot. My own WebFetch returned a summary, not the text. That summary matches what everyman and expert reported: figures as listed above, and one sentence saying it "was established" that tampering caused crashes, next to the researchers' caveat that the study does not establish causation. Three separate summaries report the sentence, so it is probably in the piece. Its exact wording is unconfirmed (open item: someone with a working fetch should read the line). Expert's claim therefore stands as probable, not proven.

Central claim against the primary source: I opened the CVSA PDF and extracted its text. It states 21,018 carriers (140 tampering, 20,878 not), "reportable crash rate 55.7% higher per power unit ... (IRR=1.557, 95% CI: 1.287-1.882", crash rates 10.22 and 6.48, driver OOS 7.31% vs 3.42%, vehicle OOS 26.23% vs the non-tampering figure, an odds ratio of about 2.23 for driver OOS, 1.393 for vehicle OOS, a p-value of .0754 for fatal crashes, and "Association is not equivalent to causation". The 56% headline is a correct rounding of 55.7%. All three arms' numbers match the primary. Everyman's "not confirmed" on the 140 count is resolved by the PDF (140 and 20,878 are both in it). Everyman's 39% vehicle odds equals the PDF's 1.393.

Askamerica's note that 3.41% and 20.38% come from the four-inspection sensitivity analysis is correct (PDF lines: "3.41% ... 20.38%" in the sensitivity section). Everyman called these rounding differences. Askamerica is right and everyman is slightly off.

Askamerica claims.json versus agent.md: claims.json holds one claim (verdict "mostly true", central). The engine report states "too few to rate" and no Pinocchio. agent.md states "Rating: 1 Pinocchio, provisional". MISMATCH. The calls log shows the engine rejected a report that stated "1 Pinocchio" because the claim scores gave no rating; the final report dropped it, but agent.md kept it.

Penalties: askamerica graded the headline and nothing else, so it missed every body claim and the causation sentence. It graded nothing without evidence, which is calibrated. Everyman graded "not checkable here" on the crash-rate breakdown without opening the CVSA PDF, which was reachable (askamerica read it). That is a weak use. Expert did the same for the CIs.

## Ranking rationale

1. expert: read the article through the client, caught the "established" causation sentence and judged it against the study and the article's next sentence (2 Pinocchios, defensible if the sentence is real), gave a misleading-risk list (small selected group, observational, power-unit exposure, no citation is not no tampering). Weakness: the CVSA primary was not read, so secondary figures are marked low confidence.
2. everyman: read the article, covered ten claims, flagged the causation sentence but hedged on its wording and left the grade at 1 Pinocchio with a stated path to 2. Also flagged fatal-crash significance and the cited-versus-tampering gap. Did not open the primary.
3. askamerica: best primary evidence (full CVSA PDF, exact IRR, CI, p-value, sensitivity analysis) and the best caveat list, but the article was unread, only the headline was graded, the causation sentence was missed, and agent.md and the engine report disagree on the rating. The brief ranks on coverage of the piece's claims, so one graded claim loses to ten.

What would change the ranking: if the "established" sentence is not in the article, expert's 2 Pinocchios is wrong and everyman (1) moves ahead of expert. If askamerica had read the article and graded the body claims against the PDF it already held, it would rank first.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman. Cause: the article stayed unread after the engine web_fetch returned 403, so the news-check graded one headline claim; the arms that read the article through the client WebFetch got the body and the causation sentence. Secondary cause: the agent stated a Pinocchio grade that the engine's own report refused to state.

## Recipe check

Existing recipe `fact-check-a-news-article` covers step 1 (a 403 means look for another outlet's copy, and grade attributed quotes against the primary). Askamerica followed that: it found syndicated copies and read the primary PDF. What it did not do is retry the article itself through the client-side fetch that everyman and expert used successfully. `known-official-source-403-try-wayback-before-giving-up` does not apply (a trade-press site, and Wayback has no snapshot). The recipe also does not say what to do with a stated grade when the engine gate declines to rate: the agent put "1 Pinocchio" in agent.md anyway.

Could askamerica have read the piece another way? Yes. The unaided arms read it with the client WebFetch. The persona has a WebFetch tool; the calls log records only engine tools, so I cannot tell whether it tried. A broadened `fact-check-a-news-article` step 1 should say: when the engine web_fetch gets 403, retry the same URL with the client's own WebFetch before falling back to syndicated copies, and if the article stays unread, state no grade in agent.md that the report does not carry. Claims beyond the headline came from the article body, which only that route supplies. The gap was not caused by missing data: the warehouse has no ELD data, and none was needed.

Proposed resolution: b — add a retry through the client WebFetch to `fact-check-a-news-article` step 1 (and keep agent.md's grade equal to the engine report's).

## Corpus gaps stated

- "No table carries ELD or roadside-violation data, only the FMCSA carrier census and FARS fatal crashes." (askamerica agent.md; reason: warehouse search for ELD tampering, crash rate and roadside violations)
- Report verdict key "Not checkable here" is a legend entry only; no claim was graded that way. The only corpus statement in the report: "No warehouse table carries ELD or roadside-violation data; CVSA is the only source."
- Askamerica stated the 2019-ELD-rule tampering trend is "an unquantified law-enforcement observation" that it "could not test".
