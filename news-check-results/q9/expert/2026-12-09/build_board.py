import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig,ax=plt.subplots(2,2,figsize=(12,8))
fig.suptitle("ICN El Nino story (3 Dec 2026): claims vs primary sources",fontsize=14)
# tiles
a=ax[0,0];a.axis("off")
for i,(t,v) in enumerate([("Claims checked","20"),("Verified","14"),("Imprecise","3"),("Not checkable","3"),("Rating","1 Pinocchio")]):
    a.text(0.02+0.2*i if i<5 else 0,0.6,v,fontsize=18,weight="bold");a.text(0.02+0.2*i,0.4,t,fontsize=9)
a.set_title("Headline tiles",fontsize=10)
b=ax[0,1];b.bar(["Article","Source"],[2.05,2.05],color=["#888","#2a6"]);b.set_ylim(0,2.5);b.set_ylabel("deg C above pre-industrial");b.set_title("Nov 2026 anomaly (Copernicus ERA5)",fontsize=10)
c=ax[1,0];c.bar(["Article\nto Mar","WMO\nto Mar","Article\nto May","WMO\nto May"],[100,99,80,80],color=["#888","#2a6","#888","#2a6"]);c.set_ylim(0,110);c.set_ylabel("% probability");c.set_title("El Nino persistence ('near-100%' per WMO)",fontsize=10)
d=ax[1,1];d.bar(["Article","WFP (Aug 2026)"],[50,49],color=["#888","#2a6"]);d.set_ylim(0,60);d.set_ylabel("million more food insecure");d.set_title("Food insecurity by end-2027",fontsize=10)
fig.text(0.5,0.01,"Sources: WMO ENSO update Nov 2026; Copernicus ERA5 via press; WFP/FAO. Shared y-limits within panel pairs; Mar value shown as 99 for near-100.",ha="center",fontsize=8)
plt.tight_layout(rect=[0,0.03,1,0.95]);plt.savefig("agent-dashboard.png",dpi=110)
