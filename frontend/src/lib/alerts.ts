import Swal from 'sweetalert2'

export async function confirmAction({
  title,
  text,
  confirmText = 'Confirm',
  cancelText = 'Cancel',
  tone = 'primary',
}: {
  title: string
  text?: string
  confirmText?: string
  cancelText?: string
  tone?: 'primary' | 'warning' | 'danger'
}): Promise<boolean> {
  const confirmButtonColor =
    tone === 'danger' ? '#b91c1c' : tone === 'warning' ? '#d97706' : '#174A84'
  const result = await Swal.fire({
    title,
    text,
    icon: tone === 'danger' ? 'error' : tone === 'warning' ? 'warning' : 'question',
    showCancelButton: true,
    confirmButtonText: confirmText,
    cancelButtonText: cancelText,
    confirmButtonColor,
    reverseButtons: true,
    focusCancel: tone === 'danger',
  })
  return result.isConfirmed
}

export async function promptInput({
  title,
  text,
  label,
  placeholder = '',
  confirmText = 'Submit',
  cancelText = 'Cancel',
  required = true,
  defaultValue = '',
  multiline = false,
  tone = 'primary',
}: {
  title: string
  text?: string
  label?: string
  placeholder?: string
  confirmText?: string
  cancelText?: string
  required?: boolean
  defaultValue?: string
  multiline?: boolean
  tone?: 'primary' | 'warning' | 'danger'
}): Promise<string | null> {
  const confirmButtonColor =
    tone === 'danger' ? '#b91c1c' : tone === 'warning' ? '#d97706' : '#174A84'
  const result = await Swal.fire({
    title,
    text,
    input: multiline ? 'textarea' : 'text',
    inputLabel: label,
    inputValue: defaultValue,
    inputPlaceholder: placeholder,
    showCancelButton: true,
    confirmButtonText: confirmText,
    cancelButtonText: cancelText,
    confirmButtonColor,
    reverseButtons: true,
    inputValidator: (value: string) => {
      if (required && !value.trim()) {
        return 'Please enter a value to continue.'
      }
      return undefined
    },
  })
  if (!result.isConfirmed) return null
  return typeof result.value === 'string' ? result.value.trim() : ''
}
