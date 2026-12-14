# Judge — news q2 — HousingWire, "Second-lien withdrawals highest since 2007", 2026-12-14

**Question/claim:** Fact-check https://www.housingwire.com/articles/second-lien-withdrawals-2007/. Central claim: $31.1B of second-lien home equity withdrawals in Q3 2026 is the largest quarterly volume since late 2007 (ICE Mortgage Monitor).

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. Grep of the everyman and expert answers for "askamerica": no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Fetched ICE Dec 2026 page and a search for earlier ICE data; NMP blocked | ICE Dec 2026 release plus Yahoo copy, ICE Aug 2026 and Dec 2025 Monitors; 18 query/catalog calls (FRED, NY Fed household debt) | ICE release via Yahoo/StockTitan/GSM mirrors; ICE PDF not retrieved |
| Vintage | Q3 2026 | Q3 2026 | Q3 2026 |
| Pinocchio grade | 1 | 1 (report.html also says 1; no mismatch) | 0 |
| Claims graded | 13 rows | 10 claims in claims.json (8 article claims, 2 quotes) | about 8 rows, no quote check |
| Central verdict | "Unresolved": ICE says the same, but a 2025 report put Q3 2025 near $33B, also "highest since 2007" | "Mostly true", with the Q3 2025 conflict named and the article faulted for omitting it | "Verified"; the $33B snippet is called unverified and dismissed |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

Central claim, checked by me. ICE's December 2025 Mortgage Monitor PDF (mortgagetech.ice.com, imt-december-2025-mortgage-monitor-report) prints: "Second lien equity withdrawals hit $33B (+7% Q/Q), the largest since 2007." It also gives $55.9B total and $22.9B cash-out for Q3 2025.

So the Q3 2025 figure printed a year ago is $33B, above the $31.1B in the new release. Both ICE editions say "largest since 2007". The new release's "+3% YoY" implies about $30.2B for Q3 2025, so ICE either revised its history down or the new record claim conflicts with its prior edition. I could not find a revision note. The article does not mention it.

- Supports everyman most closely: it marks the claim "unresolved" and notes 31.1 < 33.
- askamerica names the same conflict, but writes that it read the Dec 2025 Monitor yet "did not read the $33B in a primary text", and grades the claim "mostly true". The source finding in claims.json ("ICE says 19-year high") sits oddly beside its own conflict note. It still faults the article for omitting the conflict.
- expert grades 0 Pinocchios and "Verified" on the record, then calls the $33B snippet unverified. Its own +3% YoY arithmetic hints at the same conflict, but it does not follow it up. This is the weakest handling.

Other numbers. Strip-and-match on both sides:
- $55.4B, 552,000, $31.1B, 56% (31.1/55.4 = 56.1%), $24.3B (55.4 - 31.1): all three arms agree and these reconcile.
- Tappable equity: article says $11.3T (Walden quote) and the 0.47% math needs $11.7T (55.4/11.7 = 0.47%; 55.4/11.3 = 0.49%). All three caught it. askamerica graded it "mostly false" with Aug 2026 ICE giving $11.7T at Q2; expert reached the same arithmetic.
- 58% / 49% debt paydown: ICE release says "roughly 60%" and "about half". everyman and askamerica caught the imprecision; expert did not list it.
- HELOC 6.93% vs 30-year 6.86% and "first time since late 2022": everyman and askamerica mark it unverifiable. everyman also notes 7.2% looks odd against a 30-year fixed rate. expert does not address it. askamerica ran a FRED MORTGAGE30US query but still found no crossover source.
- Debt balances ($48,400 etc.): all three say not checkable. askamerica queried NY Fed household debt, which measures something else, and said so.
- State figures: everyman and askamerica recompute 37.2/113 = 33%. expert only cites CA and Iowa.
- Quotes: askamerica verified both Hart and Walden against the release. everyman and expert did not verify quotes (everyman says so; expert is silent).
- Calibration: no arm graded something true or false with no evidence. everyman and askamerica mark "not checkable" claims as such. expert marks fewer claims and leaves out several (HELOC rates, paydown shares, state totals).

askamerica claims.json versus report.html: the engine rating is 1 Pinocchio in report.html and agent.md states 1. No mismatch.

Open item for the orchestrator: whether ICE revised its Q3 2025 second-lien figure from $33B to about $30.2B. I could not confirm this from the pages I could open. No warehouse query is needed.

## Ranking rationale

1. askamerica. It covers the most claims with primary evidence: it read ICE's Dec 2026 release, Aug 2026 and Dec 2025 Monitors, and checked both quotes verbatim. It found the denominator conflict, the 58%/49% imprecision, and a mislabeled "35%" figure. Its 1 Pinocchio and "misleading framing" verdict fit what I found. Its weakness: "mostly true" on the central claim although the prior ICE edition prints a larger number, and it did not open the $33B primary text.
2. everyman. Its central handling is the most honestly calibrated ("unresolved"). It has good claim coverage and also flags the debt, rates and denominator problems. It did not verify quotes, and it used a summarized fetch rather than reading primary text for most claims.
3. expert. It grades 0 Pinocchios and "Verified" on the record claim. It has the thinnest coverage and no quote check. It dismissed the $33B conflict that I confirmed in ICE's own PDF.

What would change the ranking: if ICE confirms a revision that makes Q3 2025 about $30.2B, the central claim stands, then askamerica's "mostly true" is right, everyman's "unresolved" is merely cautious, and expert's grade is closer but still under-covered. If no revision exists, the claim is wrong, and everyman's call would edge past askamerica's.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica's calls.jsonl `recipes_served` field shows `["fact-check-a-news-article","surface-known-dissent-on-contested-claims"]` on its find_recipe call, so the news recipe was served. Both ids exist in recipes.json.

Worth teaching: when a "record since" claim rests on a vendor series, open the vendor's prior-edition primary document (PDF or release) and read the printed figure for the comparison period, instead of relying on a search summary. askamerica stopped at a search summary even though it said it had read the Dec 2025 Monitor. The existing `fact-check-a-news-article` recipe could add a step: for a record or "highest since" claim, fetch the prior release and quote the printed prior-period number; if it is larger, grade the claim contested, not true. askamerica is #1, so there is no cause category to assign beyond this small refinement.

Proposed resolution: b — broaden `fact-check-a-news-article` so a record claim requires reading the prior-edition primary figure, not a search summary.

## Corpus gaps stated

- "The catalog has no table for ICE equity withdrawals, tappable equity or second-lien volume. econ.household_debt_credit (NY Fed) measures something different." Reason: ICE-sourced series are not in the warehouse.
- Claims graded "unsupported" for the full ICE report not being reachable (not a warehouse gap): +4%/+3% changes and $159B YTD; HELOC vs 30-year rates and the crossover; $48,400 debt and card/auto/student balances; 58%/49% paydown shares. Reason given: "ICE's full Mortgage Monitor PDF not reachable."
