const {contextBridge,ipcRenderer}=require('electron')
contextBridge.exposeInMainWorld('tracker',{
  widget:()=>ipcRenderer.invoke('widget'),
  show:()=>ipcRenderer.invoke('show'),
  read:()=>ipcRenderer.invoke('read'),
  save:(data,revision)=>ipcRenderer.invoke('save',data,revision),
  toggleSync:()=>ipcRenderer.invoke('toggle'),
  onChange:callback=>{ipcRenderer.on('changed',()=>callback())}
})
