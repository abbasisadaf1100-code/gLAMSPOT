// Read-only bridge to Android's Firestore appointments. Demo records stay local.
export function appointmentRows(documents,uid,role){
  const field=role==="owner"?"ownerUid":"customerUid";
  return documents.filter(d=>d.data()?.[field]===uid).map(d=>{
    const a=d.data();
    return {id:d.id,salonName:String(a.parlorName||"Salon"),service:String(a.serviceName||"Service"),
      date:String(a.date||""),slot:String(a.timeSlot||""),price:typeof a.servicePrice==="number"&&Number.isFinite(a.servicePrice)&&a.servicePrice>=0?a.servicePrice:null,
      status:String(a.status||""),createdAt:typeof a.createdAt==="number"?a.createdAt:0};
  }).sort((a,b)=>b.createdAt-a.createdAt);
}

export async function loadAppointments(api,db,user,role){
  if(!user?.uid||!user.emailVerified)throw Error("Sign in with a verified email first.");
  if(!["customer","owner"].includes(role))throw Error("Unknown appointment view.");
  const field=role==="owner"?"ownerUid":"customerUid";
  const q=api.query(api.collection(db,"appointments"),api.where(field,"==",user.uid),api.limit(50));
  const result=await api.getDocsFromServer(q);
  return appointmentRows(result.docs,user.uid,role);
}

export function liveError(error){
  if(error?.code==="permission-denied")return "Firebase does not currently allow this account to read live bookings. Demo bookings still work.";
  if(error?.code==="unavailable"||error?.code==="deadline-exceeded")return "Live bookings are temporarily unavailable. Check your connection and refresh.";
  return "Live bookings could not be loaded. Please try again.";
}
