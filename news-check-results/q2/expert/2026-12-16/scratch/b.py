import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
f=plt.figure(figsize=(14,8.5))
f.suptitle("Governing/Bloomberg fire-truck lawsuit piece: 1 Pinocchio (mostly accurate, several figures unverified)",fontsize=14,weight="bold")
tiles=[("1 / 4","Pinocchio rating"),("14","claims extracted"),("7","verified"),("1","contradicted/unclear (KC SUVs)"),("6","not checkable here")]
for i,(a,b) in enumerate(tiles):
    ax=f.add_axes([0.03+i*0.19,0.78,0.17,0.12]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,fc="#eef3f8",ec="#456"));ax.text(.5,.6,a,ha="center",fontsize=20,weight="bold");ax.text(.5,.15,b,ha="center",fontsize=9)
ax=f.add_axes([0.06,0.2,0.4,0.45])
ax.bar(["Terex/REV merger\nclose","Griesbach MDL\n(E.D. Wis.)","Ann Arbor\n$2.4M, ~4yr wait","$20B overcharge\n(allegation)","KC SUVs","Terex $4.5B\nbacklog","Pierce $150M"],[1,1,1,1,0.3,0.3,0.3],color=["g","g","g","g","r","gray","gray"])
ax.set_ylim(0,1.2);ax.set_ylabel("verification (1=verified,0.3=not found)");ax.tick_params(axis="x",labelsize=7)
ax.set_title("Key claims: status (shared 0-1 scale)",fontsize=10)
ax=f.add_axes([0.58,0.2,0.38,0.45])
ax.bar(["San Diego 2015","County cited\n(~2021-26)","City, article\n(2026)"],[670,650,1530],color=["#89a","#bbb","#89a"]);ax.set_ylim(0,1700)
ax.set_ylabel("$ thousand per truck");ax.set_title("San Diego prices: article 670k->1.53M;\nCounty says ~650k->1.3M+ (not same series)",fontsize=10)
f.text(.06,.08,"Caption: left, claim status from web checks; right, article price points vs separately published County figure (n=3, unverified link).",fontsize=8)
f.text(.06,.03,"Footnote: article text read via WebFetch summary, not verbatim. Sources: courtlistener/E.D. Wis. MDL, Terex/REV release, Terex Q3 2026 release, San Diego City/County releases.",fontsize=8)
f.savefig("agent-dashboard.png",dpi=110)
