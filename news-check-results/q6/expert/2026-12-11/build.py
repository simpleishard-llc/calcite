import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt, base64
fig=plt.figure(figsize=(14,8))
fig.suptitle("Fact-check: 'FAA lost 271 air traffic controllers during last shutdown' (Wash. Examiner, 2026-12-10)",fontsize=13,weight="bold")
tiles=[("271","claimed CPC losses\n(FOIA, unverified)"),("~11,000","claimed CPC base\n(FAA: 10,694 at FY25 end)"),("2.5%","271 / ~11,000"),("1,460","FAA total FY2025 losses\n(all causes, full year)")]
for i,(n,l) in enumerate(tiles):
    ax=fig.add_axes([0.04+i*0.24,0.78,0.21,0.12]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,color="#eef3f8",transform=ax.transAxes))
    ax.text(.5,.62,n,ha="center",fontsize=22,weight="bold",transform=ax.transAxes)
    ax.text(.5,.15,l,ha="center",fontsize=9,transform=ax.transAxes)
ax=fig.add_axes([0.07,0.15,0.4,0.5])
v=[271,400,500,1460];lab=["Claimed CPC\nlosses (shutdown)","Trainees lost\n(Bedford, low)","Trainees lost\n(Bedford, high)","All FY2025\nlosses"]
ax.bar(lab,v,color=["#c0392b","#7f8c8d","#7f8c8d","#2c7fb8"]);ax.set_ylim(0,1600);ax.set_ylabel("people")
for i,x in enumerate(v):ax.text(i,x+20,str(x),ha="center")
ax.tick_params(axis="x",labelsize=8)
fig.text(0.07,0.08,"Panel 1: claimed controller loss vs. other FAA figures (shared 0-1600 axis).",fontsize=8)
ax=fig.add_axes([0.58,0.15,0.38,0.5])
ax.bar(["FY25 plan\ntarget","FY26 plan\ntarget","CPCs end\nFY25","CPCs end\nFY26"],[14633,12563,10694,11027],color=["#bbb","#bbb","#2c7fb8","#2c7fb8"]);ax.set_ylim(0,16000)
for i,x in enumerate([14633,12563,10694,11027]):ax.text(i,x+200,f"{x:,}",ha="center")
ax.tick_params(axis="x",labelsize=8)
fig.text(0.58,0.08,"Panel 2: certified controllers vs. staffing targets (FAA workforce plans).",fontsize=8)
fig.text(0.04,0.02,"Footnote: article paywalled after lead; only the lead was checked. 271 not verifiable against a public source. Sources: FAA workforce plans 2025-28, 2026-28; Senate testimony via AvWeb.",fontsize=8)
fig.savefig("agent-dashboard.png",dpi=110)
b=base64.b64encode(open("agent-dashboard.png","rb").read()).decode()
H=f"""<html><head><meta charset=utf-8><title>Fact-check: FAA 271 controllers</title></head><body style="font-family:sans-serif;max-width:900px;margin:auto">
<img src="data:image/png;base64,{b}" style="width:100%">
<h2>Core claim is plausible in scale but unverifiable; the paywalled remainder could not be checked (provisional: 2 Pinocchios, incomplete evidence)</h2>
<p>The Examiner reports that FOIA'd internal FAA data show <strong>271 of roughly 11,000</strong> certified controllers (about 2.5%) left during the 43-day shutdown. No public source confirms or contradicts 271. FAA's own plan counts <strong>10,694</strong> certified controllers at end of FY2025, consistent with "roughly 11,000". Only the lead was readable; the rest is paywalled, so quotes and other claims are <strong>not checkable here</strong>.</p>
<ul><li>Likely-misleading framing risk: 271 is a small share of the workforce and below normal annual attrition (FAA total FY2025 losses: 1,460 across all categories), and does not show causation by the shutdown. Normal-rate departures over 6 weeks would be a needed baseline, which the lead does not give.</li>
<li>Larger, publicly testified loss: FAA Administrator Bedford said about 400-500 <em>trainees</em> were lost during the shutdown (AvWeb report of Senate testimony).</li>
<li>Shutdown dates: article says Oct 1 to Nov 11, 2025 and 43 days; these are internally off by one day (Oct 1-Nov 12 is 43 days; end date from my background knowledge, not re-fetched).</li></ul>
<h3>Claims</h3><table border=1 cellpadding=4><tr><th>Claim</th><th>Verdict</th><th>Source</th><th>Confidence</th></tr>
<tr><td>~11,000 certified controllers</td><td>Supported (10,694 end FY25; 11,027 end FY26)</td><td>FAA workforce plans</td><td>Medium-high</td></tr>
<tr><td>271 lost during shutdown</td><td>Not checkable here (FOIA data not public)</td><td>Examiner lead only</td><td>Low</td></tr>
<tr><td>Existing nationwide shortage</td><td>Supported (target 12,563; 1,536 short)</td><td>FAA 2026-28 plan</td><td>Medium</td></tr>
<tr><td>43-day shutdown</td><td>Supported; date range off by a day</td><td>Background knowledge</td><td>Medium</td></tr>
<tr><td>Rest of article, quotes</td><td>Not checkable here (paywall)</td><td>-</td><td>-</td></tr></table>
<h3>Sources</h3><ul>
<li>https://www.washingtonexaminer.com/policy/infrastructure/4828676/faa-lost-271-air-traffic-controllers-last-shutdown/ (lead only)</li>
<li>https://www.faa.gov/about/plansreports/congress/air-traffic-controller-workforce-plan-2025-2028</li>
<li>https://www.faa.gov/sites/faa.gov/files/Air-Traffic-Controller-Workforce-Plan-2026-2028.pdf</li>
<li>https://avweb.com/aviation-news/500-atc-trainees-lost-during-shutdown/</li>
<li>CNN via https://krdo.com/news/2025/11/23/the-government-shutdown-may-have-made-it-tougher-to-fix-the-air-traffic-controller-shortage/</li></ul>
<p><small>Figures for the FAA plans came from search-result summaries, not the PDFs themselves.</small></p></body></html>"""
open("agent-report.html","w").write(H)
