// Serveur statique minimal pour l'application Angular (build production),
// avec fallback SPA (toutes les routes inconnues → index.html).
// Node natif, aucune dépendance. Le config Playwright le lance via `webServer`.

import { createServer } from 'node:http';
import { stat, readFile } from 'node:fs/promises';
import { join, normalize, extname, resolve } from 'node:path';

const PORT = Number(process.env.E2E_PORT ?? 4321);
// Le cwd lors de l'exécution du webServer est le répertoire du config (frontend/).
const DIST = resolve(process.cwd(), process.env.E2E_DIST ?? join('dist', 'frontend', 'browser'));

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.map': 'application/json; charset=utf-8',
  '.ico': 'image/x-icon',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.webp': 'image/webp',
  '.txt': 'text/plain; charset=utf-8',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2'
};

const server = createServer(async (req, res) => {
  try {
    const path = (req.url ?? '/').split('?')[0];
    let filePath = normalize(join(DIST, path === '/' ? 'index.html' : path));
    // Garde anti path-traversal
    if (!filePath.startsWith(normalize(DIST))) {
      res.writeHead(403);
      res.end('Forbidden');
      return;
    }

    let st;
    try {
      st = await stat(filePath);
    } catch {
      st = null;
    }

    // Fallback SPA : un chemin non-resolu (route Angular client-side) sert index.html
    if (!st || st.isDirectory()) {
      filePath = join(DIST, 'index.html');
    }

    const data = await readFile(filePath);
    res.writeHead(200, { 'Content-Type': MIME[extname(filePath)] ?? 'application/octet-stream' });
    res.end(data);
  } catch {
    res.writeHead(500);
    res.end('Internal server error');
  }
});

server.listen(PORT, () => {
  console.log(`[e2e] serveur statique sur http://localhost:${PORT} (dist : ${DIST})`);
});
