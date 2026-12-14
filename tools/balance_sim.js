// Bot mô phỏng cân bằng (Playwright, chạy headless nhanh hơn thời gian thực).
// Dùng: python3 -m http.server 8765 --directory web  rồi  NODE_PATH=$(npm root -g) node tools/balance_sim.js blade,sword 3
// Biến môi trường: GOD=1 (bất tử: hồi đầy máu mỗi tick và đo sát thương nhận), LIM=số phút game tối đa, SEED0=hạt giống đầu.
const { chromium } = require('playwright');
const weapons = (process.argv[2]||'blade,sword,fan,bow,shuriken,kunai').split(',');
const seeds = +(process.argv[3]||2);
// EVOLVE=1 ưu tiên nâng vũ khí phụ và chọn nội tại ghép.
const GODV = process.env.GOD==='1';
(async()=>{
const b=await chromium.launch();
const out=[];
for (const wk of weapons) for (let sd=+(process.env.SEED0||0); sd<+(process.env.SEED0||0)+seeds; sd++) {
  const p=await b.newPage({viewport:{width:1280,height:720}});
  const errs=[]; p.on('pageerror',e=>errs.push(e.message));
  await p.addInitScript(()=>{ window.requestAnimationFrame=()=>0; });
  await p.goto((process.env.GAME_URL || 'http://localhost:8765') + '/index.html');
  await p.waitForFunction(()=>typeof Game!=='undefined'&&Game.screen&&Game.screen.ready,null,{timeout:30000});
  const res=await p.evaluate(async ({wk,sd,GOD,LIM,focus})=>{
    // Cố định cả seed của World trong mô phỏng.
    let clock = 1234567 + sd * 777;
    Date.now = () => clock++;
    Math.random=(()=>{let s=1234+sd*777;return()=>{s=(s*1664525+1013904223)>>>0;return s/4294967296;};})();
    const run=new Run(0,wk); Game.setScreen(new PlayScreen(run));
    const inp=Game.input, log=[]; let tickTotal=0;
    const W_=()=>Game.screen.world;
    const prio=(k,run)=>{ const u=UPG[k]; if(!u) return 0; if(u.kind==='evo') return 100; if(k===run.weapon) return 90;
      if (focus && (u.kind === 'effect' || WEAPONS.some(w => run.build[w] && EVO[w].passive === k))) return 88;
      if(u.kind==='effect') return run.build[k]?60:85;   // lấy vũ khí phụ khi được chọn
      const order={might:80,tome:75,area:70,crit:68,heart:66,armor:64,speed:60,regen:58,growth:50,magnet:40,agility:45,drain:44};
      return order[k]||30; };
    const corePrio={atk:90,time:85,hp:80,crit:75,armor:70,reach:65,vamp:60,revive:78,rage:72,thorns:55,burst:74,volt:69,guard:81,swift:50,wisdom:40,dash:45,mend:50};
    const WR=(WSTAT[wk]&&(WSTAT[wk].rng||WSTAT[wk].r))?(WSTAT[wk].rng||WSTAT[wk].r)[1]:300;
    const RR=Math.max(50,Math.min(170,WR*0.5));
    function steer(w){
      const pl=w.player; let vx=0,vy=0;
      for(const m of w.mobs){ if(!m.alive||m.spawnTimer>0) continue; const dx=pl.x-m.x, dy=pl.y-m.y, d=Math.hypot(dx,dy)||1;
        const R=m.isBoss()?Math.max(150,RR+100):RR; if(d<R){ const f=(R-d)/R; vx+=dx/d*f*f*3; vy+=dy/d*f*f*3; } }
      for(const q of w.projectiles){ if(q.fromPlayer) continue; const dx=pl.x-q.x, dy=pl.y-q.y, d=Math.hypot(dx,dy)||1; if(d<120){ const f=(120-d)/120; vx+=dx/d*f*2; vy+=dy/d*f*2; } }
      // kéo nhẹ về phía quái gần nhất khi an toàn (để vũ khí tầm ngắn có việc làm)
      let near=null,nd=1e9; for(const m of w.mobs){ if(!m.alive||m.spawnTimer>0) continue; const d=Math.hypot(pl.x-m.x,pl.y-m.y); if(d<nd){nd=d;near=m;} }
      if(near && nd>RR*0.9 && vx*vx+vy*vy<0.2){ vx+=(near.x-pl.x)/nd*0.9; vy+=(near.y-pl.y)/nd*0.9; }
      return {vx,vy,near,nd};
    }
    let stageStat=null; const stages=[];
    function startStat(){ stageStat={stage:run.stage,t0:tickTotal,hp0:0,dmgTaken:0,lastHp:Game.screen.world.player.hp,minHp:999,kills0:run.kills,lvl0:run.level}; }
    startStat();
    let dead=false, lastStage=0, stuck=0, lx=0, ly=0, dashCool=0;
    const LIMIT=60*60*(LIM||60);   // tối đa 60 phút game
    while(tickTotal<LIMIT){
      const s=Game.screen; if(!(s instanceof PlayScreen)){ dead=true; break; }
      const w=s.world, pl=w.player;
      inp.down.clear();
      if(s.choices){
        // chọn thẻ
        let best=0,bp=-1; s.choices.forEach((k,i)=>{ const pr=s.coreMode? (corePrio[k]||30) : prio(k,run); if(pr>bp){bp=pr;best=i;} });
        inp.pending.add('Digit'+(best+1));
      } else if (s.shop) {
        const offer = [0, 4, 3, 2].find(i => !s.shop.status(i) && run.coins >= s.shop.offers[i][2]);
        inp.pending.add(offer === undefined ? 'Enter' : 'Digit' + (offer + 1));
      } else if(!s.paused && s.state!=='INTRO'){
        const st=steer(w);
        const mag=Math.hypot(st.vx,st.vy);
        let dx=st.vx, dy=st.vy;
        if(mag<0.05){ dx=0; dy=0; }
        // tránh kẹt: nếu đứng im khi cần chạy -> thêm nhiễu vuông góc
        if(mag>0.3 && Math.hypot(pl.x-lx,pl.y-ly)<0.3){ stuck++; } else stuck=0; lx=pl.x; ly=pl.y;
        if(stuck>8){ const t=dx; dx=-dy; dy=t; if(stuck>30) stuck=0; }
        if(dx>0.15) inp.down.add('KeyD'); if(dx<-0.15) inp.down.add('KeyA');
        if(dy>0.15) inp.down.add('KeyS'); if(dy<-0.15) inp.down.add('KeyW');
        if (run.energy === JUTSU_FULL && st.nd <= 280) inp.pending.add("KeyQ");
        if(st.nd<45 && dashCool<=0){ inp.pending.add('Space'); dashCool=60; } if(dashCool>0) dashCool--;
        // ngắm phi tiêu
        if(st.near){ inp.mouseDown=true; inp.mouseX=st.near.x-w.camX; inp.mouseY=st.near.y-w.camY+HUD_H; } else inp.mouseDown=false;
        if (s.state === 'CLEARED' && s.stateTicks > 150) {
          if (typeof Shop !== 'undefined' && run.stage < Stages.COUNT - 1) s.shop = new Shop(w);
          else s.nextStage();
        }
      }
      inp.poll(); 
      try{ s.update(); }catch(e){ return {err:String(e.stack||e)}; }
      tickTotal++;
      if(GOD){ const pl2=Game.screen.world&&Game.screen.world.player; if(pl2&&pl2.hp<pl2.maxHp&&!pl2.dead){ if(stageStat) stageStat.dmgTaken+=pl2.maxHp-pl2.hp; pl2.hp=pl2.maxHp; if(stageStat) stageStat.lastHp=pl2.maxHp; } }
      const w2=Game.screen.world; if(Game.screen instanceof PlayScreen && w2){
        const hp=w2.player.hp; if(stageStat && Game.screen.run===run){ if(hp<stageStat.lastHp) stageStat.dmgTaken+=stageStat.lastHp-hp; stageStat.lastHp=hp; stageStat.minHp=Math.min(stageStat.minHp,hp); }
        if(run.stage!==lastStage){ stageStat.t1=tickTotal; stageStat.kills=run.kills-stageStat.kills0; stageStat.lvl1=run.level; stages.push(stageStat); lastStage=run.stage; startStat(); }
        if(w2.player.dead && w2.player.deathTicks>80){ dead=true; break; }
      }
    }
    if(Game.screen instanceof PlayScreen){ stageStat.t1=tickTotal; stageStat.kills=run.kills-stageStat.kills0; stageStat.lvl1=run.level; stages.push(stageStat); }
    let dbg=null; if(Game.screen instanceof PlayScreen){ const sc=Game.screen,w=sc.world,b=w.boss(); dbg={state:sc.state,wave:sc.wave,live:w.liveMobs(),mobs:w.mobs.filter(m=>m.alive).slice(0,6).map(m=>[m.type?m.type.sprite:m.displayName(),m.hp,Math.round(m.x),Math.round(m.y),m.spawnTimer]),boss:b?{hp:b.hp,max:b.maxHp,x:Math.round(b.x),y:Math.round(b.y),st:b.st||b.state}:null,pl:[Math.round(w.player.x),Math.round(w.player.y),w.player.hp]}; }
    const e=Game.screen instanceof EndScreen? (Game.screen.win?'WIN':'LOSE'):'?';
    return {dbg,wk,sd,mainDamage:run.mainDamage,sideDamage:run.sideDamage,taken:run.taken,healed:run.healed,elites:run.elites,cause:run.cause,result:dead?(Game.screen instanceof EndScreen&&Game.screen.win?'WIN':'DEAD'):'LIMIT',diedStage:run.stage,level:run.level,kills:run.kills,build:JSON.stringify(run.build),cores:JSON.stringify(run.cores),tick:tickTotal,stages:stages.map(s=>({st:s.stage+1,sec:Math.round((s.t1-s.t0)/60),dmg:s.dmgTaken,lv:s.lvl1,kills:s.kills}))};
  },{wk,sd,focus:process.env.EVOLVE==="1",GOD:GODV,LIM:+process.env.LIM||60});
  out.push(res); console.log(JSON.stringify(res)); if(errs.length) console.log('ERR',errs.slice(0,3));
  await p.close();
}
await b.close();
})();
