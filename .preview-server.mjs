import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PORT = Number(process.env.DEFAULT_APP_PORT || 3000);
const HOST = '0.0.0.0';

const APK_CANDIDATES = [
  path.join(__dirname, '0_NotePDF.apk'),
  path.join(__dirname, 'SLATE.apk'),
  path.join(__dirname, 'SLATE-debug.apk'),
  path.join(__dirname, '00_SLATE_NotePDF.apk'),
  path.join(__dirname, '00_SLATE-NotePDF.apk'),
  path.join(__dirname, '00_APK', 'SLATE-NotePDF.apk'),
  path.join(__dirname, 'app', 'build', 'outputs', 'apk', 'release', 'app-release.apk'),
  path.join(__dirname, '00_app-debug.apk'),
  path.join(__dirname, '00_APK', 'app-debug.apk'),
  path.join(__dirname, 'app-debug.apk'),
  path.join(__dirname, 'app', 'build', 'outputs', 'apk', 'debug', 'app-debug.apk'),
  path.join(__dirname, '.build-outputs', 'app-debug.apk'),
];

const PUBLIC_ASSETS_DIR = path.join(__dirname, 'public', 'assets');
const OVERVIEW_VIDEO = path.join(PUBLIC_ASSETS_DIR, 'aistudio', 'App_Overview_83171517.mp4');

function findApkPath() {
  for (const candidate of APK_CANDIDATES) {
    if (fs.existsSync(candidate)) return candidate;
  }
  return null;
}

let cachedMeta = null;
function getApkMeta() {
  const apkPath = findApkPath();
  if (!apkPath) return null;
  const stat = fs.statSync(apkPath);
  const key = `${apkPath}:${stat.size}:${stat.mtimeMs}`;
  if (cachedMeta && cachedMeta.key === key) {
    return cachedMeta.value;
  }
  const hash = crypto.createHash('sha256').update(fs.readFileSync(apkPath)).digest('hex');
  const value = {
    path: apkPath,
    sizeBytes: stat.size,
    sizeMb: (stat.size / (1024 * 1024)).toFixed(2),
    sha256: hash,
    updatedAt: stat.mtime.toISOString(),
  };
  cachedMeta = { key, value };
  return value;
}

function renderHtml(apkMeta, hasVideo) {
  const apkFileName = apkMeta ? path.basename(apkMeta.path) : 'SLATE.apk';
  const apkSection = apkMeta
    ? `
      <div class="apk-card">
        <div class="apk-info">
          <div class="apk-name">${apkFileName}</div>
          <div class="apk-meta">${apkMeta.sizeMb} MB &bull; Package: <code>com.aistudio.notepdf.qrxvkm</code> &bull; minSdk 24 / targetSdk 36</div>
          <div class="apk-hash">SHA-256: <code>${apkMeta.sha256}</code></div>
        </div>
        <div class="apk-actions">
          <button type="button" id="apkDownloadBtn" class="download-btn" data-url="/${apkFileName}" data-filename="${apkFileName}" data-bytes="${apkMeta.sizeBytes}">
            Download APK (ডাউনলোড করুন)
          </button>
          <a class="secondary-link" href="/" target="_blank" rel="noopener noreferrer">
            Open in New Tab ↗
          </a>
        </div>
        <div id="downloadStatus" class="download-status" hidden>
          <div class="progress-track"><div id="progressBar" class="progress-bar"></div></div>
          <div id="statusText" class="status-text">Preparing download...</div>
        </div>
      </div>`
    : `<div class="apk-card missing">APK build not found yet. Run Gradle build to generate <code>SLATE-NotePDF.apk</code>.</div>`;

  const videoSection = hasVideo
    ? `
      <section class="card">
        <h2>App Overview</h2>
        <video controls preload="metadata" playsinline>
          <source src="/assets/aistudio/App_Overview_83171517.mp4" type="video/mp4" />
        </video>
      </section>`
    : '';

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>SLATE — Android APK Preview</title>
  <meta name="description" content="Offline-first Android PDF note-taking and annotation studio with Bangla and English UI." />
  <style>
    :root { color-scheme: light dark; }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      min-height: 100vh;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      background: light-dark(#f6f7f9, #111317);
      color: light-dark(#0f172a, #e2e8f0);
      padding: 24px;
      display: flex;
      justify-content: center;
      align-items: flex-start;
    }
    main {
      width: 100%;
      max-width: 760px;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
    .card {
      background: light-dark(#ffffff, #1a1f26);
      border: 1px solid light-dark(#e2e8f0, #2a313c);
      border-radius: 14px;
      padding: 24px;
    }
    h1 {
      margin: 0 0 8px 0;
      font-size: 1.5rem;
      font-weight: 700;
    }
    h2 {
      margin: 0 0 12px 0;
      font-size: 1.05rem;
      font-weight: 600;
    }
    .subtitle {
      margin: 0 0 18px 0;
      color: light-dark(#475569, #94a3b8);
      line-height: 1.5;
      font-size: 0.95rem;
    }
    .apk-card {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      padding: 16px;
      border-radius: 10px;
      background: light-dark(#f8fafc, #14181e);
      border: 1px solid light-dark(#cbd5e1, #334155);
    }
    .apk-name {
      font-weight: 700;
      font-size: 1rem;
      margin-bottom: 4px;
    }
    .apk-meta, .apk-hash {
      font-size: 0.82rem;
      color: light-dark(#475569, #94a3b8);
      word-break: break-all;
      margin-top: 2px;
    }
    code {
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 0.82em;
    }
    .apk-actions {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 8px;
    }
    .download-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      background: #2563eb;
      color: #ffffff;
      border: none;
      cursor: pointer;
      font-family: inherit;
      text-decoration: none;
      font-weight: 600;
      font-size: 0.9rem;
      padding: 11px 18px;
      border-radius: 8px;
      white-space: nowrap;
    }
    .download-btn:hover { background: #1d4ed8; }
    .download-btn:disabled { opacity: 0.65; cursor: wait; }
    .secondary-link {
      font-size: 0.8rem;
      color: light-dark(#2563eb, #60a5fa);
      text-decoration: none;
    }
    .secondary-link:hover { text-decoration: underline; }
    .download-status {
      width: 100%;
      display: flex;
      flex-direction: column;
      gap: 6px;
      margin-top: 4px;
    }
    .download-status[hidden] { display: none; }
    .progress-track {
      width: 100%;
      height: 6px;
      border-radius: 999px;
      background: light-dark(#e2e8f0, #2a313c);
      overflow: hidden;
    }
    .progress-bar {
      width: 0%;
      height: 100%;
      background: #2563eb;
      transition: width 120ms linear;
    }
    .status-text {
      font-size: 0.82rem;
      color: light-dark(#334155, #cbd5e1);
    }
    video {
      width: 100%;
      max-height: 440px;
      border-radius: 10px;
      background: #000;
    }
    .specs {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
      gap: 10px;
      margin: 0;
      padding: 0;
      list-style: none;
      font-size: 0.88rem;
    }
    .specs li {
      padding: 10px 12px;
      border-radius: 8px;
      background: light-dark(#f8fafc, #14181e);
      border: 1px solid light-dark(#e2e8f0, #2a313c);
    }
  </style>
</head>
<body>
  <main>
    <section class="card">
      <h1>SLATE (Android APK)</h1>
      <p class="subtitle">
        Offline-first Android PDF note-taking and annotation studio with Bangla &amp; English UI,
        PowerPoint-style page sidebar, Open-With in-place saving, OCR, and optional AI study assistance.
      </p>
      ${apkSection}
    </section>
    ${videoSection}
    <section class="card">
      <h2>Build Details</h2>
      <ul class="specs">
        <li><strong>Application ID:</strong><br/><code>com.aistudio.notepdf.qrxvkm</code></li>
        <li><strong>Version:</strong><br/><code>1.0 (versionCode 1)</code></li>
        <li><strong>Android SDK:</strong><br/><code>minSdk 24 &bull; targetSdk 36</code></li>
      </ul>
    </section>
  </main>
  <script>
    (function () {
      const btn = document.getElementById('apkDownloadBtn');
      const statusBox = document.getElementById('downloadStatus');
      const progressBar = document.getElementById('progressBar');
      const statusText = document.getElementById('statusText');
      if (!btn) return;

      btn.addEventListener('click', async function () {
        if (btn.disabled) return;
        const url = btn.getAttribute('data-url');
        const filename = btn.getAttribute('data-filename') || 'SLATE-NotePDF.apk';
        const expectedBytes = Number(btn.getAttribute('data-bytes') || 0);

        btn.disabled = true;
        btn.textContent = 'Downloading APK...';
        statusBox.hidden = false;
        progressBar.style.width = '4%';
        statusText.textContent = 'Downloading binary APK via authenticated session...';

        try {
          const response = await fetch(url, { credentials: 'include', cache: 'no-store' });
          const contentType = (response.headers.get('content-type') || '').toLowerCase();
          if (!response.ok) {
            throw new Error('HTTP ' + response.status);
          }
          if (contentType.includes('text/html')) {
            throw new Error('Proxy returned HTML instead of APK. Tap "Open in New Tab ↗" and try again.');
          }

          const total = Number(response.headers.get('content-length')) || expectedBytes || 0;
          const chunks = [];
          let received = 0;

          if (response.body && response.body.getReader) {
            const reader = response.body.getReader();
            while (true) {
              const step = await reader.read();
              if (step.done) break;
              chunks.push(step.value);
              received += step.value.byteLength;
              if (total > 0) {
                const pct = Math.min(100, Math.round((received / total) * 100));
                progressBar.style.width = pct + '%';
                statusText.textContent =
                  'Downloading: ' +
                  (received / (1024 * 1024)).toFixed(2) +
                  ' / ' +
                  (total / (1024 * 1024)).toFixed(2) +
                  ' MB (' + pct + '%)';
              }
            }
          } else {
            const buf = await response.arrayBuffer();
            chunks.push(new Uint8Array(buf));
            received = buf.byteLength;
          }

          if (chunks.length === 0 || received < 1000000) {
            throw new Error('Unexpected file size (' + received + ' bytes). Tap "Open in New Tab ↗" to download directly.');
          }
          const firstChunk = chunks[0];
          if (firstChunk.length < 2 || firstChunk[0] !== 0x50 || firstChunk[1] !== 0x4b) {
            throw new Error('Invalid APK header (not a ZIP/APK binary). Tap "Open in New Tab ↗" to download.');
          }

          const blob = new Blob(chunks, { type: 'application/vnd.android.package-archive' });
          const blobUrl = URL.createObjectURL(blob);
          const link = document.createElement('a');
          link.href = blobUrl;
          link.download = filename;
          document.body.appendChild(link);
          link.click();
          link.remove();

          progressBar.style.width = '100%';
          statusText.textContent =
            'Ready (' + (received / (1024 * 1024)).toFixed(2) + ' MB). Check your browser Downloads to install SLATE-NotePDF.apk.';
          setTimeout(function () { URL.revokeObjectURL(blobUrl); }, 60000);
        } catch (err) {
          progressBar.style.width = '0%';
          statusText.textContent = 'Download failed: ' + (err && err.message ? err.message : String(err));
        } finally {
          btn.disabled = false;
          btn.textContent = 'Download APK (ডাউনলোড করুন)';
        }
      });
    })();
  </script>
</body>
</html>`;
}

const MIME_TYPES = {
  '.mp4': 'video/mp4',
  '.pdf': 'application/pdf',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.json': 'application/json',
};

const server = http.createServer((req, res) => {
  let urlPath = '/';
  try {
    urlPath = decodeURIComponent((req.url || '/').split('?')[0]);
  } catch {
    res.writeHead(400, { 'Content-Type': 'text/plain' });
    res.end('Bad Request');
    return;
  }
  const method = req.method || 'GET';

  if (method !== 'GET' && method !== 'HEAD') {
    res.writeHead(405, { 'Content-Type': 'text/plain' });
    res.end('Method Not Allowed');
    return;
  }

  if (urlPath === '/health' || urlPath === '/healthz') {
    const body = JSON.stringify({ status: 'ok', framework: 'android' });
    res.writeHead(200, { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body) });
    res.end(method === 'HEAD' ? undefined : body);
    return;
  }

  if (
    urlPath === '/0_NotePDF.apk' ||
    urlPath === '/SLATE.apk' ||
    urlPath === '/SLATE-debug.apk' ||
    urlPath === '/SLATE-NotePDF.apk' ||
    urlPath === '/00_SLATE_NotePDF.apk' ||
    urlPath === '/00_SLATE-NotePDF.apk' ||
    urlPath === '/app-release.apk' ||
    urlPath === '/app-debug.apk'
  ) {
    const apkPath = findApkPath();
    if (!apkPath) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.end('APK not found');
      return;
    }
    const stat = fs.statSync(apkPath);
    const downloadName = path.basename(apkPath);
    const range = req.headers.range;
    if (range && method === 'GET') {
      const m = /^bytes=(\d*)-(\d*)$/.exec(range);
      if (m) {
        const start = m[1] ? Number(m[1]) : 0;
        const end = m[2] ? Math.min(Number(m[2]), stat.size - 1) : stat.size - 1;
        if (start <= end && start < stat.size) {
          res.writeHead(206, {
            'Content-Range': `bytes ${start}-${end}/${stat.size}`,
            'Accept-Ranges': 'bytes',
            'Content-Length': end - start + 1,
            'Content-Type': 'application/vnd.android.package-archive',
            'Content-Disposition': `attachment; filename="${downloadName}"`,
            'Cache-Control': 'no-cache',
          });
          const stream = fs.createReadStream(apkPath, { start, end });
          stream.on('error', () => res.destroy());
          stream.pipe(res);
          return;
        }
      }
    }
    res.writeHead(200, {
      'Content-Type': 'application/vnd.android.package-archive',
      'Content-Length': stat.size,
      'Accept-Ranges': 'bytes',
      'Content-Disposition': `attachment; filename="${downloadName}"`,
      'Cache-Control': 'no-cache',
    });
    if (method === 'HEAD') {
      res.end();
      return;
    }
    const stream = fs.createReadStream(apkPath);
    stream.on('error', () => res.destroy());
    stream.pipe(res);
    return;
  }

  if (urlPath.startsWith('/assets/')) {
    const rel = urlPath.slice('/assets/'.length);
    const resolved = path.resolve(PUBLIC_ASSETS_DIR, rel);
    if (!resolved.startsWith(PUBLIC_ASSETS_DIR + path.sep) || !fs.existsSync(resolved) || fs.statSync(resolved).isDirectory()) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.end('Not Found');
      return;
    }
    const stat = fs.statSync(resolved);
    const ext = path.extname(resolved).toLowerCase();
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';
    const range = req.headers.range;
    if (range && method === 'GET') {
      const m = /^bytes=(\d*)-(\d*)$/.exec(range);
      if (m) {
        const start = m[1] ? Number(m[1]) : 0;
        const end = m[2] ? Math.min(Number(m[2]), stat.size - 1) : stat.size - 1;
        if (start <= end && start < stat.size) {
          res.writeHead(206, {
            'Content-Range': `bytes ${start}-${end}/${stat.size}`,
            'Accept-Ranges': 'bytes',
            'Content-Length': end - start + 1,
            'Content-Type': contentType,
          });
          fs.createReadStream(resolved, { start, end }).pipe(res);
          return;
        }
      }
    }
    res.writeHead(200, {
      'Content-Type': contentType,
      'Content-Length': stat.size,
      'Accept-Ranges': 'bytes',
    });
    if (method === 'HEAD') {
      res.end();
      return;
    }
    fs.createReadStream(resolved).pipe(res);
    return;
  }

  if (urlPath === '/' || urlPath === '/index.html') {
    const html = renderHtml(getApkMeta(), fs.existsSync(OVERVIEW_VIDEO));
    res.writeHead(200, {
      'Content-Type': 'text/html; charset=utf-8',
      'Content-Length': Buffer.byteLength(html),
      'Cache-Control': 'no-cache',
    });
    res.end(method === 'HEAD' ? undefined : html);
    return;
  }

  res.writeHead(404, { 'Content-Type': 'text/plain' });
  res.end('Not Found');
});

server.listen(PORT, HOST, () => {
  console.log(`NotePDF preview server listening on http://${HOST}:${PORT}`);
});
