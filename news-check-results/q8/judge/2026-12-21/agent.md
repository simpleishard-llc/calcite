# Judge — news q8 (bankingdive-wells-fargo-headcount-275k-to-194k-since-2019), 2026-12-21

**Question/claim:** Fact-check Banking Dive, "Big banks whittle headcounts" (Dec. 14, 2026): every claim and quote, a 0-4 Pinocchio grade, and anything materially misleading. https://www.bankingdive.com/news/wells-fargo-citi-bofa-bank-headcount-severance-ai/877216/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product's own prompt verbatim. A grep for "askamerica" in the everyman and expert answers (and expert's report) found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 32 | 25 in claims.json (26 table rows in agent.md) | 30 |
| Central claim (cuts at BofA, Wells, Citi; savings reinvested) | Mostly true; declines True | True | Confirmed |
| Data used | Filings, call and conference transcripts, JPMorgan supplement | 10-Qs, transcripts, M&T release, FDIC `banking.financials` | 10-Qs, releases, restated Wells series, XBRL, transcripts |
| Window | Wells Sep 2025 to Sep 2026; BofA and Citi to Q3 2026 | Same, plus M&T Dec 2025 and Sep 2025 to Sep 2026 | Same, plus Wells Q3 2019 restated and M&T eight quarters |
| M&T "about 1,000 this year" | **True** (missed) | Partially false: -518 year to date, -821 over 12 months | Overstated: -518, -821, -1,028 from the June 2025 peak |
| Citi pledge | Mostly true, omits "net, excluding Mexico" | True | Needs context: net, excluding Mexico; "By 2026" |
| Other main findings | M&T 2027 dating; "Probably" dropped; JPMorgan headcount rose; Wells basis change | "Probably" dropped; Wells gross figures against reported expense; 2027 inferred | "Probably" dropped; Wells "roughly" hedge dropped; Wells basis change |
| Visual | None | Two bar charts | Full board with tiles, five charts, report |

## Verification

Checked today against primary or source documents:

- **Wells headcount.** Q3 2026 10-Q, page 3: "Headcount (#) (period-end) 194,369 197,466 210,821". The drop from 210,821 is 7.8%. All arms are right.
- **Wells 2019.** The Q3 2020 release shows 272,700 at Sep. 30, 2019 and 271,900 at Dec. 31, 2019, restated from full-time equivalents to headcount. Expert's restated figure is correct. Everyman also explains the basis change. askamerica used 271,924 and did not say the 2019 figure was first reported on a lower basis.
- **M&T.** The Q3 2026 release gives full-time equivalents of 21,562 (Sep. 2026), 21,662, 21,866, 22,080 (Dec. 2025) and 22,383 (Sep. 2025). That is -518 year to date and -821 over 12 months. The Nov. 5 transcript reads "our headcount's down 1,000 FTEs" with no period. The article's "this year" is not supported. This supports expert and askamerica. Everyman graded it True and did not check M&T's filings.
- **Citi.** The Jan. 2024 call transcript reads "reduce our headcount by a net 20 thousand, excluding Mexico ... over the medium term". In the Q&A, Jane Fraser answers "2026. By 2026." Expert is right on all of it. Everyman has the scope terms but sources the date to later coverage. askamerica graded the claim plain True, its `agent.md` omits both "net" and "excluding Mexico", and it says the end-2026 date comes from press coverage. The call transcript shows the company gave the date itself.
- **Wells gross cuts.** The transcript reads "I don't have the exact numbers, but roughly". Only expert reports that the article dropped this.
- **M&T savings.** The Dec. 9 transcript says capacity "will now more than double in 2027" and then "it will be in the hundreds of millions of dollars". The second sentence names no year. Everyman (misleading) and askamerica (mostly true, year inferred) flagged this. Expert graded it Confirmed, which is too generous.
- **JPMorgan.** The Q3 2026 supplement shows 318,153 to 322,964 employees. Only everyman used it to test the "big banks" headline.

I did not re-check the BofA figures (213,207 to about 210,000); the three arms agree.

**askamerica rating match.** `agent.md` says 1 Pinocchio and the `report.html` summary says "1 Pinocchio". No mismatch. The only Pinocchio text in the report is in that summary. The engine's computed scores are per speaker, for example author claims "Honesty 94/100", 9 graded, 1 fell short. The Scharf block is labelled "Bias +100/100 — very biased" on three "mostly true" grades out of five. That label reads far stronger than the grades support.

**Smaller askamerica point.** The M&T row in `claims.json` carries a `why_not` about a "1/1,000th interest" in BofA preferred stock. It is a search artefact and means nothing to a reader.

**Open item (needs a live query).** The FDIC subsidiary figures: Wells -7.7%, Citibank -5.0%, M&T Bank -4.3% (-912 over the year, -578 since Dec. 2025, -1,129 since June 2025), Bank of America N.A. -1.8%, and the identical count of 135,643 it reports for June and September 2025. None of these changes the ranking.

## Ranking rationale

1. **expert.** It caught the M&T error, gave the full Citi qualifier and company deadline, caught the dropped Wells hedge, and rebuilt the 2019 baseline from the restated series. Its weak spots are the M&T 2027 grade and no test of the "big banks" headline.
2. **askamerica.** It caught the one clear factual error in the article, with the right company figures, and added an FDIC cross-check that it correctly limits to direction. It missed the Citi scope qualifier and was wrong about where the deadline came from. It did not catch the Wells hedge.
3. **everyman.** It has the widest set of context findings (Citi scope, "Probably", JPMorgan, Wells basis). It graded the M&T 1,000 figure True, which is the one figure the filings contradict. A wrong True on a checkable number weighs more than its extra context.

**What would change the ranking.** If M&T had published data showing a fall near 1,000 in calendar 2026 (October is not covered by the releases), everyman would move above askamerica on the Citi finding. If askamerica had read the call transcript and reported the Citi scope and the Wells hedge, it would be level with or above expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Pledge and target scope (worth teaching).** expert and everyman read the announcing call and found "net" and "excluding Mexico". In `calls.jsonl`, askamerica searched the Citi slide deck (seq 23, 33) and an older Banking Dive story, and never fetched the call transcript. I searched `fact-check-a-news-article` for pledge, target and scope terms and found no such rule. Broaden it: for a corporate or agency target, use `web_fetch` with `find` on the announcing call's transcript, including the Q&A; record net or gross, exclusions, baseline and deadline; do not set a total beside the target unless the scope matches; grade a dropped qualifier in the claim.
- **Hedges on a speaker's numbers.** expert found the dropped "roughly" on the Wells figures. In the same recipe: when a figure is attributed to a speaker, `find` the sentence before it in the transcript and report any hedge.
- **Sector headline (everyman pattern).** When a headline says "big banks", test the largest firms the body does not name. Warehouse method: rank `banking.institutions` by assets and read `banking.financials.num_employees` for the top banks, labelled as subsidiary full-time equivalents; confirm the holding-company figure from its filing.

The cause of askamerica not ranking first is a reachable pattern it did not use. No warehouse table was needed for the missed points.

Proposed resolution: b — broaden `fact-check-a-news-article` so a pledge or speaker figure is checked against the announcing transcript's full wording (net or gross, exclusions, deadline, hedges).

## Corpus gaps stated

- "`banking.financials` holds FDIC call-report FTEs for bank subsidiaries, not company headcount, so it confirms direction and rough size only."
- BofA 13,000 hires: "The company's own count; no independent series measures hires."
- Wells $13-15B and $7-9B: "Company figures, not rebuildable from filings".
- Wells cause of decline: "no filing breaks down the cause".
- Wells spokesperson declining to comment: not graded, "no public record can test it".

Access limits, not corpus gaps: the Investing.com transcripts and M&T's SEC release returned HTTP 403 to the connector, and askamerica read them with its own fetch tool.
