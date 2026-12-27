import { useEffect, useRef, useState } from 'react'
import {
  getCountries,
  getCountryCallingCode,
  parsePhoneNumberFromString,
  type CountryCode,
} from 'libphonenumber-js/min'

const countryNames = new Intl.DisplayNames(['en'], { type: 'region' })
export const phoneCountries = getCountries()
  .map((code) => ({
    code,
    name: countryNames.of(code) ?? code,
    callingCode: getCountryCallingCode(code),
  }))
  .sort((left, right) => left.name.localeCompare(right.name))

export function splitPhoneNumber(value: string, defaultCountry: CountryCode = 'UG') {
  const parsed = parsePhoneNumberFromString(value.trim(), defaultCountry)
  if (parsed) {
    return {
      country: parsed.country ?? defaultCountry,
      number: parsed.nationalNumber,
    }
  }
  return { country: defaultCountry, number: value.trim() }
}

function formatPhoneNumber(country: CountryCode, number: string) {
  const trimmedNumber = number.trim()
  if (!trimmedNumber) return ''
  const parsed = parsePhoneNumberFromString(trimmedNumber, country)
  if (parsed) return parsed.number
  if (trimmedNumber.startsWith('+')) return trimmedNumber.replace(/[^\d+]/g, '')
  const digits = trimmedNumber.replace(/\D/g, '')
  return digits ? `+${getCountryCallingCode(country)}${digits}` : ''
}

export function PhoneNumberInput({
  value,
  defaultValue,
  onChange,
  name,
  defaultCountry = 'UG',
  placeholder = 'e.g. 700 123 456',
  required = false,
  disabled = false,
  autoComplete = 'tel-national',
  className = '',
}: {
  value?: string
  defaultValue?: string
  onChange?: (value: string) => void
  name?: string
  defaultCountry?: CountryCode
  placeholder?: string
  required?: boolean
  disabled?: boolean
  autoComplete?: string
  className?: string
}) {
  const [uncontrolledValue, setUncontrolledValue] = useState(defaultValue ?? '')
  const currentValue = value ?? uncontrolledValue
  const initialParts = splitPhoneNumber(currentValue, defaultCountry)
  const [country, setCountry] = useState<CountryCode>(initialParts.country)
  const [number, setNumber] = useState(initialParts.number)
  const lastEmittedValue = useRef(currentValue)
  const phoneInputRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    if (currentValue === lastEmittedValue.current) return
    const parts = splitPhoneNumber(currentValue, defaultCountry)
    setCountry(parts.country)
    setNumber(parts.number)
    lastEmittedValue.current = currentValue
  }, [currentValue, defaultCountry])

  useEffect(() => {
    const form = phoneInputRef.current?.form
    if (!form || value !== undefined) return
    const reset = () => {
      const initialValue = defaultValue ?? ''
      const parts = splitPhoneNumber(initialValue, defaultCountry)
      setUncontrolledValue(initialValue)
      setCountry(parts.country)
      setNumber(parts.number)
      lastEmittedValue.current = initialValue
    }
    form.addEventListener('reset', reset)
    return () => form.removeEventListener('reset', reset)
  }, [defaultCountry, defaultValue, value])

  const updateValue = (nextCountry: CountryCode, nextNumber: string) => {
    const nextValue = formatPhoneNumber(nextCountry, nextNumber)
    lastEmittedValue.current = nextValue
    if (value === undefined) setUncontrolledValue(nextValue)
    onChange?.(nextValue)
  }

  return <div className={`phone-number-fields ${className}`.trim()}>
    {name && <input type="hidden" name={name} value={currentValue} />}
    <select
      aria-label="Phone country calling code"
      value={country}
      disabled={disabled}
      onChange={(event) => {
        const nextCountry = event.target.value as CountryCode
        setCountry(nextCountry)
        updateValue(nextCountry, number)
      }}
    >
      {phoneCountries.map((option) => <option key={option.code} value={option.code}>
        {option.code} +{option.callingCode} · {option.name}
      </option>)}
    </select>
    <input
      ref={phoneInputRef}
      type="tel"
      autoComplete={autoComplete}
      inputMode="tel"
      placeholder={placeholder}
      aria-label="Personal phone number"
      value={number}
      required={required}
      disabled={disabled}
      onChange={(event) => {
        setNumber(event.target.value)
        updateValue(country, event.target.value)
      }}
    />
  </div>
}
