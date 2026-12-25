// ينفّذ سطر JavaScript في صفحة نسخة المعاينة عبر DevTools ويطبع النتيجة
const t=(await (await fetch('http://127.0.0.1:9222/json')).json()).find(x=>x.url.includes('appassets'));
if(!t){console.log('js: لا صفحة للتطبيق');process.exit(0)}
const ws=new WebSocket(t.webSocketDebuggerUrl);
ws.onopen=()=>ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:process.argv[2],returnByValue:true,userGesture:true}}));
ws.onmessage=m=>{const r=JSON.parse(m.data);if(r.id!==1)return;console.log('js:',r.result.exceptionDetails?.exception?.description??r.result.result?.value);process.exit(0)};
