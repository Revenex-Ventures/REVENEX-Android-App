import {test} from 'node:test';
import assert from 'node:assert/strict';
import {handlePaymentRequest,createServerDependencies} from '../functions/razorpay-payments/core.mjs';
const reference='00000000-0000-0000-0000-000000000001';
const order={id:reference,amount:500000,currency:'INR',key_id:'rzp_test_unit',provider_order_id:'order_Test123',status:'created'};
function fixture() {
 const calls=[];
 const deps={keyId:'rzp_test_unit',keySecret:'unit-only-secret',webhookSecret:'unit-only-webhook',
  auth:async()=>({id:'actor'}),quota:async()=>true,recoveryAccess:async()=>true,authorize:async()=>true,
  db:{failed:async(...args)=>{calls.push(['failed',...args]);return true;},reserve:async(...args)=>{calls.push(['reserve',...args]);return {...order,new_reservation:false};},
   bind:async()=>order,order:async()=>order,providerOrder:async()=>order,
   settle:async(...args)=>{calls.push(['settle',...args]);return {receipt_no:'RZP-TEST-unit',amount:500000};}},
  provider:{create:async()=>({id:'order_Test123',amount:500000,currency:'INR'}),
   payment:async()=>({id:'pay_Test123',order_id:'order_Test123',amount:500000,currency:'INR',status:'captured',captured:true}),
   payments:async()=>({items:[]})}};
 return {deps,calls};
}
function request(body,auth=true,path='') {return new Request('https://example.test/razorpay-payments'+path,{method:'POST',headers:auth?{Authorization:'Bearer user-token'}:{},body:JSON.stringify(body)});}
async function signature(secret,text) {const key=await crypto.subtle.importKey('raw',new TextEncoder().encode(secret),{name:'HMAC',hash:'SHA-256'},false,['sign']);return Buffer.from(await crypto.subtle.sign('HMAC',key,new TextEncoder().encode(text))).toString('hex');}
test('unsigned callers cannot create an order',async()=>{const {deps,calls}=fixture();assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee'},false),deps)).status,401);assert.equal(calls.length,0);});

test('shared abuse limit denies payment work before reservation or provider access',async()=>{
 const {deps,calls}=fixture();let checked;
 deps.quota=async(actor,operation)=>{checked=[actor,operation];return false;};
 const response=await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps);
 assert.equal(response.status,429);assert.deepEqual(checked,['actor','payment_create']);assert.equal(calls.length,0);
 assert.equal(response.headers.get('Retry-After'),'60');
});
test('missing shared limiter and invalid sessions fail closed without payment writes',async()=>{
 const {deps,calls}=fixture();delete deps.quota;
 assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps)).status,503);
 deps.auth=async()=>null;
 assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps)).status,401);
 assert.equal(calls.length,0);
});
test('client cannot submit an amount or actor override',async()=>{const {deps,calls}=fixture();assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee',amount:1,actor_id:'other'}),deps)).status,400);assert.equal(calls.length,0);});
test('checkout amount and public key come only from stored reservation',async()=>{const {deps,calls}=fixture();const response=await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps);const body=await response.json();assert.equal(body.amount,500000);assert.equal(body.currency,'INR');assert.equal(body.key_id,'rzp_test_unit');assert.equal(JSON.stringify(body).includes(deps.keySecret),false);assert.deepEqual(calls[0],['reserve','fee','actor','rzp_test_unit',null]);});
test('live keys are rejected even on a test-labeled Android app',async()=>{const {deps}=fixture();deps.keyId='rzp_live_unit';assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps)).status,503);});
test('invalid callback signature never credits a fee',async()=>{const {deps,calls}=fixture();const response=await handlePaymentRequest(request({action:'verify',reference,payment_id:'pay_Test123',provider_order_id:'order_Test123',signature:'0'.repeat(64)}),deps);assert.equal(response.status,400);assert.ok(!calls.some(c=>c[0]==='settle'));});
test('provider order mismatch never credits fees',async()=>{const {deps,calls}=fixture();deps.provider.payment=async()=>({id:'pay_Test123',order_id:'order_Other',amount:500000,currency:'INR',status:'captured',captured:true});const sig=await signature(deps.keySecret,'order_Test123|pay_Test123');assert.equal((await handlePaymentRequest(request({action:'verify',reference,payment_id:'pay_Test123',provider_order_id:'order_Test123',signature:sig}),deps)).status,409);assert.ok(!calls.some(c=>c[0]==='settle'));});
test('authorized payment remains pending without captured status',async()=>{const {deps,calls}=fixture();deps.provider.payment=async()=>({id:'pay_Test123',order_id:'order_Test123',amount:500000,currency:'INR',status:'authorized',captured:false});const sig=await signature(deps.keySecret,'order_Test123|pay_Test123');const body=await (await handlePaymentRequest(request({action:'verify',reference,payment_id:'pay_Test123',provider_order_id:'order_Test123',signature:sig}),deps)).json();assert.equal(body.status,'pending');assert.ok(!calls.some(c=>c[0]==='settle'));});
test('captured verified payment returns only the server receipt',async()=>{const {deps,calls}=fixture();const sig=await signature(deps.keySecret,'order_Test123|pay_Test123');const body=await (await handlePaymentRequest(request({action:'verify',reference,payment_id:'pay_Test123',provider_order_id:'order_Test123',signature:sig}),deps)).json();assert.equal(body.status,'paid');assert.equal(body.receipt_no,'RZP-TEST-unit');assert.equal(calls.filter(c=>c[0]==='settle').length,1);});
test('forged webhook is rejected before database lookup',async()=>{const {deps,calls}=fixture();assert.equal((await handlePaymentRequest(request({event:'payment.captured'},false,'/webhook'),deps)).status,400);assert.equal(calls.length,0);});
test('signed captured webhook uses fetched provider payment',async()=>{const {deps,calls}=fixture();const req=request({event:'payment.captured',payload:{payment:{entity:{id:'pay_Test123',order_id:'order_Test123'}}}},false,'/webhook');req.headers.set('x-razorpay-signature',await signature(deps.webhookSecret,await req.clone().text()));assert.equal((await handlePaymentRequest(req,deps)).status,200);assert.equal(calls.filter(c=>c[0]==='settle').length,1);});

test('prototype action names are rejected as invalid requests',async()=>{const {deps,calls}=fixture();assert.equal((await handlePaymentRequest(request({action:'constructor',fee_id:'fee'}),deps)).status,400);assert.equal(calls.length,0);});

test('provider confirmed failure persists inbox event and never credits fees',async()=>{const {deps,calls}=fixture();deps.provider.payments=async()=>({items:[{id:'pay_Failed',order_id:order.provider_order_id,amount:500000,currency:'INR',status:'failed',captured:false}]});const response=await handlePaymentRequest(request({action:'status',reference}),deps);assert.equal((await response.json()).status,'failed');assert.equal(calls.filter(c=>c[0]==='failed').length,1);assert.equal(calls.filter(c=>c[0]==='settle').length,0);});
test('late captured payment takes priority over a failed attempt',async()=>{const {deps,calls}=fixture();deps.provider.payments=async()=>({items:[{id:'pay_Failed',order_id:order.provider_order_id,amount:500000,currency:'INR',status:'failed',captured:false},await deps.provider.payment()]});assert.equal((await (await handlePaymentRequest(request({action:'status',reference}),deps)).json()).status,'paid');assert.equal(calls.filter(c=>c[0]==='failed').length,0);});
test('signed payment failed webhook fetches authoritative provider status',async()=>{const {deps,calls}=fixture();deps.provider.payment=async()=>({id:'pay_Failed',order_id:order.provider_order_id,amount:500000,currency:'INR',status:'failed',captured:false});const req=request({event:'payment.failed',payload:{payment:{entity:{id:'pay_Failed',order_id:order.provider_order_id}}}},false,'/webhook');req.headers.set('x-razorpay-signature',await signature(deps.webhookSecret,await req.clone().text()));assert.equal((await (await handlePaymentRequest(req,deps)).json()).status,'failed');assert.equal(calls.filter(c=>c[0]==='failed').length,1);});

test('late failure event never downgrades a settled order',async()=>{const {deps,calls}=fixture();deps.db.order=async()=>({...order,status:'paid'});deps.provider.payments=async()=>({items:[{id:'pay_Failed',order_id:order.provider_order_id,amount:500000,currency:'INR',status:'failed',captured:false}]});assert.notEqual((await (await handlePaymentRequest(request({action:'status',reference}),deps)).json()).status,'failed');assert.equal(calls.filter(c=>c[0]==='failed').length,0);});

test('retry recovers an existing provider order after interrupted binding without creating another',async()=>{
 const {deps,calls}=fixture();
 deps.db.reserve=async()=>({...order,provider_order_id:null,new_reservation:false});
 deps.provider.ordersByReceipt=async receipt=>{assert.equal(receipt,reference);return {items:[{id:order.provider_order_id,receipt,amount:order.amount,currency:'INR',status:'created'}]};};
 deps.provider.create=async()=>{throw Error('Must not create another order');};
 deps.db.bind=async(id,provider)=>{calls.push(['bind',id,provider]);return order;};
 const response=await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps);
 assert.equal(response.status,200);assert.equal((await response.json()).order_id,order.provider_order_id);
 assert.deepEqual(calls,[['bind',reference,order.provider_order_id]]);
});
test('ambiguous or mismatched recovered orders never bind or credit the invoice',async()=>{
 for(const items of [
  [{id:'order_A',receipt:reference,amount:500000,currency:'INR'},{id:'order_B',receipt:reference,amount:500000,currency:'INR'}],
  [{id:'order_A',receipt:reference,amount:1,currency:'INR'}]
 ]){
  const {deps,calls}=fixture();deps.db.reserve=async()=>({...order,provider_order_id:null,new_reservation:false});
  deps.provider.ordersByReceipt=async()=>({items});deps.db.bind=async()=>{calls.push(['bind']);return order;};
  assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps)).status,409);
  assert.equal(calls.length,0);
 }
});
test('unknown interrupted order outcome stays pending without blind creation',async()=>{
 const {deps,calls}=fixture();deps.db.reserve=async()=>({...order,provider_order_id:null,new_reservation:false});
 deps.provider.ordersByReceipt=async()=>({items:[{receipt:'a-different-reservation',id:'order_Other'}]});
 deps.provider.create=async()=>{calls.push(['create']);return {};};
 const response=await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps);
 assert.equal(response.status,409);assert.match((await response.json()).message,/reference/i);assert.equal(calls.length,0);
});
test('recovered paid order directs status reconciliation instead of launching checkout or issuing a receipt',async()=>{
 const {deps,calls}=fixture();deps.db.reserve=async()=>({...order,provider_order_id:null,new_reservation:false});
 deps.provider.ordersByReceipt=async()=>({items:[{id:order.provider_order_id,receipt:reference,amount:order.amount,currency:'INR',status:'paid'}]});
 const response=await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps);
 assert.equal(response.status,409);assert.match((await response.json()).message,/Check payment status/);
 assert.ok(!calls.some(c=>c[0]==='settle'));
});
test('provider recovery uses a receipt-filtered bounded lookup',async()=>{
 const deps=createServerDependencies({SUPABASE_URL:'https://example.test',SUPABASE_ANON_KEY:'unit',SUPABASE_SERVICE_ROLE_KEY:'unit',RAZORPAY_KEY_ID:'rzp_test_unit',RAZORPAY_KEY_SECRET:'unit-only'},async(url,options)=>{
  assert.equal(url,'https://api.razorpay.com/v1/orders?receipt='+reference+'&count=100');
  assert.equal(options.method,'GET');assert.ok(options.headers.Authorization.startsWith('Basic '));
  return Response.json({items:[]});
 });
 assert.deepEqual(await deps.provider.ordersByReceipt(reference),{items:[]});
});

test('original caller authorization is mandatory before any payment mutation', async()=>{
 for(const action of ['create','verify','status']) {
  const {deps,calls}=fixture();
  deps.authorize=async()=>false;
  assert.equal((await handlePaymentRequest(request({action,...(action==='create'?{fee_id:'fee'}:{reference})}),deps)).status,403);
  assert.equal(calls.length,0);
 }
 const {deps}=fixture();delete deps.authorize;
 assert.equal((await handlePaymentRequest(request({action:'create',fee_id:'fee'}),deps)).status,503);
});

test('assurance comes from the accepted bearer and actor identity comes from GoTrue',async()=>{
 const {deps}=fixture();let received;
 deps.auth=async()=>({id:'trusted-actor'});
 deps.authorize=async(...args)=>{received=args;return false;};
 const jwt='header.'+Buffer.from(JSON.stringify({aal:'aal2',sub:'untrusted-body-sub'})).toString('base64url')+'.signature';
 const req=request({action:'create',fee_id:'fee'});req.headers.set('Authorization','Bearer '+jwt);
 assert.equal((await handlePaymentRequest(req,deps)).status,403);
 assert.deepEqual(received,['trusted-actor','create','aal2']);
});

test('an old Principal authenticator session cannot reach payment authorization after recovery', async () => {
 const { deps, calls } = fixture();
 deps.recoveryAccess = async () => false;
 const result = await handlePaymentRequest(request({action:'create',fee_id:'fee_1'}),deps);
 assert.equal(result.status,403);
 assert.deepEqual(calls,[]);
});
