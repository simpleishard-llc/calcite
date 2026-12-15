# Judge — news q6, CNBC on the India-US interim trade agreement, 2026-12-15

**Question/claim:** Fact-check the CNBC article (https://www.cnbc.com/2026/12/15/india-us-trade-g20-trump-modi.html): the US and India announced the conclusion of an interim trade agreement, with a $500 billion purchase pledge and Census trade figures.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate news prompt, which carries none by design.
A grep for "askamerica" in the everyman and expert answers (agent.md, and expert agent-report.html) finds no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; Census goods page, White House Feb statement, press | Warehouse econ.trade_exports plus Census, USTR statement, joint statement, USTR India page, CNBC Nov 26 | Web: USTR statement, White House Feb statement, Onmanorama, Bloomberg |
| Vintage | Census Jan-Oct 2026 | Warehouse Jan-Sep 2026, Oct added from Census page | Dec 14 USTR statement |
| Headline figures | $44.2B / $86.8B / $42.56B (truncated to 42.5 noted); $250B called unverified, "looks high" | Same Census figures; $250B vs USTR $239.6B (4% high); 17% from CNBC Nov 26 | $500B over 5 years; no rate stated by USTR; 17% unconfirmed (Feb said 18%) |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded | 11 (5 verified or consistent, 6 not checkable) | 14 in claims.json (mostly or fully true 9, opinion 2, unsupported 2, mostly false 1) | About 9 rows in the report table |
| Central claim verdict | "Concluded" not checkable from a primary source | Mostly true: "substantial conclusion", unsigned, no text | Verified: USTR says "substantial conclusion"; not signed |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim, checked myself. I fetched the USTR statement (Dec 14, 2026). It refers to "the substantial conclusion of the U.S.-India Bilateral Trade Agreement". It says India "committed to purchase $500 billion of U.S. energy products" over five years. It says India is "committing to eliminate or reduce tariffs on all U.S. industrial goods". It gives no 17% rate or any percentage. This supports askamerica and expert, who both found the statement. It does not support everyman's "not checkable here": everyman never reached the USTR statement and said it found only pre-summit coverage.

Census figures. Everyman: exports to India $44,242M, imports $86,799M, balance -$42,556M. Askamerica: Jan-Sep warehouse $39,259.3M vs Census sum $39,259.2M, plus Oct $4,983.1M gives $44,242.4M; imports $86,798.7M; balance -$42,556.3M. After stripping commas and trailing zeros these match. Both note the article's $42.5B truncates $42.56B. Expert did not check these numbers.

$250B goods and services in 2025. Everyman says "not verified, looks high" using Census goods only ($149B). Askamerica found USTR's $239.6B and graded it mostly true (about 4% high). Askamerica's answer is better supported. Expert did not grade this claim.

17% tariff. Askamerica traced it to CNBC's Nov 26 report of a USTR Section 301 proposal and graded it true, but says the USTR release itself was not opened. Expert called it unconfirmed because the Dec 14 USTR statement has no rate; that is true of the statement but does not rule out the earlier proposal. Everyman called it an expert interpretation. Askamerica's finding is the more complete one, with a stated weakness.

Over-grading. Askamerica graded Trump's "more than $500 billion" mostly false while saying his own post was not reachable. It graded against the USTR figure, and the reasoning is stated. This is a mild risk, since the quote is a characterisation. Modi's post and the ministry list were graded "unsupported" with reasons, which is calibrated. Everyman's "not checkable" on six claims is partly a search failure (USTR and joint statements were findable), not a real evidence limit. Expert marked Trump's quote "consistent with reports" and Srivastava's quote not checkable, which is fair.

Missed claims. Everyman missed the Srivastava "nearly double" calculation, Modi's quote, and the Desai quote. Expert missed the Census figures, the $250B figure, the US mission "coming months" wording and Modi's quote. Askamerica missed nothing the others caught. Expert alone noted that some outlets say Trump "signed"; this is useful context.

Askamerica rating check. The engine's report.html states 1 Pinocchio. agent.md states 1 Pinocchio. No mismatch.

Open item for the orchestrator: none. The October warehouse gap is stated by the orchestrator and by askamerica.

## Ranking rationale

1. askamerica. Correct central verdict with the right nuance (substantial conclusion, unsigned). Most claims graded with primary-source quotes. It tied the warehouse number to the Census page and made the October gap explicit. Misleading framing of the $500B is flagged with the Bloomberg "includes existing projects" point. Limits are stated.
2. expert. Correct central verdict and USTR evidence, good misleading-framing note, and the "signed" point. Fewer claims, no Census or $250B check, and the 17% treatment is thinner.
3. everyman. Verified the Census numbers and the February framework, but could not confirm the central claim and marked six claims not checkable that primary sources could settle. Its $250B doubt was reasonable but unresolved.

All three give 1 Pinocchio, so the grade does not separate them. Coverage and primary-source depth do.

What would change the ranking: if the Trump "mostly false" grade or the 17% sourcing were shown to be wrong against the actual Trump post or USTR proposal, askamerica's lead over expert would narrow, though expert's coverage gaps would remain.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` (recipes.json) covers this item; the call log shows find_recipe was used. Askamerica did the right things: it queried econ.trade_exports, then used web_fetch for the USTR statement, joint statement and USTR India page. Nothing new from everyman or expert that askamerica missed. One small point: askamerica did not open the USTR Section 301 release for the 17% claim and relied on CNBC's own earlier report. A note in the recipe to prefer the agency release over the same outlet's report would help, but this is minor.

Proposed resolution: d — askamerica ranks first; no actionable cause beyond a minor recipe note on primary-source preference.

## Corpus gaps stated

- "The warehouse does not hold October." (econ.trade_exports ends at 2026-09; October filled from the Census page.)
- PIB page for the $500B categories (GPUs, data-center products): "loaded empty"; unconfirmed, USTR says "technology products".
- US Embassy page: "returned HTTP 403"; "coming months" wording unconfirmed.
- Trump's own post: "not reachable"; graded against USTR's figure.
- Modi's X post: "not retrievable"; graded unsupported.
- Commerce Ministry safeguarded-sector list: "not reachable and the text of the deal is unpublished"; graded unsupported.
- Srivastava mid-2027 delay and Kugelman "biggest win": "not checkable here" (prediction and opinion).
- USTR 17% proposal release: not opened; sourced via CNBC Nov 26.
