# Judge — news q2 icn-colorado-river-socal-90-percent-cuts, 2026-12-11

**Question/claim:** Inside Climate News (2026-12-10): the Metropolitan Water District (MET) takes more than 90 percent of California's Colorado River cuts (818,000 AF over 2027-28).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). Grep of everyman and expert answers for "askamerica": no hits, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search only; article via summary | Web (LA Times, KJZZ, States Newsroom); search_catalog found no table | Web (Wisevoter, ByteWire, Western Water, KJZZ, CRB); article via summary |
| Vintage | Dec 2026 | Dec 2026 | Dec 2026 |
| Claims graded | 9 | 12 | about 4 (steps summary) |
| Pinocchio grade | 1 (provisional) | 0 (provisional) | 1 |
| Central claim verdict | "Not verified" (no source for 818,000 AF) | True (KJZZ 93% MET / 7% CVWD; 818,000 = 93% of 2 x 440,000) | Corroborated 818,000 AF; ">90%" called "borderline" (CVWD ~10%) |
| Visual | none | report page + claims table | dashboard png + html |

## Verification

Central claim, my own search: multiple outlets report MET cutting 818,000 AF over 2027-28 and covering "more than 90 percent" of California's share. One report gives CVWD 31,000 AF/yr (about 10 percent); KJZZ (per askamerica) gives 93/7. No source I found gives a primary MET document. The claim is supported as reported. This favors askamerica (true) over expert (borderline, defensible given the 7% vs 10% split) over everyman (unverified, though it correctly flagged the two-year-total reading).

Cross-arm checks:
- 440,000 AF/yr California: everyman Supported; askamerica mostly true with nuance (side-deal allocation, one outlet swaps AZ/CA). Consistent.
- 818,000 / 880,000 arithmetic: everyman noticed 90% of 880,000 is about 792,000; askamerica showed 93% x 880,000 = about 818,000. Consistent.
- Nevada sued Aug 24: everyman and askamerica agree. Askamerica says Arizona "joined" (true per its sources); everyman says only a motion to intervene Oct 16 was seen. Minor.
- Deshmukh quote: askamerica found it in KJZZ ("not an easy decision... a very important start"). Expert says "not found in any source" and graded it not checkable; everyman also not checkable. Expert and everyman missed what askamerica found.
- Askamerica graded "northern California water" and "haven't met in months" as unsupported with searches shown. Neither other arm covered them. These rest on summary text, which askamerica disclosed.

Askamerica claims.json vs report: engine rating in report.html is "0 Pinocchios (provisional)", same as agent.md. No mismatch. Two "unsupported" claims with 0 Pinocchios is a lenient but caveated call, provisional because the article text was 403 and only a summary was read. All three arms read only a summary of the article; each disclosed it.

Open item: none that needs a warehouse query. The warehouse has no Colorado River allocation data, per askamerica's search_catalog.

## Ranking rationale

1. askamerica: most claims (12), central verdict supported by named secondary sources, found the Deshmukh and Hasencamp quotes, flagged two unsupported claims, disclosed the 403 and summary limit. Weakness: 0 Pinocchios despite two unsupported claims, and no primary MET or docket document.
2. expert: corroborated 818,000 AF and the DOJ motion, raised the useful 7% vs 10% tension and the "two-year total vs annual allotment" framing. Few claims, called the Deshmukh quote not found when KJZZ carries it, no primary document.
3. everyman: central claim left "not verified" after two searches, several claims "not checkable". Honest about limits, but thinnest evidence.

What would change the ranking: if the article text showed "more than 90 percent" is wrong against MET's own board figures (for example CVWD at 10 percent), expert would move above askamerica. If the northern California claim is in the article and true, askamerica's unsupported grade would count against it.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica used find_recipe and the existing recipe `fact-check-a-news-article`; the web path it took matches that recipe. Expert's source-split observation (7% vs 10%) is worth carrying: when sources disagree on a share, state both. Recipe `surface-known-dissent-on-contested-claims` covers that. No new recipe warranted. Askamerica is #1, so no cause classification is needed beyond the line below.

Proposed resolution: d — askamerica ranked first; no change needed, the warehouse has no Colorado River allocation table and the web path worked.

## Corpus gaps stated

- "search_catalog found no table on Colorado River allocations or these statements, so every claim was graded from independent sources."
- report.html: "The warehouse has no Colorado River allocation data."
- Access gap: connector fetch returned HTTP 403 on the article and /amp/; own WebFetch returned only a summary (not a corpus gap, an access limit).
