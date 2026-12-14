
const {test}=require('node:test'), assert=require('node:assert/strict');
const {decodeShape,solveMotion,startBroker,connectRole}=require('./collision-link.cjs');
const os=require('os'),path=require('path'),crypto=require('crypto');
const raw={x:0,y:0,w:4,h:4,cols:1,rows:1,runs:'AAAB'};
const shape=decodeShape(raw);
const S=(x,y,vx,vy,t,extra={})=>({x,y,vx,vy,t,shape,size:4,bottomPad:0,enabled:true,held:false,flying:true,...extra});
const h=[S(0,0,750,0,0),S(6,0,750,0,8),S(12,0,-750,0,0),S(6,0,-750,0,8)];
const k=[S(0,0,1250,0,0),S(20,0,1250,0,16),S(10,-10,0,1250,0),S(10,10,0,1250,16)];
const near=(a,b)=>assert.ok(Math.abs(a-b)<1e-7, String(a)+' != '+String(b));
test('head-on position is 4 and 8 in both orderings',()=>{
 const [a0,a1,b0,b1]=h;
 const ab=solveMotion(a0,a1,b1,b0),ba=solveMotion(b0,b1,a1,a0);
 assert.ok(ab&&ba);near(a1.x+ab.a.dx,4);near(b1.x+ab.b.dx,8);
 near(ba.a.dx,ab.b.dx);near(ba.b.dx,ab.a.dx);
 assert.ok(ab.a.vx<0&&ab.b.vx>0);
});
test('two bodies crossing at high speed do not tunnel',()=>{
 const [a0,a1,b0,b1]=k;
 assert.ok(solveMotion(a0,a1,b1,b0));assert.ok(solveMotion(b0,b1,a1,a0));
});
test('paths crossing at different times are not treated as a hit',()=>{
 const [a0,a1,b0,b1]=k;
 assert.equal(solveMotion(a0,a1,{...b1,t:35},{...b0,t:19}),null);
});
test('relative motion with skewed samples still finds the shared contact',()=>{
 const [a0,a1]=k;
 const b0=S(10,-5,0,1250,4),b1=S(10,15,0,1250,20);
 const ab=solveMotion(a0,a1,b1,b0),ba=solveMotion(b0,b1,a1,a0);
 assert.ok(ab&&ba);near(ab.a.dx,ba.b.dx);near(ab.b.dy,ba.a.dy);
});
test('held and disabled pets remain non-collidable',()=>{
 const [a0,a1,b0,b1]=h;
 assert.equal(solveMotion(a0,a1,{...b1,held:true},b0),null);
 assert.equal(solveMotion(a0,a1,{...b1,enabled:false},b0),null);
});
const wait=ms=>new Promise(r=>setTimeout(r,ms));
for(const order of ['AB','BA']) test('actual broker sends one paired crossing event in order '+order,async()=>{
 const home=path.join(os.tmpdir(),'pet-port-test-'+crypto.randomUUID());
 const events=[];const broker=startBroker({home});
 await broker.ready;
 const A=connectRole({id:'A',home,onHit:m=>events.push(['A',m])});
 const B=connectRole({id:'B',home,onHit:m=>events.push(['B',m])});
 try {
   for(let i=0;i<50&&!(A.connected&&B.connected);i++) await wait(10);
   assert.ok(A.connected&&B.connected);
   const t=Date.now(), [a0,a1,b0,b1]=k;
   const packet=(p,offset)=>({...p,shape:raw,sampleAt:t+offset});
   A.publish(packet(a0,0)); B.publish(packet(b0,0));
   for(let i=0;i<50&&broker.states.size!==2;i++) await wait(10);
   assert.equal(broker.states.size,2);
   const cases={A:[A,a1],B:[B,b1]};
   for(const id of order){const [client,point]=cases[id];client.publish(packet(point,16));await wait(25);}
   for(let i=0;i<50&&events.length<2;i++) await wait(10);
   assert.equal(events.length,2); assert.equal(events[0][1].impact,events[1][1].impact);
   assert.deepEqual(events.map(e=>e[0]).sort(),['A','B']);
 }finally{A.close();B.close();await broker.close();}
});

test('broker detects lagged crossing even after the first peer sent another frame',async()=>{
 const home=path.join(os.tmpdir(),'pet-port-lag-'+crypto.randomUUID());
 const events=[],broker=startBroker({home}); await broker.ready;
 const A=connectRole({id:'A',home,onHit:m=>events.push(['A',m])});
 const B=connectRole({id:'B',home,onHit:m=>events.push(['B',m])});
 try {
  for(let i=0;i<50&&!(A.connected&&B.connected);i++) await wait(10);
  assert.ok(A.connected&&B.connected);
  const t=Date.now(), [a0,a1,b0,b1]=k;
  const packet=(p,offset)=>({...p,shape:raw,sampleAt:t+offset});
  A.publish(packet(a0,0)); B.publish(packet(b0,0)); await wait(35);
  A.publish(packet(a1,16));await wait(30);
  A.publish(packet({...a1,x:40},32));await wait(30);
  B.publish(packet(b1,16));
  for(let i=0;i<30&&events.length<2;i++) await wait(10);
  assert.equal(events.length,2);
  assert.equal(events[0][1].impact,events[1][1].impact);
  assert.ok(events.find(([id])=>id==='A')[1].x < 20);
 }finally{A.close();B.close();await broker.close();}
});

test('renderer reload starts a fresh epoch and ignores late old packets',async()=>{
 const home=path.join(os.tmpdir(),'pet-port-epoch-'+crypto.randomUUID());
 const events=[],broker=startBroker({home}); await broker.ready;
 const A=connectRole({id:'A',home,onHit:m=>events.push(['A',m])});
 const B=connectRole({id:'B',home,onHit:m=>events.push(['B',m])});
 try {
  for(let i=0;i<50&&!(A.connected&&B.connected);i++) await wait(10);
  assert.ok(A.connected&&B.connected);
  const now=Date.now();
  const put=(link,point,epoch,dt,impact=0)=>link.publish({...point,shape:raw,rendererEpoch:epoch,sampleAt:now+dt,impact});
  const stationary=(x)=>S(x,0,0,0,0,{flying:false});
  put(B,stationary(12),1,0);put(A,stationary(0),10,0);
  await wait(40);
  put(A,S(22,0,1200,0,0),10,16);
  for(let i=0;i<30&&events.length<2;i++) await wait(10);
  assert.equal(events.length,2);
  const impact=events[0][1].impact;
  assert.equal(events.find(([id])=>id==='A')[1].rendererEpoch,10);
  put(A,stationary(0),11,35); put(B,stationary(12),1,35,impact);
  await wait(40);
  put(A,stationary(99),10,40,impact);
  await wait(30);
  assert.equal(broker.states.get('A').rendererEpoch,11);
  assert.equal(broker.states.get('A').x,0);
  put(A,S(22,0,1200,0,0),11,60);
  for(let i=0;i<30&&events.length<4;i++) await wait(10);
  assert.equal(events.length,4);
  assert.equal(events.slice(2).find(([id])=>id==='A')[1].rendererEpoch,11);
 }finally{A.close();B.close();await broker.close();}
});
