const fs=require('node:fs')
const path=require('node:path')
const out='build/Chekopotam-0.4.0'
fs.cpSync(path.dirname(require('electron')),out,{recursive:true,filter:p=>!p.endsWith('default_app.asar')})
fs.renameSync(out+'/electron.exe',out+'/Chekopotam.exe')
const dir=out+'/resources/app/'
fs.mkdirSync(dir,{recursive:true})
for(const file of ['package.json','main.cjs','sync.cjs','merge.cjs','preload.cjs','index.html','widget.html','icon.png'])
  fs.copyFileSync(file,dir+file)
