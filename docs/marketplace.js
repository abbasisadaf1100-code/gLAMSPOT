// Real salon applications and curated listings. No client grants owner roles.
const clean=(v)=>String(v??"").trim();
export function applicationInput(input){
  const result={displayName:clean(input.displayName),phoneNumber:clean(input.phoneNumber),
    salonName:clean(input.salonName),city:clean(input.city),serviceName:clean(input.serviceName),price:Number(input.price)};
  if(result.displayName.length<2||result.displayName.length>100||!/^\+[1-9]\d{7,14}$/.test(result.phoneNumber))throw Error("Enter your name and international contact number, for example +923001234567.");
  if(result.salonName.length<2||result.salonName.length>100||result.city.length<2||result.city.length>60||result.serviceName.length<2||result.serviceName.length>100||!Number.isInteger(result.price)||result.price<1||result.price>100000)throw Error("Enter a valid salon, city, service and PKR price.");
  return result;
}
function verified(user){
  if(!user?.uid||!user.emailVerified)throw Error("Sign in with a verified email first.");
}
export async function getPartnerStatus(api,db,user){
  verified(user);
  const [profile,application]=await Promise.all([
    api.getDocFromServer(api.doc(db,"users",user.uid)),
    api.getDocFromServer(api.doc(db,"ownerApplications",user.uid))
  ]);
  const p=profile.exists()?profile.data():null,a=application.exists()?application.data():null;
  return {profile:p?{displayName:p.displayName,phoneNumber:p.phoneNumber}:null,
    approved:p?.role==="OWNER"&&p?.ownerStatus==="APPROVED",
    application:a?{status:a.status,salonName:a.salonName||""}:null};
}
export async function submitPartnerApplication(api,db,user,input){
  verified(user);
  const data=applicationInput(input),profileRef=api.doc(db,"users",user.uid),applicationRef=api.doc(db,"ownerApplications",user.uid);
  return api.runTransaction(db,async tx=>{
    const profile=await tx.get(profileRef),existing=await tx.get(applicationRef);
    if(existing.exists())return {created:false};
    const p=profile.exists()?profile.data():null;
    if(p?.role==="OWNER"&&p?.ownerStatus==="APPROVED")throw Error("This account is already approved as a salon owner.");
    const identity=p?{displayName:p.displayName,phoneNumber:p.phoneNumber}:{displayName:data.displayName,phoneNumber:data.phoneNumber};
    const createdAt=Date.now();
    if(!p)tx.set(profileRef,{...identity,role:"CUSTOMER",ownerStatus:"NONE",createdAt});
    tx.set(applicationRef,{userId:user.uid,...identity,salonName:data.salonName,city:data.city,serviceName:data.serviceName,price:data.price,status:"PENDING",createdAt});
    return {created:true};
  });
}
export async function getApprovedSalons(api,db,user){
  verified(user);
  const q=api.query(api.collection(db,"parlors"),api.where("status","==","APPROVED"),api.where("visibility","==","PUBLIC"),api.limit(30));
  const result=await api.getDocsFromServer(q);
  return result.docs.map(d=>{const s=d.data();return {id:d.id,name:clean(s.name),city:clean(s.city),address:clean(s.address),category:clean(s.category),phone:clean(s.phone)};});
}
export async function getApprovedServices(api,db,user,parlorId){
  verified(user);
  if(typeof parlorId!=="string"||!parlorId||parlorId.includes("/"))throw Error("Choose a valid salon.");
  const q=api.query(api.collection(db,"services"),api.where("parlorId","==",parlorId),api.where("isActive","==",true),api.where("visibility","==","PUBLIC"),api.limit(30));
  const result=await api.getDocsFromServer(q);
  return result.docs.map(d=>{const s=d.data();return {id:d.id,title:clean(s.title),price:s.price,duration:s.durationMinutes};}).filter(s=>s.title&&Number.isFinite(s.price)&&s.price>=0);
}
export function partnerError(error){
  if(error?.code==="permission-denied")return "Firebase has not enabled this live feature for your account yet.";
  if(error?.code==="unavailable")return "Connection unavailable. Please try again.";
  if(!error?.code&&error instanceof Error)return error.message;
  return "The request could not be completed. Please try again.";
}
