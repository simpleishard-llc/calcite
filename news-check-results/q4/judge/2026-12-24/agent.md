# Judge — news q4 Brownfield Ag News, U.S. dairy production and export growth, 2026-12-24

**Question/claim:** Fact-check https://brownfieldagnews.com/news/growing-u-s-dairy-production-increases-the-need-for-new-export-markets/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product prompt verbatim.

A search for "askamerica" in the everyman and expert answers (and the expert's HTML report) finds nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | FAS dairy report, WASDE, ERS, CoBank outlook, secondary IDFA and Rabobank | WASDE, FAS, NASS, ERS, CoBank, Census trade tables, Rabobank, IDFA via Dairy Foods | WASDE (three months), ERS, NASS, CoBank, the interview audio (machine transcript) |
| Vintage and window | Dec 2026; Jan-Oct | Dec 2026; export values Jan-Sep | Dec 2026; Jan-Oct |
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios |
| Claims graded | 14 rows | 15 rows in agent.md; report grades 10 with a verdict plus 2 "not checkable" for the author and Geiger, and 3 fidelity items | 15 rows |
| Central claim (more milk needs new export markets) | Holds | Mostly true | Supported |
| Cheese 1.68B lb | False: it is the FAS export forecast | False: it is the FAS export forecast | False: origin not found; suggests a price line was misread |
| Quotes | Wording "not checkable here"; notes CoBank writes "golden era" | Wording unconfirmed, yet several quotes graded "true"; "golden era" mentioned only in report.html | Checked against audio: "golden era", not "golden year"; two remarks joined |
| Visual | None | Dashboard and HTML report | Dashboard and HTML report |

## Verification

**Cheese figure.** I extracted the text of the FAS December 2026 report (Dairy: World Markets and Trade). It says: "U.S. cheese production in 2027 is forecast to increase 1 percent to a record 6.9 million tons" and "Exports of U.S. cheese are forecast to reach 763,000 tons and surpass the expected record of 733,000 tons in 2026." The export table shows 613, 733, 763 and +4%. 763,000 metric tons is 1.68 billion lb. This supports the everyman and askamerica diagnosis in full.

- Expert's "False" is right. Its account of the error is wrong. It says "I could not find where '1.68' came from" and offers the WASDE cheese price (+3.9%) as the likely source; its dashboard repeats this. It also writes that a 2027 record "is my inference and not a USDA projection". FAS does project a record 2027 for production and for exports. Its "what would change the rating" line calls it an "invented USDA 'record'". The export figure is a real USDA record forecast with the wrong label. A correction written from the expert's answer would miss that the fix is one word, "exports".

**Article text.** I fetched the raw page. It prints "golden year", "a lot more cheese and butterfat", "1.68 billion", "in 202." and "We will have to find new export homes for a lot of that" directly after the $15 billion sentence.

**Quotes.** I did not listen to the audio. I read the expert's machine transcript in full.

- It has "what people would call a golden era". CoBank's written outlook also uses "golden era", as everyman and askamerica both report. The expert's misquote finding is well supported.
- The transcript says "a lot of cheese and a lot of butter fat", not "a lot more". Askamerica and everyman graded the printed wording. Askamerica marked "making a lot more cheese" down to "mostly true" against Geiger on a word the audio does not contain.
- The splice is real: the $15 billion remark is at about 2:49 and "find export homes for that" at about 8:00. The expert's "mean something else" is stronger than the transcript shows. At the $15 billion point Geiger had just spoken of export share and growth opportunity, and named cheese as part of the new plants. Later he says more cheese capacity is coming and needs new customers.
- "Large milk production growth in 2027" is the article's paraphrase. The transcript has no such statement. Expert says so. Askamerica graded it "partially false" as a Geiger claim and counted it in a speaker score of "Bias +83/100 — very biased".
- The transcript supports the 65% figure as what Geiger said.

**Milk and prices.** All three give 231.7, 237.6 and 240.4 billion lb and +1.2% for 2027, and cheese -13% and butter -30% for 2026 prices. No dispute. WASDE December p.33 confirms the milk figures.

**Central claim.** The same page shows fat-basis exports rising from 20.3 to 20.5 billion lb in 2027 and domestic use from 223.2 to 227.6. Askamerica reports this; everyman does not. It supports askamerica's "mostly true": more milk needs export growth over the period, but the 2027 increase goes mostly to home use.

**Exporter table.** Everyman's U.S., EU and New Zealand cheese export figures match the FAS table.

**Quote calibration.** Everyman and askamerica both say the wording cannot be confirmed and both still grade several quotes "True". This does not separate them.

**Coverage and framing by arm.**

- Askamerica does not grade the tariffs remark and says why. Everyman lists it as "not checkable here". Expert checks it on audio.
- Askamerica says it "did not judge the piece's overall framing misleading". Its report never mentions Class III or Class IV. Everyman reports CoBank's warning on weak Class III prices and three framing problems.
- Askamerica says the WASDE, which the article implies as the source, carries no cheese forecast. Expert says this too.
- Askamerica's export evidence is Jan-Sep value from the warehouse. The other arms had Jan-Oct volume. It is a longer lag but does not change a verdict.
- Askamerica splits "cheese and butterfat" and "record exports" into two rows each, which inflates its true count.

**Engine rating.** report.html shows no engine-computed Pinocchio figure. "Two Pinocchios" is summary prose and matches agent.md. The engine shows Honesty 75/100 (author) and 83/100 (Geiger). The cheese error sits in the "Source Audit ... (not scored)" group, so those scores leave out the worst error in the piece. The claims.json entry for cheese also carries a stray note about a whey share in a Dairy Herd passage that a reader cannot follow.

**Open items needing a live query:** askamerica's Jan-Sep values (cheese $2.44B against $2.23B; butterfat $485M against $404M) and 2025 cheese exports of 612,671 t. The last agrees with FAS (613,000 t).

## Ranking rationale

**1. expert.** It is the only arm that checked the quotes against their primary source, which the task asked for. It found a wrong quote inside quotation marks and a joining of two remarks that no other arm could see. It also showed that the "large growth" wording is not Geiger's. Its verdicts and grade are sound. Its weak point is large: it failed to find the FAS report and gave a wrong explanation of the main error, though it labels the price theory an inference.

**2. askamerica.** The cheese finding matches everyman's. It adds the 2027 supply and use split, which bears directly on the central claim. Its primary sourcing is stronger: NASS, the Rabobank release and the CoBank staff page read directly, plus warehouse trade data and a dashboard. Weak points: quotes graded "true" with unconfirmed wording, no framing flag, no Class III caveat, and "golden era" kept out of agent.md.

**3. everyman.** It identifies the cheese error exactly, with the FAS sentences and unit conversion, and gives a correct suggested correction. It puts "golden era" in front of the reader and flags three framing problems. Its 65% and Rabobank evidence rests on search excerpts, it misses the 2027 export against home use split, and it has no visual. It shares askamerica's quote grading weakness.

**What would change the ranking.** The gap between second and third is narrow. If flagging misleading framing and putting "golden era" in the main answer count for more than direct sourcing and the 2027 split, everyman passes askamerica, and that would raise a severity defect. If the correct origin of 1.68 billion counts for more than the quote audit, expert drops below askamerica.

## Severity invariant

No flag. Askamerica ranks above everyman, by a narrow margin.

## Recipe check

Covering recipe: `fact-check-a-news-article` (step on words in quotation marks). The pattern to add comes from expert and everyman.

What the recipe already holds: the quoted-words step caps a quote no source carries at "mostly true". Askamerica did not follow it for several quotes. Step 31 already covers the article's own words around a quote, and askamerica's "large growth" row applies it.

What would be new:

1. When the quoted words cannot be confirmed, search the speaker's own published report for the distinctive phrase and near-variants of it. If one exists, put both wordings in that claim's row.
2. Search that report for caveats on the same topic (price spreads, risks) before judging whether the framing misleads.

Neither addition closes the main gap with expert, which is the audio transcript. It found the splice and showed which words are the article's own. Askamerica has no way to transcribe audio.

Proposed resolution: d — expert's lead rests on transcribing the interview audio with a shell; the quoted-words rule already exists, and the near-variant and caveat searches are optional small additions.

## Corpus gaps stated

- agent.md: "NASS (no warehouse table)" for the "making a lot more cheese" claim.
- agent.md: "ERS (no warehouse table)" for the butterfat claim.
- report.html: "The warehouse does not hold NASS dairy product output, so production figures come from NASS, ERS and FAS documents."
- report.html: the export values are the highest "in the warehouse, which starts in 2013" (agent.md states the same limit).
- claims.json, "golden year", not checkable here: "'Golden year' is figurative praise that no evidence can test."
- claims.json, "new export homes", not checkable here: "It is a belief about what will be needed through 2028, which no present evidence can test."
- report_issue (sourcing): "NASS Dairy Products (monthly cheese, butter, dry product output) and dairy export forecasts are not in the warehouse".
- report_issue (defect): describe_table on ag.wasde_livestock_projections and ag.agricultural_exports returned "The data server lists no columns ... its column metadata is missing".
- agent.md: "I computed no world total from the warehouse" for the 65% share (a choice, not a stated gap).
