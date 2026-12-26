import { createServer } from 'node:http'
import { createReadStream } from 'node:fs'
import { readFile, stat } from 'node:fs/promises'
import { extname, resolve, sep } from 'node:path'
import { Writable } from 'node:stream'
import { renderToPipeableStream } from 'react-dom/server'

const root = process.cwd()
const production = process.env.NODE_ENV === 'production'
const clientDirectory = resolve(root, 'dist/client')
const apiBase = (process.env.SSR_API_ORIGIN ?? 'http://localhost:8080/api/v1').replace(/\/$/, '')
const institutionCode = process.env.VITE_INSTITUTION_CODE ?? 'MMI'
const port = Number(process.env.PORT ?? 3000)
let vite
let template
let createApp

if (production) {
  template = await readFile(resolve(clientDirectory, 'index.html'), 'utf8')
  ;({ createApp } = await import('./dist/server/entry-server.js'))
} else {
  const { createServer: createViteServer } = await import('vite')
  vite = await createViteServer({
    server: { middlewareMode: true },
    appType: 'custom',
  })
}

function jsonForHtml(value) {
  return JSON.stringify(value)
    .replaceAll('<', '\\u003c')
    .replaceAll('>', '\\u003e')
    .replaceAll('&', '\\u0026')
    .replaceAll('\u2028', '\\u2028')
    .replaceAll('\u2029', '\\u2029')
}

function accessCookie(cookieHeader = '') {
  return cookieHeader.split(';').map((part) => part.trim())
    .find((part) => part.startsWith('TIMS_ACCESS_TOKEN='))
}

async function loadBootstrap(cookie) {
  if (!cookie) return { authenticated: false, bootstrap: null }
  try {
    const response = await fetch(`${apiBase}/auth/me/bootstrap`, {
      headers: {
        Cookie: cookie,
        'X-Institution-Code': institutionCode,
      },
      signal: AbortSignal.timeout(5000),
    })
    if (response.status === 401 || response.status === 403) {
      return { authenticated: false, bootstrap: null }
    }
    if (!response.ok) {
      console.error(`SSR session bootstrap returned HTTP ${response.status}`)
      return { authenticated: true, bootstrap: null }
    }
    return { authenticated: true, bootstrap: await response.json() }
  } catch (error) {
    console.error('SSR session bootstrap failed:', error)
    return { authenticated: true, bootstrap: null }
  }
}

function contentType(path) {
  return ({
    '.css': 'text/css; charset=utf-8',
    '.html': 'text/html; charset=utf-8',
    '.ico': 'image/x-icon',
    '.js': 'text/javascript; charset=utf-8',
    '.json': 'application/json; charset=utf-8',
    '.png': 'image/png',
    '.svg': 'image/svg+xml',
    '.webp': 'image/webp',
    '.woff2': 'font/woff2',
  })[extname(path)] ?? 'application/octet-stream'
}

async function serveStatic(request, response) {
  if (!production || request.method !== 'GET' && request.method !== 'HEAD') return false
  let pathname
  try {
    pathname = decodeURIComponent(new URL(request.url, 'http://localhost').pathname)
  } catch {
    response.writeHead(400).end('Bad request')
    return true
  }
  if (pathname === '/' || pathname === '/index.html') return false
  const file = resolve(clientDirectory, `.${pathname}`)
  if (!file.startsWith(`${clientDirectory}${sep}`)) {
    response.writeHead(404).end('Not found')
    return true
  }
  try {
    const details = await stat(file)
    if (!details.isFile()) return false
    response.setHeader('Content-Type', contentType(file))
    response.setHeader('Content-Length', details.size)
    if (pathname.startsWith('/assets/')) {
      response.setHeader('Cache-Control', 'public, max-age=2592000, immutable')
    }
    if (request.method === 'HEAD') response.end()
    else createReadStream(file).pipe(response)
    return true
  } catch {
    return false
  }
}

async function renderRequest(request, response) {
  if (request.method !== 'GET' && request.method !== 'HEAD') {
    response.writeHead(405, { Allow: 'GET, HEAD' }).end('Method not allowed')
    return
  }
  if (await serveStatic(request, response)) return
  const url = new URL(request.url, 'http://localhost')
  if (url.pathname === '/healthz') {
    response.writeHead(200, { 'Content-Type': 'text/plain; charset=utf-8' }).end('ok\n')
    return
  }

  const session = await loadBootstrap(accessCookie(request.headers.cookie))
  try {
    let html = template
    if (!production) {
      html = await readFile(resolve(root, 'index.html'), 'utf8')
      html = await vite.transformIndexHtml(url.pathname + url.search, html)
      ;({ createApp } = await vite.ssrLoadModule('/src/entry-server.tsx'))
    }
    const marker = '__TIMS_SSR_OUTLET__'
    const markerIndex = html.indexOf(marker)
    if (markerIndex < 0) throw new Error('The HTML template is missing the SSR outlet.')

    const stateTag = `<script id="tims-initial-state" type="application/json">${jsonForHtml(session)}</script>`
    const headClose = html.indexOf('</head>')
    if (headClose < 0) throw new Error('The HTML template is missing its closing head tag.')
    html = `${html.slice(0, headClose)}${stateTag}${html.slice(headClose)}`
    const outletIndex = html.indexOf(marker)
    const prefix = html.slice(0, outletIndex)
    const suffix = html.slice(outletIndex + marker.length)

    const stream = renderToPipeableStream(
      createApp(url.pathname + url.search, session.bootstrap, session.authenticated),
      {
        onShellReady() {
          response.statusCode = 200
          response.setHeader('Content-Type', 'text/html; charset=utf-8')
          response.setHeader('Cache-Control', 'private, no-store')
          response.setHeader('Vary', 'Cookie')
          if (request.method === 'HEAD') {
            response.end()
            stream.abort()
            return
          }
          response.write(prefix)
          const destination = new Writable({
            write(chunk, encoding, callback) {
              if (response.write(chunk, encoding)) callback()
              else response.once('drain', callback)
            },
            final(callback) {
              if (response.destroyed) {
                callback()
                return
              }
              response.end(suffix, callback)
            },
          })
          destination.on('error', (error) => {
            console.error('SSR response stream failed:', error)
            response.destroy(error)
          })
          stream.pipe(destination)
        },
        onShellError(error) {
          console.error('SSR could not render the application shell:', error)
          if (!response.headersSent) response.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' })
          response.end('The application could not be rendered.')
        },
        onError(error) {
          console.error('SSR render error:', error)
        },
      },
    )
    response.on('close', () => {
      if (!response.writableEnded) stream.abort()
    })
    const timeout = setTimeout(() => stream.abort(), 20_000)
    response.on('finish', () => clearTimeout(timeout))
  } catch (error) {
    console.error('SSR request failed:', error)
    if (!response.headersSent) response.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' })
    response.end('The application could not be rendered.')
  }
}

const server = createServer((request, response) => {
  if (vite) {
    vite.middlewares(request, response, () => {
      void renderRequest(request, response)
    })
  } else {
    void renderRequest(request, response)
  }
})

server.listen(port, '0.0.0.0', () => {
  console.log(`TIMS ${production ? 'SSR' : 'development'} server listening on port ${port}`)
})

async function close() {
  server.close()
  if (vite) await vite.close()
}

process.on('SIGINT', close)
process.on('SIGTERM', close)
