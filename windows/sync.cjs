const http = require('node:http')
const crypto = require('node:crypto')
const fs = require('node:fs')
const {merge} = require('./merge.cjs')
const limit = 16*1024*1024
const blank = {format:'chekopotam-backup',version:1,theme:'DARK',entries:[],schedules:[],statuses:[],completions:[]}

function storage(file) {
  let state = fs.existsSync(file) ? JSON.parse(fs.readFileSync(file,'utf8')) :
    {snapshot:blank,base:blank,revision:0,lastSync:null}
  function commit(next) {
    next.revision = state.revision + Number(!require("node:util").isDeepStrictEqual(state.snapshot,next.snapshot))
    fs.writeFileSync(file+'.tmp',JSON.stringify(next),{flush:true})
    if(fs.existsSync(file)) fs.copyFileSync(file,file+'.bak')
    fs.renameSync(file+'.tmp',file)
    state=next
  }
  return {
    read:()=>state,
    save(snapshot,revision){
      if(state.revision!==revision) throw Error('Данные обновились. Повтори изменение.')
      commit({...state,snapshot})
    },
    exchange({requestId,lastReply,snapshot}){
      if(typeof requestId!=='string'||requestId.length!==36||state.recent?.includes(requestId)) throw Error('Повтор')
      // Advance the common ancestor only after Android confirmed the last response.
      const base = state.pending && lastReply===state.pending.id ? state.pending.snapshot : state.base
      const merged=merge(base,state.snapshot,snapshot)
      const reply=Buffer.from(JSON.stringify({replyTo:requestId,snapshot:{...merged,theme:snapshot.theme}}))
      if(reply.length>limit) throw Error('Размер')
      commit({...state,base,snapshot:merged,pending:{id:requestId,snapshot:merged},
        recent:[...(state.recent||[]).slice(-127),requestId],lastSync:new Date().toISOString()})
      return reply
    }
  }
}
function createServer(store,code,onChange){
  const seen=new Set()
  const key=crypto.createHash('sha256').update(code).digest()
  const server=http.createServer({requestTimeout:15000,headersTimeout:8000},async(req,res)=>{
    const fail=status=>res.writeHead(status,{Connection:'close'}).end()
    if(req.method!=='POST'||req.url!=='/sync') return fail(404)
    let message
    try{
      let size=0
      const chunks=[]
      for await(const chunk of req){
        size+=chunk.length
        if(size>limit+28) return fail(413)
        chunks.push(chunk)
      }
      const raw=Buffer.concat(chunks)
      const d=crypto.createDecipheriv('aes-256-gcm',key,raw.subarray(0,12))
      d.setAuthTag(raw.subarray(-16))
      message=JSON.parse(Buffer.concat([d.update(raw.subarray(12,-16)),d.final()]).toString())
    }catch{return fail(403)}
    try{
      if(seen.has(message.requestId)) return fail(409)
      const previous=store.read().revision
      const reply=store.exchange(message)
      seen.add(message.requestId)
      if(seen.size>5000) seen.delete(seen.values().next().value)
      const iv=crypto.randomBytes(12)
      const c=crypto.createCipheriv('aes-256-gcm',key,iv)
      res.writeHead(200,{'Content-Type':'application/octet-stream','Cache-Control':'no-store'})
      res.end(Buffer.concat([iv,c.update(reply),c.final(),c.getAuthTag()]))
      onChange(previous!==store.read().revision)
    }catch{if(!res.headersSent) fail(409)}
  })
  server.maxConnections=5
  return server
}
module.exports={storage,createServer}
