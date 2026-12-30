// Optional compressed image attachments. One document per slot, no Storage billing.
export const photoSlots=Object.freeze(["logo","photo1","photo2","photo3"]);
export const maxImageChars=150000;
export function isImage(value){
  return typeof value==="string"&&value.length>=28&&value.length<=maxImageChars&&/^data:image\/jpeg;base64,\/9j\/[A-Za-z0-9+/]+={0,2}$/.test(value);
}
export function validatedPhotos(photos={}){
  if(!photos||typeof photos!=="object"||Array.isArray(photos))throw Error("Invalid photo list.");
  const result={};
  for(const [slot,image] of Object.entries(photos)){
    if(!photoSlots.includes(slot)||!isImage(image))throw Error("Choose up to four compressed JPEG images.");
    result[slot]=image;
  }
  return result;
}
export async function compressPhoto(file,slot){
  if(!photoSlots.includes(slot)||!file||!["image/jpeg","image/png","image/webp"].includes(file.type)||file.size>8*1024*1024)throw Error("Choose a JPG, PNG or WebP image under 8 MB.");
  const url=URL.createObjectURL(file);
  try{
    const image=new Image();
    await new Promise((resolve,reject)=>{image.onload=resolve;image.onerror=()=>reject(Error("This picture could not be opened."));image.src=url;});
    if(!image.naturalWidth||!image.naturalHeight||image.naturalWidth*image.naturalHeight>40000000)throw Error("Choose a smaller picture.");
    const max=slot==="logo"?512:900;
    const canvas=document.createElement("canvas"),context=canvas.getContext("2d");
    if(!context)throw Error("Image editing is not available in this browser.");
    for(let size=max;size>=240;size=Math.floor(size*.8)){
      const scale=Math.min(1,size/Math.max(image.naturalWidth,image.naturalHeight));
      canvas.width=Math.max(1,Math.round(image.naturalWidth*scale));canvas.height=Math.max(1,Math.round(image.naturalHeight*scale));
      context.fillStyle="#fff";context.fillRect(0,0,canvas.width,canvas.height);context.drawImage(image,0,0,canvas.width,canvas.height);
      for(const quality of [.8,.65,.5,.35]){
        const result=canvas.toDataURL("image/jpeg",quality);
        if(isImage(result))return result;
      }
    }
    throw Error("Picture is too large after compression. Choose another picture.");
  }finally{URL.revokeObjectURL(url);}
}
export const photoDocId=(uid,slot)=>uid+"_"+slot;
export function imageRows(docs){
  const result={};
  for(const d of docs){const a=d.data();if(photoSlots.includes(a.slot)&&isImage(a.dataUrl))result[a.slot]=a.dataUrl;}
  return result;
}
