export const slots = ["10:00 AM","11:00 AM","12:00 PM","02:00 PM","03:00 PM","04:00 PM","05:00 PM"];
const catalog = [
  ["rose","Rose & Pearl Studio","Hyderabad","Latifabad","Hair Styling","salon",2200,["Haircut & blow dry","Hair styling","Hair color consultation"]],
  ["glow","Glow Petal Beauty","Hyderabad","Qasimabad","Facials & Skincare","spa",1800,["Classic facial","Hydrating facial","Skin care consultation"]],
  ["bridal","Ivory Bloom Bridal","Hyderabad","Auto Bhan","Bridal & Makeup","bridal",6500,["Party makeup","Bridal consultation","Mehndi makeup"]],
  ["nail","Pink Lotus Nails","Hyderabad","City Centre","Nail Care","nails",1200,["Manicure","Pedicure","Nail art"]],
  ["velvet","Velvet Leaf Studio","Karachi","Clifton","Hair Styling","salon",3000,["Haircut & blow dry","Hair styling","Hair color consultation"]],
  ["spa","Misty Garden Spa","Karachi","DHA","Massage & Spa","spa",3500,["Relaxation massage","Foot spa","Aromatherapy"]]
];
export const demoSalons = catalog.map(([id,name,city,area,category,photo,price,services]) => ({
  id:"sample_"+id,name,city,area,category,photo,price,
  services: services.map((title,i)=>({id:"sample_"+id+"_service_"+i,title,price:Math.round(price*(.75+i*.25)),duration:30+i*15}))
}));
export const newState = ()=>({bookings:[],salons:[],saved:[]});
export const activeStates = ["REQUESTED","CONFIRMED","COMPLETED"];
export const money = value => "PKR "+Number(value).toLocaleString("en-PK");
export function dateISO(date=new Date()){
  const pad=n=>String(n).padStart(2,"0"); return date.getFullYear()+"-"+pad(date.getMonth()+1)+"-"+pad(date.getDate());
}
export function dateChoices(now=new Date()){
  return Array.from({length:10},(_,i)=>{const d=new Date(now);d.setDate(d.getDate()+i);return {id:dateISO(d),label:i===0?"Today":i===1?"Tomorrow":d.toLocaleDateString("en-PK",{weekday:"short",day:"numeric",month:"short"})}});
}
export function visibleSalons(state){
  return [...demoSalons,...state.salons.filter(s=>s.status==="APPROVED")];
}
export function isSlotAvailable(state,salonId,date,slot){
  return slots.includes(slot)&&visibleSalons(state).some(s=>s.id===salonId)&&!state.bookings.some(b=>b.salonId===salonId&&b.date===date&&b.slot===slot&&activeStates.includes(b.status));
}
export function requestBooking(state,{salonId,serviceId,date,slot},now=new Date()){
  const salon=visibleSalons(state).find(s=>s.id===salonId),service=salon?.services.find(s=>s.id===serviceId);
  if(!salon||!service)throw Error("Choose a salon and service.");
  if(!dateChoices(now).some(d=>d.id===date))throw Error("Choose an available date.");
  if(!isSlotAvailable(state,salonId,date,slot))throw Error("That sample slot is already reserved. Choose another.");
  if(state.bookings.length>=100)throw Error("Practice booking limit reached.");
  const booking={id:crypto.randomUUID(),salonId,salonName:salon.name,serviceId,service:service.title,price:service.price,date,slot,status:"REQUESTED",rating:0};
  return {...state,bookings:[booking,...state.bookings]};
}
export function decideBooking(state,id,next,role){
  const booking=state.bookings.find(b=>b.id===id);
  if(!booking)throw Error("Practice booking not found.");
  const allowed=role==="salon"?(booking.status==="REQUESTED"?["CONFIRMED","REJECTED"]:booking.status==="CONFIRMED"?["COMPLETED"]:[]):role==="customer"&&["REQUESTED","CONFIRMED"].includes(booking.status)?["CANCELLED"]:[];
  if(!allowed.includes(next))throw Error("This booking cannot change to that status.");
  return {...state,bookings:state.bookings.map(b=>b.id===id?{...b,status:next}:b)};
}
export function rateBooking(state,id,rating){
  const b=state.bookings.find(x=>x.id===id);
  if(!b||b.status!=="COMPLETED"||b.rating||!Number.isInteger(rating)||rating<1||rating>5)throw Error("Only completed, unrated practice appointments can be rated.");
  return {...state,bookings:state.bookings.map(x=>x.id===id?{...x,rating}:x)};
}
export function submitSalon(state,{name,city,service,price}){
  name=name.trim();city=city.trim();service=service.trim();price=Number(price);
  if(name.length<2||name.length>60||city.length<2||city.length>40||service.length<2||service.length>60||!Number.isInteger(price)||price<1||price>100000)throw Error("Enter valid fictional salon details and a price between PKR 1 and 100,000.");
  if(state.salons.length>=20)throw Error("Practice salon limit reached.");
  const id="test_"+crypto.randomUUID();
  return {...state,salons:[{id,name,city,area:"Sample area",category:"Demo service",photo:"salon",price,status:"PENDING",services:[{id:id+"_service",title:service,price,duration:60}]},...state.salons]};
}
export function decideSalon(state,id,approved){
  if(!state.salons.some(s=>s.id===id&&s.status==="PENDING"))throw Error("Only pending practice salons can be reviewed.");
  return {...state,salons:state.salons.map(s=>s.id===id?{...s,status:approved?"APPROVED":"REJECTED"}:s)};
}
export function toggleSaved(state,id){
  return {...state,saved:state.saved.includes(id)?state.saved.filter(x=>x!==id):[...state.saved,id]};
}
