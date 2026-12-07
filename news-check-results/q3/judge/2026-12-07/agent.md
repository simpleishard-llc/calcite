# Judge — news q3 texastribune-daga-democratic-ags-70-percent-of-americans, 2026-12-07

**Question/claim:** Democratic attorneys general will now represent 70% of Americans and three-quarters of U.S. GDP, up from about half before the Nov. 3 election (DAGA, quoted in the Texas Tribune piece on AG-elect Nathan Johnson).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). A grep of the everyman and expert answers (and expert's agent-report.html) found no mention of "askamerica". No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (WebFetch gave a summary, not full text) | Web (35 fetches), 2 warehouse tables (officials.presidential_state_winners, geo.rural_urban_continuum), NPR/OPB | Web, Census figures for King County |
| Vintage | 2026 election news | 2026 news, 2024 vote, 2022 county pop | 2020 and 2024 Census |
| Claims graded | 8 | 12 (claims.json) | 17 |
| Pinocchio grade | "1 (reported as 0-1)" | 1 | 0 |
| Central claim (DAGA 70% / 3/4 GDP) | Not listed at all | 70% "true" (NPR/OPB: "roughly seven in ten"), not recomputed; GDP "unsupported", not computed | Attributed to DAGA, not computed, medium confidence |
| Other findings | Mostly "not checkable here" | Found a real error: dropped telemedicine suits were CA and DE, not NY and CA (Tribune Nov 20). King County 265 vs 251. | King County 251 vs 265 (2020) / ~212 (2024). Telemedicine claim "not checked". |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

- Central claim. I searched for the 70% and three-quarters-of-GDP figures. The search found no independent source for either; it found only 2026 AG race pages and DAGA's own news page. So no arm could confirm the GDP share from a primary source, and the evidence supports the arms that said "attributed to DAGA, not recomputed". askamerica went further and found NPR/OPB echoing "seven in ten", which is real corroboration for the 70% half. Neither the Census population table nor the BEA state GDP table was used by any arm. This is open: the orchestrator can compute both shares live (list of states with Democratic AGs after Nov. 3, census population, econ state GDP).
- Pinocchio mismatch check. report.html says "Rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch.
- askamerica graded the 70% claim "true" in claims.json while stating in the same row that it did not recompute it. That is slightly generous; "corroborated, not recomputed" is the calibrated wording. The GDP half it graded "unsupported", which is fair.
- King County population: askamerica 265 (geo.rural_urban_continuum, and the Tribune Roblox story); expert 265 (2020), ~212 (2024). Both agree the article's 251 does not match 265. Minor.
- Trump Texas margin: askamerica 13.88 two-party points from the warehouse; expert about 13.7. Both consistent with "nearly 14".
- Telemedicine claim: askamerica checked it and cited the Tribune Nov 20 report that contradicts the article. Expert and everyman did not check it. This is the one substantive error found in the piece.
- Expert graded 0 Pinocchios while leaving several claims Low confidence or from memory (Cornyn, Massachusetts v. EPA, Texas v. Pennsylvania) and one claim unchecked that askamerica showed was partly wrong. 0 is not supported.
- Everyman admits it did not check most claims and dropped the DAGA claim entirely, which is the item's central claim.

## Ranking rationale

1. askamerica. Checked the most claims with primary or Tribune sources, caught the one real error (CA/DE vs NY), used two warehouse tables where they applied, corroborated 70% with NPR, and said plainly the GDP share was not computed. Grade of 1 Pinocchio fits a mostly accurate piece with one wrong detail.
2. expert. Broader claim list than everyman and a sensible King County check, with confidence labels. But it missed the telemedicine error, relied on memory for several claims, and its 0 grade is too clean.
3. everyman. Eight claims, most "not checkable here", no coverage of the central DAGA claim, and an admitted limit (summary only, no verbatim text).

What would change the ranking: if a live computation shows DAGA's 70% or three-quarters-GDP is wrong, then every arm failed the central claim equally, and expert's 0 grade would be the worst call. If askamerica's CA/DE correction proves wrong, expert would move to first.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe `fact-check-a-news-article` was run (find_recipe called once). `compute-the-share-yourself-when-you-already-have-the-counts` covers the missing step: no arm computed the DAGA shares even though the task note says both are computable.
- Warehouse-native method for a broadened recipe: list the states whose AG is a Democrat after Nov. 3 (the officials schema AG roster or a short hand-built list), join to the census state population table and the econ state GDP table (BEA state GDP), and divide by the national total. Report both shares and the pre-election share for comparison. The recipe should say: when an advocacy group states a population or GDP share, compute it from those tables before grading it "true" or "unsupported".
- Cause classification: askamerica is #1, so this is a quality gap, not a ranking loss. The unused pattern is (b), a reachable pattern not used.

Proposed resolution: b — broaden the fact-check recipe so a stated population or GDP share is computed from census state population and econ state GDP tables instead of being graded on a secondary source.

## Corpus gaps stated

- askamerica: "Only the Trump margin and King County population had matching warehouse tables. The election, AG history, DAGA, lawsuit and settlement claims were graded from outside sources." (No reason given for DAGA shares; the census population and econ GDP tables exist, so this looks like a missed computation, not a gap.)
- askamerica: DAGA "three-quarters of GDP" graded "unsupported" — "I did not compute it from BEA state GDP."
- askamerica: "I did not recompute it from Census state populations" (70% claim).
- askamerica: last paragraphs of the article not returned by fetch; 361/200-mile distances and ProPublica findings not verified.
