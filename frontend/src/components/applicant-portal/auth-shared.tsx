import { useState, type InputHTMLAttributes, type ReactNode } from 'react'
import { Eye, EyeOff, LockKeyhole } from 'lucide-react'

export function PasswordField({ label, icon, help, error, showToggle = true, className = 'applicant-account-wide', ...props }: InputHTMLAttributes<HTMLInputElement> & {
  label: ReactNode
  icon?: ReactNode
  help?: ReactNode
  error?: ReactNode
  showToggle?: boolean
  className?: string
}) {
  const [show, setShow] = useState(false)
  return <>
    <label className={className}>
      {label}
      <span className="login-input">
        {icon ?? <LockKeyhole size={16} aria-hidden="true" />}
        <input {...props} type={show ? 'text' : 'password'} />
        {showToggle && <button type="button" aria-label={show ? 'Hide password' : 'Show password'} onClick={() => setShow((value) => !value)} disabled={props.disabled}>
          {show ? <EyeOff size={16} /> : <Eye size={16} />}
        </button>}
      </span>
      {help && <small>{help}</small>}
    </label>
    {error && <p className="applicant-account-field-error applicant-account-wide" role="alert">{error}</p>}
  </>
}