# Judge — news q4 icn-rooftop-solar-q3-installs-down-24pct, 2026-12-17

**Question/claim:** Inside Climate News (Dan Gearino, 2026-12-17), "Inside Clean Energy: rooftop solar tough year". Central claim: Q3 2026 US residential solar installs fell 24% (to 870 MW) and tariffs, rates and the credit phaseout made 2026 the worst year of the decade for new rooftop capacity.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py today (fingerprinted); askamerica used the production news-check prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no match. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | SEIA Q4 SMI (via search), pv magazine USA, Bloomberg Law, WoodMac coverage | Mercom, POWER (relays of SEIA/WoodMac), WoodMac 2025 leaderboard read directly, pv magazine USA, EnergySage. Warehouse searched; no relevant table | pv-tech, Mercom, pv magazine, Solar Power World, GV Wire. Some SEIA text via snippets |
| Vintage/window | Q3 2026; 2025 ranking | Q3 2026; 2025 ranking; Q4 2025 share | Q3 2026; Apr and Aug 2026 bankruptcy dates |
| Headline figures | 10.4 GW (-13%), resi 870 MW (-24%) | same, plus utility 8.7 GW (-12%), commercial 598 MW (+4%), resi lowest since Q3 2020 | same as askamerica, TaiyangNews 10.3 GW variance noted |
| Overall Pinocchio | 1 | 1 | 1 |
| Claims graded | 11 (4 verified, 1 partly inaccurate, 1 disputed, 1 plausible, 5 not checked) | 10 (4 true groups of figures counted separately; 2 partially false, 2 unsupported, 1 not checkable) | about 8 stated in prose; 2 flagged not verified |
| Central-claim verdict | "Worst of decade" plausible, not verified | "Worst of decade" partially false: only Q3 is shown to be the weakest in six years; full-year not reported | "Worst of decade" not primary-checked |
| Visual | none | report.html (engine report) | agent-report.html and dashboard PNG |

## Verification

- Q3 headline figures. I tried the SEIA Q4 2026 page directly; it returned HTTP 403 to me as it did to all three arms. All three arms report the same set: 10.4 GW, -13%; residential 870 MW, -24%; commercial 598 MW, +4%. askamerica cites Mercom and POWER for these, and its calls.jsonl shows fetches of both. I could not confirm the SEIA text myself. This is the same level of evidence for all arms (secondary relays of SEIA).
- Freedom Forever ranking. A WebSearch of the Wood Mackenzie 2025 installer leaderboard shows Sunrun first at 12.7% and Freedom Forever second at 6.1% (3.9% in Q4). This supports askamerica and everyman, who flagged the "top installer" wording. The expert accepted "top" from Solar Power World. Solar Power World's list is based on 2024 kW installed, so it does not establish a 2025 top rank. This is an expert miss, though the article's wording may rest on that list.
- Freedom Forever bankruptcy. Chapter 11 on April 15, 2026 (pv magazine USA, pv-tech) and conversion to Chapter 7 on Aug 7 (pv magazine USA). All three arms state this. The expert adds that the article's linked source covers only April. Good catch.
- Central claim ("worst year of the decade"). No arm found a full-year 2026 residential total. askamerica correctly says full-year is not yet reported and Q4 is a forecast, and grades the claim partially false. everyman calls it plausible (SEIA about -20%) but unverified. The expert lists it as not checked. The evidence supports askamerica's calibrated verdict: Q3 is established, the ranking claim is not. One caution: "partially false" is a firm grade where the evidence is only absent, not contrary. It is the weakest part of askamerica's work, but it explains the gap clearly and does not say true or false.
- Solar Negotiators closure (Nov 18, 2026, GV Wire). Only the expert checked it. askamerica did not list the claim. everyman marked it not checked. Coverage miss for askamerica and everyman.
- WoodMac 6% a year 2027-2031. askamerica (true, via Mercom) and expert (confirmed) checked. everyman did not.
- 30% credit for commercial and nonprofit, Gold Path Solar 85% to 50%. No arm found a primary source. askamerica graded both "unsupported", the expert "not checkable"/"not verified", everyman "not checked". All are calibrated. No arm graded either true or false.
- askamerica engine rating vs agent.md. `report.html` states "Rating: 1 Pinocchio"; `agent.md` states "Rating: 1 Pinocchio". No mismatch. claims.json has 10 claims, central claims are "worst year" (partially false) and Gold Path labor share (unsupported).
- Article text. All three arms read the article only through a summarizing fetch (askamerica got 403 on the page and /amp/). All disclose it. Quote grading was limited for all. askamerica did grade one quote as "not checkable here", which is appropriate.

## Ranking rationale

1. askamerica. Best primary-source evidence: it read the WoodMac 2025 leaderboard directly and found the Sunrun-first ranking. It was the only arm to give a reasoned verdict on the central "worst year" claim, and it kept the "not checkable" label to a private quote. It separated Chapter 11 from Chapter 7 with dates. Weaknesses: it did not cover Solar Negotiators or the H2 2025 rush claim, and "partially false" on the central claim is firmer than absent evidence strictly allows.
2. expert. Verified the most claims against sources, including Solar Negotiators and the Chapter 11 link gap, and noted the TaiyangNews variance. It missed the WoodMac ranking dispute and left the central "worst year" claim unchecked, so its verdict "every checkable claim held up" is thin on the piece's main overreach.
3. everyman. Caught the ranking dispute and the Chapter 11 history, and gave a good framing note on the 25D expiration. But five of eleven claims were left unchecked, including figures (commercial 598 MW, 6% forecast) that the other two arms verified.

What would change the ranking: a primary SEIA or WoodMac full-year 2026 residential total that shows 2026 is clearly the worst year would turn askamerica's "partially false" into an overgrade and lift the expert. If the article's "top installer" wording cites Solar Power World's list, the ranking dispute is weaker and the expert and askamerica move closer.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica was served `fact-check-a-news-article` and `surface-known-dissent-on-contested-claims` (calls.jsonl seq 2). It followed the fact-check recipe: fetch article, search the catalog, check primary and relay sources, report rating.
- Warehouse tables: search_catalog returned only EIA and census tables; no SEIA or WoodMac segment installation series. askamerica said so and fell back to web sources, which is allowed.
- Pattern from the expert that askamerica did not reach: checking every named local-business or event claim in the article (Solar Negotiators closure) with a news search. This is covered by the existing `fact-check-a-news-article` recipe; it is an execution gap, not a recipe gap.
- Pattern from everyman: add a framing note on attributing a decline to several causes when the source stresses one (25D expiration). Optional.

Proposed resolution: d — askamerica ranks first; the one missed claim (Solar Negotiators) is covered by the existing fact-check-a-news-article recipe, so no change is needed.

## Corpus gaps stated

- "search_catalog found no table with SEIA or Wood Mackenzie installation figures by segment. It returned only EIA generation and capacity tables and census tables." (agent.md)
- claims.json, central claim: "search_catalog returned only EIA/census tables, no SEIA segment installation series (term 'rooftop' unmatched)."
- claims.json, 30% credit claim: "search_catalog has no tax-credit rule table."
- Quote claim graded "not checkable here": Jake Trubiano, "We're back on the horse and picking up momentum." Reason: "A private interview remark and a figurative statement of sentiment; no published source or evidence can test it."
- Gold Path Solar labor-hours figure graded "unsupported": "Company-reported interview figure; no published primary source."

Open item for the orchestrator: no live warehouse query was needed or run; no askamerica number depends on one.
