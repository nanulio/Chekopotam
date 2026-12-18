const {app,BrowserWindow,ipcMain,Tray,Menu,nativeImage,safeStorage,screen}=require('electron')
const path=require('node:path')
const os=require('node:os')
const crypto=require('node:crypto')
const {storage,createServer}=require('./sync.cjs')
const {merge}=require('./merge.cjs')
app.setPath('userData',path.join(app.getPath('appData'),'Chekopotam'))
const fs=require("node:fs")
let tray,mini,quitting=false,win,server,code=''
if(!app.requestSingleInstanceLock()) app.quit()
else app.whenReady().then(async()=>{
  const store=storage(path.join(app.getPath('userData'),'tracker.json'))
  function read(){
    const {snapshot,revision,lastSync}=store.read()
    const addresses=os.networkInterfaces()
    return {snapshot,revision,lastSync,code,addresses:Object.values(addresses).flat()
      .filter(n=>!n.internal && n.family==='IPv4' && /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(n.address)).map(n=>n.address)}
  }
  const keyFile=path.join(app.getPath('userData'),'pair.bin')
  const widgetFile=path.join(app.getPath('userData'),'widget.json')
  const show=()=>{win.show();if(win.isMinimized())win.restore();win.focus()}
  const options={preload:path.join(__dirname,'preload.cjs'),sandbox:true,contextIsolation:true,nodeIntegration:false}
  const notify=()=>{for(const w of [win,mini]) if(w&&!w.isDestroyed())w.webContents.send('changed')}
  function widget(){
    if(mini){mini.close();return}
    const area=screen.getPrimaryDisplay().workArea
    const pos=fs.existsSync(widgetFile)?JSON.parse(fs.readFileSync(widgetFile)): {x:area.x+area.width-362,y:area.y+32}
    mini=new BrowserWindow({...pos,width:336,height:396,frame:false,resizable:false,skipTaskbar:true,webPreferences:options,backgroundColor:'#122019'})
    mini.webContents.setWindowOpenHandler(()=>({action:'deny'}))
    mini.webContents.on('will-navigate',e=>e.preventDefault())
    function persist(){const [x,y]=mini.getPosition();fs.writeFileSync(widgetFile,JSON.stringify({x,y}))}
    mini.on('moved',persist)
    persist()
    mini.on('closed',()=>{mini=null;if(!quitting)fs.rmSync(widgetFile,{force:true})})
    mini.loadFile(path.join(__dirname,'widget.html'))
  }
  ipcMain.handle('show',show)
  ipcMain.handle('widget',widget)
  ipcMain.handle('read',read)
  ipcMain.handle('save',(event,snapshot,revision)=>{
    const old=store.read().snapshot
    merge(old,snapshot,old)
    store.save(snapshot,revision)
    for(const w of [win,mini]) if(w && w.webContents!==event.sender)w.webContents.send("changed")
    return read()
  })
  async function toggle(existing){
    if(server){
      fs.rmSync(keyFile,{force:true})
      server.close()
      server.closeAllConnections()
      server=null
      code=''
    }else{
      const secret=existing||crypto.randomBytes(8).toString('hex')
      const listener=createServer(store,secret,changed=>{if(changed)notify()})
      await new Promise((resolve,reject)=>{
        listener.once('error',reject)
        listener.listen(47831,'0.0.0.0',resolve)
      })
      try {if(!existing)fs.writeFileSync(keyFile,safeStorage.encryptString(secret))}catch(error){listener.close();throw error}
      server=listener
      code=secret
    }
    return read()
  }
  ipcMain.handle('toggle',()=>toggle())
  win=new BrowserWindow({width:1160,height:820,minWidth:880,minHeight:660,autoHideMenuBar:true,
    icon:path.join(__dirname,'icon.png'),backgroundColor:'#101813',
    webPreferences:{preload:path.join(__dirname,'preload.cjs'),sandbox:true,contextIsolation:true,nodeIntegration:false}})
  win.webContents.setWindowOpenHandler(()=>({action:'deny'}))
  win.webContents.on('will-navigate',e=>e.preventDefault())
  win.on('close',e=>{if(!quitting){e.preventDefault();win.hide()}})
  win.on('minimize',()=>win.hide())
  app.on('before-quit',()=>{quitting=true})
  tray=new Tray(nativeImage.createFromPath(path.join(__dirname,'icon.png')).resize({width:32}))
  tray.setToolTip('Чекопотам')
  tray.on('click',show)
  tray.setContextMenu(Menu.buildFromTemplate([
    {label:'Открыть Чекопотам',click:show},
    {label:'Показать / скрыть виджет',click:widget},
    {type:'separator'},{label:'Выйти',click:()=>app.quit()}
  ]))
  if(fs.existsSync(widgetFile))widget()
  if(fs.existsSync(keyFile)){
    try{await toggle(safeStorage.decryptString(fs.readFileSync(keyFile)))}
    catch{tray.setToolTip('Чекопотам · включи обмен повторно')}
  }
  win.removeMenu()
  win.loadFile(path.join(__dirname,'index.html'))
})
app.on('second-instance',()=>{win?.show();win?.restore();win?.focus()})
app.on('window-all-closed',()=>app.quit())
