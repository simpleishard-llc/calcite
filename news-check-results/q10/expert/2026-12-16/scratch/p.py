import requests,time,json
def get(p):
    for i in range(6):
        r=requests.get("https://lda.gov/api/v1/filings/",params=p,timeout=60)
        if r.status_code==200: return r.json()
        time.sleep(5*(i+1))
    return {"count":"ERR"}
out={}
terms=["litigation funding","litigation finance","litigation financing","third party litigation funding"]
for y in (2024,2025,2026):
  for per in ("first_quarter","second_quarter","third_quarter","fourth_quarter"):
    row=[]
    for q in terms[:3]:
        row.append(get({"filing_year":y,"filing_period":per,"filing_specific_lobbying_issues":q,"page_size":1})["count"]);time.sleep(.5)
    out[f"{y} {per}"]=row; print(y,per,row,flush=True)
json.dump(out,open("lda_q.json","w"))
