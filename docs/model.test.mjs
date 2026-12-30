import test from "node:test";
import assert from "node:assert/strict";
import {newState,visibleSalons,dateChoices,slots,isSlotAvailable,requestBooking,decideBooking,rateBooking,submitSalon,decideSalon,toggleSaved} from "./model.js";
const now=new Date(2026,11,30), date=dateChoices(now)[1].id;
const salon=visibleSalons(newState())[0],service=salon.services[0],slot=slots[0];
const requested=()=>requestBooking(newState(),{salonId:salon.id,serviceId:service.id,date,slot},now);
test("complete customer and simulated salon booking cycle",()=>{
  const initial=requested(),id=initial.bookings[0].id;
  assert.equal(initial.bookings[0].status,"REQUESTED");
  assert.equal(isSlotAvailable(initial,salon.id,date,slot),false);
  assert.throws(()=>requestBooking(initial,{salonId:salon.id,serviceId:service.id,date,slot},now));
  assert.throws(()=>decideBooking(initial,id,"CONFIRMED","customer"));
  let s=decideBooking(initial,id,"CONFIRMED","salon");
  s=decideBooking(s,id,"COMPLETED","salon");
  s=rateBooking(s,id,5);
  assert.equal(s.bookings[0].rating,5);
  assert.throws(()=>rateBooking(s,id,4));
});
test("cancelled and rejected reservations release the slot",()=>{
  const initial=requested(),id=initial.bookings[0].id;
  assert.equal(isSlotAvailable(decideBooking(initial,id,"REJECTED","salon"),salon.id,date,slot),true);
  assert.equal(isSlotAvailable(decideBooking(initial,id,"CANCELLED","customer"),salon.id,date,slot),true);
});
test("salon approval gates practice discovery and uses the same booking model",()=>{
  let s=submitSalon(newState(),{name:"Sample beauty",city:"Hyderabad",service:"Haircut",price:900});
  const demo=s.salons[0];
  assert.equal(visibleSalons(s).length,6);
  assert.throws(()=>requestBooking(s,{salonId:demo.id,serviceId:demo.services[0].id,date,slot},now));
  s=decideSalon(s,demo.id,true);assert.equal(visibleSalons(s).length,7);
  s=requestBooking(s,{salonId:demo.id,serviceId:demo.services[0].id,date,slot},now);
  assert.equal(s.bookings[0].price,900);
});
test("invalid dates, service IDs and prices are rejected",()=>{
  assert.throws(()=>requestBooking(newState(),{salonId:salon.id,serviceId:"fake",date,slot},now));
  assert.throws(()=>requestBooking(newState(),{salonId:salon.id,serviceId:service.id,date:"1900-01-01",slot},now));
  assert.throws(()=>submitSalon(newState(),{name:"Sample",city:"Hyderabad",service:"Haircut",price:-1}));
});
test("favorite toggling is reversible",()=>{
  const s=toggleSaved(newState(),salon.id);
  assert.deepEqual(s.saved,[salon.id]);
  assert.deepEqual(toggleSaved(s,salon.id).saved,[]);
});
