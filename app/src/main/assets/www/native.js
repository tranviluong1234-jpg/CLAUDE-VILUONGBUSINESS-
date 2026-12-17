/* native.js - noi giao dien voi Android Native (ViLuongBridge). Chi chay khi co cau noi. */
function askFree(t){
  const B=window.ViLuongBridge;
  if(!B||!SET.key){return say('Chưa cấu hình API Key AI. Vào Cài đặt, mục Trợ lý để nhập. Các lệnh tạo đơn, tìm sản phẩm, mở YouTube, bản đồ vẫn dùng được.')}
  window.AIH=window.AIH||[];AIH.push({role:'user',content:t});if(AIH.length>12)AIH.shift();
  B.askAI('a'+Date.now(),SET.key,'claude-sonnet-5-5','Bạn là trợ lý giọng nói tiếng Việt của cửa hàng máy móc Vĩ Lương. Trả lời ngắn gọn, tự nhiên, không dùng markdown.',JSON.stringify(AIH));
}
(function(){
const B=window.ViLuongBridge;if(!B)return;
const J=s=>{try{return JSON.parse(s)}catch(e){return null}};

/* 1. Bo du lieu mau cua ban demo: ung dung that chi dung du lieu cua nguoi dung */
ORDERS.length=0;CUS.length=0;MACH.length=0;HIST.length=0;pend.length=0;NOTI.length=0;ACC={bank:'',no:'',name:''};
E('sim')&&E('sim').remove();
{const sm=$('#t-su [data-s]');if(sm){const p=sm.parentNode,l=p.previousElementSibling;if(l&&l.tagName=='LABEL')l.remove();p.remove()}}
{const wf=E('wf');if(wf)wf.closest('.row').remove()}
['music','movie'].forEach(k=>{E('w-'+k).innerHTML='<button class="xx" data-wx="'+k+'" aria-label="Đóng">✕</button><div class="mut">Nói “mở bài …” hoặc “mở phim …” để mở YouTube.</div>'});

/* 2. Chuc nang chua ho tro trong ban nay: vo hieu hoa, ghi chu ro rang */
['s_pkt','s_shk','s_gc','s_ting','sy','gin','bd','rd2','s_ev','wx','wxt'].forEach(id=>{const e=E(id);if(!e)return;e.disabled=true;(e.closest('.row')||e.parentNode).style.opacity='.5'});
$$('[data-rp]').forEach(c=>{c.disabled=true});
E('lb').insertAdjacentHTML('afterend','<div class="mut" style="color:var(--bad)">Đăng nhập Google và Google Drive chưa hỗ trợ trong bản này (cần cấu hình OAuth). Dùng “Sao lưu ra máy”.</div>');E('gs').textContent='Chưa hỗ trợ';
E('wxt').insertAdjacentHTML('afterend','<div class="mut">Chưa có nguồn dữ liệu thời tiết.</div>');
E('s_nm').insertAdjacentHTML('afterend','<div class="mut">Gọi trợ lý bằng nút nổi hoặc chạm quả cầu. Nghe từ khóa đánh thức khi ở nền chưa hỗ trợ.</div>');

/* 3. Tieng noi: Native TTS va Native SpeechRecognizer */
speak=function(t,vo){try{const p=VP[vo||SET.voice]||[1,1];B.ttsConfig(SET.vol/100,Math.min(2,SET.rate*p[1]),Math.min(2,p[0]));B.speak(String(t),true)}catch(e){lg('LỖI','TTS: '+e.message)}};
let LISTENING=false,FOLLOW=0,eqT=null;
function eqOn(){E('orb').classList.add('on');E('eq').classList.add('on');if(!eqT)eqT=setInterval(()=>$$('#eq s').forEach(s=>s.style.height=(6+Math.random()*28)+'px'),140)}
function eqOff(){E('orb').classList.remove('on');E('eq').classList.remove('on');clearInterval(eqT);eqT=null}
listen=function(){if(LISTENING){B.stopListening();LISTENING=false;eqOff();return}B.stopSpeak();LISTENING=true;eqOn();$('#stat').textContent='Đang nghe lệnh…';B.startListening('vi-VN')};

/* 4. Thong bao Android -> lich su, bong bong tro ly, doc to */
function syncCfg(){try{const p=VP[SET.voice]||[1,1],rate=Math.min(2,SET.rate*p[1]),pitch=Math.min(2,p[0]);
 B.readConfig(JSON.stringify({on:E('rd').checked&&SET.on,apps:[...selPk],hours:[...hrs],dndOn:E('dnd').checked,dndFrom:tm(E('d1').value),dndTo:tm(E('d2').value),dndAllow:E('dndr').checked,vol:SET.vol/100,rate,pitch}));B.ttsConfig(SET.vol/100,rate,pitch)}catch(e){lg('LỖI','Đồng bộ cấu hình: '+e)}}
function pullN(){const a=J(B.pullNotifs())||[];if(!a.length)return;const now=Date.now();
 a.forEach((r,i)=>{const last=i==a.length-1,ph=/^[+\d][\d\s.-]{7,}$/.test(r.title||'')?r.title.replace(/[\s.-]/g,''):'',pa=PA.on;if(!(last&&now-r.t<600000))PA.on=false;
  const it=ingest({src:r.app,who:r.title||r.app,ph,txt:r.text});PA.on=pa;if(!it)return;it.t=new Date(r.t);
  if(!it.cat&&!r.read&&canRead())B.speak(cleanTts(r.app+'. '+(r.title?r.title+'. ':'')+r.text),false)});renderHist()}
var REAL=[],selPk=new Set();
renderApps=function(){if(!scanned){E('apps').innerHTML='<div class="mut">Bấm “Quét ứng dụng trên máy” để lấy danh sách.</div>';E('hid').hidden=true;return}
 const row=a=>`<div class="row app"><span class="tile">📱</span><div><b>${esc(a.label)}</b><div class="mut">${a.sys?'Ứng dụng hệ thống':'Ứng dụng cài đặt'}</div></div>${selPk.has(a.pkg)?`<button class="b" data-test="${esc(a.label)}" style="flex:0 0 auto">🔊 Nghe thử</button>`:''}<label class="sw"><input type="checkbox" data-pk="${esc(a.pkg)}" ${selPk.has(a.pkg)?'checked':''}><span></span></label></div>`;
 const on=REAL.filter(a=>selPk.has(a.pkg)),off=REAL.filter(a=>!selPk.has(a.pkg));E('apps').innerHTML=on.length?on.map(row).join(''):'<div class="mut">Chưa chọn ứng dụng nào. Mở mục ẩn bên dưới để chọn.</div>';E('appsh').innerHTML=off.map(row).join('');E('hn').textContent=off.length;E('hid').hidden=false};
function scanApps(){REAL=(J(B.appsJson())||[]).sort((a,b)=>a.label.localeCompare(b.label,'vi'));scanned=true;E('scanst').textContent='Tìm thấy '+REAL.length+' ứng dụng';renderApps()}
E('scan').onclick=()=>{E('scanst').textContent='Đang quét…';setTimeout(()=>{scanApps();syncCfg()},30)};
E('t-tb').addEventListener('change',e=>{const p=e.target.dataset.pk;if(p){e.target.checked?selPk.add(p):selPk.delete(p);renderApps()}syncCfg()});
E('hrs').addEventListener('click',()=>setTimeout(syncCfg,0));
E('t-cai').addEventListener('input',()=>syncCfg());
E('t-cai').addEventListener('click',()=>setTimeout(syncCfg,60));

/* 5. Quyen that, cai dat he thong */
function rPerm(){const s=J(B.getStatusJson())||{};const L=[['Micro',s.mic,'mic'],['Thông báo',s.postNotif,'mic'],['Truy cập thông báo (đọc thông báo)',s.notifAccess,'notif'],['Hiện trên ứng dụng khác',s.overlay,'overlay'],['Bỏ qua tối ưu pin',s.battery,'battery'],['Tự khởi chạy (chỉnh trong cài đặt máy)',null,'app'],['Nhận dạng giọng nói của máy',s.recognition,null]];
 E('perml').innerHTML=L.map(x=>`<div class="row app"><span>${x[1]===null?'➖':x[1]?'✅':'⬜'} ${x[0]}</span>${x[2]&&!x[1]?`<button class="b" data-perm="${x[2]}">${x[1]===null?'Mở':'Cấp'}</button>`:''}</div>`).join('')}
{const pa=E('pall');pa.id='pall2';pa.textContent='Cấp quyền còn thiếu'}
const rs0=rSet;rSet=function(){rs0();rPerm();E('ttsl').innerHTML='<div class="mut">Giọng đọc do Android quản lý. Cài thêm gói giọng tiếng Việt trong cài đặt của máy.</div><button class="b pri" id="ttsopen" style="width:100%;margin-top:6px">Mở cài đặt TTS của máy</button>'};
Object.keys(VP).forEach(v=>HAVE.add(v));
E('t-cai').addEventListener('click',e=>{const t=e.target,k=t.dataset.perm;if(k){k=='mic'?B.requestMic():B.openSetting(k)}
 if(t.id=='ttsopen')B.openSetting('tts');if(t.id=='s_def'){B.openSetting('assist')}
 if(t.id=='pall2'){const s=J(B.getStatusJson())||{};if(!s.mic||!s.postNotif)B.requestMic();else if(!s.notifAccess)B.openSetting('notif');else if(!s.overlay)B.openSetting('overlay');else if(!s.battery)B.openSetting('battery');else toast('Đã cấp đủ quyền chính')}});
E('t-cai').addEventListener('change',e=>{if(e.target.id=='bgo')e.target.checked?B.startBubble():B.stopBubble()});

/* 6. Goi dien, Zalo, ban do, YouTube, danh ba, chia se, in */
document.addEventListener('click',e=>{const t=e.target.closest('[data-act="call"]');if(!t)return;e.stopPropagation();const p=decodeURIComponent(t.dataset.p||'');if(!p)toast('Khách chưa có số điện thoại');else B.dial(p)},true);
E('o_ct').onclick=()=>B.pickContact();
if(!navigator.share)navigator.share=t=>{B.shareText(t.text);return Promise.resolve()};
try{Object.defineProperty(navigator,'clipboard',{value:{writeText:t=>{B.copyText(t);return Promise.resolve()}},configurable:true})}catch(e){}
media=function(kind,title){go('web');webMode(kind);E('w-'+kind).innerHTML='<button class="xx" data-wx="'+kind+'" aria-label="Đóng">✕</button><h3>'+esc(title)+'</h3><div class="mut">Mở YouTube trên máy để '+(kind=='music'?'nghe nhạc':'xem phim')+'.</div><button class="b pri" data-yt="'+esc(title)+'" style="width:100%;margin-top:8px">Mở lại trên YouTube</button>';B.openUrl('https://www.youtube.com/results?search_query='+encodeURIComponent(title));say('Đang mở YouTube để tìm '+title+'.')};
stopMedia=function(){};
E('t-web').addEventListener('click',e=>{const y=e.target.dataset.yt;if(y)B.openUrl('https://www.youtube.com/results?search_query='+encodeURIComponent(y))});
showLotto=function(st,d,sp){go('web');webMode('lotto');E('lrg').innerHTML=Object.keys(STN).map(r=>`<button class="chip ${r==st?'on':''}" data-r="${r}">${r}</button>`).join('');
 if(!st){E('lres').innerHTML='<div class="mut">Chọn một đài để xem.</div>';return}const ds=d.toLocaleDateString('vi-VN'),m='Bản này chưa kết nối nguồn dữ liệu kết quả xổ số '+st+' nên chưa đọc được. Bạn mở trang kết quả để xem.';
 E('lres').innerHTML='<div class="mut">'+m+'</div><a class="b pri" target="_blank" href="https://www.google.com/search?q='+encodeURIComponent('kết quả xổ số '+st+' ngày '+ds)+'" style="display:block;text-align:center;text-decoration:none;margin-top:8px">Mở trang kết quả</a>';if(sp)say(m)};
startPrint=function(){const sh=E('modal').querySelector('.sheet');if(!sh)return;B.printHtml('<!doctype html><html><head><meta charset="utf-8"><style>'+document.querySelector('style').textContent+'body{background:#fff;overflow:visible}</style></head><body>'+sh.outerHTML+'</body></html>')};
E('modal').addEventListener('click',e=>{const a=e.target.dataset&&e.target.dataset.a;if(a=='PDF'){e.stopPropagation();startPrint()}else if(a=='JPG'){e.stopPropagation();toast('Chưa hỗ trợ lưu JPG. Dùng In rồi chọn Lưu thành PDF.')}},true);

/* 7. Luu tru: file trong may (nguyen tu), nen anh, sao luu va khoi phuc */
const SKEYS=['on','lock','say','pocket','ting','shake','gc','log','name','vol','rate','tts','voice','bgo','key','swap'];
const UIIDS=['rd','dnd','d1','d2','dndr','s_sn','s_sp','s_sa','s_ow','s_db','s_bk','s_bn','s_bt','o_se','wk','s_nm'];
function snap(full){return{v:2,t:Date.now(),orders:ORDERS.map(o=>({...o,img:full?o.img:(o.img?'1':'')})),customers:CUS,
 machines:MACH.map(m=>({...m,media:m.media.map(x=>({v:x.v,u:full&&!x.v&&String(x.u).startsWith('data:')?x.u:''}))})),hist:HIST.map(h=>({...h,t:h.t.toISOString()})),acc:ACC,
 set:Object.fromEntries(SKEYS.map(k=>[k,SET[k]])),hrs:[...hrs],selPk:[...selPk],ui:Object.fromEntries(UIIDS.map(i=>[i,E(i).type=='checkbox'?E(i).checked:E(i).value])),keep:KEEP,geo:STORE_GEO,pa:PA}}
async function toData(u){try{const b=await (await fetch(u)).blob(),bm=await createImageBitmap(b),s=Math.min(1,720/Math.max(bm.width,bm.height)),c=document.createElement('canvas');c.width=Math.round(bm.width*s);c.height=Math.round(bm.height*s);c.getContext('2d').drawImage(bm,0,0,c.width,c.height);return c.toDataURL('image/jpeg',0.72)}catch(e){lg('LỖI','Nén ảnh: '+e);return u}}
async function pack(){for(const o of ORDERS)if(o.img&&o.img.startsWith('blob:'))o.img=await toData(o.img);for(const m of MACH)for(const x of m.media)if(!x.v&&String(x.u).startsWith('blob:'))x.u=await toData(x.u)}
let lastSig='',saving=false;
async function saveNow(force){if(saving)return;const sig=JSON.stringify(snap(false));if(!force&&sig==lastSig)return;saving=true;try{await pack();B.saveState(JSON.stringify(snap(true)));lastSig=sig}catch(e){lg('LỖI','Lưu dữ liệu: '+e)}saving=false}
setInterval(saveNow,5000);document.addEventListener('visibilitychange',()=>{if(document.hidden)saveNow(true)});addEventListener('pagehide',()=>saveNow(true));
function applySnap(d){ORDERS.length=0;ORDERS.push(...(d.orders||[]));CUS.length=0;CUS.push(...(d.customers||[]));MACH.length=0;MACH.push(...(d.machines||[]).map(m=>({...m,media:(m.media||[]).filter(x=>x.u)})));
 HIST.length=0;HIST.push(...(d.hist||[]).map(h=>({...h,t:new Date(h.t)})));pend.length=0;HIST.forEach(h=>{if(h.cat&&/Chờ/.test(h.st))pend.push(h)});HID=HIST.reduce((m,h)=>Math.max(m,h.id||0),0);
 ACC=d.acc||{bank:'',no:'',name:''};SKEYS.forEach(k=>{if(d.set&&d.set[k]!==undefined)SET[k]=d.set[k]});hrs.clear();(d.hrs||[]).forEach(h=>hrs.add(h));selPk.clear();(d.selPk||[]).forEach(p=>selPk.add(p));
 Object.entries(d.ui||{}).forEach(([i,v])=>{const e=E(i);if(!e)return;if(e.type=='checkbox')e.checked=!!v;else e.value=v});KEEP=d.keep||0;STORE_GEO=d.geo||'';if(d.pa)Object.assign(PA,d.pa);
 Object.keys(MAPK).forEach(id=>{E(id).checked=!!SET[MAPK[id]]});E('bgo').checked=!!SET.bgo;E('vol').value=SET.vol;E('rate').value=SET.rate;E('volv').textContent=SET.vol;E('ratev').textContent=(+SET.rate).toFixed(1);E('key').value=SET.key||'';
 $$('[data-kd]').forEach(c=>{c.checked=(+c.dataset.kd==KEEP)});$('#wake').textContent='🎙 '+(SET.name||'OK trợ lý');
 NOTI.length=0;HIST.slice().sort((a,b)=>b.t-a.t).slice(0,30).forEach(h=>NOTI.push({src:h.src,who:h.who,txt:h.txt}));
 renderOrders();cus(CF);kho();renderHist();renderN();renderH();upd();gm();sbl();rSet();renderApps();syncCfg()}
function restoreText(txt){let d;try{d=JSON.parse(txt)}catch(e){return toast('File sao lưu không hợp lệ')}if(!Array.isArray(d.orders)||!Array.isArray(d.customers))return toast('File sao lưu không hợp lệ');
 dlg('<b>Khôi phục dữ liệu?</b><div class="mut">Sẽ thay thế dữ liệu hiện tại bằng: '+d.orders.length+' đơn, '+d.customers.length+' khách, '+(d.machines||[]).length+' mục kho, '+(d.hist||[]).length+' lịch sử. Hãy sao lưu dữ liệu hiện tại trước nếu cần.</div><div class="row" style="margin-top:10px"><button class="b" id="rx">Hủy</button><button class="b pri" id="ry">Khôi phục</button></div>');
 E('rx').onclick=closePr;E('ry').onclick=()=>{applySnap(d);closePr();saveNow(true);toast('Đã khôi phục '+ORDERS.length+' đơn, '+CUS.length+' khách, '+MACH.length+' mục kho')}}
E('bl2').onclick=async()=>{await pack();const d=snap(true);delete d.set.key;B.exportBackup(JSON.stringify(d))};
{const lab=E('rf').closest('label');lab.outerHTML='<button class="b" id="rfb" type="button">📱 Khôi phục từ máy</button>';E('rfb').onclick=()=>B.importBackup()}

/* 8. Su kien tu Native */
window.onNative=function(type,d){switch(type){
 case 'partial':$('#stat').textContent='… '+d.text;break;
 case 'final':LISTENING=false;eqOff();if(d.text){FOLLOW=Date.now();done(d.text)}break;
 case 'error':LISTENING=false;eqOff();if(d.name!='no_match'&&d.name!='speech_timeout')toast(ERR[d.name]||('Lỗi: '+d.name));lg('LỖI','Native '+d.name);break;
 case 'tts':if(d.state=='idle'&&FOLLOW&&Date.now()-FOLLOW<25000){FOLLOW=0;setTimeout(()=>{if(!LISTENING&&!document.hidden)listen()},700)}break;
 case 'permission':rPerm();break;
 case 'notification':case 'resume':pullN();rPerm();break;
 case 'autoListen':go('tro');listen();break;
 case 'contact':E('o_cu').value=d.name;E('o_ph').value=d.phone;break;
 case 'backup':toast(d.ok?'Đã sao lưu ra máy':'Sao lưu thất bại: '+(d.err||''));break;
 case 'restore':restoreText(d.text);break;
 case 'toast':toast(d.msg);break;
 case 'ai':if(d.ok){AIH.push({role:'assistant',content:d.text});say(d.text)}else{AIH.pop();say('Không gọi được AI: '+d.error)}break}};

/* 9. Khoi dong: nap du lieu da luu */
{const st=J(B.loadState());if(st)applySnap(st);else{rSet();renderApps();syncCfg()}}
if(selPk.size){try{scanApps()}catch(e){}}
rPerm();lastSig=JSON.stringify(snap(false));
setTimeout(pullN,600);
if(B.consumePendingAutoListen())setTimeout(()=>{go('tro');listen()},700);
})();
