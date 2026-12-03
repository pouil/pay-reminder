'use strict';
(async()=>{try{
const token=location.pathname.split('/').pop();
const r=await fetch('/api/v2/public/'+encodeURIComponent(token));const d=await r.json();if(!r.ok)throw Error(d.error);
document.getElementById('name').textContent=d.batch.name;
document.getElementById('info').textContent='补款截止：'+d.batch.due+'\n'+d.batch.note;
if(d.batch.status!=='active'){document.getElementById('hint').textContent=d.batch.status==='cancelled'?'本批次已取消。':'本批次已结束。';return;}
const feed=new URL(d.feed,location.origin).href;
document.getElementById('actions').hidden=false;
document.getElementById('subscribe').href=feed.replace(/^https?:/,'webcal:');
document.getElementById('copy').onclick=async()=>{try{await navigator.clipboard.writeText(feed);document.getElementById('copy').textContent='已复制订阅地址';}catch{window.prompt('复制后添加到日历订阅',feed);}};
if(/MicroMessenger|QQ\//i.test(navigator.userAgent))document.getElementById('hint').textContent='请点右上角菜单，在浏览器中打开后开启提醒。';
}catch(e){document.getElementById('name').textContent='暂时无法打开';document.getElementById('info').textContent=e.message;}})();
