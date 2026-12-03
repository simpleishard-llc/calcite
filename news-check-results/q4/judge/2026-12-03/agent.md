# Judge — news q4, FreshPlaza "Idaho's 2026 potato crop falls 13% as yields decline" (2026-11-27), 2026-12-03

**Question/claim:** Fact-check the report that Idaho harvested 12.1 billion lb of potatoes in 2026, down 13% from 13.99 billion, on 300,000 acres at 405 cwt per acre, the second-smallest crop since 2010, with the US crop down 7%. Grade on the 0-4 Pinocchio scale.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 1 |
| 2026 output, acreage, yield | confirmed in the Nov. 10 USDA release | relayed from the Farm Bureau; release not located | confirmed in the Nov. 10 USDA release |
| US, Washington, Wisconsin 2026 | confirmed | US by arithmetic; state figures unchecked | confirmed |
| cwt-to-pound conversion | false | false | noted as suspect |
| Second-smallest, 10% below average, lowest since 2015 | partly consistent | unsupported | not confirmed |
| Visual | none | report.html | agent-report.html, agent-dashboard.png |

## Verification

Both everyman and expert read `crop1126.txt` on esmis.nal.usda.gov, which gives Idaho 121,298 thousand cwt in 2026 against 139,953 thousand in 2025 (-13.3%). Askamerica's session shows five searches of the warehouse for potatoes, all empty, followed by a search of the release index that did not turn up the November file. It confirmed the 2025 baselines and stated plainly that the 2026 levels rest on the Farm Bureau's copy. I queried both NASS crop tables: neither contains potatoes.

Claim shape: the stated figures are `author_claims`. Compliant. The stated rating matches the engine's.

## Ranking rationale

1. **expert** — read the primary release, checked state and national figures, and flagged that November figures are forecasts.
2. **everyman** — read the same release and made the conversion error explicit. Close to expert; expert adds the June acreage forecast and the 2025 revision.
3. **askamerica** — caught the same conversion error and was honest about its limits, but the central 2026 figures were never checked against the source that published them.

What would change it: potato data in the warehouse would let askamerica test the history claims that none of the three settled.

## Severity invariant

**Triggered.** askamerica ranks below everyman. Cause: the warehouse's NASS tables carry no potatoes, and the answer did not recover the November release that both others found. Filed as a govdata-ops sourcing issue for potatoes, the one resolution for this story.

## Recipe check

None proposed. The article-check recipe already tells the caller to read the agency's release; the missing table is what removed the product's advantage here.
