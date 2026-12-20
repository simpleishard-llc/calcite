import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt, base64
fig=plt.figure(figsize=(14,9)); fig.suptitle("KLCC 12/12/2026 El Nino / snow-drought piece: 3 Pinocchios",fontsize=16,weight="bold")
tiles=[("2.4M","acres claimed for Oregon 'last year' (2025)"),("~0.32-0.34M","actual Oregon 2025 acres (NWCC / ODF)"),("2.1-2.6M","Oregon 2026 acres (ODF / Axios)"),("Apr 8 2026","WA statewide drought (article: 2025)")]
for i,(a,b) in enumerate(tiles):
    ax=fig.add_axes([0.03+i*0.245,0.80,0.23,0.11]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,fc="#eef2f7",ec="#334"));ax.text(.5,.62,a,ha="center",fontsize=18,weight="bold");ax.text(.5,.2,b,ha="center",fontsize=8.5)
ax=fig.add_axes([0.07,0.40,0.4,0.3])
labs=["2025 actual\n(NWCC)","Article claim\n('last year')","2024 record\n(ODF)","2026 actual\n(ODF)"];vals=[0.324,2.4,1.9,2.1]
ax.bar(labs,vals,color=["#4a7","#c44","#888","#47a"]);ax.set_ylim(0,3);ax.set_ylabel("Million acres, Oregon")
ax.set_title("Oregon burned acres (shared axis 0-3M)",fontsize=10)
ax2=fig.add_axes([0.55,0.40,0.42,0.3]);ax2.axis("off")
rows=[("Oregon 2.4M acres 2025","FALSE (2026 figure)"),("Prior record 2M","~1.9M ODF / 2.08M NWCC"),("WA drought Apr 8 'last year'","Misdated: 2026"),("Portland worst AQI Aug 6","Event was 2026"),("Worst snow drought 'last year'","Winter 2025-26 (2026)"),("Jan-Nov warmest","Not verified for Oregon"),("El Nino strongest on record","Unproven; CPC: very strong")]
for j,(a,b) in enumerate(rows): ax2.text(0,1-j*0.14,a,fontsize=9);ax2.text(0.52,1-j*0.14,b,fontsize=9,weight="bold")
ax2.set_title("Claim-by-claim result",fontsize=10)
fig.text(0.07,0.30,"Left: sizes of the Oregon acreage claim vs sources. Right: verdicts. Core story (record 2026 fire, snow drought, strong El Nino) is real; dates/figures shifted a year.",fontsize=9)
fig.text(0.03,0.02,"Sources: NWCC 2025 report; ODF/OPB 10/24/2026; Axios 10/28/2026; WA Ecology 4/8/2026; NRCS Oregon 2026 reports; NOAA CPC ENSO discussion. Article text read via summarizing fetch tool.",fontsize=8)
fig.savefig("agent-dashboard.png",dpi=110)
