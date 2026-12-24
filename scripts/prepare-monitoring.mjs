#!/usr/bin/env node
// Pin both the archive and each cached file. The distribution contains only this manifest.
import {execFileSync} from 'node:child_process';
import {createHash} from 'node:crypto';
import {createReadStream} from 'node:fs';
import {mkdir, mkdtemp, readdir, rm, writeFile} from 'node:fs/promises';
import {join, relative, sep} from 'node:path';
import {fileURLToPath} from 'node:url';

const version = process.env.MONITORING_VERSION;
if (!/^\d+\.\d+\.\d+$/.test(version)) throw new Error('Expected a released monitoring version');
const directory = fileURLToPath(new URL('../target/monitoring/', import.meta.url));
const archive = join(directory, `fluxzero-dev-monitoring-${version}.jar`);
const output = process.env.AUDITLOG_OUTPUT;

async function sha256(file) {
  const digest = createHash('sha256');
  for await (const chunk of createReadStream(file)) digest.update(chunk);
  return digest.digest('hex');
}

const staging = await mkdtemp(join(directory, 'files-'));
try {
  const jar = join(process.env.JAVA_HOME, 'bin', process.platform === 'win32' ? 'jar.exe' : 'jar');
  execFileSync(jar, ['xf', archive], {cwd: staging});
  const files = {};
  for (const entry of await readdir(staging, {recursive: true, withFileTypes: true})) {
    if (!entry.isFile()) continue;
    const file = join(entry.parentPath, entry.name);
    files[relative(staging, file).split(sep).join('/')] = await sha256(file);
  }
  if (!files['auditlog.jar'] || !files['ui/index.html']) throw new Error('Incomplete monitoring bundle');
  const manifest = {version, sha256: await sha256(archive), files: Object.fromEntries(Object.entries(files).sort())};
  await mkdir(output, {recursive: true});
  await writeFile(join(output, 'manifest.json'), JSON.stringify(manifest, null, 2) + '\n');
} finally {
  await rm(staging, {recursive: true, force: true});
}
