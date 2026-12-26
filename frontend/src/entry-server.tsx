import App from './App'
import type { ApiSessionBootstrap } from './admissions-api'

export function createApp(
  location: string,
  initialBootstrap: ApiSessionBootstrap | null,
  authenticated: boolean,
) {
  return <App
    location={location}
    initialBootstrap={initialBootstrap}
    authenticated={authenticated}
  />
}
