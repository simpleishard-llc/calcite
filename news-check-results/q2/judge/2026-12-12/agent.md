# Judge — news q2 ibtimes-ethylene-oxide-port-neches, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** IBTimes UK, 2026-12-07, relaying a New York Times investigation: ethylene oxide at 420 ppt (38x EPA's 11 ppt benchmark) near Indorama's Port Neches, Texas plant, which a July 2025 Trump proclamation exempted from the 2024 HON rule deadlines. https://www.ibtimes.co.uk/ethylene-oxide-detected-near-texas-chemical-plant-1837204

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 1, askamerica 1, expert 2 Pinocchios. All three read the Boston Globe relay of the Times story (none read the Times original), confirm 420 ppt / 38x, confirm Proclamation 10957 lists the plant for a two-year deadline extension, and flag the headline's implication that the exemption caused the readings.

## Spot check

`environment.tri_releases`, 2023, ethylene oxide (CAS 75-21-8), fugitive + stack air, queried by me: Dow Plaquemine LA 34,369 lb; Huntsman Petrochemical Port Neches TX (the Indorama plant) 20,180 lb; BASF Geismar LA 10,280 lb. askamerica's figures match.

## Ranking and reasons

**1. askamerica.** The only arm to test the article's "largest industrial source of ethylene oxide emissions in 2023" line against federal data: TRI puts Port Neches second, behind Dow Plaquemine, so it grades the claim partially false and says the Times may have used another inventory it could not identify. It also located both quotes (Barclay in the Globe, Sakamiti in Raw Story), confirmed the 12,000 ppt spike from relays, read the proclamation text, and graded the headline framing "mostly true" with the exemption-only-delays point stated. Its claim table puts the two quoted people under `subject_claims` with speakers. It did not dispute the overall 1-Pinocchio grade despite the partially false claim; a 2 would be equally defensible.

**2. expert.** Careful on the arithmetic (38.2x) and the framing, adds that a one-day average is not a 70-year exposure, and grades 2 Pinocchios for the headline. But it accepts the 7.3-tonne figure without testing the "largest source" ranking, and leaves the 12,000 ppt spike unverified.

**3. everyman.** Similar coverage to expert, also accepts the emissions ranking untested, and could not place Barclay's "They don't seem to care" quote, which askamerica found in the Globe.

## What would change the ranking

expert would move ahead with a TRI or NEI ranking check. askamerica's lead rests on the one claim it tested that the others did not; on the rest the three are close.

## Corpus-gap audit

askamerica: "the warehouse has no ambient ethylene oxide table." Verified: `environment.air_quality_annual` holds only the five criteria pollutants. EPA AQS publishes ambient air-toxics monitoring, including ethylene oxide (parameter 43601). Filed simpleishard-llc/govdata-ops#2116 (`type:sourcing`, `kind:gap`, `schema:environment`, `status:open`), verified.

## Recipe check

Nothing new: askamerica already reached the warehouse-native check (TRI) the other arms skipped.
