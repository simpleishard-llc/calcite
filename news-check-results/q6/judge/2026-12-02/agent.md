# Judge — news q6, Our World in Data "The US and EU have sharply reduced emissions of sulfur dioxide" (2026-11-28), 2026-12-02

**Question/claim:** Fact-check the OWID data insight: US SO2 emissions peaked at 31 Mt in 1973 and EU emissions at 35.5 Mt in 1980; both fell about 94% from peak by 2022; global emissions have fallen but still rise in India and Indonesia; the cuts came from scrubbers, lower-sulfur coal and less coal burned. Grade on the 0-4 Pinocchio scale.

Rank: [[askamerica, expert], everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (provisional) | 0 | 0 |
| US 31 Mt 1973 to ~94% | magnitude fits EPA (~31.2M short tons 1970); 1973 peak unconfirmed | 31.14 to 2.00 Mt, -93.6% | 31.1 to 2.0 Mt, -93.6% |
| EU 35.5 Mt 1980 to ~94% | not checkable | 35.48 to 2.09 Mt, -94.1% | 35.5 to 2.1 Mt, -94.1% |
| World / India / Indonesia | India partly; Indonesia not found | world 141.0 to 73.5 Mt; both countries at series peak in 2022 | world -47.9%; both at series highs in 2022 |
| Causes | supported in general | mostly true; weights not quantified, gas switching also matters | consistent, not quantified |
| Independent cross-check | EPA ~94% (1970-2023), EEA >90% (1990-2021), via search | `environment.egrid_emission_rates`: power-sector SO2 1.41M to 0.75M tons 2018-2023, directional only | EPA and EEA figures via Statista summaries |
| Caveats | modeled; EU membership changes; different peak years | data end 2022; different peak years; single inventory | modeled; ends 2022; different peak years; EU pre-1990 back-cast |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica and expert both recomputed the piece from OWID's CEDS-based CSV and agree to the decimal. That confirms OWID reports its chart faithfully; it does not independently confirm the inventory. Neither reached a government national total directly: the warehouse has no national criteria-pollutant inventory (filed today as govdata-ops #1843; only the 2018-2023 power-sector eGRID table exists), and expert's EPA/EEA figures came through Statista summaries. Askamerica says plainly which check is independent and which is not.

Everyman worked from a summary of the page, could not open the data, and left the EU figure and Indonesia unchecked.

Claim shape: OWID's own assertions, all `author_claims`; the author's recollection is correctly graded as opinion. Compliant.

## Ranking rationale

askamerica and expert are tied. Both reproduce every figure from the underlying data and give the same caveats. Askamerica's eGRID cross-check is government data but only for one sector and recent years; expert's EPA/EEA cross-check covers the right span but only via a secondary aggregator, and it adds the useful world-level contrast (-47.9%). Neither difference outweighs the other. Everyman is third: accurate on what it reached, but most of the piece unchecked.

What would break the tie: a direct read of EPA's national trends table by either persona.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Recipe check

The tie is caused by a missing warehouse table (EPA Air Pollutant Emissions Trends), filed as #1843 (resolution: sourcing issue). No method gap.
