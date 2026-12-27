// Serves this folder on 127.0.0.1, saves the rendered PNGs here, then exits.
import http from 'node:http';
import { readFile, writeFile } from 'node:fs/promises';
import { basename, dirname, join, normalize, extname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = dirname(fileURLToPath(import.meta.url));
const types = { '.html': 'text/html', '.png': 'image/png', '.svg': 'image/svg+xml' };

http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://x');
  if (req.method === 'POST') {
    const chunks = [];
    for await (const c of req) chunks.push(c);
    const body = Buffer.concat(chunks);
    if (url.pathname === '/log') console.log(body.toString());
    else {
      const name = basename(url.searchParams.get('name'));
      await writeFile(join(root, name), body);
      console.log('saved', name, body.length);
      if (url.searchParams.has('last')) setTimeout(() => process.exit(0), 200);
    }
    return res.end();
  }
  try {
    const file = join(root, normalize(decodeURIComponent(url.pathname)));
    res.setHeader('content-type', types[extname(file)] ?? 'application/octet-stream');
    res.end(await readFile(file));
  } catch { res.statusCode = 404; res.end(); }
}).listen(8931, '127.0.0.1');
