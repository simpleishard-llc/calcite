import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig=plt.figure(figsize=(13,8))
fig.suptitle("CBS wildfire resource-shortage report: fact-check board (2026-12-16)",fontsize=15,weight="bold")
tiles=[("3,170","denied (UTF) requests per CBS\n(records not public; unverified)"),("578,637 ac","Big Grass Fire final (InciWeb)"),("12%","Forest Service workforce drop\nGAO-27-108734: CONFIRMED"),("1 Pinocchio","overall rating")]
for i,(a,b) in enumerate(tiles):
    ax=fig.add_axes([0.03+i*0.245,0.74,0.22,0.15]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,fc="#eef3f8",ec="#345"));ax.text(.5,.62,a,ha="center",fontsize=18,weight="bold");ax.text(.5,.2,b,ha="center",fontsize=8.5)
ax=fig.add_axes([0.07,0.1,0.38,0.5])
n=["Morrill NE","Big Grass OR/ID","Rowe Creek OR","Tartar ID","Sinlahekin WA","Ross TX"];v=[642029,578637,373785,158027,154162,90400]
ax.barh(n[::-1],v[::-1],color="#c0562b");ax.set_xlim(0,700000);ax.set_title("Largest 2026 fires, acres (different snapshots)",fontsize=10)
fig.text(0.07,0.04,"Caption: Big Grass is #2 behind Morrill on the Aug-23 NIFC snapshot, consistent with CBS.",fontsize=8)
ax=fig.add_axes([0.56,0.1,0.38,0.5])
c=["Confirmed","Partly/plausible","Unverified"];k=[5,3,5]
ax.bar(c,k,color=["#2a7","#db3","#999"]);ax.set_ylim(0,6);ax.set_title("Claims by verdict (n=13)",fontsize=10)
fig.text(0.56,0.04,"Caption: counts of the 13 claims checked; shared 0-6 axis.",fontsize=8)
fig.text(0.03,0.005,"Footnote: CBS text was read via a fetch summarizer, not verbatim. Sources: GAO, InciWeb, NIFC, news reports; see report.",fontsize=7)
fig.savefig("agent-dashboard.png",dpi=110)
