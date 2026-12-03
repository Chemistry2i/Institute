import { useMemo, useState } from 'react'
import { Building2, ClipboardList, Download, FileText, PackageCheck, Search, ShieldCheck, Truck, UsersRound, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { useAppContext } from '../app-context'
import { admissionsApi } from '../admissions-api'
import { adminNavigationItems, navigationItems, roles, type Permission, type RoleName } from '../data'
import { Badge, Button, Card } from './ui'

const permissionLabels: Record<Permission, string> = {
  'dashboard.view': 'View institutional dashboard',
  'admissions.view': 'Review admissions and matriculation',
  'students.view': 'View and manage student records',
  'students.manage': 'Manage student contacts and submit lifecycle requests',
  'students.lifecycle.approve': 'Approve student lifecycle requests',
  'students.documents.verify': 'Verify student documents',
  'student:account:link': 'Link or unlink verified student accounts',
  'student:self:profile:read': 'Read the authenticated student profile',
  'student:self:profile:write': 'Update the authenticated student profile',
  'student:self:read': 'Read the authenticated student academic records',
  'student:self:registration:write': 'Manage the authenticated student registrations',
  'student:self:learning:write': 'Submit work for the authenticated student assignments',
  'student:self:documents': 'Upload and read the authenticated student documents',
  'student:sponsor:self:manage': 'Manage the authenticated student sponsor consent',
  'student:sponsor:self:read': 'Read students who consented to share with this sponsor',
  'finance:self:read': 'Read the authenticated student finance statement',
  'documents:self:request': 'Request and read the authenticated student documents',
  'communications:self:preferences': 'Manage the authenticated student notification preferences',
  'operations:read': 'Read operational records',
  'operations:write': 'Manage operational records',
  'academics.view': 'Manage academic structure',
  'registration.view': 'Manage registration and enrollment',
  'timetabling.view': 'Manage teaching schedules',
  'attendance.view': 'Manage attendance records',
  'examinations.view': 'Manage assessments and results',
  'finance.view': 'View finance and student accounts',
  'finance.approve': 'Approve financial adjustments, refunds, and reversals',
  'scholarships.view': 'View scholarships and sponsor allocations',
  'scholarships.manage': 'Manage scholarship programs and applications',
  'scholarships.approve': 'Approve or reject scholarship applications',
  'learning.view': 'View course spaces and learning records',
  'learning.write': 'Manage resources and assignments in assigned course spaces',
  'learning.manage': 'Manage learning across all course spaces',
  'learning.grade': 'Review and grade assignment submissions',
  'library.view': 'Manage library services',
  'staff.view': 'Manage staff and HR',
  'staff.manage': 'Manage staff profiles, roles, and account status',
  'accommodation.view': 'Manage residences and accommodation',
  'accommodation.write': 'Manage rooms, housing applications, and maintenance',
  'accommodation.manage': 'Check residents in and out',
  'student:self:accommodation:write': 'Submit or withdraw personal housing requests',
  'internship.view': 'Manage internships and research',
  'internship.manage': 'Manage internship hosts, placements, and research assignments',
  'internship.review': 'Review placement requests, logbooks, and research proposals',
  'internship.supervise': 'Supervise assigned placements and research projects',
  'internship.ethics': 'Review research ethics submissions and decisions',
  'student:self:internship:write': 'Submit internship requests, logbooks, and research proposals',
  'welfare.view': 'Manage restricted student support',
  'welfare.manage': 'Manage confidential welfare cases, appointments, referrals, and follow-ups',
  'welfare.assigned': 'View and update welfare cases assigned to you',
  'student:self:welfare:write': 'Submit confidential welfare and appointment requests',
  'student:self:quality:write': 'Submit eligible quality surveys and course evaluations',
  'graduation.view': 'Manage graduation and alumni',
  'graduation.manage': 'Manage candidate eligibility, clearance, and ceremony workflows',
  'graduation.alumni.manage': 'Manage alumni profiles and engagement records',
  'communications.view': 'Manage institutional communications',
  'communications.read': 'Read notification delivery records',
  'communications.write': 'Create and retry notifications and campaigns',
  'communications.approve': 'Independently approve institutional campaigns',
  'quality.view': 'Manage quality assurance',
  'quality.manage': 'Manage evaluations, programme reviews, evidence, and improvement actions',
  'quality.review': 'Make independent review and verification decisions',
  'quality.publish': 'Publish aggregated survey results',
  'procurement.view': 'Manage procurement and inventory',
  'procurement.manage': 'Manage suppliers, requisitions, and inventory records',
  'procurement.approve': 'Approve and reject procurement requisitions',
  'procurement.receive': 'Receive purchase order deliveries',
  'procurement.stock': 'Issue and adjust inventory stock',
  'procurement.assets': 'Manage institutional asset records',
  'administration.manage': 'Manage system administration and audit',
  'administration.read': 'Read system health and integration configuration',
  'audit.read': 'Read tenant audit events',
  'reports.view': 'View and export reports',
  'users.manage': 'Manage users and roles',
  'settings.manage': 'Manage institution settings',
}

const allPermissions = [...navigationItems, ...adminNavigationItems,
  { label: 'Read integration configuration', href: '/administration/jobs-integrations', icon: ShieldCheck, permission: 'administration.read' as const },
  { label: 'Read audit log', href: '/administration/audit-log', icon: ShieldCheck, permission: 'audit.read' as const },
  { label: 'Manage student lifecycle', href: '/students/lifecycle', icon: UsersRound, permission: 'students.manage' as const },
  { label: 'Approve student lifecycle', href: '/students/lifecycle', icon: ShieldCheck, permission: 'students.lifecycle.approve' as const },
  { label: 'Verify student documents', href: '/students/documents', icon: FileText, permission: 'students.documents.verify' as const },
  { label: 'Manage staff and employment status', href: '/staff', icon: UsersRound, permission: 'staff.manage' as const },
  { label: 'Approve financial actions', href: '/finance/refunds', icon: ShieldCheck, permission: 'finance.approve' as const },
  { label: 'Manage scholarship programs and applications', href: '/scholarships/awards', icon: FileText, permission: 'scholarships.manage' as const },
  { label: 'Approve scholarship applications', href: '/scholarships/applications', icon: ShieldCheck, permission: 'scholarships.approve' as const },
  { label: 'Manage learning across all course spaces', href: '/learning/courses', icon: FileText, permission: 'learning.manage' as const },
  { label: 'Manage assigned course learning', href: '/learning/courses', icon: FileText, permission: 'learning.write' as const },
  { label: 'Grade learning submissions', href: '/learning/submissions', icon: ShieldCheck, permission: 'learning.grade' as const },
  { label: 'Submit assignment work', href: '/student/learning', icon: FileText, permission: 'student:self:learning:write' as const },
  { label: 'Manage residence inventory and applications', href: '/accommodation', icon: FileText, permission: 'accommodation.write' as const },
  { label: 'Manage accommodation check-in and check-out', href: '/accommodation/allocations', icon: ShieldCheck, permission: 'accommodation.manage' as const },
  { label: 'Submit personal housing requests', href: '/student/accommodation', icon: FileText, permission: 'student:self:accommodation:write' as const },
  { label: 'Manage internships and research', href: '/internship', icon: FileText, permission: 'internship.manage' as const },
  { label: 'Review internship and research work', href: '/internship/logbooks', icon: ShieldCheck, permission: 'internship.review' as const },
  { label: 'Supervise assigned internships and research', href: '/internship/placements', icon: UsersRound, permission: 'internship.supervise' as const },
  { label: 'Review research ethics decisions', href: '/internship/research', icon: ShieldCheck, permission: 'internship.ethics' as const },
  { label: 'Submit student internship and research work', href: '/student/internship', icon: FileText, permission: 'student:self:internship:write' as const },
  { label: 'Manage confidential welfare support', href: '/welfare', icon: UsersRound, permission: 'welfare.manage' as const },
  { label: 'Access assigned welfare cases', href: '/welfare/cases', icon: ShieldCheck, permission: 'welfare.assigned' as const },
  { label: 'Submit student welfare requests', href: '/student/welfare', icon: FileText, permission: 'student:self:welfare:write' as const },
  { label: 'Manage quality assurance', href: '/quality', icon: ClipboardList, permission: 'quality.manage' as const },
  { label: 'Make independent quality decisions', href: '/quality/programme-reviews', icon: ShieldCheck, permission: 'quality.review' as const },
  { label: 'Publish quality survey results', href: '/quality/surveys', icon: FileText, permission: 'quality.publish' as const },
  { label: 'Submit student quality surveys', href: '/student/quality-surveys', icon: FileText, permission: 'student:self:quality:write' as const },
  { label: 'Manage procurement and inventory', href: '/procurement', icon: ClipboardList, permission: 'procurement.manage' as const },
  { label: 'Approve institutional campaigns', href: '/communications/broadcasts', icon: ShieldCheck, permission: 'communications.approve' as const },
  { label: 'Approve procurement requisitions', href: '/procurement/requisitions', icon: ShieldCheck, permission: 'procurement.approve' as const },
  { label: 'Receive purchase order deliveries', href: '/procurement/requisitions', icon: Truck, permission: 'procurement.receive' as const },
  { label: 'Issue and adjust inventory stock', href: '/procurement/inventory', icon: PackageCheck, permission: 'procurement.stock' as const },
  { label: 'Manage institutional asset records', href: '/procurement/assets', icon: Building2, permission: 'procurement.assets' as const },
]

export function UsersRolesPage() {
  const { role, setRole } = useAppContext()
  const [query, setQuery] = useState('')
  const [inviteOpen, setInviteOpen] = useState(false)
  const [inviting, setInviting] = useState(false)
  const [comparisonRole, setComparisonRole] = useState<RoleName>('Academic Registrar')
  const currentRole = roles.find((item) => item.name === role) ?? roles[0]
  const comparedRole = roles.find((item) => item.name === comparisonRole) ?? roles[0]
  const filteredRoles = roles.filter((item) => `${item.name} ${item.description}`.toLowerCase().includes(query.toLowerCase()))
  const permissionMetrics = useMemo(() => ({
    granted: currentRole.permissions.length,
    total: allPermissions.length,
    privileged: currentRole.permissions.filter((permission) => ['users.manage', 'settings.manage', 'administration.manage'].includes(permission)).length,
  }), [currentRole])

  const exportMatrix = () => {
    const matrix = allPermissions.map((item) => ({
      permission: item.permission,
      label: permissionLabels[item.permission],
      selectedRoleGranted: currentRole.permissions.includes(item.permission),
      comparisonRoleGranted: comparedRole.permissions.includes(item.permission),
    }))
    const blob = new Blob([JSON.stringify({ role: currentRole.name, comparisonRole: comparedRole.name, matrix }, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${currentRole.shortName.toLowerCase()}-permission-matrix.json`
    link.rel = 'noopener'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
    toast.success('Permission matrix exported.')
  }

  const submitInvite = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (inviting) return
    const form = new FormData(event.currentTarget)
    setInviting(true)
    try {
      const result = await admissionsApi.inviteUser({
        email: String(form.get('email')),
        firstName: String(form.get('firstName')),
        lastName: String(form.get('lastName')),
        roleName: String(form.get('roleName')),
      })
      toast.success(result.message)
      setInviteOpen(false)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The invitation could not be sent.')
    } finally {
      setInviting(false)
    }
  }

  return <>
    <div className="module-toolbar">
      <label className="toolbar-search"><Search size={16} /><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search roles and templates" aria-label="Search roles" /></label>
      <div className="toolbar-actions"><Button type="button" variant="outline" size="sm" onClick={exportMatrix}><Download size={15} /> Export matrix</Button><Button type="button" size="sm" onClick={() => setInviteOpen(true)}><UsersRound size={15} /> Invite user</Button></div>
    </div>
    {inviteOpen && <Card className="user-invite-card"><div className="table-card-head"><div><h2>Invite a user</h2><p>They’ll receive an activation link by email.</p></div><button type="button" className="icon-button" onClick={() => setInviteOpen(false)} aria-label="Close invitation form"><X size={17} /></button></div><form className="identity-fields" onSubmit={(event) => void submitInvite(event)}><label>First name<input name="firstName" required maxLength={80} /></label><label>Last name<input name="lastName" required maxLength={80} /></label><label>Institutional email<input name="email" type="email" required maxLength={180} /></label><label>Role<select name="roleName" required><option value="ADMISSIONS_OFFICER">Admissions Officer</option><option value="QUALITY_ASSURANCE_OFFICER">Quality Assurance Officer</option><option value="PROCUREMENT_OFFICER">Procurement Officer</option><option value="COMMUNICATIONS_OFFICER">Communications Officer</option><option value="STUDENT_REGISTRAR">Student Registrar</option><option value="STUDENT_LIFECYCLE_APPROVER">Student Lifecycle Approver</option><option value="STUDENT_DOCUMENT_VERIFIER">Student Document Verifier</option><option value="PARENT_SPONSOR">Parent / Sponsor</option><option value="SUPER_ADMINISTRATOR">Super Administrator</option></select></label><div className="settings-actions"><Button type="button" variant="ghost" onClick={() => setInviteOpen(false)}>Cancel</Button><Button type="submit" loading={inviting} disabled={inviting}>{inviting ? 'Sending invite…' : 'Send invitation'}</Button></div></form></Card>}
    <div className="users-layout">
      <Card className="roles-card"><div className="table-card-head"><div><h2>Role templates</h2><p>{filteredRoles.length} of {roles.length} templates</p></div><ShieldCheck size={19} className="header-icon" /></div><div className="role-list">{filteredRoles.map((item) => <button type="button" className={`role-list-item ${item.name === role ? 'selected' : ''}`} key={item.name} onClick={() => { setRole(item.name); toast.success(`Previewing ${item.name}`) }}><span className="role-avatar" style={{ background: item.color }}>{item.shortName}</span><span><strong>{item.name}</strong><small>{item.description}</small><small>{item.permissions.length} of {allPermissions.length} permissions granted</small></span><span aria-hidden="true">›</span></button>)}</div></Card>
  <Card className="permission-card"><div className="table-card-head"><div><div className="eyebrow">Currently previewing</div><h2>{currentRole.name}</h2><p>{permissionMetrics.granted} permissions granted · {permissionMetrics.privileged} privileged grants</p></div><Badge tone="success">Active template</Badge></div>
        <div className="role-comparison-control"><label>Compare with<select value={comparisonRole} onChange={(event) => setComparisonRole(event.target.value as RoleName)}>{roles.map((item) => <option key={item.name}>{item.name}</option>)}</select></label></div>
        <div className="permission-grid">{allPermissions.map((item) => {
          const granted = currentRole.permissions.includes(item.permission)
          const comparisonGranted = comparedRole.permissions.includes(item.permission)
          return <div className={`permission-row ${granted ? '' : 'permission-row-denied'}`} key={item.permission}><span className={`permission-check ${granted ? '' : 'permission-check-denied'}`}><ShieldCheck size={13} /></span><span><strong>{permissionLabels[item.permission]}</strong><small>{item.permission}</small></span><span className={`permission-state ${granted ? '' : 'permission-state-denied'}`}>{granted ? 'Granted' : 'Not granted'}</span><span className="permission-comparison-state">{comparisonGranted ? 'Compare: yes' : 'Compare: no'}</span></div>
        })}</div>
        <div className="permission-note"><ShieldCheck size={16} /><span>This preview uses the same permission IDs as navigation. Server-side authorization must enforce these grants when the API is connected.</span></div>
      </Card>
    </div>
  </>
}
