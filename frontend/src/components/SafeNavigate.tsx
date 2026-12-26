import { Navigate, type NavigateProps } from 'react-router-dom'

export function SafeNavigate(props: NavigateProps) {
  if (typeof window === 'undefined') return null
  return <Navigate {...props} />
}
