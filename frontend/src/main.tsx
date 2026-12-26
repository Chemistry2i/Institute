import { StrictMode } from 'react'
import { createRoot, hydrateRoot } from 'react-dom/client'
import App from './App'
import { clearStaffToken, saveStaffSession, type ApiSessionBootstrap } from './admissions-api'

const root = document.getElementById('root')
if (!root) throw new Error('The application root element is missing.')

const bootstrapElement = document.getElementById('tims-initial-state')
const initialState = bootstrapElement?.textContent
  ? JSON.parse(bootstrapElement.textContent) as {
    authenticated: boolean
    bootstrap: ApiSessionBootstrap | null
  }
  : null

if (initialState?.authenticated) saveStaffSession(true)
else clearStaffToken()

const application = <StrictMode>
  <App initialBootstrap={initialState?.bootstrap ?? null} />
</StrictMode>

if (root.hasChildNodes()) hydrateRoot(root, application)
else createRoot(root).render(application)
