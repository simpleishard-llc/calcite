# Judge — news story q2 (Fortune, truck drivers), 2026-12-09

**Question/claim:** Fact-check Fortune (2026-12-07), "Trump administration removed 33,000 truck drivers from roads in immigration crackdown." Central claim: the administration removed 33,000 drivers from the roads as part of a migrant crackdown.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both fingerprint markers (composed by compose_prompt.py); askamerica used the product's own news prompt verbatim. askamerica was resumed once for a claim-grouping fix only (the Bahar quote moved to subject_claims); its engine restarted during the resume and re-ran its fetches, with no change to findings. Grep for "askamerica" in the everyman and expert agent.md files returned no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; trade press (Transport Topics, CCJ, FleetOwner). DOT release 403. | Web plus warehouse (EIA diesel). FMCSA release, EO 14286, TT, FreightWaves, NPR, Forum page read. | Web only; FreightWaves, Overdrive, C-SPAN, NewsNation, FMCSA Aug release. |
| Vintage | Dec 2026 coverage | FMCSA Nov 4 2026; TT Dec 3 2026; diesel to Dec 7 2026 | FMCSA Aug 2026 (26,000+) as "latest official" |
| Pinocchio grade | 2 | 1 (engine and agent.md agree) | 2 |
| Claims graded | 12 | 10 author claims plus 1 subject claim | about 8 listed, 5 marked not checkable |
| Verdict on central claim | "Not matched"; found no source for 33,000 | Mostly true on the figure; headline framing partially false | Partly supported; no primary doc for 33,000; confidence medium-low |
| Visual | none | diesel line chart dashboard | dashboard png and html report |

## Verification

Central claim. The article rests on the 33,000 figure. askamerica fetched the FMCSA release (operation-highway-shield page). The logged fetch text in calls.jsonl reads: "Knocked 33,000 drivers out of service who could not speak basic English or read road signs" and "Revoked 31,000 illegally issued licenses". My own fetch of that FMCSA URL returned HTTP 403, so I could not read the page directly. A web search found no 33,000 in the older DOT/FreightWaves items (26,000+, Aug 2026). Those are earlier counts, consistent with a later 33,000 and a 35,000 figure at Dec 3. The logged quote is the only primary-source text available and it supports askamerica: the figure is real, the measure is out-of-service orders, and the immigration arrests (5,188) are a separate number.

- everyman said "I found no source for 33,000" and listed 28,000/31,000/35,000 as conflicts. That is wrong: the 31,000 is a separate licence-revocation count in the same FMCSA line. It graded the headline number "not matched" when a primary release exists.
- expert called 26,000 (Aug 2026) the latest official figure. That is stale by three months. It never found the Nov 4 release.
- 5,200 vs 5,188: all three agree.
- SONAR $3.77: askamerica says true per a FreightWaves search summary (Dec 3, fuel-inclusive); it called the 37% unsupported. everyman said unconfirmed and suggested a different series. expert said not found. I did not check this independently. Open item for the orchestrator: whether SONAR NTI hit $3.77 on Dec 3 2026.
- Diesel: askamerica warehouse value $5.286 on 2026-12-07 vs $3.758 on 2025-12-01, peak $6.292 on 2026-11-02. Report text shows $5.29, $3.76, $6.29, +41%. Consistent. A live query is needed to confirm the warehouse numbers (open item). The Nov 2 peak and later fall is context the other arms did not find.
- 60% of cargo: only askamerica checked it (64% to 73% by measure) and graded it mostly false. everyman and expert left it unchecked.
- ATRI turnover 48%/46.6%: everyman found FleetOwner reporting on ATRI and graded it supported. askamerica graded it unsupported (page 403). expert not checkable. everyman's evidence is the stronger of the three here, though it was a secondary source.

Penalties. askamerica missed the DOT "100% preventable" quote and the Belzer quote; both everyman and expert listed them. everyman graded one claim "Mostly supported" for a deregulation history claim with no check. expert's "not checkable" list covers claims everyman and askamerica did check (60%, 18% foreign-born), so it left work undone.

askamerica claims.json vs report. Engine rating in report.html: 1 Pinocchio (75/100 honesty; 3 true, 3 mostly true, 1 partially false, 1 mostly false, 2 unsupported, 10 graded). agent.md states 1 Pinocchio. No mismatch. agent.md also says its own editorial read would weigh the headline framing more heavily; the headline claim is graded partially false, which supports a 2.

## Ranking rationale

1. askamerica. It was the only arm to reach the primary FMCSA wording for the 33,000 figure and to split the figure from the immigration arrests. It checked the most claims against reads of actual pages, ran the diesel query, and flagged the omitted diesel decline. It stated limits and the engine restart. Weakness: 1 Pinocchio with a lead sentence "balanced and mostly accurate" undersells a headline it graded partially false. It dropped the "100% preventable" quote.
2. everyman. Wide claim coverage (12) and a good framing critique (temporary out-of-service vs removal, two groups blended). But it wrongly said no source for 33,000, so its central numeric check was wrong, and it never reached a primary document.
3. expert. Same correct framing critique and the same 2 Pinocchio grade. But it relied on a stale 26,000 figure as the latest official, left more claims unchecked, and called its central number medium-low confidence when a primary release existed.

What would change the ranking: if the FMCSA page does not actually carry the 33,000 text, askamerica would lose its main edge and everyman would move up; if the SONAR $3.77 claim is false, askamerica's "true" on it would cost it.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe `fact-check-a-news-article` was served (find_recipe returned it). It covers this task. Patterns worth teaching: everyman and expert both asked what the headline measure means (temporary out-of-service vs removal) and askamerica reached it too. everyman's use of trade press for ATRI turnover found a source askamerica missed; the existing recipe could say to try an alternate secondary page when the cited page returns 403. askamerica also left the quoted-expert claims (DOT "100% preventable", Belzer) ungraded and unlisted; the recipe's extract-every-claim step covers that, so this is a use gap, not a recipe gap.

askamerica is #1, so no loss classification applies.

Proposed resolution: d — askamerica ranked first; no change needed beyond optionally noting the 403 fallback and quoted-claim coverage in the existing recipe.

## Corpus gaps stated

- "The warehouse has no table for out-of-service counts, arrests, SONAR or turnover; only diesel was checked there." (agent.md Limits)
- Turnover 48%/46.6%, graded unsupported: "Cited page thehaulway.com returned HTTP 403 ... engine copy search returned only 2013-2018 ATA articles ... no ATRI 2024 page loaded."
- 37% year-over-year, graded unsupported: "No year-ago NTI value found; the SONAR page read carries no historical values."
- Bahar visa cap remark, graded unsupported: "USCIS H-2B page returned 403; no page read states the cap."
- agent.md: "Haulway, USCIS and Congress.gov pages returned 403, so those claims are not confirmed."
- No claim was graded "not checkable here" in claims.json.
