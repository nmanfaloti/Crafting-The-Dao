// node shot.mjs largeur hauteur  nom=params ...
import{spawn}from'child_process';import{writeFileSync}from'fs';
const[W,H,...jobs]=process.argv.slice(2);
const ch=spawn('google-chrome',['--headless=new','--no-sandbox','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist','--hide-scrollbars','--remote-debugging-port=9341',`--window-size=${W},${H}`,'--user-data-dir=/tmp/chr'+process.pid,'about:blank'],{stdio:'ignore'});
const sl=t=>new Promise(r=>setTimeout(r,t));let t;for(let i=0;i<60&&!t;i++){await sl(250);try{t=(await(await fetch('http://127.0.0.1:9341/json')).json()).find(x=>x.type=='page')}catch{}}
const ws=new WebSocket(t.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);let id=0;const P={};ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)P[m.id](m.result||m);else if(m.method=='Runtime.exceptionThrown')console.log(m.params.exceptionDetails.exception?.description)};
const send=(m,p={})=>new Promise(r=>{P[++id]=r;ws.send(JSON.stringify({id,method:m,params:p}))});
await send('Runtime.enable');await send('Emulation.setDeviceMetricsOverride',{width:+W,height:+H,deviceScaleFactor:1,mobile:false});
for(const j of jobs){const k=j.indexOf('='),n=j.slice(0,k);await send('Page.navigate',{url:'http://localhost:8781/view.html?'+j.slice(k+1)});
 for(let i=0;i<300;i++){await sl(200);const r=await send('Runtime.evaluate',{expression:'document.title'});if(r.result?.value=='ok')break}
 const r=await send('Runtime.evaluate',{expression:'c.toDataURL("image/jpeg",.92)'});writeFileSync(n+'.jpg',Buffer.from(r.result.value.split(',')[1],'base64'));console.log(n)}
ch.kill();process.exit(0);
