import base64
img=base64.b64encode(open("agent-dashboard.png","rb").read()).decode()
rows=[
("DOT removed 33,000+ commercial drivers from roads since April 2025 (English proficiency / road-sign test)","Partly supported. Latest official figure found: 26,000+ out-of-service for ELP (FMCSA, Aug 2026); a 35,000 figure attributed to FMCSA's Barrs appears in secondary coverage. 33,000 not located in a primary DOT document. Out-of-service is a temporary status and counts violations, not unique drivers; this is not removal from the country or licence revocation.","Medium-low"),
("DHS/DOT arrested 5,200 immigrants with CDLs since Jan 2025","Supported as rounding of Mullin's 5,188 (C-SPAN, NewsNation, others). 'In the country illegally' is the agencies' assertion.","Medium"),
("DHS Secretary Markwayne Mullin","Consistent with C-SPAN and NewsNation coverage of Mullin as Homeland Security Secretary.","Medium"),
("April 2025 executive order on English proficiency; failing check triggers out-of-service","Supported: EO 14286 (Apr 28, 2025); enforcement restored June 25, 2025; CVSA out-of-service criterion.","High"),
("DOT spokesperson: crashes caused by foreigners ' 100% preventable'","Quote not located in a primary source; not verified.","Not checkable here"),
("FMCSA does not track crash data by citizenship, status or CDL category","Consistent with Mullin saying he did not have fatality numbers; Barrs gave only a rough 20-49 range for ELP-related injury/fatal crashes. Not independently confirmed.","Low-medium"),
("ATRI turnover 48% in 2024 vs 46.6% in 2023","Searches did not find these figures; not verified. (ATA, not ATRI, publishes quarterly large-truckload turnover.)","Not checkable here"),
("Trucking moves about 60% of US cargo; foreign-born about 18% of workforce","Not verified in this run.","Not checkable here"),
("SONAR National Truckload Index $3.77/mile, highest since July 5, up 37% y/y","Not found. Searches show a record $3.83 in June 2026; $3.77 matched only a diesel rack price. Not verified.","Not checkable here"),
("Expert quotes (Belzer, Bahar)","Attributed opinion; original interviews not accessible.","Not checkable here"),
]
t="".join(f"<tr><td>{a}</td><td>{b}</td><td>{c}</td></tr>" for a,b,c in rows)
src=["https://fortune.com/2026/12/07/trump-administration-removed-33000-truck-drivers-from-roads-immigration-crackdown/","https://finance.yahoo.com/economy/policy/articles/trump-administration-removed-33-000-224228979.html","https://www.freightwaves.com/news/the-real-impact-of-secretary-duffys-driver-timeout","https://www.freightwaves.com/?p=577798","https://www.overdriveonline.com/business/article/15774485/10000-cdl-drivers-outofservice-for-elp-violations-wheres-the-rates-bump","https://www.newsnationnow.com/us-news/immigration/dhs-sanctuary-cdl-arrests/","https://c-span.org/program/news-conference/homeland-secy-mullin-on-arrest-of-5000-illegal-migrants-with-commercial-trucking-licenses/688587","https://www.fmcsa.dot.gov/newsroom/trumps-transportation-secretary-sean-p-duffy-moves-codify-english-proficiency-requirements","https://www.marketscale.com/industries/transportation/truckload-spot-rates-hit-all-time-record-383-per-mile-as-freight-market-surges.md"]
s="".join(f"<li>{u}</li>" for u in src)
open("agent-report.html","w").write(f"""<html><body style="font-family:sans-serif;max-width:900px;margin:auto">
<h1>Fortune's "33,000 removed" headline earns 2 Pinocchios: real enforcement, overstated framing</h1>
<img src="data:image/png;base64,{img}" style="width:100%">
<h2>Findings</h2>
<p><strong>Overall: 2 Pinocchios (out of 4).</strong> The enforcement exists and the arrest count checks out, but the headline says drivers were "removed from the roads" in an "immigration crackdown." The underlying measure is English-language-proficiency out-of-service orders, which are temporary, count citations rather than unique drivers, and include drivers of any nationality who failed an English or road-sign test.</p>
<ul>
<li>The 33,000 figure: the latest official count I found was <strong>26,000+</strong> (FMCSA, Aug 2026); secondary coverage cites 35,000. I found no primary document for 33,000, so it is plausible but unconfirmed.</li>
<li>5,200 arrests matches Mullin's 5,188 (Jan 20, 2025 to early Dec 2026) per press coverage.</li>
<li>Not verified: the DOT "100% preventable" quote, ATRI turnover (48%/46.6%), the 60% cargo share, the 18% foreign-born share, SONAR $3.77/mile, and the expert quotes. The SONAR figure could not be found and may be wrong.</li>
<li>Fair point in the piece: FMCSA does not break out crash data by citizenship, so no one can say these drivers crash more.</li>
<li>What would change the grade: a primary DOT release giving 33,000 and defining it, which would raise it to about 1 Pinocchio.</li>
</ul>
<h2>Claim-by-claim</h2>
<table border="1" cellpadding="4" style="border-collapse:collapse"><tr><th>Claim</th><th>Answer and key values</th><th>Confidence / status</th></tr>{t}</table>
<h2>Method and caveats</h2>
<p>Only the Fortune page (via summary tool; the Yahoo syndication confirms the headline) and web search were used. Search summaries are secondary; no primary DOT table with 33,000 was reached. Dallas Express returned 403. The board's claim tally is an illustrative grouping.</p>
<h2>Sources</h2><ul>{s}</ul></body></html>""")
