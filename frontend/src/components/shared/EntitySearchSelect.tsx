import { useEffect, useId, useRef, useState, type KeyboardEvent } from 'react'
import { admissionsApi } from '../../admissions-api'

export type StudentSearchOption = {
  id: string
  studentNumber: string
  firstName: string
  lastName: string
  email?: string
  status?: string
}

export type EntitySelectOption = {
  value: string
  label: string
  detail?: string
}

export function EntitySearchSelect({
  label,
  name,
  value: controlledValue,
  options,
  onChange,
  required = false,
  disabled = false,
  placeholder = 'Search and select',
  emptyMessage = 'No matching options.',
  onSearch,
}: {
  label: string
  name: string
  value?: string
  options: EntitySelectOption[]
  onChange?: (value: string) => void
  required?: boolean
  disabled?: boolean
  placeholder?: string
  emptyMessage?: string
  onSearch?: (query: string) => void
}) {
  const id = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [activeIndex, setActiveIndex] = useState(-1)
  const [uncontrolledValue, setUncontrolledValue] = useState('')
  const value = controlledValue ?? uncontrolledValue
  const selected = options.find((option) => option.value === value)
  const normalizedQuery = query.trim().toLocaleLowerCase()
  const matches = options.filter((option) =>
    `${option.label} ${option.detail ?? ''}`.toLocaleLowerCase().includes(normalizedQuery))

  const select = (option: EntitySelectOption) => {
    if (controlledValue === undefined) setUncontrolledValue(option.value)
    onChange?.(option.value)
    setQuery('')
    setOpen(false)
    setActiveIndex(-1)
    inputRef.current?.setCustomValidity('')
  }

  const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      setOpen(true)
      setActiveIndex((current) => Math.min(current + 1, matches.length - 1))
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setOpen(true)
      setActiveIndex((current) => Math.max(current - 1, 0))
    } else if (event.key === 'Enter' && open && matches[activeIndex]) {
      event.preventDefault()
      select(matches[activeIndex])
    } else if (event.key === 'Escape') {
      setOpen(false)
      setQuery('')
    }
  }

  return <div className="live-field entity-search-field">
    <label htmlFor={id}>{label}</label>
    <input type="hidden" name={name} value={value} />
    <div className="entity-search-control">
      <input
        ref={inputRef}
        id={id}
        role="combobox"
        aria-autocomplete="list"
        aria-expanded={open}
        aria-controls={`${id}-options`}
        aria-activedescendant={open && activeIndex >= 0 ? `${id}-option-${activeIndex}` : undefined}
        autoComplete="off"
        value={open ? query : selected?.label ?? ''}
        placeholder={placeholder}
        required={required && !value}
        disabled={disabled}
        onFocus={() => { setOpen(true); setQuery(''); setActiveIndex(-1); onSearch?.('') }}
        onBlur={() => setOpen(false)}
        onChange={(event) => {
          setQuery(event.target.value)
          setOpen(true)
          setActiveIndex(-1)
          onSearch?.(event.target.value)
          if (controlledValue === undefined) setUncontrolledValue('')
          onChange?.('')
          if (required) event.currentTarget.setCustomValidity('Select an option from the list.')
        }}
        onInvalid={(event) => {
          if (required && !value) event.currentTarget.setCustomValidity('Select an option from the list.')
        }}
        onKeyDown={handleKeyDown}
      />
      {open && <div className="entity-search-options" id={`${id}-options`} role="listbox" aria-label={`${label} options`}>
        {matches.length
          ? matches.map((option, index) => <button
            type="button"
            role="option"
            aria-selected={option.value === value}
            id={`${id}-option-${index}`}
            key={option.value}
            onMouseDown={(event) => event.preventDefault()}
            onClick={() => select(option)}
          >
            <strong>{option.label}</strong>{option.detail && <small>{option.detail}</small>}
          </button>)
          : <span>{emptyMessage}</span>}
      </div>}
    </div>
  </div>
}

export function StudentSearchSelect({
  label,
  name,
  onSelect,
  lookup,
  selectedStudent: controlledStudent,
  required = false,
  placeholder = 'Search by student name, number, or email',
}: {
  label: string
  name: string
  onSelect?: (student: StudentSearchOption | null) => void
  lookup?: (query: string) => Promise<StudentSearchOption[]>
  selectedStudent?: StudentSearchOption | null
  required?: boolean
  placeholder?: string
}) {
  const id = useId()
  const [query, setQuery] = useState('')
  const [uncontrolledStudent, setUncontrolledStudent] = useState<StudentSearchOption | null>(null)
  const selected = controlledStudent === undefined ? uncontrolledStudent : controlledStudent
  const [rows, setRows] = useState<StudentSearchOption[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [activeIndex, setActiveIndex] = useState(-1)
  const search = query.trim()

  useEffect(() => {
    let active = true
    setError('')
    if (selected || search.length < 2) {
      setRows([])
      setLoading(false)
      return () => { active = false }
    }
    setLoading(true)
    const timer = window.setTimeout(() => {
      void (lookup
        ? lookup(search)
        : admissionsApi.students(search, '', 0, 10).then((page) => page.content))
        .then((students) => { if (active) setRows(students) })
        .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : 'Student records could not be searched.') })
        .finally(() => { if (active) setLoading(false) })
    }, 220)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [lookup, search, selected])

  const choose = (student: StudentSearchOption) => {
    if (controlledStudent === undefined) setUncontrolledStudent(student)
    setQuery('')
    setRows([])
    setActiveIndex(-1)
    onSelect?.(student)
  }

  const clear = () => {
    if (controlledStudent === undefined) setUncontrolledStudent(null)
    setQuery('')
    setRows([])
    setActiveIndex(-1)
    onSelect?.(null)
  }

  const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      setActiveIndex((current) => Math.min(current + 1, rows.length - 1))
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setActiveIndex((current) => Math.max(current - 1, 0))
    } else if (event.key === 'Enter' && rows[activeIndex]) {
      event.preventDefault()
      choose(rows[activeIndex])
    } else if (event.key === 'Escape') {
      setRows([])
      setActiveIndex(-1)
    }
  }

  return <div className="live-field entity-search-field">
    <label htmlFor={id}>{label}</label>
    <input type="hidden" name={name} value={selected?.id ?? ''} />
    {selected
      ? <div className="entity-search-selected">
        <span><strong>{selected.firstName} {selected.lastName}</strong><small>{selected.studentNumber}{selected.email ? ` · ${selected.email}` : ''}</small></span>
        <button type="button" className="ui-button ui-button-ghost ui-button-sm" onClick={clear}>Change</button>
      </div>
      : <div className="entity-search-control">
        <input
          id={id}
          role="combobox"
          aria-autocomplete="list"
          aria-expanded={search.length >= 2}
          aria-controls={`${id}-options`}
          aria-activedescendant={activeIndex >= 0 ? `${id}-option-${activeIndex}` : undefined}
          autoComplete="off"
          value={query}
          placeholder={placeholder}
          required={required}
          onChange={(event) => { setQuery(event.target.value); setActiveIndex(-1) }}
          onKeyDown={handleKeyDown}
        />
        {search.length < 2 && <span className="entity-search-hint">Enter at least 2 characters to search.</span>}
        {search.length >= 2 && <div className="entity-search-options" id={`${id}-options`} role="listbox" aria-label={`${label} suggestions`}>
          {loading ? <span role="status">Searching students…</span>
            : error ? <span role="alert">{error}</span>
              : rows.length ? rows.map((student, index) => <button type="button" role="option" aria-selected={index === activeIndex} id={`${id}-option-${index}`} key={student.id} onMouseEnter={() => setActiveIndex(index)} onMouseDown={(event) => event.preventDefault()} onClick={() => choose(student)}>
                <strong>{student.firstName} {student.lastName}</strong>
                <small>{[student.studentNumber, student.email, student.status?.replace(/_/g, ' ')].filter(Boolean).join(' · ')}</small>
              </button>)
                : <span>No students match this search.</span>}
        </div>}
      </div>}
  </div>
}
