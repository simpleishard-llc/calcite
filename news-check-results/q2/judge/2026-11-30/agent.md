# Judge — news q2, RedState "Sean Duffy Has Comforting Update on Thanksgiving Air Travel, Including the Main Cause of Delays" (2026-11-28), 2026-11-30

**Question/claim:** Fact-check the piece relaying Transportation Secretary Duffy's X post: 167,412 flights over the four-day holiday, a 30-minute average delay, delay causes 45% weather / 35% volume / 9% runway construction / 4% ATC staffing / 2% equipment / 5% other (Tue-Fri), "over 50,000 flights a day" Sun-Tue, "record-breaking volume", weather as the "majority" of delays, AAA's 81.5M-traveler forecast, and the mid-November nationwide ground stop. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided `agent.md` mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 | 2 (own grade; engine said too few rated claims) | 1 |
| AAA forecast | true | true (AAA page, "near-record", down 0.1%) | true |
| Duffy's flight count, average delay, cause shares | relayed by Fox; not independently checkable | unsupported; no FAA/DOT release; 167,412 is ~41,900/day vs ~45,000 typical | not checkable |
| "Record-breaking volume" | not supported (AAA forecast down 0.2%) | mostly false: `transport.tsa_checkpoint_daily` Tue-Fri 9.38M (2025) vs 9.31M (2026), -0.7% | not supported (AAA) |
| "Majority" from weather | 45% is a plurality | 45% is a plurality | not raised |
| Ground stop | Nov 13, not Nov 14; >4 hours | confirmed Nov 13 in `transport.faa_atcscc_advisories`; omitted scale (longest in 25 years, ~18,000 cancellations) | Nov 13; Tue-Fri window excludes it |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

The decisive difference is the "record" claim. Everyman and expert rebut it with AAA's pre-holiday forecast; askamerica measured the actual holiday screenings from the warehouse TSA table and found 2026 below 2025, which is the evidence the claim needs. Askamerica's two warehouse tables (TSA daily screenings, FAA ATCSCC advisories) are named with the values read in its `agent.md`. None of the three could check Duffy's own flight counts or delay-cause shares: those come from FAA OPSNET, which none could reach and which the warehouse does not hold (filed as govdata-ops #1722).

Shape: Duffy's statements are `subject_claims` with speaker "Sean Duffy"; author framing is `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Only arm to test "record" against actual holiday screening counts and the only one to confirm the ground stop from FAA's own advisories; also caught the plurality/majority slip.
2. everyman. Caught the plurality slip and the ground-stop date, but rebutted "record" only with a forecast.
3. expert. Similar coverage to everyman without the majority/plurality point; lowest confidence of the three. Close to everyman.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check and gap

No arm used a method askamerica lacked. Gap filed: govdata-ops #1722 (FAA OPSNET/ATADS daily operations and delays by cause), `type:sourcing`, `kind:gap`, `schema:transport`, `status:open`. Askamerica also noted `transport` BTS delay data ends 2026-08-31; not filed (normal BTS publication lag).
