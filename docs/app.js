import {demoWhatsApp} from "./config.js";
import {initializeAuth,authError} from "./auth.js";
import {liveError} from "./live.js";
import {partnerError} from "./marketplace.js";
import {photoSlots,isImage,compressPhoto} from "./media.js";
import {newState,visibleSalons,dateChoices,slots,isSlotAvailable,requestBooking,decideBooking,rateBooking,submitSalon,decideSalon,toggleSaved,money} from "./model.js";
const app=document.querySelector("#app"),toast=document.querySelector("#toast");
const safe=value=>String(value??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"})[c]);
const allowedPhoto=x=>["salon","spa","bridal","nails"].includes(x)?x:"salon";
let user=null,auth=null,authReady=false,authIssue="",authMode="signin",authMessage="",authBusy=false;
let page="explore",city="All cities",query="",partnerTab="inbox",detail=null,timer;
const emptyLive=()=>({customer:{phase:"idle",rows:[]},owner:{phase:"idle",rows:[]}});
let liveViews=emptyLive(),liveGeneration=0;
const freshMarket=()=>({catalog:null,partner:null,services:{},publicPhotos:{},selected:"",busy:false,photoBusy:false,images:{},imagesLoaded:false,message:"",error:"",draft:{}});
let market=freshMarket();
let key="glamspot_practice_guest_v1",state=load(key);
function load(storageKey){try{const value=JSON.parse(localStorage.getItem(storageKey)||"null");if(value&&Array.isArray(value.bookings)&&Array.isArray(value.salons)&&Array.isArray(value.saved))return value;}catch{}return newState();}
function persist(next){try{localStorage.setItem(key,JSON.stringify(next));state=next;}catch{throw Error("Could not save this practice record. Check browser storage settings.");}}
function notify(text){toast.textContent=text;toast.hidden=false;clearTimeout(timer);timer=setTimeout(()=>toast.hidden=true,4000);}
function change(fn,message){try{persist(fn());render();if(message)notify(message);return true;}catch(e){notify(e.message||"Could not complete this action.");return false;}}
function go(next){page=next;render();window.scrollTo({top:0,behavior:"instant"});app.focus({preventScroll:true});}
function openSalon(id){const s=visibleSalons(state).find(x=>x.id===id);if(!s)return;detail={id,date:dateChoices()[0].id,slot:"",service:"",confirmed:false};go("detail");}
const demoNote='<div class="notice"><strong>Demo mode:</strong> salons, prices, bookings and approvals are fictional. No real appointment or payment is created.</div>';
const empty=(heading,description,action="")=>'<div class="panel empty"><h3>'+safe(heading)+'</h3><p>'+safe(description)+'</p>'+action+'</div>';
const statusLabel=x=>({"REQUESTED":"Requested","CONFIRMED":"Confirmed","REJECTED":"Rejected","CANCELLED":"Cancelled","COMPLETED":"Completed","PENDING":"Pending","APPROVED":"Approved"})[x]||"Unknown";
const status=x=>'<span class="status status-'+safe(String(x).toLowerCase())+'">'+statusLabel(x)+'</span>';
function whatsApp(){
  if(!/^\+[1-9]\d{7,14}$/.test(demoWhatsApp))return '<p class="small">Demo WhatsApp contact is not configured.</p>';
  return '<a class="secondary" href="https://wa.me/'+demoWhatsApp.slice(1)+'?text=Hello%2C%20I%20am%20testing%20GlamSpot." target="_blank" rel="noopener noreferrer">WhatsApp demo coordinator</a>';
}
function salonCard(s){const saved=state.saved.includes(s.id);return '<article class="card"><div class="photo-wrap"><img class="card-photo" loading="lazy" src="./assets/'+allowedPhoto(s.photo)+'.jpg" alt="'+safe(s.category)+' illustrative salon photo"><span class="tag">Demo</span><button class="heart" data-action="save" data-id="'+safe(s.id)+'" aria-label="'+(saved?'Remove saved salon':'Save salon')+'" aria-pressed="'+saved+'">'+(saved?'♥':'♡')+'</button></div><div class="card-body"><div class="category">'+safe(s.category)+'</div><h3>'+safe(s.name)+'</h3><p class="location">'+safe(s.area)+', '+safe(s.city)+'</p><div class="card-actions"><span class="price">From '+money(Math.min(...s.services.map(x=>x.price)))+'</span><button class="primary" data-action="open" data-id="'+safe(s.id)+'">Book now</button></div></div></article>';}
function visibleResults(){return visibleSalons(state).filter(s=>(city==="All cities"||s.city===city)&&[s.name,s.city,s.area,s.category,...s.services.map(x=>x.title)].some(x=>String(x).toLowerCase().includes(query.toLowerCase().trim())));}
function searchResults(){const list=visibleResults();return list.length?list.map(salonCard).join(""):empty("No matching salons","Try another city or service.");}
function explore(){
  const cities=["All cities",...new Set(visibleSalons(state).map(s=>s.city))];
  if(!cities.includes(city))city="All cities";
  return '<section class="hero"><div class="hero-copy"><p class="eyebrow">GlamSpot · Beauty & wellness</p><h1>Find your next beauty appointment.</h1><p class="lead">Explore salons, choose your service and reserve a sample appointment in a few taps.</p></div><img class="hero-photo" src="./assets/salon.jpg" alt="Illustrative elegant beauty salon"></section><div class="actions"><button class="primary" data-nav="real">Browse real salons</button><button class="secondary" data-nav="live-partner">Register your salon</button></div>'+demoNote+
  '<div class="control"><div class="field"><label for="search">Find a salon or service</label><input id="search" type="search" placeholder="Hair, makeup, facial…" value="'+safe(query)+'"></div><div class="field"><label for="city">City</label><select id="city">'+cities.map(x=>'<option'+(x===city?' selected':'')+'>'+safe(x)+'</option>').join("")+'</select></div><button class="secondary" data-action="location">Use my location</button></div><div class="section-head"><h2>Explore salons</h2><span id="count" class="small">'+visibleResults().length+' demo listings</span></div><div id="results" class="grid">'+searchResults()+'</div>';
}
function detailPage(){
  const salon=visibleSalons(state).find(s=>s.id===detail?.id);if(!salon)return empty("Salon unavailable","Choose another sample salon.",'<button class="primary" data-nav="explore">Explore salons</button>');
  const service=salon.services.find(x=>x.id===detail.service);
  const date=dateChoices().find(x=>x.id===detail.date);
  if(!date){detail.date=dateChoices()[0].id;detail.slot="";}
  const slotAvailable=detail.slot&&isSlotAvailable(state,salon.id,detail.date,detail.slot);
  const dates=dateChoices().map(d=>'<button class="chip '+(detail.date===d.id?"selected":"")+'" aria-pressed="'+(detail.date===d.id)+'" data-action="date" data-id="'+d.id+'">'+safe(d.label)+'</button>').join("");
  const slotButtons=slots.map(s=>{const available=isSlotAvailable(state,salon.id,detail.date,s);return '<button class="chip '+(detail.slot===s&&available?"selected":!available?"unavailable":"")+'" aria-pressed="'+(detail.slot===s&&available)+'" '+(!available?"disabled":"")+' data-action="slot" data-id="'+safe(s)+'">'+safe(s)+'</button>';}).join("");
  const services=salon.services.map(s=>'<button class="service '+(detail.service===s.id?"selected":"")+'" aria-pressed="'+(detail.service===s.id)+'" data-action="service" data-id="'+safe(s.id)+'"><span><strong>'+safe(s.title)+'</strong><span class="small">'+s.duration+' min · Sample service</span></span><span class="price">'+money(s.price)+'</span></button>').join("");
  return '<button class="back" data-nav="explore">‹ Back to salons</button><div class="detail-hero"><img src="./assets/'+allowedPhoto(salon.photo)+'.jpg" alt="Illustrative '+safe(salon.category)+' salon"><div class="overlay"><span class="tag">Demo salon · '+safe(salon.category)+'</span><h1>'+safe(salon.name)+'</h1></div></div><div class="panel"><p><strong>'+safe(salon.area)+', '+safe(salon.city)+'</strong> · Sample area</p>'+whatsApp()+'</div>'+demoNote+
  '<div class="detail-grid"><div><section class="panel"><h3>1. Choose date & sample slot</h3><div class="chips">'+dates+'</div><p class="small">Available slots · simulated on this device</p><div class="slots">'+slotButtons+'</div></section><section class="panel"><h3>2. Select service offered</h3>'+services+'</section></div><section class="panel summary"><h3>3. Review sample booking</h3><dl><dt>Service</dt><dd>'+safe(service?.title||"Not selected")+'</dd><dt>Date</dt><dd>'+safe(detail.date)+'</dd><dt>Time</dt><dd>'+safe(detail.slot||"Not selected")+'</dd></dl><div class="total"><span>Sample total</span><span>'+money(service?.price||0)+'</span></div>'+
  (detail.confirmed?'<div class="notice" role="status"><strong>Demo request submitted!</strong><br>Use the salon test desk to accept or reject it.</div><button class="primary full" data-nav="bookings">View demo bookings</button><button class="quiet full" data-action="again">Book another service</button>':'<button id="confirm" class="primary full" data-action="confirm" '+(!service||!slotAvailable?'disabled':'')+'>Confirm Demo Booking</button><p class="small" style="margin:10px 0 0">No payment or real salon reservation.</p>')+
  '</section></div>';
}
function bookingCard(b,owner=false){
  let actions="";
  if(owner&&b.status==="REQUESTED")actions='<button class="primary" data-action="decision" data-id="'+safe(b.id)+'" data-next="CONFIRMED">Accept</button><button class="danger" data-action="decision" data-id="'+safe(b.id)+'" data-next="REJECTED">Reject</button>';
  if(owner&&b.status==="CONFIRMED")actions='<button class="primary" data-action="decision" data-id="'+safe(b.id)+'" data-next="COMPLETED">Complete service</button>';
  if(!owner&&["REQUESTED","CONFIRMED"].includes(b.status))actions='<button class="danger" data-action="decision" data-id="'+safe(b.id)+'" data-next="CANCELLED">Cancel booking</button>';
  if(!owner&&b.status==="COMPLETED"&&!b.rating)actions='<div><p class="small">Rate your practice appointment</p><div class="actions rating">'+[1,2,3,4,5].map(n=>'<button class="secondary" data-action="rate" data-id="'+safe(b.id)+'" data-rating="'+n+'" aria-label="Rate '+n+' out of 5">'+n+'★</button>').join("")+'</div></div>';
  return '<article class="panel"><div class="booking"><div><span class="category">Demo appointment</span><h3>'+safe(b.salonName)+'</h3><p>'+safe(b.service)+' · '+money(b.price)+'</p><p>'+safe(b.date)+' · '+safe(b.slot)+'</p></div>'+status(b.status)+'</div>'+(b.rating?'<p class="small">Practice rating: '+b.rating+'/5</p>':'')+'<div class="actions">'+actions+'</div></article>';
}
function livePanel(role){
  const view=liveViews[role];
  const title=role==="owner"?"Live salon appointments":"Live appointments from Android";
  const description="Shows up to 50 appointments assigned to your account from Firebase. Read-only for now.";
  if(!user?.emailVerified)return '<section class="panel"><h2>'+title+'</h2><p>Sign in and verify your email to see live appointments.</p><button class="secondary" data-nav="account">Sign in</button></section>';
  const rows=view.rows.map(b=>'<article class="panel"><div class="booking"><div><span class="category">Live appointment</span><h3>'+safe(b.salonName)+'</h3><p>'+safe(b.service)+(b.price===null?"":" · "+money(b.price))+'</p><p>'+safe(b.date)+' · '+safe(b.slot)+'</p></div>'+status(b.status)+'</div></article>').join("");
  return '<section class="panel"><h2>'+title+'</h2><p>'+description+'</p><button class="secondary" data-action="live-refresh" data-id="'+role+'" '+(view.phase==="loading"?"disabled":"")+'>'+(view.phase==="loading"?"Loading…":"Refresh live bookings")+'</button>'+(view.phase==="error"?'<p role="alert">'+safe(view.message)+'</p>':view.phase==="ready"?(rows||'<p>No live appointments found for this account.</p>'):'')+'</section>';
}
async function refreshLive(role){
  if(!["customer","owner"].includes(role)||!auth||!user?.emailVerified||liveViews[role].phase==="loading")return;
  const generation=liveGeneration,uid=user.uid;
  liveViews[role]={phase:"loading",rows:[]};render();
  try{
    const rows=await auth.loadAppointments(role);
    if(generation!==liveGeneration||user?.uid!==uid)return;
    liveViews[role]={phase:"ready",rows};
  }catch(error){
    if(generation!==liveGeneration||user?.uid!==uid)return;
    liveViews[role]={phase:"error",rows:[],message:liveError(error)};
  }
  if(page==="bookings"||page==="partner")render();
}
function bookingsPage(){return '<h1>My bookings</h1>'+livePanel("customer")+demoNote+'<h2>Practice bookings</h2><p>Practice appointments are saved only in this browser for '+(user?.emailVerified?'your signed-in account.':'the guest session.')+'</p>'+(state.bookings.length?state.bookings.map(b=>bookingCard(b)).join(""):empty("No appointments yet","Choose a demo salon to test booking.",'<button class="primary" data-nav="explore">Explore salons</button>'))+'<button class="secondary full" data-nav="partner">Open salon test desk</button>';}
function savedPage(){const saved=visibleSalons(state).filter(s=>state.saved.includes(s.id));return '<h1>Saved salons</h1>'+demoNote+(saved.length?'<div class="grid">'+saved.map(salonCard).join("")+'</div>':empty("No saved salons","Tap the heart on a salon to save it.",'<button class="primary" data-nav="explore">Explore salons</button>'));}
function marketFeedback(){
  return market.error?'<p role="alert">'+safe(market.error)+'</p>':market.message?'<p role="status">'+safe(market.message)+'</p>':"";
}
function marketGate(title){
  return '<h1>'+title+'</h1><div class="panel"><p>Sign in and verify your email to continue.</p><button class="primary" data-nav="account">Sign in</button></div>';
}
const photoName=slot=>slot==="logo"?"Salon logo":"Salon photo "+slot.slice(-1);
function photoEditor(){
  const disabled=market.busy||market.photoBusy?"disabled":"";
  return '<section class="photo-editor"><h3>Logo &amp; salon photos (optional)</h3><p class="small">Add one logo and up to three pictures you have permission to publish. JPG, PNG or WebP, up to 8 MB each. We compress images before upload; they stay private until reviewed.</p><div class="photo-grid">'+photoSlots.map(slot=>'<div class="photo-cell"><label for="media-'+slot+'">'+photoName(slot)+'</label>'+(isImage(market.images[slot])?'<img src="'+safe(market.images[slot])+'" alt="'+photoName(slot)+' preview">':'<div class="photo-placeholder">No image selected</div>')+'<input id="media-'+slot+'" data-photo="'+slot+'" type="file" accept="image/jpeg,image/png,image/webp" '+disabled+'>'+(market.images[slot]?'<button type="button" class="quiet" data-action="remove-photo" data-id="'+slot+'" '+disabled+'>Remove</button>':'')+'</div>').join("")+'</div>'+(market.photoBusy?'<p role="status">Compressing picture…</p>':'')+'</section>';
}
function gallery(id){
  const photos=market.publicPhotos[id]||{};
  const logo=isImage(photos.logo)?'<img class="public-logo" src="'+safe(photos.logo)+'" alt="Approved salon logo">':'<img class="public-logo" src="./assets/icon-192.png" alt="Default GlamSpot logo">';
  const pictures=photoSlots.filter(slot=>slot!=="logo"&&isImage(photos[slot])).map(slot=>'<img loading="lazy" src="'+safe(photos[slot])+'" alt="'+photoName(slot)+'">').join("");
  return logo+(pictures?'<div class="public-gallery">'+pictures+'</div>':'<p class="small">No approved salon photos yet.</p>');
}
function preservePartnerDraft(){
  const form=document.querySelector("#partner-application");
  if(form)market.draft=Object.fromEntries(new FormData(form));
}
async function selectPhoto(input){
  const slot=input.dataset.photo,file=input.files?.[0];
  if(!file||!photoSlots.includes(slot)||market.busy||market.photoBusy)return;
  const generation=liveGeneration;preservePartnerDraft();market.photoBusy=true;market.error="";render();
  try{
    const data=await compressPhoto(file,slot);
    if(generation===liveGeneration)market.images[slot]=data;
  }catch(error){if(generation===liveGeneration)market.error=error.message||"Picture could not be opened.";}
  finally{if(generation===liveGeneration){market.photoBusy=false;if(page==="live-partner")render();}}
}
function realPage(){
  if(!user?.emailVerified)return marketGate("Real salons");
  const selected=market.catalog?.find(s=>s.id===market.selected);
  const button='<button class="secondary" data-action="market-catalog" '+(market.busy?"disabled":"")+'>Refresh approved salons</button>';
  const list=market.catalog===null?'<p>Load approved listings from Firebase.</p>':!market.catalog.length?'<p>No approved salons have been published yet.</p>':market.catalog.map(s=>'<article class="panel"><h3>'+safe(s.name)+'</h3><p>'+safe(s.city)+(s.address?" · "+safe(s.address):"")+'</p><p>'+safe(s.category)+'</p><button class="primary" data-action="market-services" data-id="'+safe(s.id)+'" '+(market.busy?"disabled":"")+'>View services</button></article>').join("");
  const details=selected?'<section class="panel"><h2>'+safe(selected.name)+'</h2>'+gallery(selected.id)+((market.services[selected.id]||[]).map(s=>'<div class="service"><span><strong>'+safe(s.title)+'</strong><span class="small">'+safe(s.duration||"")+' min</span></span><strong>'+money(s.price)+'</strong></div>').join("")||'<p>No published services found.</p>')+(/^\+[1-9]\d{7,14}$/.test(selected.phone)?'<a class="secondary" href="https://wa.me/'+selected.phone.slice(1)+'" target="_blank" rel="noopener noreferrer">WhatsApp salon</a>':'')+'<p class="small">Live appointment creation is not yet enabled. Demo booking remains available.</p></section>':"";
  return '<h1>Real salons</h1><p>Administratively approved businesses, separate from demo salons.</p><div class="actions">'+button+'<button class="secondary" data-nav="live-partner">Register salon</button></div>'+marketFeedback()+details+list;
}
function livePartnerPage(){
  if(!user?.emailVerified)return marketGate("Register your salon");
  const a=market.partner,p=a?.profile,d=market.draft;
  const statusButton='<button class="secondary" data-action="market-partner" '+(market.busy?"disabled":"")+'>Check application status</button>';
  let body='<p>Check your account before submitting a real application.</p>';
  if(a?.approved)body='<div class="notice">Your owner account has been approved. The administrator will publish your curated salon listing.</div>';
  else if(a?.application)body='<div class="notice"><strong>'+safe(statusLabel(a.application.status))+'</strong><br>'+safe(a.application.salonName||"Salon partner application")+'</div><p>Approval is managed by the administrator. No real privileges are granted automatically.</p>'+(a.application.status==="PENDING"?(!market.imagesLoaded?'<button class="secondary" data-action="load-photos" '+(market.busy?"disabled":"")+'>Manage salon photos</button>':photoEditor()+'<button class="primary" data-action="save-photos" '+((market.busy||market.photoBusy)?"disabled":"")+'>Save salon photos</button>'):'');
  else if(a)body='<form id="partner-application" class="stack"><div class="field"><label for="p-name">Your name</label><input id="p-name" name="displayName" value="'+safe(p?.displayName||d.displayName||"")+'" '+(p?"readonly":"")+' required minlength="2" maxlength="100"></div><div class="field"><label for="p-phone">Private contact number (+92...)</label><input id="p-phone" name="phoneNumber" type="tel" value="'+safe(p?.phoneNumber||d.phoneNumber||"")+'" '+(p?"readonly":"")+' required maxlength="16"></div><div class="field"><label for="p-salon">Salon name</label><input id="p-salon" name="salonName" value="'+safe(d.salonName||"")+'" required minlength="2" maxlength="100"></div><div class="field"><label for="p-city">City</label><input id="p-city" name="city" value="'+safe(d.city||"")+'" required minlength="2" maxlength="60"></div><div class="field"><label for="p-service">Primary service</label><input id="p-service" name="serviceName" value="'+safe(d.serviceName||"")+'" required minlength="2" maxlength="100"></div><div class="field"><label for="p-price">Starting price (PKR)</label><input id="p-price" name="price" type="number" min="1" max="100000" value="'+safe(d.price||"")+'" required></div><p class="small">Your contact and application are private to your account and the administrator. Your application will not automatically be published.</p>'+photoEditor()+'<button class="primary full" '+((market.busy||market.photoBusy)?"disabled":"")+'>Submit real salon application</button></form>';
  return '<button class="back" data-nav="explore">‹ Back to explore</button><h1>Register your salon</h1><section class="panel"><p>Apply to become an approved GlamSpot salon owner.</p>'+statusButton+marketFeedback()+body+'</section>';
}
async function marketAction(operation,...args){
  if(!auth||!user?.emailVerified||market.busy||market.photoBusy)return;
  const generation=liveGeneration,uid=user.uid;
  if(operation==="applyPartner")market.draft=args[0];market.busy=true;market.error="";market.message="Working…";render();
  try{
    const result=await auth[operation](...args);
    if(generation!==liveGeneration||user?.uid!==uid)return;
    if(operation==="approvedSalons"){market.catalog=result;market.selected="";market.services={};market.publicPhotos={};}
    if(operation==="approvedServices"){market.selected=args[0];market.services[args[0]]=result;try{const photos=await auth.approvedMedia(args[0]);if(generation===liveGeneration&&user?.uid===uid)market.publicPhotos[args[0]]=photos;}catch(error){if(generation===liveGeneration&&user?.uid===uid)market.error=partnerError(error);}if(generation!==liveGeneration||user?.uid!==uid)return;}
    if(operation==="partnerStatus"){market.partner=result;market.imagesLoaded=false;market.images={};} if(operation==="partnerMedia"){market.images=result;market.imagesLoaded=true;} if(operation==="savePhotos")market.message="Photos saved privately for review.";
    if(operation==="applyPartner"){
      const partner=await auth.partnerStatus();
      if(generation!==liveGeneration||user?.uid!==uid)return;
      market.partner=partner;market.draft={};market.imagesLoaded=false;market.images={};
      market.message=result.created?"Salon application submitted for administrator review.":"An application already exists.";
    }else if(operation!=="savePhotos")market.message="";
  }catch(error){if(generation===liveGeneration&&user?.uid===uid){market.error=partnerError(error);market.message="";}}
  finally{if(generation===liveGeneration&&user?.uid===uid){market.busy=false;if(["real","live-partner"].includes(page))render();}}
}
function partnerPage(){
  const tabs='<div class="chips"><button class="chip '+(partnerTab==="inbox"?"selected":"")+'" data-action="partner-tab" data-id="inbox">Salon test desk</button><button class="chip '+(partnerTab==="registration"?"selected":"")+'" data-action="partner-tab" data-id="registration">New salon test</button></div>';
  let body="";
  if(partnerTab==="inbox")body='<p>Simulate the salon owner receiving, accepting, rejecting and completing a customer appointment. No real partner privileges are granted.</p>'+(state.bookings.length?state.bookings.map(b=>bookingCard(b,true)).join(""):empty("No booking requests","Create a customer demo booking first.",'<button class="primary" data-nav="explore">Explore salons</button>'));
  else body='<div class="panel"><h3>Register a fictional salon</h3><form id="salon-form" class="stack"><div class="field"><label for="salon-name">Fictional salon name</label><input id="salon-name" name="name" required minlength="2" maxlength="60"></div><div class="field"><label for="salon-city">Sample city</label><input id="salon-city" name="city" value="Hyderabad" required minlength="2" maxlength="40"></div><div class="field"><label for="salon-service">Sample service</label><input id="salon-service" name="service" required minlength="2" maxlength="60"></div><div class="field"><label for="salon-price">Sample price (PKR)</label><input id="salon-price" name="price" type="number" min="1" max="100000" required></div><button class="primary full">Submit test salon</button></form></div><h2>Simulated approval desk</h2>'+
  state.salons.map(s=>'<article class="panel"><div class="booking"><div><h3>'+safe(s.name)+' (Test)</h3><p>'+safe(s.city)+' · '+safe(s.services[0].title)+'</p></div>'+status(s.status)+'</div><div class="actions">'+(s.status==="PENDING"?'<button class="primary" data-action="salon-decision" data-id="'+safe(s.id)+'" data-next="APPROVED">Simulate approval</button><button class="danger" data-action="salon-decision" data-id="'+safe(s.id)+'" data-next="REJECTED">Reject</button>':s.status==="APPROVED"?'<button class="primary" data-action="open" data-id="'+safe(s.id)+'">Book demo salon</button>':'')+'</div></article>').join("");
  return '<h1>Salon test area</h1><button class="primary" data-nav="live-partner">Register a real salon</button>'+livePanel("owner")+demoNote+tabs+body;
}
function accountPage(){
  const install='<div class="install"><h3>Install on iPhone</h3><p>Open the hosted app in Safari, tap Share, then Add to Home Screen. Open as Web App if available.</p><p class="small">Your browser or password manager can remember sign-in credentials; GlamSpot does not save passwords in its practice data.</p></div>';
  if(!authReady)return '<section class="panel auth"><h1>Account</h1><p>Checking authentication availability…</p>'+install+'</section>';
  if(!auth)return '<section class="panel auth"><img class="auth-logo" src="./assets/icon-192.png" alt=""><h1>Welcome to GlamSpot</h1><div class="notice">Firebase web sign-in is not yet configured on this host. Practice the booking flow as a guest.</div>'+(authIssue?'<p>'+safe(authIssue)+'</p>':'')+'<button class="primary full" data-nav="explore">Continue as guest</button>'+install+'</section>';
  if(user?.emailVerified)return '<section class="panel auth"><h1>My account</h1><p>'+safe(user.email)+'</p><span class="status status-confirmed">Verified email</span><p>Practice records remain local to this device. No real salon role has been granted.</p><button class="primary full" data-nav="explore">Explore salons</button><button class="secondary full" data-action="signout" '+(authBusy?'disabled':'')+'>Sign out</button>'+install+'</section>';
  if(user)return '<section class="panel auth"><h1>Verify your email</h1><p>Complete verification for '+safe(user.email)+' before using your signed-in practice account.</p><div class="actions"><button class="primary full" data-action="verify-refresh" '+(authBusy?'disabled':'')+'>I have verified my email</button><button class="secondary full" data-action="resend" '+(authBusy?'disabled':'')+'>Resend verification email</button><button class="quiet full" data-action="signout" '+(authBusy?'disabled':'')+'>Sign out</button></div><p class="auth-status" role="status">'+safe(authMessage)+'</p>'+install+'</section>';
  const reset=authMode==="reset",register=authMode==="register";
  return '<section class="panel auth"><img class="auth-logo" src="./assets/icon-192.png" alt=""><h1>'+(reset?'Reset password':register?'Create account':'Welcome to GlamSpot')+'</h1><p>'+(reset?'Enter your account email.':register?'Create a verified email account.':'Sign in with your existing GlamSpot email.')+'</p><form id="auth-form"><div class="field"><label for="email">Email address</label><input id="email" type="email" name="email" autocomplete="email" required></div>'+
  (reset?'':'<div class="field"><label for="password">Password</label><div class="password-wrap"><input id="password" name="password" type="password" autocomplete="'+(register?'new-password':'current-password')+'" '+(register?'minlength="6"':'')+' required><button type="button" data-action="password">Show</button></div></div>')+
  '<button class="primary full" '+(authBusy?'disabled':'')+'>'+(reset?'Send reset link':register?'Create account':'Sign in')+'</button></form><p class="auth-status" role="status">'+safe(authMessage)+'</p><div class="auth-links">'+(authMode==="signin"?'<button class="quiet" data-action="auth-mode" data-id="register">Create account</button><button class="quiet" data-action="auth-mode" data-id="reset">Forgot password?</button>':'<button class="quiet" data-action="auth-mode" data-id="signin">Back to sign in</button>')+'</div><button class="secondary full" data-nav="explore">Continue as guest</button>'+install+'</section>';
}
function render(){
  document.querySelector("#account-link").textContent=user?.emailVerified?"My account":"Sign in";
  document.querySelectorAll(".bottom button").forEach(b=>{const active=b.dataset.nav===(page==="detail"?"explore":page);b.classList.toggle("active",active);if(active)b.setAttribute("aria-current","page");else b.removeAttribute("aria-current");});
  app.innerHTML=({explore,detail:detailPage,bookings:bookingsPage,saved:savedPage,partner:partnerPage,account:accountPage,real:realPage,"live-partner":livePartnerPage}[page]||explore)();
}
async function authAction(fn,success){if(!auth||authBusy)return;authBusy=true;authMessage="Working…";render();try{await fn();authMessage=success||"";}catch(e){authMessage=authError(e);}finally{authBusy=false;render();}}
function accountChanged(next){liveViews=emptyLive();market=freshMarket();liveGeneration++;user=next;const nextKey=next?.emailVerified?"glamspot_practice_uid_"+next.uid+"_v1":"glamspot_practice_guest_v1";if(nextKey!==key){key=nextKey;state=load(key);detail=null;if(page==="detail")page="explore";}render();}
function locate(){
  if(!navigator.geolocation){notify("Location unavailable. Select a city manually.");return;}
  notify("Checking approximate city…");
  navigator.geolocation.getCurrentPosition(({coords})=>{
    const centers=[["Hyderabad",25.3969,68.3772],["Karachi",24.8607,67.0011]];
    const rad=x=>x*Math.PI/180;
    const distance=(lat,lng)=>{const a=Math.sin(rad(coords.latitude-lat)/2)**2+Math.cos(rad(lat))*Math.cos(rad(coords.latitude))*Math.sin(rad(coords.longitude-lng)/2)**2;return 6371*2*Math.asin(Math.sqrt(Math.min(1,a)));};
    const nearest=centers.map(([name,lat,lng])=>({name,d:distance(lat,lng)})).sort((a,b)=>a.d-b.d)[0];
    if(nearest.d<=40){city=nearest.name;render();notify("Showing sample listings for "+city+". Coordinates are not saved.");}else notify("No nearby sample city. Please select a city manually.");
  },()=>notify("Location not available. Select a city manually."),{enableHighAccuracy:false,timeout:12000,maximumAge:300000});
}
document.addEventListener("click",event=>{
  const b=event.target.closest("button");if(!b||b.disabled)return;
  if(b.dataset.nav){go(b.dataset.nav);return;}
  const {action,id,next,rating}=b.dataset;
  switch(action){
    case "market-catalog":marketAction("approvedSalons");break;
    case "market-services":marketAction("approvedServices",id);break;
    case "market-partner":marketAction("partnerStatus");break;
    case "load-photos":marketAction("partnerMedia");break;
    case "save-photos":marketAction("savePhotos",{...market.images});break;
    case "remove-photo":if(photoSlots.includes(id)&&!market.busy&&!market.photoBusy){preservePartnerDraft();delete market.images[id];render();}break;
    case "live-refresh":refreshLive(id);break;
    case "open":openSalon(id);break;
    case "save":change(()=>toggleSaved(state,id));break;
    case "location":locate();break;
    case "date":detail.date=id;detail.slot="";detail.confirmed=false;render();break;
    case "slot":detail.slot=id;detail.confirmed=false;render();break;
    case "service":detail.service=id;detail.confirmed=false;render();break;
    case "again":detail.confirmed=false;detail.service="";detail.slot="";render();break;
    case "confirm":
      if(change(()=>requestBooking(state,{salonId:detail.id,serviceId:detail.service,date:detail.date,slot:detail.slot}),"Demo request submitted.")){detail.confirmed=true;detail.slot="";render();document.querySelector(".summary").scrollIntoView({behavior:"smooth",block:"nearest"});}
      break;
    case "decision":change(()=>decideBooking(state,id,next,page==="partner"?"salon":"customer"),"Practice booking updated.");break;
    case "rate":change(()=>rateBooking(state,id,Number(rating)),"Practice rating saved.");break;
    case "partner-tab":partnerTab=id;render();break;
    case "salon-decision":change(()=>decideSalon(state,id,next==="APPROVED"),"Practice salon updated.");break;
    case "auth-mode":authMode=id;authMessage="";render();break;
    case "password":{const input=document.querySelector("#password");input.type=input.type==="password"?"text":"password";b.textContent=input.type==="password"?"Show":"Hide";break;}
    case "signout":authAction(()=>auth.signOut(),"Signed out.");break;
    case "verify-refresh":authAction(()=>auth.refresh(),"Verification status refreshed.");break;
    case "resend":authAction(()=>auth.resend(),"Verification email requested. Check your inbox and spam folder.");break;
  }
});
document.addEventListener("input",e=>{if(e.target.id==="search"){query=e.target.value;document.querySelector("#results").innerHTML=searchResults();document.querySelector("#count").textContent=visibleResults().length+" demo listings";}});
document.addEventListener("change",e=>{if(e.target.dataset?.photo){selectPhoto(e.target);return;}if(e.target.id==="city"){city=e.target.value;render();}});
document.addEventListener("submit",e=>{
  if(e.target.id==="partner-application"){e.preventDefault();marketAction("applyPartner",{...Object.fromEntries(new FormData(e.target)),photos:{...market.images}});}
  if(e.target.id==="salon-form"){e.preventDefault();const v=Object.fromEntries(new FormData(e.target));change(()=>submitSalon(state,v),"Practice salon submitted for approval.");}
  if(e.target.id==="auth-form"){e.preventDefault();const data=new FormData(e.target),email=String(data.get("email")).trim(),password=String(data.get("password")||"");
    if(authMode==="reset")authAction(()=>auth.reset(email),"If the account exists, password reset instructions have been requested.");
    else if(authMode==="register")authAction(()=>auth.register(email,password),"Verification email requested.");
    else authAction(()=>auth.signIn(email,password),"Signed in. Verify your email if needed.");}
});
window.addEventListener("storage",e=>{if(e.key===key){state=load(key);render();}});
render();
initializeAuth(accountChanged).then(result=>{auth=result;authReady=true;render();}).catch(e=>{authIssue="Authentication setup could not load. Please check the Firebase Web configuration and internet connection.";authReady=true;render();});
if("serviceWorker" in navigator&&location.protocol!=="file:")navigator.serviceWorker.register("./sw.js").catch(()=>{});
