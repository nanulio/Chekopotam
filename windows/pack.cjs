const fs=require('node:fs')
const path=require('node:path')
const out='build/Chekopotam-0.4.2'
fs.cpSync(path.dirname(require('electron')),out,{recursive:true,filter:p=>!p.endsWith('default_app.asar')})
fs.renameSync(out+'/electron.exe',out+'/Chekopotam.exe')
const dir=out+'/resources/app/'
fs.mkdirSync(dir,{recursive:true})
for(const file of ['package.json','main.cjs','addresses.cjs','sync.cjs','merge.cjs','preload.cjs','index.html','widget.html','icon.png'])
  fs.copyFileSync(file,dir+file)
async function embedIcon(){
  const sharp=require('sharp')
  const sizes=[16,20,24,32,40,48,64,96,128,256]
  const images=await Promise.all(sizes.map(size=>sharp('icon.png').resize(size).png().toBuffer()))
  fs.writeFileSync('build/hippo.ico',await require('png-to-ico').default(images))
  await require('rcedit').rcedit(out+'/Chekopotam.exe',{icon:'build/hippo.ico'})
}
embedIcon().catch(error=>{console.error(error);process.exitCode=1})
