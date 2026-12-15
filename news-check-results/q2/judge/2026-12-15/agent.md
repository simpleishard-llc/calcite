# Judge — news q2, KFF Health News "FEMA Delays Pushed These Rural Voters Toward Democrats. But a Fix Won't Be Easy.", 2026-12-15

**Question/claim:** Fact-check the KFF Health News article (https://kffhealthnews.org/elections/fema-hurricane-helene-recovery-midterm-voters-democrats-flip-north-carolina/): extract every claim and quote, verify against primary sources, grade 0-4 Pinocchios, flag misleading framing.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design. A grep of the everyman and expert answers for "askamerica" found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | 3 web searches; GAO-26-108427; WebFetch gave only a summary of the article | Web and primary pages (GAO, BPR, House report, WLOS, Edwards site, KFF poll); fedregister text from the warehouse; one FEMA view query | Web primary and news sources, a Python tally of county swings |
| Vintage / window | 2026 results, GAO FY2025 | 2026 results, GAO July 2025 | 2026 results, 2024 baseline for swing |
| Overall grade | 1 Pinocchio | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 14 (about half "not confirmed here") | 15 in claims.json (10 true, 2 mostly true, 1 partially false, 2 unsupported) | 22 items (15 verified, 5 partial, 2 groups not checkable) |
| Central claim verdict | Causation "rests on anecdote"; still graded 1 Pinocchio | Unsupported; no data isolates a FEMA effect | Not shown; Helene-area swing +20.5 to +27.0 vs statewide +22.7 |
| Caught GAO "plan" distortion | No | Yes | Yes |
| Caught Edwards ethics omission | No | Yes | Yes |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim: the article's causal headline (FEMA delays pushed voters toward Democrats). I searched the web for NC 2026 results. Decision Desk HQ shows Cooper at about 58.75% to 39.05% statewide (a margin above 19 points). Expert and askamerica both cite 58.66 to 39.14 (WFMY). Both are close; the totals differ by snapshot. A statewide Cooper margin near +19.5 against Trump R+3.21 in 2024 gives the +22.7 statewide swing that expert uses. No source I found isolates a storm effect. This supports the expert and askamerica verdicts (causation not shown, a broad swing) over everyman's softer "1 Pinocchio, every checkable claim held up".
- GAO: all three use GAO-26-108427 for "15% of incident management workforce" and "over 130". Everyman notes the 15% is incident-management staff, not the whole workforce. Askamerica and expert grade the "at Trump's behest ... strategic workforce plan" line as partly false (GAO says the agency Strategic Plan was rescinded, no "at Trump's behest" wording). Everyman missed this.
- $11B vs $60B: askamerica grades it true (matches NC Budget & Tax Center, "about $11 billion" and "$60 billion", though it notes combined figures differ). Expert grades it partly true and lists $7.5B to $15B alternatives. Both are defensible; expert states the spread more fully. Everyman found no source.
- Six counties flipped: askamerica says "unsupported" (Madison and Henderson fit, Swain went Whatley). Expert confirms five (Madison, Henderson, Haywood, Transylvania, Jackson) and notes 22 Trump counties flipped statewide. Expert gives more evidence. Everyman: not confirmed.
- Poll: askamerica "true" (about half). Expert "partly", citing KFF's 44% local-economy figure versus AP's national "about half". The article says the U.S. economy, so askamerica's grade is reasonable; expert's caveat is a fair note, not a clear error.
- Edwards: both askamerica and expert report he withdrew after a House Ethics censure recommendation, a confound the article omits. Everyman did not find it.
- Check of askamerica's own statement: the orchestrator's live query found 54 NC county rows for year 2024 / 'Tropical Storm' in disasters.disasters_pa_obligated_by_county with $2.42B federal obligated. Askamerica's call log (seq 17) filtered incident_type = 'Hurricane' AND year = 2024 and got no NC rows. FEMA codes Helene's NC declaration as 'Tropical Storm'. So agent.md's "its FEMA county view returned no NC rows" is askamerica's own filter error, not a data gap. The statement is wrong as written. It did not change a verdict, because the $11B figure was graded on the web source.
- Askamerica engine rating vs agent.md: report.html shows "Rating 2 Pinocchios" and agent.md says "Rating: 2 Pinocchios". No mismatch. claims.json holds 15 claims; report.html tally reads true 8, mostly true 2, partially false 1, unsupported 2 (the 10 in claims.json vs 8 in the chart: the chart count and the file differ by two true claims; the grade is unaffected). Defect in text: the agent.md opening line reads "are very biased and accurate, with misleading framing; 2 claims could not be confirmed". That is a garbled summary sentence. It also says "2 claims could not be confirmed" while the body lists more unconfirmed items.
- Over-grading: no arm graded true or false where no evidence was possible. Everyman marked quotes "not checkable". Askamerica and expert did the same for interview quotes.

## Ranking rationale

1. expert: widest coverage (22 items), the strongest primary-source quantification of the central claim (county swing against the statewide swing), the best sourcing on the $11B spread and the six-county count, and it names what would change its view. It states its own limits (ecological inference, president vs Senate).
2. askamerica: right overall grade and right central verdict, caught the GAO misstatement and the Edwards omission, noted Swain went Whatley. It did not quantify the swing, left six-county as "unsupported" where five could be named, and made a false statement about the FEMA view from its own filter error. The summary sentence is garbled. Its warehouse use was thin (election tables stop at 2024; one fedregister text lookup worked).
3. everyman: only 3 searches, article text came as a summary, about half the claims left "not confirmed", missed the GAO distortion and the Edwards ethics context, and graded 1 Pinocchio on "every claim I could check held up". It did flag the causation weakness and the 15% scope.

What would change the ranking: if the expert's swing numbers are wrong (an open item the orchestrator can check against county results), expert and askamerica would be close, since askamerica has the correct verdict with fewer unsupported numbers. If everyman had read the full article and the GAO plan wording, it would move up.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Recipe `fact-check-a-news-article` was served (call seq 1) and its attribution and per-claim steps were followed. It has no step for a causal headline resting on a swing: the pattern expert used is to compute the swing for the affected counties and compare it with the statewide and nationwide swing before grading the causal claim. A broadened recipe is warranted: for a "X pushed voters" claim, pull the 2024 county results from `officials` (president, senate), state that 2026 results are not in the warehouse, then take 2026 county results from the state board or a results page and compare the affected-county swing to the statewide swing.
- Recipe `rank-disaster-aid-waits-across-every-declaration` covers FEMA aid waits by county (disasters.disaster_declarations, public_assistance_projects, ihp_valid_registrations_by_county). It was not served here. For a "FEMA delays" claim it supplies a warehouse-native check the arm did not run: PA-declared counties with no obligated project, by days since declaration.
- Askamerica filtered disasters.disasters_pa_obligated_by_county on a guessed incident_type ('Hurricane'). A recipe step should say to list distinct incident_type values for the state and year before filtering, because an empty result from a guessed filter is not evidence of a data gap.

Classification of why askamerica is not #1: (b) reachable pattern not used. The county-swing comparison and the distinct-value check on a filter were both available and not used.

Proposed resolution: b — broaden `fact-check-a-news-article` with a swing-versus-statewide step for causal voter claims and a distinct-value check before any categorical filter returns "no rows".

## Corpus gaps stated

- "The warehouse has no 2026 election rows (officials schema ends 2024)" (agent.md). Stated reason: seat tables stop at 2024. Also in claims.json: "Warehouse officials.senate_election_results has no 2026 rows" and "Warehouse lacks 2026 House rows".
- "its FEMA county view returned no NC rows" (agent.md; also claims.json "Warehouse FEMA PA county view returned no NC 2024 rows"). Reason given: none beyond the empty result. Judged false by the orchestrator's live query: the rows exist under incident_type 'Tropical Storm'. This is a filter error, not a gap.
- "Warehouse seat tables stop at 2024" (claims.json, Democrats take control of Congress).
- "Not graded": interview quotes from Ager, Smith, Dowler, DeLauro, Whitener, Vance and spokespeople ("interview or speech remarks with no published primary text found"); Lancet link (403), WaPo (timeout), Ballotpedia Shuler (empty), NCSBE results (empty shells).
