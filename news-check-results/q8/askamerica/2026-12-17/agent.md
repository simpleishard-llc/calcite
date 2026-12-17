# The Impakter article's claims about US coal-plant NOx and SO2 emissions, Belews Creek and Duke Energy are very biased and mostly accurate, with misleading framing.

**Rating: 2 Pinocchios.**

Article: https://impakter.com/us-coal-plants-drive-8-percent-pollution-increase/ (Beren Torlak, Dec 10, 2026). Report page: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q8/askamerica/2026-12-17/report.html

## Summary
Impakter's coal section is a close rewrite of a Reuters story by Tim McLaughlin (Dec 9, 2026). The Reuters page returned HTTP 401. I read two syndicated Reuters copies (KFGO and Duke FM) and graded against those. Every coal figure and quote matches Reuters, so the facts hold up. The problem is framing.

- **The 8% is really 8.8%.** 327,198 tons vs 300,703 tons is +8.8%, which rounds to 9%. Reuters printed 8% and Impakter copied it.
- **The comparison to 2025 is dropped.** Reuters says emissions "remained slightly above 2025 levels", at about 326,000 tons. That is +0.4% on 2025. Impakter's headline ("Drive 8% Increase") leaves this out, and the 2024 base was a record low.
- **The Robbins quote is trimmed.** The full sentence reads: "What stands out most in this data isn't just that Duke is burning more coal, but that these aging plants are burning it dirtier." Impakter cut it to the second half. Robbins is the executive director of CleanAIRE North Carolina, an advocacy group.

## Warehouse checks
- **Emissions tables:** the warehouse has no quarterly plant-level NOx or SO2 table. It holds only annual national and state EPA trends and eGRID through 2023. The emission totals are therefore graded on Reuters' relay of EPA data, not on EPA's own data.
- **EIA-923 coal net generation, Q3** (energy.eia_plant_generation, fuel code COL):

| Year | Net generation (TWh) |
|---|---|
| 2024 | 192.5 |
| 2025 | 205.7 |
| 2026 | 207.8 |

  - 2026 is +8.0% on 2024. The 2026 figure may be partial.
  - Fleet-wide, higher volume explains most of the rise in emissions, so "ran harder" is mostly right.
- **Belews Creek:** Q3 generation was 3,237 GWh in 2024 and 3,297 GWh in 2026 (+1.8%), while NOx rose 62%. That supports a higher emission rate at that plant, as Robbins says. It also means "ran harder" does not explain Belews. The piece does not show that rates rose fleet-wide.

## Claim grades

| Claim | Grade |
|---|---|
| Central: coal-plant pollution up 8% on Q3 2024's record low | Mostly true (8.8% on the stated tons) |
| 327,198 vs 300,703 tons, 195 plants | True (matches Reuters) |
| Half the increase from West Virginia and North Carolina | True (matches Reuters) |
| Emissions fell by roughly half over a decade | True (matches Reuters) |
| Plants "ran harder" | Mostly true (fleet generation +8.0%; Belews +1.8%) |
| Belews Creek 4,194 tons NOx, highest in the country, +62% on 2024 | True (matches Reuters) |
| White House statement on $1.1B and jobs | True as relayed (Reuters quotes it); the $1.1B itself is not verified |
| Duke statement: below federal limits, NOx down 76%, SO2 down 98% | True as relayed; the percentages are Duke's own and unverified |
| Robbins: "These aging plants are burning it dirtier" | Mostly true (trimmed fragment; supported at Belews, not shown fleet-wide) |
| EPA COBRA tool: up to $4.6B a year for Duke's three largest NC plants | True as relayed (a modelled estimate) |
| Hargreaves Lansdown: 2.2M clients, names, NI numbers and balances accessed | True (Guardian) |
| Right to disconnect in 13 member states; due 15 December | True (Euronews) |
| First climate case against a state-controlled oil and gas company | True (OilPrice copy; Reuters returned 401) |
| Norwegian state holds 67% of Equinor | True (Equinor shareholder page, 30 Sep 2026, 67.0%) |
| Framing: the 2025 comparison is omitted | Partially false (the omission makes the rebound read larger) |

## Misleading framing
This applies to the central claim. The headline and deck stress the rise on a record-low base and omit that emissions are only slightly above 2025. That is what moves the rating to 2 Pinocchios.

## Limits
- I did not open EPA's own emissions data, so the Q3 totals, the state split and the plant rankings rest on Reuters' relay.
- I read the Equinor Reuters story, the Euronews piece and the Guardian piece only in part or via secondary copies.
- The Pexels photo-credit pages returned 403, and I did not open the Klimado and Impakter sibling-article links beyond their top lines.

## Sources
- Reuters via KFGO: https://kfgo.com/2026/12/09/us-coal-fired-pollution-rebounds-from-record-lows-raising-health-concerns/
- Reuters via Duke FM: https://duke.fm/2026/12/09/us-coal-fired-pollution-rebounds-from-record-lows-raising-health-concerns-2/
- Equinor shareholders: https://www.equinor.com/investors/our-shareholders
- Guardian: https://www.theguardian.com/business/2026/dec/09/hackers-hargreaves-lansdown-client-data-cyber-attack
- Euronews: https://www.euronews.com/2026/12/09/youre-fired-eu-moves-to-ban-algorithmic-sacking
- OilPrice: https://oilprice.com/Latest-Energy-News/World-News/Climate-Groups-to-Sue-Equinor-Over-Oil-and-Gas-Expansion.html
- Warehouse table: energy.eia_plant_generation (EIA-923)
