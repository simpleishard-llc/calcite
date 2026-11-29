# Judge — news q3, WSOC-TV "SC ranks worst in the country for drunk driving" (2026-11-27), 2026-11-29

**Question/claim:** Fact-check the article, which relays a ConsumerAffairs study: South Carolina is the worst state for drunk driving; it has the highest rates of drunk drivers in deadly crashes and of deaths from them; both rates are more than twice the national average; North Carolina ranked 29th. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Study access | ConsumerAffairs 403; article read as a summary | Read the article and the ConsumerAffairs study directly | ConsumerAffairs 403 even with browser UA; used Wisevoter/Yahoo reproductions |
| Other sources | FITSNews / Beck & Beck NHTSA analysis | NHTSA Traffic Safety Facts DOT HS 813 813 (2024); warehouse `transport.fatal_crashes` | NHTSA 2024 share of deaths by state |
| Overall grade | 1 | 1 | 1 |
| SC rates | cites 9.2 and 6.92 per 100k from different sources | study: 7.3 and 7.6 per 100k; NHTSA 417 deaths, about 7.5 per 100k; 0.67 vs 0.36 per 100M VMT | 7.3 vs about 3.3; 7.6 vs about 3.5 |
| "Twice national" | not checkable | death half 2.2x confirmed; driver half unverified (no national figure printed) | both halves about 2.2x |
| NC 29th | not checkable | unsupported; NHTSA NC 449 of 1,619 (28%) fits mid-table | not checkable |
| Framing | depends on metric; DUI arrests mid-pack | composite index; SC third on share of deaths (40.2%); not first on arrests | composite; SC 40% second to Vermont 41%, tied with Texas |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Askamerica's warehouse check: 2024 total traffic deaths SC 1,038 and NC 1,619 from `transport.fatal_crashes`, matching NHTSA's table. 417/1,038 = 40.2%, consistent with its stated share. NC 449/1,619 = 27.7%, consistent with "28%". The 0.67 vs 0.36 per 100M VMT figures come from the NHTSA PDF, not the warehouse; the warehouse has no alcohol fields (gap filed: #1651).

Expert's national driver rate (about 3.3 per 100k) closes the one half askamerica left unverified. On the share-of-deaths ranking the two disagree slightly (askamerica: SC third; expert: second to Vermont, tied with Texas). Both read NHTSA 2024; a tie at 40% explains "second/third" either way. Not material.

Everyman's figures (9.2 per 100k from an older ConsumerAffairs page on 2022 data; 6.92 from a law-firm analysis) do not match the current study's 7.3/7.6, and it did not reconcile them.

## Ranking rationale

1. askamerica. The only arm that read the study itself, plus the NHTSA primary report, plus a warehouse cross-check of totals. It placed the composite against official measures (rate per VMT, share of deaths, arrests). Weak point: left the driver-rate half of "twice the average" unverified.
2. expert. Correct figures through reproductions, verified both halves of "twice", useful Vermont caveat. Did not reach the study or compute from NHTSA counts. Close; if the second half of claim 3 is weighted heavily, the gap narrows to near even.
3. everyman. Right direction, but mismatched figures from older or secondary sources and two claims unchecked.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Nothing new to teach: askamerica used the client fetch successfully where the unaided arms were blocked, and translated a private index into official measures. Gap filed: #1651 (FARS alcohol-impaired fatalities). Askamerica is #1, so no loss resolution applies.
