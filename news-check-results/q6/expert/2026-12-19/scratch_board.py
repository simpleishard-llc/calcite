import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig=plt.figure(figsize=(14,8)); fig.suptitle("Nextgov / Wyden .gov DMARC report: fact-check board",fontsize=16,weight="bold")
tiles=[("102 / 28","domains / agencies claimed\n(letter not found: unverified)"),("4 of 4","named-domain claims confirmed\nby live DNS 2026-12-19"),("3","conflicting DMARC records at\n_dmarc.dc3on.gov = the setup error"),("1 / 4","Pinocchio: facts hold,\ncounts unverifiable")]
for i,(a,b) in enumerate(tiles):
    ax=fig.add_axes([0.04+i*0.24,0.72,0.22,0.17]);ax.axis("off");ax.add_patch(plt.Rectangle((0,0),1,1,fc="#eef3f8",ec="#345"))
    ax.text(.5,.62,a,ha="center",fontsize=24,weight="bold");ax.text(.5,.2,b,ha="center",fontsize=9)
ax=fig.add_axes([0.08,0.18,0.5,0.42])
names=["passport.gov","whistleblower.gov","dc3on.gov","jira.protectivedns\n.cisa.gov"]
pol=[0,0,0,0]; # enforcement level: 0 none/absent/broken
ax.barh(names,[0,0,0,0.0001],color="#c33");ax.set_xlim(0,3);ax.set_xticks([0,1,2,3]);ax.set_xticklabels(["none/\nabsent/\nbroken","quarantine","reject","(shared\ndomain)"])
for i,t in enumerate(["no _dmarc record","no _dmarc record","3 conflicting p=reject records","p=none (monitor only)"]): ax.text(.05,i,t,va="center",fontsize=9)
ax.set_title("Effective DMARC enforcement, named domains",fontsize=10)
fig.text(0.08,0.10,"Caption: all four sit at no effective enforcement (BOD 18-01 required p=reject by 2018-10-16).",fontsize=8)
ax2=fig.add_axes([0.66,0.18,0.3,0.42]);v=["Confirmed","Partly/\nnuanced","Not checkable"];n=[10,3,3]
ax2.bar(v,n,color=["#2a7","#e90","#888"]);ax2.set_ylim(0,12);ax2.set_title("Claims by verdict (n=16)",fontsize=10)
for i,x in enumerate(n): ax2.text(i,x+.2,x,ha="center")
fig.text(0.66,0.10,"Caption: same 0-12 axis; counts of extracted claims.",fontsize=8)
fig.text(0.04,0.02,"Footnote: DNS via dig @8.8.8.8 on 2026-12-19; CISA BOD 18-01; Nextgov, Defense One, White House. Wyden letter text not retrieved.",fontsize=8)
fig.savefig("agent-dashboard.png",dpi=110)
