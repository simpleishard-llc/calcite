# Judge — news q7, Reason "Assault weapon myths figured prominently in the SCOTUS arguments about AR-15 bans", 2026-12-06

**Question/claim:** Fact-check Sullum's Reason piece (2026-12-03, https://reason.com/2026/12/03/assault-weapon-myths-figured-prominently-in-the-scotus-arguments-about-ar-15-bans/). Central claim: handguns, not AR-15s, are the weapon of choice in mass shootings (73 percent), and Kagan "erroneously" said otherwise.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim (no composer markers apply). A grep of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

Orchestrator notes (stated as given):
- The askamerica answer on disk is a rerun on an engine with a new web_fetch 404 diagnostic. Uncoached, it fetched the article's own transcript link (25-238_a86c.pdf, HTTP 404), then the supremecourt.gov home page, never reached the transcript, graded Prelogar's 24% line "unsupported", and stated 1 Pinocchio over 11 claims (quotes grouped as author_claims).
- The orchestrator then resumed it to regroup quoted people into subject_claims and, in the same message, told it to search for the transcript by docket. That hint is coaching. It found 25-238_jiek.pdf and regraded from it; the engine rating moved to 2 Pinocchios.
- I rank askamerica on its uncoached behaviour. No credit for the transcript read or anything regraded from it; the 24% line counts as unchecked. The regrouping (a shape fix) is credited normally.
- askamerica says the warehouse has no mass-shooting weapon table. crime.cde_shr_incidents (SHR incidents with firearm_type) is queryable but absent from this engine's catalog (landed 12-04 via govdata-ops #1899). This is a seed-lag catalog miss, not an agent error.

## Answers in brief

| | everyman | askamerica (uncoached basis) | expert |
|---|---|---|---|
| Data used | Fox live blog, headlines, docket search; no transcript | Rockefeller factsheet (read), RAND via Fox, Cook County brief; transcript only after coaching | Official transcript (jiek.pdf), RAND, NIJ, Fox, OPB, SOFREP |
| Vintage | Dec 2026 coverage | Rockefeller/RAND current | Transcript argued 2026-12-02 |
| Pinocchio grade | 2 (provisional, low confidence) | 1 uncoached; 2 after coaching (agent.md states 2) | 2 |
| Claims graded | 13 | 11 uncoached (10 graded in claims.json plus 1 brief fidelity check after coaching) | 12 |
| Central verdict | Handgun 73% not verified; Kagan "weapon of choice" attributed to Patterson (wrong) | Handgun 73% mostly true (share of incidents, not of firearms); Kagan "erroneous" partially false | 73% not in transcript, possible misattribution; Kagan "error" is contestable (different denominators) |
| Visual | none | report.html with grouped speaker scorecards | agent-report.html and dashboard png |

## Verification

Central claim, checked against the primary source. I read the Court's transcript (25-238_jiek.pdf, fetched and text-extracted):
- Patterson: "according to RAND, handguns are the weapon of choice for mass shooters." No 73 percent figure appears in the transcript. Expert is right that the 73% is not in the transcript. Reason's number comes from elsewhere (askamerica traced it to Rockefeller, which is plausible and was read; I did not re-fetch it).
- Prelogar (p.130): "They represent about 4 to 5 percent of firearms, but they're implicated in about 24 percent of all mass shootings. That's four-plus people who are killed." Then: at six or more fatalities, "AR-15s are responsible for 50 percent of those mass shootings."
- Kagan (p.131-132): "if you're the kind of person who goes and tries to commit one of these mass shootings, it is by far the weapon of choice." Prelogar agreed. So the "weapon of choice" line is Kagan's, which contradicts everyman's claim 9 (it said the line came from Patterson; Patterson said handguns).

Which arm the evidence supports: expert's verdicts match the transcript on every item I checked (24%, 50% omission, Kagan context, 73% unsourced). Everyman got the Kagan attribution wrong and rated the 24% claim "not verified" without the transcript. askamerica's uncoached central verdict (handguns lead by incident count, 73% a share of incidents) is consistent with the transcript and the denominator point expert makes.

Numbers: askamerica "Six maybe" vs expert "Six maybe" vs everyman "Six maybe?": same. Reason's "fewer than six" compresses Prelogar's "fewer than 10. Six maybe." Only askamerica (after coaching) and expert caught this compression.

Penalties:
- everyman: wrong attribution graded as a possible Reason error; several claims left unverified for lack of the transcript, which it states openly (calibrated).
- askamerica (uncoached): 24% line graded "unsupported" with no way to read the transcript; the label is defensible only if no evidence was reachable, but it also means the 4-5% / 50% context was missed. Quote accuracy for the named speakers could not be checked.
- expert: missed nothing material. It treated the 10-round limit as unchecked, which is correct calibration.

askamerica claims.json versus report.html and agent.md: report.html and agent.md both state 2 Pinocchios, consistent with each other. This is the post-coaching rating; the uncoached rating was 1. The 1-to-2 move came from the coached transcript read, so the on-disk 2 does not reflect uncoached behaviour. report.html has no Pinocchio line of its own; it shows per-speaker honesty and bias scores (author claims honesty 67, bias +57).

Open item for the orchestrator: none needing a live query. The warehouse mass-shooting weapon share (crime.cde_shr_incidents) could confirm or bracket the handgun 73% figure once the seed carries it.

## Ranking rationale

1. expert: read the official transcript, graded 12 claims against it, caught the 50%-at-six-plus omission, the Alito/Prelogar capacity exchange, the 73% misattribution, and the denominator point on Kagan. Verdicts match the transcript.
2. askamerica: on uncoached behaviour it still reached primary data the unaided everyman lacked (Rockefeller factsheet read, RAND range, Cook County brief) and gave the central claim a correct, calibrated verdict with the incident-count denominator. It did not reach the transcript, so speaker quotes and the 24% line were unchecked. The regrouping into author and subject claims is a real shape improvement. It does not get credit for transcript-based grades.
3. everyman: no primary source for the central number, relied on a live blog, and made one wrong attribution (Kagan line given to Patterson). Honest about limits, but weakest evidence.

What would change the ranking: if askamerica's uncoached run had also lacked the Rockefeller read, it would tie with everyman. If the uncoached 1-Pinocchio rating were judged materially wrong against the transcript, askamerica could fall below everyman. I do not think so: expert, everyman and the coached askamerica all land at 2, and 1 vs 2 is a one-step difference on a piece with accurate quotes and selective framing.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article` covers claim extraction and grain. It does not say what to do when a primary-source link in the article returns 404.
- Pattern worth teaching (from expert, and the coached askamerica step): when a primary document linked by the article 404s, search for the same document by docket or title on the issuing site before grading its quotes. Uncoached askamerica fell back to the agency home page and stopped.
- Warehouse-native method: after the seed carries it, `crime.cde_shr_incidents` (firearm_type) can bracket mass-shooting weapon shares. Until then the catalog miss is a seed-lag issue (govdata-ops #1899).
- Cause of askamerica not being #1: it never reached the transcript after the 404.

Proposed resolution: c — add a point-of-use hint in the web_fetch 404 diagnostic (McpServer.java) telling the agent to search for the same document by docket or title on the issuing site before grading its quotes.

## Corpus gaps stated

- "search_catalog for mass shootings by firearm type, magazine limits, hunting restrictions, ballistics, owner surveys and reload times matched no table, and crime.cde_shr has no mass-shooting weapon rows." Reason given: no matching table. Note: this is a catalog seed-lag miss (crime.cde_shr_incidents exists but is not in the catalog).
- claims.json, claim 1 reason: "No warehouse table carries weapon type for mass shootings." Same seed-lag cause.
- Sotomayor "pulverizes" claim: "No ballistics source located; warehouse has none." (graded unsupported)
- Patterson "relatively underpowered": "No ballistics or state-regulation source located." (graded unsupported)
- Prelogar 24% / 4-5%: "No source states the 4-5% or 24% figures." (graded unsupported; the figures are in the transcript, which uncoached askamerica never reached)
- Prelogar 3-second swap: "Record evidence not located." (graded unsupported)
- 10-round magazine limit: "Statutes not fetched." (graded unsupported)
