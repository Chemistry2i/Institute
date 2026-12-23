import { useState, type InputHTMLAttributes, type ReactNode } from 'react'
import { Eye, EyeOff, LockKeyhole } from 'lucide-react'

export function PasswordField({ label, icon, help, helpId, error, showToggle = true, className = 'applicant-account-wide', show, onShowChange, ...props }: InputHTMLAttributes<HTMLInputElement> & {
  label: ReactNode
  icon?: ReactNode
  help?: ReactNode
  helpId?: string
  error?: ReactNode
  showToggle?: boolean
  className?: string
  show?: boolean
  onShowChange?: (show: boolean) => void
}) {
  const [internalShow, setInternalShow] = useState(false)
  const isShown = show ?? internalShow
  const toggle = () => {
    const next = !isShown
    if (onShowChange) onShowChange(next)
    else setInternalShow(next)
  }
  return <>
    <label className={className}>
      {label}
      <span className="login-input">
        {icon ?? <LockKeyhole size={16} aria-hidden="true" />}
        <input {...props} type={isShown ? 'text' : 'password'} />
        {showToggle && <button type="button" aria-label={isShown ? 'Hide password' : 'Show password'} onClick={toggle} disabled={props.disabled}>
          {isShown ? <EyeOff size={16} /> : <Eye size={16} />}
        </button>}
      </span>
      {help && <small id={helpId}>{help}</small>}
    </label>
    {error && <p className="applicant-account-field-error applicant-account-wide" role="alert">{error}</p>}
  </>
}