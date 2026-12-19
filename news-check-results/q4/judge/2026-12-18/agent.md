# Judge — news q4 utilitydive-woodmac-acp-q3-2026-storage-record-6-7gw, 2026-12-18

**Question/claim:** Fact-check Utility Dive, "Energy storage up, prices down in Q3: WoodMac/ACP" (Dec 15, 2026). Central claim: the U.S. deployed 6.7 GW/16.2 GWh in Q3 2026, "setting a record for quarterly installation volumes."

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (askamerica-news-desktop, no compose_prompt fingerprint by design); everyman and expert prompts were composed by compose_prompt.py today with fingerprints. A grep for "askamerica" in the everyman and expert outputs found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | WoodMac release, Reuters/pv magazine on tariff probe | Article, Latitude/REM copies of release, pv magazine Q2, energy-storage.news Q3 2025, Utility Dive SEIA and Google/Voltus pages; warehouse searched, no table | Article (via summarizer), WoodMac release, solarbuildermag |
| Vintage/window | Q3 2026 | Q3 2026 vs Q2 2026 and Q3 2025 | Q3 2026 |
| Pinocchio grade | 1 | 2 | 0-1 |
| Claims graded | 19 rows (12 verified or consistent, 7 not checkable) | 12 in claims.json | about 11 listed in one line; no per-claim table |
| Central claim verdict | Verified as a record (no GWh test); notes in a side bullet that Q2 was the GWh record at 18.9 GWh | Partially false: GW is a record, GWh is not (Q2 18.9 GWh above Q3 16.2 GWh) | Core figures match; no flaw found |
| Visual | none | report.html, dashboard | agent-report.html, dashboard png |

## Verification

- Central claim. The WoodMac release (Latitude Media copy) says: "The U.S. energy storage market installed a record 6.7 GW of battery energy storage systems in Q3 2026." The 16.2 GWh appears only in the subhead and is not called a record. The pv magazine USA headline for Q2 reads "record 18.9 GWh in Q2". Q2 GWh above Q3 GWh means the article's GW/GWh pairing overstates the record. This supports askamerica's verdict. Everyman had the Q2 fact but did not apply it to the claim; expert missed it.
- Price claim ($938 to $857/kW, -9%). Release copies carry no price figures. Everyman and askamerica both called it unverified and checked the arithmetic (-8.6%). Expert says it matches the release, which I could not confirm in the copies read. Expert's "matches" is unsupported by evidence I can find.
- Texas 917 MW and Illinois 379 MW: not in the release copies. All three arms said they could not confirm.
- "Year to date 16%": release says utility-scale up 16% over year-ago levels. Everyman flagged the period label as unconfirmed. Askamerica graded it true and noted the period is the article's reading. Expert listed it as not confirmed.
- Named quotes. The article text I fetched attributes everything to organizations (WoodMac, ACP, Anza) and quotes no named person. Only the byline (Brian Martucci) appears. The release names John Hensley, Allison Feeney and Allison Weis, but the article does not quote them. So the empty subject_claims in askamerica's claims.json is not missed coverage. The fetch tool summarizes, so this rests on its report.
- Askamerica minor issues: it graded "Those groups project 708 GWh by 2030" true on the strength of a SEIA/Benchmark source, but the article words it as the WoodMac/ACP groups. That is a possible misattribution it did not flag. It also computed +28% for utility-scale GW against the stated +30%, and still graded the claim true; the release itself says +30%.
- Engine rating vs stated grade. report.html says "Rating: 2 Pinocchios, as computed by the engine from the graded claims". agent.md says "Rating: 2 Pinocchios." No mismatch.
- Open item: none that needs a warehouse query. The warehouse has no WoodMac/ACP table, and the engine's catalog searches (calls 5, 14, 15) found none.

## Ranking rationale

1. askamerica. It is the only arm that found the central flaw (GWh is not a record) and backed it with a dated primary-adjacent source. It reused the engine's grading, kept unsupported claims unscored, and its rating matches its text. Weaknesses: a 2 Pinocchio grade is a bit harsh for one framing issue, and the 708 GWh attribution went unflagged.
2. everyman. Broadest per-claim table and good use of "not checkable" (7 items, each with a reason). It checked the tariff probe through Reuters-based reports. It held the Q2 GWh fact but did not connect it to the central claim, so its central verdict (verified) is wrong on the GWh half. It said 1 Pinocchio.
3. expert. One-paragraph output. No per-claim table, no source per claim, and it says the price claim matches the release when no price figure appears in the release copies. It missed the central flaw. It did note its limits (summarizer read, paywalled Monitor).

What would change the ranking: if the full Monitor PDF showed GWh also at a record on some other basis, or if the article text carried a qualifier like "in power terms", askamerica's central verdict would weaken and everyman would move up.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica followed `fact-check-a-news-article` (served at call 1) and the engine's claim-level verdict scheme worked. The thing worth teaching: when an article pairs a record with two units (GW and GWh), test each unit against the prior quarter. Askamerica did this by checking the prior quarter's release. The existing recipe `fact-check-a-news-article` covers general claim checking; a one-line addition about testing each unit of a multi-unit "record" claim against the prior period is warranted but minor. Everyman's flagging that the "year to date" label may be a mislabel is also a pattern worth keeping. No warehouse-native method applies, since the data is a private-market report not in the warehouse.

Askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica ranked first; optionally add a multi-unit record test to `fact-check-a-news-article`.

## Corpus gaps stated

- "search_catalog found no table with WoodMac/ACP quarterly storage deployments or system prices. The EIA 860/860M tables hold generator inventory only, through 2025." Reason: private-market report, not in the warehouse.
- $938/kW to $857/kW graded unsupported: "The two prices appear only in the article." Pages tried returned no price figure.
- Texas 917 MW and Illinois 379 MW graded unsupported: "Not in the press release copies; the full Monitor PDF returned empty."
