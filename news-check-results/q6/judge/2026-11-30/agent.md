# Judge — news q6, NBC News "Hundreds of thousands still without power after severe Thanksgiving weather" (2026-11-27/28), 2026-11-30

**Question/claim:** Fact-check NBC's storm roundup: over a foot of snow across the mid-Mississippi Valley, top report 15 inches (French Village, MO), Ste. Genevieve 14, St. Louis 7.3; "multiple locations in Tennessee reporting 2 to 3 feet"; Central Park's wettest Thanksgiving on record at 1.82 inches; 69 mph gust at Avalon, NJ; 33 million under coastal flood alerts; ~940,000 customers out at peak and 260,167 still out (PowerOutage.us); 162 cancellations and 3,515 delays (FlightAware); Macy's parade postponed for the first time; a Staten Island death; utility crew counts; a Florida disaster declaration. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided `agent.md` mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 | 1 | 1 (provisional, low-medium confidence) |
| Snow totals | 15 in / 7.3 in supported by coverage | 15 in, Ste. Genevieve 14 in, "over a foot" match NWS local storm reports | not checkable |
| Tennessee 2-3 feet | no source found | mostly false: NWS Memphis reports 0.5-2 inches; likely "inches" misprinted as "feet"; conflicts with the piece's own 15-inch maximum | not discussed |
| Central Park 1.82 in | record supported, figure unconfirmed | unverified | plausible (prior record 1.15 in, 1985) |
| Outages 940k / 260k | within outlets' range | unverified (source live-only) | corroborated by secondary coverage |
| Flights | 162 canceled looks low vs 400-460+ elsewhere | unverified | not checkable |
| Macy's first postponement | supported | true (Macy's via AP) | doubtful (balloons grounded in 1971) |
| Warehouse | n/a | `weather.ghcnd_daily` ends 2026-11-15, so no warehouse check; no outage table | n/a |

## Verification

The Tennessee figure is the one clear error, and askamerica alone disproved it with primary NWS reports rather than noting an absence of sources. Everyman's flight-count point is real but depends on snapshot time (FlightAware totals climb through the day), so it is weaker than it looks. Expert's 1971 note concerns balloons grounded, not a postponed parade; it does not contradict "first postponement".

Askamerica got no help from the warehouse: daily station data stops at 2026-11-15 (tracked: govdata-ops #1494 2025-2026 rewrite running, #1723 SIGSEGV in the weather workers), and there is no event-level outage table (filed #1726).

Shape: NWS, PowerOutage.us, FlightAware and the utilities are `subject_claims` with speakers; framing `author_claims`. Compliant.

## Ranking rationale

1. askamerica. Only arm to settle the article's one real error from primary data and to confirm the snow totals from NWS reports.
2. everyman. Flagged Tennessee as unsourced and raised the flight-count discrepancy; more claims corroborated than expert.
3. expert. Corroborated outages, but low confidence overall and a misplaced doubt on the Macy's claim.

## Severity invariant

No flag.

## Recipe check and gap

No method to teach. Gap filed: govdata-ops #1726 (DOE OE-417 / EAGLE-I event-level outage counts), `type:sourcing`, `kind:gap`, `schema:energy`, `status:open`. Weather freshness already tracked (#1494, #1723).
