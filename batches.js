'use strict';
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const sessions = new Map();
const attempts = new Map();
const today = () => new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10);
const cancelEvent = event => event.replace(/STATUS:CANCELLED\r\n/g, '').replace('BEGIN:VEVENT', 'BEGIN:VEVENT\r\nSTATUS:CANCELLED').replace(/BEGIN:VALARM[\s\S]*?END:VALARM\r\n/g, '');
const status = b => b.cancelled ? 'cancelled' : b.due < today() ? 'ended' : 'active';
function validate(b) {
  if (!b.name || typeof b.name !== 'string' || !b.name.trim() || b.name.length > 80) throw Error('请填写批次名称（最多80字）');
  if (!/^\d{4}-\d{2}-\d{2}$/.test(b.due) || !Number.isFinite(Date.parse(b.due)) || new Date(b.due).toISOString().slice(0,10) !== b.due) throw Error('请选择有效截止日期');
  if (!Number.isInteger(Number(b.remindDays)) || Number(b.remindDays) < 0 || Number(b.remindDays) > 60) throw Error('提前提醒须为0至60天');
  return {name:b.name.trim(), due:b.due, remindDays:Number(b.remindDays), note:String(b.note || '').slice(0,500)};
}
module.exports = ({loadData, saveData, readBody, json, buildIcs}) => async (req,res,url) => {
  const p = url.pathname;
  if (p === '/subscribe.js') { res.writeHead(200, {'Content-Type':'text/javascript; charset=utf-8'}); res.end(fs.readFileSync(path.join(__dirname,'public/subscribe.js'))); return true; }
  if (p.startsWith('/b/')) { res.writeHead(200, {'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}); res.end(fs.readFileSync(path.join(__dirname,'public/subscribe.html'))); return true; }
  if (!p.startsWith('/api/v2/') && !p.startsWith('/calendar/')) return false;
  res.setHeader('Cache-Control','no-store');
  if (p === '/api/v2/login' && req.method === 'POST') {
    const key = req.socket.remoteAddress;
    const a = attempts.get(key) || {n:0,until:Date.now()+600000};
    if (Date.now()>a.until) { a.n=0; a.until=Date.now()+600000; }
    attempts.set(key,a);
    if (++a.n>10) { json(res,429,{error:'尝试过多，请10分钟后重试'}); return true; }
    const b = await readBody(req);
    if (String(b.pin) !== (process.env.ADMIN_PIN || '8888')) { json(res,401,{error:'口令不正确'}); return true; }
    const token=crypto.randomBytes(32).toString('hex'); sessions.set(token,Date.now()+86400000); attempts.delete(key);
    json(res,200,{token}); return true;
  }
  const bodyData = ['POST','PUT'].includes(req.method) ? await readBody(req) : null;
  const db = loadData(); db.batches ||= [];
  let m = p.match(/^\/(?:api\/v2\/public|calendar)\/([a-f0-9]{32})(?:\.ics)?$/);
  if (m && ['GET','HEAD'].includes(req.method)) {
    const b = db.batches.find(x=>x.token===m[1]);
    if (!b) { json(res,404,{error:'批次不存在'}); return true; }
    if (p.startsWith('/calendar/')) {
      // Stable UIDs survive rescheduling. Cancelled feeds retain tombstones and no alarms.
      const order={item:b.name,updatedAt:b.updatedAt, reminders:[{id:b.id,title:'补款',due:b.due,remindDays:b.remindDays || 1,note:b.note,seq:b.seq,updatedAt:b.updatedAt}]};
      let ics=buildIcs(order,'');
      if(!b.remindDays) ics=ics.replace(/BEGIN:VEVENT\r\n[\s\S]*?END:VEVENT\r\n/g, event => event.includes('-adv@payreminder') ? cancelEvent(event) : event);
      if(b.cancelled) ics=ics.replace(/BEGIN:VEVENT\r\n[\s\S]*?END:VEVENT\r\n/g, cancelEvent);
      res.writeHead(200,{'Content-Type':'text/calendar; charset=utf-8'}); res.end(req.method==='HEAD'?'':ics);
    } else json(res,200,{batch:{name:b.name,due:b.due,note:b.note,remindDays:b.remindDays,status:status(b)},feed:'/calendar/'+b.token+'.ics'});
    return true;
  }
  const token=(req.headers.authorization || '').replace(/^Bearer /,'');
  if (!sessions.has(token) || sessions.get(token)<Date.now()) { sessions.delete(token); json(res,401,{error:'请重新登录'}); return true; }
  const origin=(process.env.PUBLIC_BASE_URL || '').replace(/\/$/,'');
  const view=b=>({...b,status:status(b),buyerUrl:origin+'/b/'+b.token});
  if(p==='/api/v2/batches' && req.method==='GET') { json(res,200,{batches:db.batches.map(view)}); return true; }
  try {
    if(p==='/api/v2/batches' && req.method==='POST') {
      const fields=validate(bodyData);
      if(fields.due<today()) throw Error('新批次截止日期不能早于今天');
      const b={...fields,id:crypto.randomBytes(16).toString('hex'),token:crypto.randomBytes(16).toString('hex'),seq:0,cancelled:false,updatedAt:new Date().toISOString()};
      db.batches.unshift(b);saveData(db);json(res,201,{batch:view(b)});return true;
    }
    m=p.match(/^\/api\/v2\/batches\/([a-f0-9]{32})(\/qr)?$/);
    const b=m && db.batches.find(x=>x.id===m[1]);
    if(b && m[2] && req.method==='GET') {
      if(!/^https:\/\//.test(origin)) throw Error('请先配置 PUBLIC_BASE_URL 为公网 HTTPS 地址');
      const png=await require('qrcode').toBuffer(view(b).buyerUrl,{width:600,margin:2});res.writeHead(200,{'Content-Type':'image/png'});res.end(png);return true;
    }
    if(b && !m[2] && req.method==='PUT') {
      const body=bodyData;
      if(body.action==='cancel') b.cancelled=true;
      else { if(status(b)!=='active') throw Error('已结束或取消的批次不可重新开启，请创建新批次');Object.assign(b,validate(body));if(b.due<today()) throw Error('截止日期不能早于今天'); }
      b.seq++;b.updatedAt=new Date().toISOString();saveData(db);json(res,200,{batch:view(b)});return true;
    }
    json(res,404,{error:'接口或批次不存在'});
  } catch(e) { json(res,400,{error:e.message}); }
  return true;
};
