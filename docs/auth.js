import {firebaseConfig} from "./config.js";
import {loadAppointments} from "./live.js";
import {getPartnerStatus,submitPartnerApplication,getApprovedSalons,getApprovedServices,getPartnerMedia,savePartnerMedia,getApprovedMedia} from "./marketplace.js";
const sdk="https://www.gstatic.com/firebasejs/13.5.1/";
const expectedProject="glamspot-b6857";
export async function initializeAuth(onChange){
  let config=firebaseConfig;
  if(!config&&["glamspot-b6857.web.app","glamspot-b6857.firebaseapp.com"].includes(location.hostname)){
    const res=await fetch("/__/firebase/init.json",{cache:"no-store"});
    if(res.ok)config=await res.json();
  }
  if(!config)return null;
  if(config.projectId!==expectedProject||!config.apiKey||!config.appId)throw Error("The Firebase Web app configuration is missing or belongs to a different project.");
  const [{initializeApp},api]=await Promise.all([import(sdk+"firebase-app.js"),import(sdk+"firebase-auth.js")]);
  const auth=api.getAuth(initializeApp(config));
  api.onAuthStateChanged(auth,onChange);
  async function market(operation,...args){
    const user=auth.currentUser;
    if(!user?.emailVerified)throw Error("A verified account is required.");
    const firestore=await import(sdk+"firebase-firestore.js");
    return operation(firestore,firestore.getFirestore(auth.app),user,...args);
  }
  return {
    partnerStatus:()=>market(getPartnerStatus),
    applyPartner:(data)=>market(submitPartnerApplication,data),
    approvedSalons:()=>market(getApprovedSalons),
    approvedServices:(id)=>market(getApprovedServices,id),
    partnerMedia:()=>market(getPartnerMedia),
    savePhotos:(photos)=>market(savePartnerMedia,photos),
    approvedMedia:(id)=>market(getApprovedMedia,id),
    async loadAppointments(role){
      const user=auth.currentUser;
      if(!user?.emailVerified)throw Error("A verified account is required.");
      const firestore=await import(sdk+"firebase-firestore.js");
      return loadAppointments(firestore,firestore.getFirestore(auth.app),user,role);
    },
    async signIn(email,password){return api.signInWithEmailAndPassword(auth,email,password);},
    async register(email,password){
      const {user}=await api.createUserWithEmailAndPassword(auth,email,password);
      await api.sendEmailVerification(user);return user;
    },
    async reset(email){await api.sendPasswordResetEmail(auth,email);},
    async resend(){if(auth.currentUser&&!auth.currentUser.emailVerified)await api.sendEmailVerification(auth.currentUser);},
    async refresh(){const user=auth.currentUser;if(user){await api.reload(user);await api.getIdToken(user,true);}onChange(user);},
    async signOut(){await api.signOut(auth);}
  };
}
export function authError(error){
  const code=error?.code||"";
  const messages={
    "auth/invalid-credential":"Email or password is incorrect.",
    "auth/invalid-email":"Enter a valid email address.",
    "auth/weak-password":"Use at least six characters, including letters and numbers.",
    "auth/email-already-in-use":"This email may already have an account. Try signing in or resetting the password.",
    "auth/too-many-requests":"Too many attempts. Please try again later.",
    "auth/network-request-failed":"Could not connect. Check your internet and try again.",
    "auth/operation-not-allowed":"Email/password sign-in is not enabled for this Firebase project."
  };
  return messages[code]||"Authentication could not finish. Please check your network and try again.";
}
