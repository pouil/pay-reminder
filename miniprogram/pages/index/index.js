const empty = () => ({name:'',due:'',remindDays:'3',note:''});
Page({
  data:{base:'',pin:'',logged:false,batches:[],form:empty(),editing:'',showForm:false,filter:'active',busy:false,qr:''},
  onLoad(){this.setData({base:wx.getStorageSync('base')||'',logged:!!wx.getStorageSync('token')});if(this.data.logged)this.load();},
  input(e){this.setData({[e.currentTarget.dataset.field]:e.detail.value});},
  async request(path,method='GET',data){
    const base=this.data.base.replace(/\/$/,'');
    return new Promise((resolve,reject)=>wx.request({url:base+path,method,data,header:{Authorization:'Bearer '+wx.getStorageSync('token')},success:r=>{if(r.statusCode===401){wx.removeStorageSync('token');this.setData({logged:false});}r.statusCode<300?resolve(r.data):reject(Error(r.data.error||'请求失败'));},fail:()=>reject(Error('连接失败，请检查服务地址及合法域名配置'))}));
  },
  error(e){wx.showToast({title:e.message||'操作失败',icon:'none'});},
  async login(){if(this.data.busy)return;this.setData({busy:true});try{if(!/^https?:\/\//.test(this.data.base))throw Error('请输入完整服务地址');const d=await this.request('/api/v2/login','POST',{pin:this.data.pin});wx.setStorageSync('base',this.data.base);wx.setStorageSync('token',d.token);this.setData({logged:true,pin:''});await this.load();}catch(e){this.error(e);}finally{this.setData({busy:false});}},
  async load(){try{const d=await this.request('/api/v2/batches');this.setData({batches:d.batches});this.refresh();}catch(e){this.error(e);}},
  refresh(){const labels={active:'进行中',ended:'已结束',cancelled:'已取消'};this.setData({visible:this.data.batches.filter(b=>b.status===this.data.filter).map(b=>({...b,label:labels[b.status]}))});},
  filter(e){this.setData({filter:e.currentTarget.dataset.value});this.refresh();},
  create(){this.setData({form:empty(),editing:'',showForm:true,qr:''});},
  edit(e){const b=this.data.batches.find(x=>x.id===e.currentTarget.dataset.id);this.setData({form:{name:b.name,due:b.due,remindDays:String(b.remindDays),note:b.note},editing:b.id,showForm:true,qr:''});},
  close(){this.setData({showForm:false});},
  async save(){if(this.data.busy)return;this.setData({busy:true});try{await this.request('/api/v2/batches'+(this.data.editing?'/'+this.data.editing:''),this.data.editing?'PUT':'POST',this.data.form);this.setData({showForm:false});await this.load();wx.showToast({title:'已保存'});}catch(e){this.error(e);}finally{this.setData({busy:false});}},
  cancel(e){const id=e.currentTarget.dataset.id;wx.showModal({title:'取消整个批次？',content:'所有买家的日历将在刷新后取消该批次提醒。此操作不可恢复。',success:async r=>{if(r.confirm){try{await this.request('/api/v2/batches/'+id,'PUT',{action:'cancel'});await this.load();}catch(e){this.error(e);}}}});},
  copy(e){const b=this.data.batches.find(x=>x.id===e.currentTarget.dataset.id);if(!b.buyerUrl.startsWith('https://')){this.error(Error('服务端需配置公网 PUBLIC_BASE_URL'));return;}wx.setClipboardData({data:b.buyerUrl});},
  qr(e){wx.downloadFile({url:this.data.base.replace(/\/$/,'')+'/api/v2/batches/'+e.currentTarget.dataset.id+'/qr',header:{Authorization:'Bearer '+wx.getStorageSync('token')},success:r=>{if(r.statusCode===200)this.setData({qr:r.tempFilePath});else this.error(Error('生成失败，请检查公网地址配置'));},fail:()=>this.error(Error('二维码下载失败，请检查 downloadFile 合法域名'))});},
  hideQr(){this.setData({qr:''});},
  logout(){wx.removeStorageSync('token');this.setData({logged:false,batches:[],visible:[],qr:'',showForm:false});}
});
