# Judge — news q1, Heartlander News "Kansas City ranked 5th most dangerous city in America despite lowest violent crime rates since 2018" (2026-11-30), 2026-12-01

**Question/claim:** Fact-check the Heartlander piece: SmartAsset ranks Kansas City 79th of 83 large cities for safety while KCPD reports 2025 homicides down 5% to the lowest since 2018, nonfatal shootings -31%, robberies -27%, 75% homicide clearance vs 58% national, 118 homicides through Nov. 19, 2026 vs 128, FBI national violent crime -4.5% (2024) and a record drop in 2025, plus quotes from Tuohey, Alexiou and others. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321 (each agent was pointed at its own `prompt.md`); askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 2 | 1 |
| SmartAsset rank | 79th of 83, composite | 5th from bottom; adds KC's violent-crime component (15.5 per 1,000, second-worst in the bottom ten) | 5th least safe, 79th inferred |
| KC homicides 2025 | KCPD via search; 138 vs 139 count conflict | Return A (`crime.cde_reta`): 141 to 135, -4.3%, lowest since 2016 | KCPD via search summary |
| "Lowest violent crime since 2018" | only homicide shown | Return A violent total 7,094 in 2025, lowest of 2016-2025 | only homicide shown |
| Shootings -31% / robberies -27% | accurate (KCPD release) | unsupported; Return A robberies -20.3% | not confirmed |
| 75% clearance | accurate as police-reported | unsupported (KCPD page 403) | verified via search summary |
| FBI 2024 / 2025 national | not verified | both read from FBI PDFs | 2024 from recollection; 2025 verified |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's warehouse queries are in `calls.jsonl` against `crime.cde_reta` (Kansas City PD Return A). Its Return A figures give the one direct test of the headline: total violent offenses at their lowest of the decade in 2025, which the unaided arms could not show and both described as "only homicide is documented". That finding cuts in the piece's favour, which makes askamerica's 2-Pinocchio grade harder to square with its own evidence.

Askamerica graded the KCPD-sourced figures (shootings, robberies, clearance) "unsupported" because the KCPD release returned 403. Both unaided arms reached the same release through search summaries and report that it states these figures. "Unsupported" on figures that the cited police release contains is a calibration miss: the honest grade was "not verified here", and the miss pushed the overall grade up a notch. `crime.cde_reta` also carries cleared counts (schema comment: reported/unfounded/actual/cleared), so the clearance-rate claim was checkable in the warehouse and was not computed.

## Ranking rationale

1. askamerica. Only arm to test the headline's violent-crime claim against agency-level primary data, and only arm to read both FBI national reports. Loses ground on the overstated "unsupported" grades and the 2-Pinocchio verdict, which is harsher than its own findings justify.
2. everyman. Correct on the ranking and the KCPD figures, useful context on other rankings and the 2024-vs-2025 timing mismatch; left the FBI figures unverified.
3. expert. Similar coverage to everyman but leaned on recollection for the FBI 2024 figures and confirmed less.

What would change it: if the KCPD release does not contain the -31%/-27% figures (no arm read it directly), askamerica's "unsupported" grades become correct and its lead widens. Everyman vs expert is close; expert's FBI 2025 check against everyman's broader KCPD coverage is roughly even.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

One pattern worth teaching: when a police department's release is unreachable, Return A in `crime.cde_reta` holds cleared counts, so a clearance-rate claim can be recomputed rather than graded unsupported. Askamerica ranked first, so no resolution was required today; noted as a candidate if it recurs. No gap filed: the unverified items are KCPD-only figures (nonfatal shootings, year-to-date 2026 homicides) with no federal dataset behind them, and quotes.
