# Judge — news q2 ajc-georgia-142-of-159-counties-health-shortage, 2026-12-07

**Question/claim:** 142 of Georgia's 159 counties are health professional shortage areas (attributed to a Georgia House study committee); 82 counties have no OB/GYNs and 63 have no pediatricians; $4M United Health Foundation effort.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK (compose_prompt markers present); askamerica ran the product's own news-check prompt verbatim (no fingerprint by design). A grep of the everyman and expert answers and expert's agent-report.html finds no mention of "askamerica", so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (MedicalDaily, Georgia Policy Institute, WABE/GPB, WSB). No HRSA or state table pulled | Warehouse HRSA AHRF (health.ahrf_physician_specialty, ahrf_physician_supply, 2022-2023) plus Georgia Board of Health Care Workforce 2020, UHG release, linked HR 753 report | Web only (UHG release, Goodwill, ACASignups, AJC 11/2, Atlanta News First, state workforce board via search summary) |
| Vintage | Mixed; flags year dependence | AHRF 2022/2023; Board 2019-20 | Mixed; 2020 board count, 2026 news |
| Headline figures | 142: partly verified (GPI says 149 primary-care HPSAs); 82: verified, year-dependent; 63: not checked; ACA 400k imprecise | 142: unsupported (not in cited HR 753 report); 82: mostly true but stale (AHRF 75, Board 82); 63: partially false (Board 65, AHRF 68); "fourth of counties": unsupported (AHRF 15 of 159 with zero PCPs) | 142: supported; 82 and 63: supported; ACA mixed (370k/430k); Goodwill $4.7M vs $4.5M flagged |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 14 | 9 rows in claims.json (3 of them restate the grant split and ACA passage) | 13 |
| Central-claim verdict | Partly verified, definition caveat | Event real, $4M includes ~$0.5M in-kind; shortage stats attributed to a committee that did not publish them | Supported, with in-kind caveat |
| Visual | none | dashboard.png (OB/GYN counts, article vs sources) | agent-dashboard.png |

## Verification

Central claim. WebSearch shows the 142/82/63 figures appear in AJC and MedicalDaily and are attributed to a House study committee. None of the coverage links the committee's own report. Older sources carry the same numbers: "Sixty three Georgia counties have no pediatrician" is in a 2017 House Rural Development Council presentation, and a 2015 Healthcare Georgia Foundation report gives 79 no-OB/GYN and 63 no-pediatrician. Georgia Policy Institute gives 82 and 65. So the 63 and 82 figures are old and recycled; 142 of 159 HPSA is plausible but I found no HRSA table confirming it for 2026. The evidence best supports askamerica's reading (attribution unsupported, figures dated, not a clean "supported"). It does not support expert's flat "check out".

Numbers across arms (commas and units stripped, substring-matched):
- 82 no-OB/GYN: askamerica "82 (Georgia Board of Health Care Workforce, 2019-2020 licensure)" vs expert "2020 state count also 82 OB/GYN" vs everyman "Board ... 2019-20 shows 82". All agree.
- 63 no-pediatrician: askamerica Board 65 (2019-20), AHRF 65 (2022), 68 (2023). Everyman: not checked. Expert: "2026 Atlanta News First: 63", a press echo, not primary. The 63 matches 2015-2017 sources, so expert's support is circular.
- 142/159 = 89.3%: all arms consistent. Everyman cites 149 primary-care HPSAs (GPI), noting the definition issue. Expert cites "Georgia workforce board / HRSA via search summary", with no table read.
- Goodwill: askamerica and expert both find UHG says $4.7M and nearly 60,000; AJC says $4.5M and more than 60,000. Everyman did not check it.
- ACA: askamerica 430,000 (MedicalDaily); expert 370,000/430,000; everyman 350,000/474,000. All call 400,000 imprecise or order-of-magnitude. Askamerica did not query warehouse ACA tables.
- Grant split $3M + $0.5M + ~$0.5M in-kind: all three note cash is about $3.5M or in-kind is included (everyman did not state it).

Warehouse figures (75 and 68, 15 of 159) cannot be checked by me. Open item for the orchestrator: rerun the logged SQL on health.ahrf_physician_specialty (obgyn_gen, ped_gen, GA, 2022-2023) and ahrf_physician_supply. Caveat: AHRF counts general OB-GYN physicians only, so a gap against the Board's 82 is partly definition, and "stale" is a softer label than askamerica states.

Penalties: expert graded 142, 82 and 63 "supported" with a search summary and a press echo as evidence. Everyman's 142 caveats and "not checked" on 63 are better calibrated. Askamerica graded 142 "unsupported" because the cited report lacks it, which is fair, but it did not try HRSA's HPSA data directly (stated in claims.json). Askamerica's two "not confirmed" claims were handled with explicit reasons.

Rating consistency (askamerica): report.html says "Rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch. Note agent.md also calls the piece "very biased" (bias 82), which sits oddly beside a 1 Pinocchio mostly accurate grade, but the Pinocchio figures agree.

Missed claims: expert and everyman checked the ACA 900,000 and 11-29% premium claims more directly than askamerica, which folded them into one reconstructed claim. Everyman and expert both list the three quotes as not checkable. Askamerica did not list the quotes at all.

## Ranking rationale

1. askamerica. Only arm that tested the article's attribution (the House committee did not publish these figures) and found the 82 and 63 figures trace to older Board data. It used warehouse AHRF counts and primary state data, and gave dated, quoted values. Weaknesses: thin on ACA and quotes, did not try HRSA HPSA.
2. everyman. Honest about depth ("no primary HRSA/state data"), flagged definition and year dependence on 142 and 82, and marked 63 unchecked rather than guess. Missed the Goodwill discrepancy and in-kind point.
3. expert. More primary sources on UHG and Goodwill and on ACA ranges, but it graded the three shortage figures "supported" on search summaries and a recycled 63. Central verdict is overconfident.

What would change the ranking: if a live query shows the AHRF counts are wrong or a different definition than stated, askamerica's "stale" framing weakens and it could fall to middle. If HRSA data shows 142 is exact for 2026 and the committee did publish the figures, expert's verdict would be correct and move up.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica did the right thing on tracing a quoted statistic to its original source and date (see recipe id covering a fixed "as of" date on a widely cited statistic, near recipes.json line 487). Expert and everyman did not add a pattern askamerica missed, except more direct checks of the ACA claims. Gap: askamerica reported "The warehouse has no HPSA table", so the central 142 claim could not be tested in the warehouse. A new or broadened recipe is not needed for ranking, but a warehouse-native method would be a HRSA HPSA designation dataset in the health schema, queried by county FIPS for Georgia.

Proposed resolution: a — HRSA HPSA designation data (primary care, dental, mental health, by county) is missing from the health schema, so the central 142-of-159 claim could not be checked in the warehouse.

## Corpus gaps stated

- "The warehouse has no HPSA table." (142 of 159 claim; HRSA's own HPSA data was not fetched.)
- "Warehouse has no foundation grant table; UHF's own release was not located" (the $4M claim).
- ACA claim: "warehouse ACA tables were not queried" and WABE returned HTTP 403.
- The legislature landing page "returned only a 'Loading' stub"; this is a web limit, not a warehouse gap.
- "2 claims could not be confirmed" (summary line): the 142 HPSA claim and the "fourth of counties" claim are graded unsupported rather than false.
