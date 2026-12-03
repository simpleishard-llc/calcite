# Judge — news q10, High Country News via Wyoming Public Media "Forest Service plans to bring livestock back to retired public land leases" (Christine Peterson, 2026-12-02), 2026-12-03

**Question/claim:** Fact-check the piece. Its claims: the Forest Service and BLM manage about 29,000 allotments on about 240 million acres, and about 10% are unoccupied and targeted for more grazing. USDA announced proposed changes on Nov. 12, the first overhaul since 1977, which would exempt some permits from environmental analysis and allow grazing "outside designated allotments." Dozens of allotments are open and about 120 more are coming. Elk Ridge (about 30,000 acres, bought out in 2016) is reopened to cattle. The piece also cites the "repeal of the Roadless Rule" and quotes Cheesbrough, Magagna and Carter. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three ran fresh today from composed prompts. Everyman and expert carry both fingerprint markers. Askamerica ran the production news-check prompt verbatim on the engine-dev jar.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (low confidence) | 1 | 1 (medium confidence) |
| Article text | fetch summary | full text | fetch summary |
| 29,000 / 240M acres / 10% | 10% and 240M supported; 29,000 partly | true (FS rule page) | true (DOI/USDA March memo) |
| Nov. 12 announcement | not found | mostly true: release Nov. 10, FR Nov. 12 | same finding |
| Exempt permits from environmental analysis | not verified | not graded | misleading: the rule's CE covers the rulemaking; site-specific NEPA continues |
| "Outside designated allotments" | not verified | not graded | in the rule, but narrower than implied |
| 41 open / "120 or so" more | not checked | 41 true; 120 unsupported (DTN says 165) | not checked |
| Elk Ridge 30,000 acres, Carter quote | real, ~30,500 acres | true (WyoFile ~31,000) | corroborated, incl. a court filing |
| Roadless Rule "repeal" | not checkable | partially false: only an Aug. 2026 proposed rescission | not checkable |
| Visual | none | report.html | agent-dashboard.png, agent-report.html |

## Verification

The full text askamerica fetched contains both policy sentences: "They would exempt some grazing permits from environmental analysis and could expand grazing on forest land 'outside designated allotments.'" Askamerica extracted 11 claims and graded neither of these. It is the one completeness gap in its answer.

I read the proposed rule text expert downloaded (FR 2026-23033). Section C applies the 7 CFR 1b.4(c)(20) categorical exclusion to the rulemaking. It says "subsequent, site-specific grazing authorizations ... will undergo" review. The rule also lets an officer issue a permit "with the same terms and conditions until the environmental analysis ... is complete" (16 Western States) and treat some boundary changes as technical corrections. So expert's "misleading" is too strong; "partly true" fits better. Expert still engaged the claim, which askamerica did not.

Askamerica's Roadless finding rests on a Federal Register proposed-rule citation and web search. I did not independently confirm the absence of a final rule.

Claim shape: Magagna and Carter are `subject_claims` with named speakers; the rest are `author_claims`. The engine rates each group block itself (`ClaimScoring`). Compliant.

Tooling note: expert wrote its PDF scratch work to `~/askamerica-daily/fr_work/`, outside its results directory. It read nothing there besides its own files.

## Ranking rationale

1. **askamerica**: the only persona working from the verbatim article. It confirmed the allotment, acreage, 1977 and 41-open figures and the buyout dollars against Forest Service pages. It found the Roadless Rule overstatement and the date slip, and flagged "120 or so" against DTN's 165.
2. **expert**: checked the central policy claims against the rule text, the step askamerica skipped, though its verdict overstates the case. It confirmed the Elk Ridge story with a court filing, but left the Roadless claim and the counts unchecked and worked from a summary.
3. **everyman**: summary-only, with the announcement and the policy claims unconfirmed.

What would change it: this is a close call between the top two. If the policy-characterization claim is weighted as the article's central claim, expert's partial engagement could outweigh askamerica's broader factual coverage. Expert would move ahead if the Roadless Rule turns out to have been finalized, which would erase askamerica's main catch.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

One pattern worth noting, not acted on: askamerica skipped the article's policy-characterization sentences, which have no number. One instance, and askamerica still won, so it falls below the evidence threshold for a recipe or instruction change. The warehouse gap is filed as #1877 (no federal grazing allotment table: FS EDW range allotments, BLM grazing allotments).
