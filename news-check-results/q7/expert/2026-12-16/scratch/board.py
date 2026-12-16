import matplotlib; matplotlib.use('Agg')
import matplotlib.pyplot as plt
fig=plt.figure(figsize=(13,8))
fig.suptitle('Fact-check: "Missouri Sues Top Fertilizer Companies" (Farm Policy News, 2026-12-11)',fontsize=14,weight='bold')
tiles=[('1 Pinocchio','overall grade (0-4)'),('~20','claims extracted'),('15','verified'),('3','not checkable here'),('1','unreconciled number')]
for i,(a,b) in enumerate(tiles):
    ax=fig.add_axes([0.03+i*0.19,0.78,0.17,0.12]);ax.axis('off')
    ax.add_patch(plt.Rectangle((0,0),1,1,fc='#eef3f8',ec='#456'));ax.text(.5,.58,a,ha='center',fontsize=18,weight='bold');ax.text(.5,.15,b,ha='center',fontsize=9)
ax=fig.add_axes([0.07,0.38,0.38,0.3])
ax.bar(['AG press release\n(95%, 2021)','Article via complaint\n($470 to $1,400)'],[95,198.3],color=['#2a6','#c53'])
for x,v in enumerate([95,198]): ax.text(x,v+3,f'+{v}%',ha='center')
ax.set_ylim(0,230);ax.set_ylabel('2021 nitrogen price rise, %')
fig.text(0.07,0.31,'Panel 1: nitrogen price rise, two framings. Same axis, 95% vs 198% implied.',fontsize=9)
ax=fig.add_axes([0.57,0.38,0.38,0.3])
ax.bar(['Verified','Partly','Not checkable'],[15,2,3],color=['#2a6','#ea3','#999']);ax.set_ylim(0,20);ax.set_ylabel('claims')
fig.text(0.57,0.31,'Panel 2: claim verdicts (n=20).',fontsize=9)
fig.text(0.03,0.04,'Sources: AP (via KTAR), DTN, Missouri AG release 2026-12-09, SupermarketNews, News Tribune. Complaint itself not retrieved. Grades are the agent\'s judgement.',fontsize=8)
fig.savefig('agent-dashboard.png',dpi=110)
