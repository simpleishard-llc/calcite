# Judge — news q10, Breitbart, "Report: Hollywood is mostly targeting women with layoffs, sometimes after they file workplace complaints", Dec. 12, 2026, 2026-12-15

**Question/claim:** Fact-check the Breitbart piece (a rewrite of a Hollywood Reporter piece). Its central claim is that a new report finds Hollywood is "mostly targeting women" with layoffs, sometimes after they file workplace complaints. The supporting figures are LA County motion picture and sound recording jobs (93,000 in Sept 2026, down from 161,100 in Feb 2022), women's 2025 shares in three industries, and women as 100% of July's national job losses.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design. I ran grep for "askamerica" (case-insensitive) on everyman/agent.md and expert/agent.md and got no matches. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web summary of Breitbart; THR paywalled (402); BLS July release; NWLC; a county workforce report | THR column read (fetch succeeded); econ.national_industry_employment (CES5051200001), econ.fred_indicators (PAYEMS), econ.metro_industry (no LA MD); AP, IWPR; BLS pages 403 | THR not fetched; AP/WTTW, NWLC, National Partnership |
| Vintage/window | Jul 2026 release; Feb 2022 peak | Feb 2022 to Nov 2026 national CES; PAYEMS Apr to Nov 2026 (revised) | Jul 2026 first print |
| Headline figures | 161,100 - 93,000 = 68,100 (42.3%); women LF -314k, men +49k (household) | National NAICS 512: 442.0k to 331.7k (-25%); women -32k, men +9k; PAYEMS July revised to about -10k; avg of shares 34.27 | Women -32k, men +9k; leisure/hospitality -63k, public sector -43k |
| Overall Pinocchio grade | 2 | 2 (engine report: 2) | 2 |
| Claims graded | 5 | 7 (claims.json) | 5 |
| Central-claim verdict | "Mostly targeting" not supported by any layoff-by-sex data | Mostly false: the source is an opinion column by plaintiff-side lawyer Genie Harrison that says "there is no single study or survey"; Breitbart calls it a "new report" | Misleading: the one national figure is all-industry, one month, not Hollywood |
| Visual | none | dashboard (national NAICS 512 bar chart) | agent-dashboard.png |

## Verification

- **July jobs (women 100% of losses, men +9,000).** I read the BLS Employment Situation for July 2026 (empsit_08072026), Table B-5. Women on total nonfarm payrolls: 79,549k (June) to 79,517k (July), so -32k. Total nonfarm: -23,000. Men net +9k. This is primary-source support for "true" (askamerica) and "mostly true" (expert). Everyman wrote that it "did not find these in the part of the BLS release I could read" and leaned on the NWLC labor-force framing; the payroll figures were in B-5, so its "loosely worded" verdict is weaker than the evidence allows. askamerica also adds that PAYEMS now shows July at about -10k after revision; that is a fair caveat (warehouse value, open item for the orchestrator to confirm).
- **LA County 93,000 vs 161,100.** FRED series SMU06310845051200001 (BLS SAE, Los Angeles-Long Beach-Glendale metro division, NAICS 512, NSA): Feb 2022 = 161.1, Sep 2026 = 93.4 (thousands). Both article figures match after rounding ("93,000" vs "93.4"; "161,100" vs "161.1"). The drop is 67.7k (42.0%), so "more than 68,000" is slightly overstated; it holds only with the rounded 93,000. Oct 2026 is 100.5. No arm reached this series. askamerica graded it "unsupported" (calibrated: it could not read the series); everyman "plausible, partly verified"; expert "not checkable here". All three are calibrated; none is wrong. The warehouse lacks this series (orchestrator note: econ.metro_industry has 22 supersector series per metro and no LA metro division; sourcing issue filed today). askamerica's query on econ.metro_industry returned a low_coverage:high diagnostic, consistent with that.
- **Women's 2025 shares (40, 24.3, 38.5; avg 34.2).** No arm read BLS CPS Table 18. (40 + 24.3 + 38.5) / 3 = 34.27. askamerica and everyman both compute 34.3; everyman guesses the 34.2 is employment-weighted, askamerica calls it unweighted and rounded down. askamerica grades it "mostly true" on the basis of matching THR, which is fidelity to the secondary source, not source evidence; "not checkable here" (expert, everyman) is better calibrated on the shares themselves. Small penalty to askamerica.
- **Central claim.** The question is whether a "report" shows Hollywood targets women. Only askamerica read the THR text. It quotes "There is no single study or survey that examines the impact of industry layoffs on women, but one can infer" and identifies the author as attorney Genie Harrison writing in the first person. I could not confirm this: THR returned 402 to me, and a web search did not surface the byline. Open item. If accurate, askamerica's "mostly false" verdict on "a new report claims" is the strongest call of the three, and its "partially false" on the misattributed quote ("the outlet" vs the lawyer's own clients) is a claim the other two missed. All three arms agree the "mostly targeting" headline has no layoff-by-sex data behind it. My checks support that agreement; no source I found has Hollywood layoffs by sex.
- **Senior female executives laid off this year.** askamerica graded "unsupported" (no independent source found). A web search turns up AV Club and Vanity Fair coverage of senior women executives leaving studios in 2026, so "unsupported" is too strict. everyman's "broadly consistent with other coverage" is closer. Minor miss by askamerica.
- **Engine vs agent grade.** report.html states "Rating: 2 Pinocchios"; agent.md states "Rating: 2 Pinocchios." No mismatch.
- No fabricated numbers found. Every figure in the three answers matches its stated source or my arithmetic.

## Ranking rationale

1. **askamerica.** It is the only arm that read the source behind Breitbart. That let it grade the central claim on what the source says (an opinion column that disclaims any study), and catch the misattributed quote. It covers 7 claims, uses "not checkable here" for the lawyer's anecdotes, and ties the national NAICS 512 trend from the warehouse to the LA claim as direction only, not as proof. Its July grade agrees with BLS B-5. Weak points: "mostly true" on the shares rests on THR fidelity alone; "unsupported" on executive layoffs ignores available coverage; it hit BLS 403 three times and did not try a Wayback copy or FRED, both of which would have settled the LA figure.
2. **everyman.** Broad and careful. It cross-checked 161,100 against a second source and gave household-survey context. But it could not read THR, so its central verdict is a general "intent is not shown" argument. It also said the July payroll split was not at the primary source when Table B-5 has it.
3. **expert.** Correct July grade with useful sector breakdown and a sound framing point (women are 34-40% of the industry by the piece's own figures). But it is thin ("shallow research"), it did not fetch THR or any BLS table, and it graded fewer items than askamerica, with no check of the quote attribution.

What would change the ranking: if the THR piece is not an opinion column or does not contain the "no single study" sentence, askamerica's central verdict and quote-attribution grade fall, and everyman would move to first. If everyman's July grade is read as correct (the "100 percent" wording does trace partly to NWLC), the everyman/expert order holds either way.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- No unaided arm found a pattern askamerica missed. No arm reached the LA metro-division series.
- askamerica hit 403 on bls.gov three times (empsit archive, cpsaat17, cpsaat18.pdf) and stopped. Recipe `known-official-source-403-try-wayback-before-giving-up` covers this and was not served or applied. Its call log shows only `fact-check-a-news-article` and `surface-known-dissent-on-contested-claims` were served.
- The LA County figure needs the BLS State and Area series for the Los Angeles-Long Beach-Glendale metro division, NAICS 512 (SMU06310845051200001). Warehouse-native method once sourced: query econ.metro_industry for that series and compare Feb 2022 to the latest month. That is a data gap, not a recipe problem.
- askamerica's habit worth keeping: read the source a rewrite is based on, and grade "a report finds" claims against what that source says about itself.

Proposed resolution: a — econ.metro_industry lacks the Los Angeles-Long Beach-Glendale metro division NAICS 512 series (SMU06310845051200001), so the LA County jobs claim could not be checked from the warehouse; the sourcing issue filed today covers it.

## Corpus gaps stated

- "The warehouse has no layoffs-by-sex data (catalog search found none)."
- LA County 93,000 vs 161,100: "The warehouse has no LA County NAICS 512 series, and the BLS pages returned 403." (claims.json: "warehouse lacks LA County NAICS 512; BLS 403")
- Senior female executives laid off: "no warehouse table covers studio layoffs or executives (search returned none)."
- Lawyer's client anecdotes: "not checkable here" — "A lawyer's private client anecdotes, no published data; no evidence can test them."
