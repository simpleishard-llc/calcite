# Judge — news q9, Newsweek via Yahoo "Trump administration targets immigrant truckers. What crash data shows" (2026-12-03), 2026-12-04

**Question/claim:** Fact-check Newsweek's report on the administration's push against non-domiciled truck drivers. The claims: FMCSA's 17 fatal crashes (30 deaths) in 2025 involving non-domiciled drivers; DHS Secretary Mullin's 5,188 CDL-related arrests or removals; federal large-truck figures (5,218 / 5,389 / 5,837 trucks in fatal crashes for 2024 / 2023 / 2022, and 5,340 deaths in 2024); and the statement that federal crash records don't track citizenship. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 (provisional) | 0 | 1 |
| 17 crashes / 30 deaths | reported as DOT stated | mostly true: Feb 13, 2026 final rule; FMCSA says "caused by", the article "involved" | verified in FR 2026-02965; the interim rule said 5 and 12 |
| 5,188 arrests/removals | not checkable | true as stated (Wash. Examiner, NY Post) | corroborated (C-SPAN, NewsNation) |
| 5,218 trucks in 2024 | "not confirmed" (confused with 5,340 deaths) | unsupported: NSC 403, no warehouse truck fields | verified (NSC) |
| 2022 figure | not checked | flagged the article's own 5,837 vs 5,873 inconsistency | 5,837 unverified; found 5,252 crashes and 5,936 deaths |
| Context | 17 is about 0.3% of truck fatal crashes | 17 against about 200,000 non-domiciled CDL holders (5% of interstate drivers) | 17 is under 0.4%; California audit confirmed |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

`transport.fatal_crashes` is FARS's crash-level file, with counts of vehicles and persons but no vehicle body type, license state or CDL fields. So askamerica could not count large trucks in fatal crashes from the warehouse, and with the NSC page returning 403 to its fetch it left the 2022-2024 truck counts unsupported. Expert reached the NSC figure for 2024. Both arms independently confirmed the FMCSA final rule's 17/30 attribution and the 5,188 figure.

The first report.html summary said "about 0.5 Pinocchios" while the engine's rating was 0. Askamerica was resumed, and the republished report opens "Overall rating: 0 Pinocchios," which I checked in the file.

Claim shape: Newsweek's own reporting is `author_claims` and Mullin is `subject_claims` with speaker. Compliant.

Gap audit: no FARS vehicle-level data in the warehouse. Filed as govdata-ops #1936 (type:sourcing, kind:gap, schema:transport, status:open), verified open. Sibling of #1651 (FARS alcohol fields).

## Ranking rationale

1. **expert** — verified the most figures from primary or near-primary sources, including the 2024 truck count and the earlier interim-rule figure that shows the administration's own number grew. Its grade of 1 reflects the one unverified 2022 figure.
2. **askamerica** — the strongest framing analysis: "caused by" vs "involved", the base rate against non-domiciled CDL holders, and the article's internal 2022 inconsistency. But it left the truck-count series unverified for lack of a table.
3. **everyman** — a provisional 2 resting partly on confusing deaths with trucks involved.

What would change it: close. With FARS vehicle data in the warehouse, askamerica could have computed every truck figure directly, and would likely place first.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Resolution (askamerica not #1)

The loss traces to a real data gap: no vehicle-level FARS data, so no large-truck counts. Resolution: govdata-ops #1936 filed.

## Recipe check

Nothing new. Askamerica treated "involved" vs "caused" and base rates correctly without prompting.
