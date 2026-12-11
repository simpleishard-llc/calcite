# Judge — news q10 washex-state-unemployment-systems-cyberattacks-17-states, 2026-12-11

**Question/claim:** Washington Examiner (2026-12-10): DOL is investigating cyber incidents at state workforce agencies; problems at over a dozen state UI sites; at least 17 states affected per the Washington Post; at least 10 states took systems offline.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). No unaided arm cites askamerica.ai (grep of everyman and expert files found no "askamerica" match). The askamerica answer is a same-day rerun on an engine build with a recipe catalog updated today; judged as the askamerica answer. Its calls.jsonl holds two sessions (seq restarts at 1); the second (14:31 onward) produced the current files.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | WebFetch summary of article, CBS/AP | CBS, AP via Orlando Sentinel, Nextgov, Yahoo copy of WaPo; warehouse searched (no table) | ABC11/AP, Nextgov, Yahoo/Engadget (WaPo), oig.dol.gov index |
| Grade | 2 Pinocchios | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 5 | 4 | about 4, in prose (OIG attribution, quote, 17, 10) |
| Central claim verdict | Partly confirmed (investigation real; "criminal investigation" via spokesperson) | True in substance; statement was from the OIG, not the department | 17 supported; DOL attribution wrong (OIG) |
| "At least 10 offline" | Contradicted (7 to 8) | Partially false (7 per AP/CBS) | Unsupported (7 / 9 at one point) |
| Visual | none | report.html | dashboard png + report |

## Verification

Central claim checked by search (AP, via SecurityWeek and ABC11): the DOL Office of Inspector General said it is "aware of cybersecurity incidents affecting state workforce agencies and is taking swift action"; DOL said "open criminal investigation"; 17 states hit per an unnamed official, at least 7 took portals offline, sites down in 9 states at one point (not all attack-related). This supports askamerica and expert: the central claim is true in substance with an OIG attribution wrinkle, and the "10 offline" figure is not supported.

- everyman says the Post attribution is "NOT CONFIRMED" and that it found no Post article. A Yahoo copy of the WaPo report ("at least 17 state unemployment systems") exists and askamerica and expert both reached it. This is a miss. everyman also admits it read only a summary of the article, so its 2 Pinocchio grade rests on thin text and on that miss. It did not catch the OIG-vs-department attribution.
- askamerica: the engine rating in report.html ("Rating: 1 Pinocchio") matches agent.md ("1 Pinocchio"). No mismatch. claims.json has 4 claims, all with sources; the "10 states" claim lists searches and a counter-figure. It states that the WaPo original timed out and so it could not rule out a different count there. That is calibrated.
- askamerica said paywall after two paragraphs and graded only the visible text. Fair: the article is paywalled for every arm.
- expert caught the same OIG attribution and the missing verbatim "spate" quote, and added the AP caveat about unclear relation. It says "rest of article paywalled: not checkable here", which is calibrated. It is terse and has no claim table.
- Open item: none that needs a warehouse query.

## Ranking rationale

1. askamerica: correct central verdict, four claims each tied to named primary or near-primary reporting, caught the OIG attribution and the omitted AI and criminal-probe context, noted the sidebar "70%" is not a claim, stated what it could not reach. Its claims.json is structured and the engine rating matches the prose.
2. expert: same grade and same key findings (OIG attribution, 7 versus 10, 17 supported via WaPo copy), but fewer claims laid out, no per-claim table, and it did not use the "criminal investigation" confirmation. Sound, less complete.
3. everyman: read only a summary, wrongly said the Post report was not found, graded 2 Pinocchios on partly mistaken grounds, missed the OIG attribution. It did correctly contradict the "10" figure and noted context omissions.

What would change the ranking: if the Post original showed a count of 10 offline, all three would be wrong on claim 4 and askamerica's hedge would matter most. If expert's table of claims were fuller, it could tie askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica used the existing recipe fact-check-a-news-article (served at seq 1 in both sessions) and searched the catalog before concluding there was no warehouse table for cyber incidents. The method was web-sourced, which fits since the corpus has no outage or incident data. Nothing done by everyman or expert is missing from askamerica's approach. Both sessions of askamerica pulled in extra Washington Examiner pages (sidebar articles), which cost a few calls but caught the "70%" sidebar. No change warranted.

Proposed resolution: d — askamerica ranks first; no actionable cause.

## Corpus gaps stated

- "The warehouse has no table for cyber incidents or portal outages (search_catalog flagged 'cyberattack' as unmatched). econ.state_ui_claims holds claims counts only." Reason: no incident or outage dataset; graded on primary reporting instead.
- "The WaPo original and DOL pages timed out." Reason: fetch failure, not a corpus gap.
