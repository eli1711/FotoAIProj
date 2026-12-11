import { execFileSync, spawn, spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { createServer } from 'node:net';
import { openSync, closeSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { once } from 'node:events';
import { join } from 'node:path';

const root = fileURLToPath(new URL('../', import.meta.url));
process.chdir(root);
const windows = process.platform === 'win32';
function npm(args) {
  // Arguments are constants; never interpolate secrets into a shell command.
  return windows
    ? execFileSync('cmd.exe', ['/d','/s','/c', 'npm.cmd ' + args.join(' ')], {cwd:root,windowsHide:true,encoding:'utf8'})
    : execFileSync('npm', args, {cwd:root,encoding:'utf8'});
}
const status = JSON.parse(npm(['exec','--yes','--package=supabase@3.6.0','--','supabase','status','--output','json']));
if (new URL(status.API_URL).hostname !== '127.0.0.1' || new URL(status.DB_URL).hostname !== '127.0.0.1') {
  throw new Error('Only the local Supabase stack is allowed');
}
const container = 'supabase_db_photoai_studio';
function sql(input) {
  return execFileSync('docker', ['exec','-i',container,'psql','-X','-v','ON_ERROR_STOP=1','-U','postgres','-d','postgres'],
    {input,encoding:'utf8',windowsHide:true,stdio:['pipe','pipe','pipe']});
}
const runId = randomBytes(8).toString('hex');
const role = 'photoai_smoke_' + runId;
const password = randomBytes(24).toString('hex');
sql("create role " + role + " login inherit password '" + password + "'; grant photoai_runtime to " + role + ";");
const server = createServer().listen(0,'127.0.0.1'); await once(server,'listening');
const port = server.address().port; await new Promise(resolve => server.close(resolve));
const log = openSync('.tools/smoke-backend.log','w');
// Resolve the real JVM: Oracle javapath can launch a child whose lifetime exceeds the shim.
const javaDiagnostic = spawnSync('java',['-XshowSettings:properties','-version'],{encoding:'utf8',windowsHide:true});
const javaHome = /^\s*java\.home\s*=\s*(.+)$/m.exec(javaDiagnostic.stderr ?? '')?.[1]?.trim();
if(!javaHome) throw new Error('Cannot resolve the JVM installation');
const child = spawn(join(javaHome,'bin',windows?'java.exe':'java'),['-jar',join(root,'backend/target/backend-0.1.0-SNAPSHOT.jar')],{
  cwd:root,windowsHide:true,stdio:['ignore',log,log],
  env:{...process.env,SERVER_PORT:String(port),DATABASE_URL:'jdbc:postgresql://127.0.0.1:54322/postgres',
    DATABASE_USER:role,DATABASE_PASSWORD:password,JWT_ISSUER_URI:status.API_URL+'/auth/v1',
    JWT_JWKS_URI:status.API_URL+'/auth/v1/.well-known/jwks.json',JWT_AUDIENCE:'authenticated'},
});
try {
  let ready=false;
  for(let i=0;i<90;i++) {
    if(child.exitCode!==null) throw new Error('Backend failed; inspect ignored .tools/smoke-backend.log');
    try { const health=await fetch('http://127.0.0.1:'+port+'/actuator/health'); if(health.ok){ready=true;break;} } catch {}
    await new Promise(resolve=>setTimeout(resolve,500));
  }
  if(!ready) throw new Error('Local backend did not become ready');
  const args=['test','test/local_auth_test.dart','--dart-define=RUN_LOCAL_AUTH=true',
    '--dart-define=SUPABASE_URL='+status.API_URL,'--dart-define=SUPABASE_PUBLISHABLE_KEY='+status.PUBLISHABLE_KEY,
    '--dart-define=API_BASE_URL=http://127.0.0.1:'+port+'/api/v1','--dart-define=SMOKE_RUN_ID='+runId];
  const flutter=process.env.FLUTTER_BIN || (windows ? root+'.tools/flutter/bin/flutter.bat':'flutter');
  const quotePowerShell = value => "'" + value.replaceAll("'", "''") + "'";
  const result=windows
    ? spawn('powershell.exe',['-NoProfile','-Command','& '+quotePowerShell(flutter)+' '+args.map(quotePowerShell).join(' ')],{cwd:root+'frontend',windowsHide:true,stdio:'inherit'})
    : spawn(flutter,args,{cwd:root+'frontend',stdio:'inherit'});
  const [code]=await once(result,'exit');
  if(code!==0) throw new Error('Local Flutter/Auth/API smoke failed');
  const reportFile=process.env.SMOKE_PHASE==='2'?'docs/phase2-smoke-result.json':'docs/phase1-smoke-result.json';
  writeFileSync(reportFile,JSON.stringify({executedAt:new Date().toISOString(),
    result:'passed',services:'local Supabase Auth + PostgreSQL + Spring API + Dart repository',
    checks:['signup','email OTP','login','refresh','profiles A/B','settings A/B','closed DTO',
      'password recovery','new password','logout','refresh revocation','project lifecycle','project isolation','project revision']},null,2)+'\n');
  console.log('Local end-to-end smoke passed; no credentials included in the report.');
} finally {
  child.kill();
  if(child.exitCode===null) await once(child,'exit');
  closeSync(log);
  // Remove only synthetic identities from this run and its temporary login role.
  const syntheticOwner="select id from auth.users where email like 'phase1-"+runId+"-%@example.invalid'";
  sql("delete from app.notifications where owner_id in ("+syntheticOwner+"); delete from app.audit_logs where owner_id in ("+syntheticOwner+"); delete from app.projects where owner_id in ("+syntheticOwner+"); delete from auth.users where email like 'phase1-"+runId+"-%@example.invalid'; drop role "+role+";");
}

