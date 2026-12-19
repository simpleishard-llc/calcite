# Judge — news q3 cardinal-danville-homeless-count-156-to-195, 2026-12-18

**Question/claim:** Fact-check the Cardinal News article (Dec. 14, 2026) on Danville housing instability. Central claim: the point-in-time (PIT) homeless count rose from 156 (Jan 2025) to 195 (Jan 2026), "about a 43% increase."

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (askamerica-news-desktop, no compose_prompt fingerprint by design); everyman and expert prompts composed by compose_prompt.py today with fingerprints. Grep for "askamerica" in the everyman and expert files found no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 13 | 6 in claims.json (plus a prose summary of the rest) | about 8 (4 rows plus a not-checkable list) |
| Central verdict | 43% is wrong; true change is 25% | "partially false"; 25.0% by the article's own numbers | 43% is false; 25.0% |
| Data used | Cardinal page, WDBJ7, one search. No primary source. | census.acs_income (live SQL), Zillow page, three linked Cardinal stories, article text | Cardinal raw page, WDBJ7, USAFacts, Data USA, census.gov QuickFacts |
| Vintage | Jan 2025 / Jan 2026 counts | ACS 2024 income ($44,423); Zillow page dated Dec 17, 2026 | ACS 2020-24 (secondary); QuickFacts 2019-23 |
| Slug "more than 400" | Counted as an error against the piece | Not charged (not in displayed headline) | Noted as leftover, not charged |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

- Central claim, checked by me. WebFetch of the Cardinal page: the sentence reads "In January 2026, that number was 195 — about a 43% increase over 2025." The correction note ("updated at 2:15 p.m. on Dec. 15 to correct the percentage increase") is present, and the text still shows 43%. (195-156)/156 = 25.0%. WDBJ7 (fetched by me) gives 156 and 195, +39, about 25%. All three arms reach the same arithmetic. The primary agency table (the CoC's own PIT report) was not reachable by any arm or by me, so 156/195 rest on two outlets.
- Headline: displayed headline is "...with homelessness rising"; "more than 400" appears only in URL slugs. Askamerica and expert read this correctly. Everyman called it "unsupported" and let it raise the grade to 2 Pinocchios, although it also says the displayed headline lacks it. That is over-charging.
- Median income: askamerica $44,423 (census.acs_income, Danville city, FIPS 51590, 2024). The orchestrator confirmed this live. Expert got $44,423 from Data USA and $44,400 from USAFacts. Substring match "44,4" holds on both sides. Everyman did not check (said "plausible").
- Rent: askamerica read Zillow's own page ($1,150, +$150, 42% below $1,995). Expert and everyman only checked 1,150/1,995 = 0.576. I did not re-fetch the Zillow page.
- Askamerica's pent-up demand grade ("true as a relay") rests on an earlier Cardinal story, not an independent source. Graded true for attribution, which is fair as worded, but it is thin.
- Askamerica said no web search found 2026 locality totals and that 156/195 "could not be independently confirmed." WDBJ7 has both numbers. Everyman and expert found it. This is a miss on corroboration, not an error in the verdict.
- Expert's flag that 195 covers four localities, not Danville alone, is correct per the Cardinal text. Askamerica put the four localities in its measure text but did not flag it as a framing point.
- claims.json vs report.html vs agent.md for askamerica: report.html states "Rating: 1 Pinocchio"; agent.md states "Rating: 1 Pinocchio." No mismatch. claims.json holds one central claim graded "partially false" and a second claim marked central (housing authority figures, "unsupported"). The central-claim flag on the housing authority item looks overbroad, but it did not change the grade.
- Open items for the orchestrator: none needed beyond the live income check already given.

## Ranking rationale

1. askamerica. Correct central verdict. The only arm with primary-source evidence for two context figures (ACS income from the warehouse, Zillow's own page). Followed linked Cardinal stories to check relayed figures. Did not charge the slug. Used "unsupported" and "not independently checkable" for the housing authority and shelter items, which is calibrated. Weak spots: did not corroborate the counts with WDBJ7, did not flag the four-locality scope, and the pent-up demand "true" is a relay.
2. expert. Same central verdict and grade. Corroborated counts with WDBJ7 and flagged the four-locality scope and cumulative shelter stays. Income came only from secondary sites (Census API unreachable). Rent not checked against Zillow. Fewer claims graded.
3. everyman. Right arithmetic and WDBJ7 corroboration, widest claim list. But 2 Pinocchios rests partly on the slug, which is not the displayed headline. No primary source on any figure, and it left income and rent unchecked while calling them plausible. It was honest about that limit.

What would change the ranking: if the CoC's PIT report shows 156/195 are wrong, the arms that called the counts "verified" (expert) lose ground and askamerica's hedge gains. If an editor confirms the slug was the live headline for a time, everyman's slug point gains weight. If the orchestrator's live check showed a different income value, askamerica would drop.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Served: fact-check-a-news-article and surface-known-dissent-on-contested-claims. The first covers the method used here. Askamerica followed it.
- Pattern worth teaching: when the article cites a count, search for a second outlet's report of the same count (WDBJ7 found it for everyman and expert; askamerica's search missed it). Also state the geographic scope of a figure (four localities vs one city) as a framing check. These fit as small additions to fact-check-a-news-article; no new recipe is needed.
- Warehouse note: askamerica's catalog search found HUD PIT only at CoC and state grain. A CoC-level PIT table (Virginia Balance of State) could check the trend direction, but not the four-locality figure.
- Askamerica is #1, so no loss classification applies.

Proposed resolution: d — no loss to resolve; optionally add a "second-outlet corroboration and geographic scope" line to fact-check-a-news-article.

## Corpus gaps stated

- "HUD point-in-time counts only by Continuum of Care and by state, not for these four localities." (claims.json reason: "Catalog search found HUD PIT only at CoC and state grain, not these four localities; arithmetic on the article's numbers is the check.")
- "The 156 and 195 counts themselves could not be independently confirmed." Reason: the warehouse grain above and "A web search found no 2026 locality totals."
- Housing authority figures graded "unsupported": "No independent record found; the storymap link did not load usable text." (search_catalog for "Danville housing authority public housing units budget" ran; no table named.)
- House of Hope counts, waitlist numbers and quotes: "not independently checkable. They are private remarks or single-source figures."

## Orchestrator note

This judgement is of an askamerica rerun. The first askamerica run today graded the URL slug "more than 400" as the article's headline and rated the piece 3 Pinocchios; it ranked last (severity defect). One resolution was made before the rerun: a REQUIRED step in recipe `fact-check-a-news-article` to grade the displayed h1/title, never slug-only words, plus a note that Virginia independent cities are county-equivalents in `census.acs_income`. The recipe was served in the rerun (`recipes_served` in calls.jsonl), and the rerun graded the displayed headline and used the warehouse income row, so the behaviour change is attributable to it. The rerun graded fewer of the piece's quotes than the first run did.
