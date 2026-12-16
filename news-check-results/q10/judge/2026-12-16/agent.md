# Judge — news q10 tech-lobbying-litigation-finance-disclosures-up-a-third, 2026-12-16

**Question/claim:** Bloomberg Government (Dec 9, 2026): tech companies and groups increased lobbying on litigation finance; disclosure forms citing it rose by a third; Google and Samsung among them; PTAB changes drove interest; sued tech firms target investors. Article is paywalled; all arms saw only headline and lede.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. Grep for "askamerica" in everyman and expert answers: no hits, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only; no LDA filings | law.lobbying_filings + lobbying_activities (Senate LDA), plus web | Live LDA API (lda.gov), plus web |
| Window | none | Posted year 2023-2026; also Q1-Q3 same-period | 2024, 2025, 2026 Q1-Q3 |
| Headline figures | none; "a third" not checkable | 318 vs 230 (+38%); 305 vs 224 (+36%); same-period 258 vs 217 (+19%); Samsung 0 to 4 | 304 vs 241 (+26%); 433 vs 344 (+26%); 2024 153, 2025 341 |
| Pinocchio grade | Unrated, provisional 0 | 1 Pinocchio | 1 Pinocchio, provisional |
| Claims graded | 7 (4 not checkable or not checked) | 5 | about 5 (rolled into prose) |
| Central claim verdict | Partly supported, unverified | True (increase); "a third" mostly true, window-dependent | Roughly supported (+26% vs "about a third") |
| Visual | none | dashboard.png, report.html | agent-dashboard.png |

## Verification

- Central claim: a web search confirms the "up a third" figure is Bloomberg Law's own count, repeated in its Dec 11 newsletter. No independent primary figure is available to me. Direction (increase) is supported by both data arms; the exact size is window-dependent: askamerica +19% to +38%, expert +26%. A third sits inside askamerica's range and just above expert's. Both data arms' verdicts are consistent with the evidence; everyman's is not evidence-based.
- Google: expert says Google filed 3 filings in 2026 "mentioning litigation" (2 in 2025), counted this as support. Askamerica found no Google filing naming litigation funding in either year. These conflict. Expert's match term ("litigation") is broad and may not mean litigation funding, so askamerica's "unsupported" is the more careful grade. Open item: orchestrator should run a live query of Google filings with litigation-funding text, 2025 vs 2026.
- Samsung: askamerica 0 to 4 (Q1-Q3); expert "4 in 2026, none in 2025". Agree.
- askamerica claims.json vs report.html: report rating is "1 Pinocchio"; agent.md states "1 Pinocchio". No mismatch. claims.json verdicts (true, mostly true, unsupported, mostly true, unsupported) match agent.md.
- Open item: askamerica counts (318/230, 258/217) are from a warehouse query I cannot rerun. Expert's counts use different terms and a different filing universe, hence different totals.
- Everyman's note that "a third" counts forms and not spending is a fair framing point, but it had no data.

## Ranking rationale

1. askamerica: ran a warehouse query, showed that the one-third figure depends on the counting window (+19% same-period vs +36-38% posted year), checked named filers, and graded Google as unsupported rather than accepting it. Used "unsupported" only for claims with no evidence. Rating matches its claim set.
2. expert: also tested the central number against primary LDA data, with a clean same-window comparison (+26%), and added useful context (2024 to 2025 jump of +123%). But it called Google supported on a loose keyword match, and did not show the window sensitivity. Grade of 1 Pinocchio is reasonable.
3. everyman: no primary data; most claims "not checkable". Calibrated and honest, but it added nothing a reader could not get from the Bloomberg newsletter.

What would change the ranking: if a live query shows Google filings do name litigation funding and rose in 2026, expert's Google grade would be right and the two data arms would be near tie. If askamerica's counts prove wrong, expert moves first.

## Severity invariant

No flag. askamerica ranks first.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method; askamerica followed it and used the lobbying tables. Nothing new from everyman. Expert's multi-year trend (2024 to 2026) is worth adding as a check in the same recipe: when a claim says "up X% this year", also show the prior-year jump to flag whether "this year" is the smaller change. This is a minor tweak, and askamerica is #1.

Proposed resolution: d — askamerica is #1; no actionable cause.

## Corpus gaps stated

- Claim 3 (Google and Samsung increased lobbying): "unsupported" as written; "No Google filing's text names litigation funding in 2025 or 2026"; this is a keyword finding, not a table gap.
- Claim 5 (tech firms targeting investors): "unsupported"; "no table or page I read states it" (claims.json: warehouse shows tech filers lobbying on litigation funding but nothing on targeting investors).
- Article body and quotes: not readable (paywall); SIIA quote from Chris Mohr not graded.
