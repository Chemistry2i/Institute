import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import {
  ArrowRight,
  ArrowUp,
  Award,
  BadgeCheck,
  BookOpen,
  CalendarDays,
  CheckCircle2,
  ChevronDown,
  ClipboardList,
  Clock,
  CreditCard,
  FileText,
  Filter,
  GraduationCap,
  Headphones,
  HelpCircle,
  LogIn,
  Mail,
  MapPin,
  Menu,
  MessageSquare,
  Phone,
  Receipt,
  Search,
  Send,
  ShieldCheck,
  Smartphone,
  Upload,
  UserPlus,
  Users,
  X,
} from 'lucide-react'
import {
  admissionsApi,
  type ApiIntake,
  type ApiProgramme,
  type ApiPublicInstitutionProfile,
} from '../../admissions-api'
import heroBgImg from '../../assets/admissions-hero-bg.webp'
import heroStudentImg from '../../assets/admissions-hero-student.webp'
import { LegalDocumentModal, type LegalDocKey } from '../LegalPages'
import { ModalShell } from '../ModuleWorkspace'
import { Button, Skeleton } from '../ui'

type IntakeCategory = 'all' | 'undergrad' | 'diploma' | 'postgrad'

const defaultInstitutionLogo = '/institution-logo.svg'
const envInstitutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo

function categorizeIntake(name: string): Exclude<IntakeCategory, 'all'> {
  const lower = name.toLowerCase()
  if (lower.includes('postgrad') || lower.includes('master') || lower.includes('phd') || lower.includes('pgd')) return 'postgrad'
  if (lower.includes('diploma') || lower.includes('certificate') || lower.includes('weekend') || lower.includes('distance')) return 'diploma'
  return 'undergrad'
}

function formatFee(amount: number, currency = 'UGX') {
  if (!Number.isFinite(amount) || amount <= 0) return 'No fee'
  return `${currency} ${amount.toLocaleString()}`
}

function formatShortDate(isoDate: string) {
  if (!isoDate) return 'Open'
  const parsed = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(parsed.getTime())) return isoDate
  return parsed.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })
}

const ADMISSIONS_FAQS = [
  {
    q: 'Can I apply for more than one programme choice in a single intake?',
    a: 'Yes. You can select up to three ranked programme choices (1st, 2nd, and 3rd choice) during the application wizard before submitting.',
  },
  {
    q: 'How do I pay the application fee and get my receipt?',
    a: 'After completing the form, generate your payment reference inside the portal and pay via Mobile Money, card, or bank channel. Your payment receipt is issued immediately upon verification.',
  },
  {
    q: 'Can I save my application and finish uploading documents later?',
    a: 'Yes. Your applicant account saves your progress automatically so you can sign back in anytime before the intake closing date.',
  },
  {
    q: 'How will I know when my application moves to Faculty Review or Offer Issued?',
    a: 'You can track live stage progress inside your Applicant Portal dashboard, and email/SMS notifications are sent at every milestone.',
  },
  {
    q: 'Can I download a copy of my submitted application form?',
    a: 'Yes. You can download your official Application Form PDF and Admission Letter directly from your applicant dashboard whenever needed.',
  },
]

const scrollReveal = {
  initial: { opacity: 0, y: 24 },
  whileInView: { opacity: 1, y: 0 },
  viewport: { once: true, amount: 0.12 },
  transition: { duration: 0.42, ease: 'easeOut' as const },
}

export function ApplicantAdmissionsLanding({
  onLogin,
  onRegister,
  onTrackApplication,
}: {
  onLogin: () => void
  onRegister: () => void
  onTrackApplication: () => void
}) {
  const navigate = useNavigate()
  const [category, setCategory] = useState<IntakeCategory>('all')
  const [campusFilter, setCampusFilter] = useState('ALL')
  const [programmeQuery, setProgrammeQuery] = useState('')
  const [facultyFilter, setFacultyFilter] = useState('ALL')
  const [heroMessage, setHeroMessage] = useState('')
  const [heroFeedback, setHeroFeedback] = useState('')
  const [selectedIntake, setSelectedIntake] = useState('')
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [intakes, setIntakes] = useState<ApiIntake[]>([])
  const [institution, setInstitution] = useState<ApiPublicInstitutionProfile | null>(null)
  const [catalogLoading, setCatalogLoading] = useState(true)
  const [openFaqIndex, setOpenFaqIndex] = useState<number | null>(0)
  const [showBackToTop, setShowBackToTop] = useState(false)
  const [legalDoc, setLegalDoc] = useState<LegalDocKey | null>(null)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [verifyOpen, setVerifyOpen] = useState(false)
  const [verifyType, setVerifyType] = useState('ADMISSION_LETTER')
  const [verifyCode, setVerifyCode] = useState('')

  useEffect(() => {
    const onScroll = () => setShowBackToTop(window.scrollY > 320)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  useEffect(() => {
    let active = true
    setCatalogLoading(true)
    void admissionsApi.catalog()
      .then((result) => {
        if (!active) return
        setProgrammes(result.programmes ?? [])
        setIntakes((result.intakes ?? []).filter((item) => item.active))
        setInstitution(result.institution ?? null)
      })
      .catch(() => {
        if (!active) return
        setProgrammes([])
        setIntakes([])
        setInstitution(null)
      })
      .finally(() => {
        if (active) setCatalogLoading(false)
      })
    return () => { active = false }
  }, [])

  const campuses = institution?.campuses ?? []
  const currency = institution?.currency || 'UGX'
  const institutionName = institution?.name || 'TIMS Admissions'
  const logoSrc = institution?.logoDataUrl || envInstitutionLogo

  const campusNameFor = (campusId?: string | null) => {
    if (!campusId) return 'All campuses'
    return campuses.find((c) => c.id === campusId)?.name ?? 'Campus'
  }

  const visibleIntakes = useMemo(() => {
    return intakes.filter((item) => {
      if (category !== 'all' && categorizeIntake(item.name) !== category) return false
      if (campusFilter !== 'ALL' && item.campusId && item.campusId !== campusFilter) return false
      return true
    })
  }, [category, campusFilter, intakes])

  const placementByProgrammeId = useMemo(() => {
    const map = new Map<string, { seats: number; applications: number }>()
    for (const intake of intakes) {
      for (const cap of intake.programmeCapacities ?? []) {
        const current = map.get(cap.programmeId) ?? { seats: 0, applications: 0 }
        map.set(cap.programmeId, {
          seats: current.seats + (cap.seatCapacity || 0),
          applications: current.applications + (cap.applications || 0),
        })
      }
    }
    return map
  }, [intakes])

  const faculties = useMemo(
    () => Array.from(new Set(programmes.map((p) => p.faculty?.trim()).filter(Boolean))).sort(),
    [programmes],
  )

  const filteredProgrammes = useMemo(() => {
    const q = programmeQuery.trim().toLowerCase()
    return programmes.filter((p) => {
      if (facultyFilter !== 'ALL' && (p.faculty?.trim() || '') !== facultyFilter) return false
      if (!q) return true
      return p.name.toLowerCase().includes(q)
        || p.code.toLowerCase().includes(q)
        || (p.faculty ?? '').toLowerCase().includes(q)
    })
  }, [programmes, programmeQuery, facultyFilter])

  const totalPlacements = useMemo(
    () => intakes.reduce((sum, intake) => sum + intake.programmeCapacities.reduce((s, c) => s + (c.seatCapacity || 0), 0), 0),
    [intakes],
  )

  const nextClosingIntake = useMemo(() => {
    if (!intakes.length) return null
    return [...intakes].sort((a, b) => a.closesOn.localeCompare(b.closesOn))[0]
  }, [intakes])

  const startApplicationForIntake = (intakeName: string) => {
    setSelectedIntake(intakeName)
    try {
      sessionStorage.setItem('tims-selected-intake-name', intakeName)
    } catch {
      // ignore storage errors
    }
    onRegister()
  }

  const handleHeroMessage = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const trimmed = heroMessage.trim()
    if (!trimmed) return
    try {
      sessionStorage.setItem('tims-pending-staff-question', trimmed)
    } catch {
      // ignore storage errors
    }
    setHeroFeedback(`Question saved: "${trimmed}". Sign in or register to send it directly to Admissions.`)
    setHeroMessage('')
  }

  const submitDocumentVerification = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const code = verifyCode.trim()
    if (!code) return
    setVerifyOpen(false)
    navigate(`/verify/${encodeURIComponent(verifyType)}/${encodeURIComponent(code)}`)
  }

  const scrollToSection = (id: string) => {
    setMobileMenuOpen(false)
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' })
  }

  return (
    <div id="top" className="admissions-landing">
      <header className="admissions-landing-header">
        <div className="admissions-landing-container admissions-landing-header-inner">
          <a href="#top" className="admissions-landing-brand">
            <img
              src={logoSrc}
              alt={`${institutionName} logo`}
              className="admissions-landing-logo"
              onError={(event) => {
                if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) {
                  event.currentTarget.src = defaultInstitutionLogo
                }
              }}
            />
            <div>
              <strong>{institutionName}</strong>
              <small>Admissions &amp; Student Application Portal</small>
            </div>
          </a>

          <nav aria-label="Application navigation" className="admissions-landing-nav">
            <a href="#intakes"><CalendarDays size={14} /> Intakes</a>
            <a href="#guidelines"><ClipboardList size={14} /> Guidelines</a>
            <a href="#programmes"><BookOpen size={14} /> Programmes</a>
          </nav>

          <div className="admissions-landing-header-actions">
            <Button type="button" variant="ghost" size="sm" className="admissions-landing-desktop-only" onClick={onTrackApplication}>
              <FileText size={14} /> Track
            </Button>
            <Button type="button" variant="outline" size="sm" className="admissions-landing-auth-desktop" onClick={onLogin}>
              <LogIn size={14} /> Login
            </Button>
            <Button type="button" size="sm" className="admissions-landing-auth-desktop" onClick={onRegister}>
              <UserPlus size={14} /> Register
            </Button>
            <button
              type="button"
              className="admissions-landing-mobile-menu-btn"
              aria-label={mobileMenuOpen ? 'Close menu' : 'Open menu'}
              aria-expanded={mobileMenuOpen}
              onClick={() => setMobileMenuOpen((cur) => !cur)}
            >
              {mobileMenuOpen ? <X size={18} /> : <Menu size={18} />}
            </button>
          </div>
        </div>

        {mobileMenuOpen && (
          <nav className="admissions-landing-mobile-drawer" aria-label="Mobile navigation">
            <a href="#intakes" onClick={() => setMobileMenuOpen(false)}><CalendarDays size={15} /> Open Intakes</a>
            <a href="#guidelines" onClick={() => setMobileMenuOpen(false)}><ClipboardList size={15} /> Guidelines</a>
            <a href="#programmes" onClick={() => setMobileMenuOpen(false)}><BookOpen size={15} /> Programmes</a>
            <a href="#support" onClick={() => setMobileMenuOpen(false)}><Headphones size={15} /> Message Staff</a>
            <button type="button" onClick={() => { setMobileMenuOpen(false); onTrackApplication() }}><FileText size={15} /> Track Application</button>
            <button type="button" onClick={() => { setMobileMenuOpen(false); setVerifyOpen(true) }}><ShieldCheck size={15} /> Verify Document</button>
            <button type="button" onClick={() => { setMobileMenuOpen(false); onLogin() }}><LogIn size={15} /> Applicant Login</button>
            <button type="button" onClick={() => { setMobileMenuOpen(false); onRegister() }}><UserPlus size={15} /> Register</button>
          </nav>
        )}
      </header>

      <main className="admissions-landing-main">
        <section
          className="admissions-landing-hero-band"
          style={{ backgroundImage: `url(${heroBgImg})` }}
        >
          <div className="admissions-landing-hero-scrim" aria-hidden="true" />
          <div className="admissions-landing-container admissions-landing-hero">
            <motion.div
              className="admissions-landing-hero-copy"
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.45, ease: 'easeOut' }}
            >
              <span className="admissions-landing-status-pill" role="status">
                <span className="admissions-landing-status-dot" aria-hidden="true" />
                {intakes.length > 0 ? `${intakes.length} Active Intake${intakes.length === 1 ? '' : 's'} Open` : 'Admissions Portal Open'}
              </span>

              <h1>Apply for admission in minutes, right from your phone.</h1>

              <p className="admissions-landing-lead">
                Review open academic intakes at {institutionName}, check available programme placements, read the
                step-by-step application guidelines, upload your credentials, and track every stage online.
              </p>

              <div className="admissions-landing-hero-ctas">
                <Button type="button" onClick={onRegister}>
                  <UserPlus size={15} /> Register &amp; Start Application
                </Button>
                <Button type="button" variant="outline" className="admissions-landing-hero-login-btn" onClick={onLogin}>
                  <LogIn size={15} /> Applicant Login
                </Button>
                <Button type="button" variant="ghost" className="admissions-landing-hero-ghost-btn" onClick={() => scrollToSection('guidelines')}>
                  <ClipboardList size={15} /> Read Guidelines
                </Button>
              </div>

              <div className="admissions-landing-facts">
                <div>
                  <strong>{nextClosingIntake ? formatShortDate(nextClosingIntake.closesOn) : 'Rolling'}</strong>
                  <span>Next intake deadline</span>
                </div>
                <div>
                  <strong>{intakes.length}</strong>
                  <span>Open admission intakes</span>
                </div>
                <div>
                  <strong>{totalPlacements > 0 ? totalPlacements.toLocaleString() : programmes.length}</strong>
                  <span>{totalPlacements > 0 ? 'Total placements available' : 'Accredited programmes'}</span>
                </div>
              </div>
            </motion.div>

            <motion.div
              className="admissions-landing-hero-visual"
              initial={{ opacity: 0, y: 24 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.52, delay: 0.1, ease: 'easeOut' }}
            >
              <div className="admissions-landing-photo-frame">
                <img
                  src={heroStudentImg}
                  alt="Smiling student holding her smartphone while completing her online admission application"
                  width={864}
                  height={1152}
                  fetchPriority="high"
                />
              </div>

              <div className="admissions-landing-phone-card">
                <div className="admissions-landing-phone-bar">
                  <span><Smartphone size={15} /> <strong>My Application</strong></span>
                  <span className="admissions-landing-live-tag">
                    <span className="admissions-landing-status-dot" aria-hidden="true" />
                    Staff Live
                  </span>
                </div>

                <div className="admissions-landing-progress-box">
                  <div className="admissions-landing-progress-head">
                    <strong>{programmes[0]?.name ?? 'Online Application'}</strong>
                    <span>75%</span>
                  </div>
                  <div className="admissions-landing-progress-track">
                    <div className="admissions-landing-progress-fill" style={{ width: '75%' }} />
                  </div>
                  <small>Step 3: Academic Records Verified</small>
                </div>

                <div className="admissions-landing-chat">
                  <small className="admissions-landing-chat-label">Message Admissions Staff</small>
                  <div className="admissions-landing-chat-bubble outgoing">
                    Hi! I just uploaded my academic transcript and ID. What is next?
                  </div>
                  <div className="admissions-landing-chat-bubble incoming">
                    <strong>Admissions Office</strong>
                    <span>Both verified! Complete your application fee payment to proceed to review.</span>
                  </div>
                </div>

                <form onSubmit={handleHeroMessage} className="admissions-landing-chat-form">
                  <label htmlFor="hero-staff-msg" className="visually-hidden">Message admissions staff</label>
                  <input
                    id="hero-staff-msg"
                    type="text"
                    value={heroMessage}
                    onChange={(event) => setHeroMessage(event.target.value)}
                    placeholder="Draft a question for staff…"
                  />
                  <button type="submit" aria-label="Save question for admissions staff">
                    <Send size={14} />
                  </button>
                </form>
                {heroFeedback && (
                  <div className="admissions-landing-chat-feedback-box">
                    <small>{heroFeedback}</small>
                    <button type="button" onClick={onLogin}>Sign in to send →</button>
                  </div>
                )}
              </div>
            </motion.div>
          </div>
        </section>

        <section className="admissions-landing-trust-bar" aria-label="Portal highlights">
          <div className="admissions-landing-container admissions-landing-trust-grid">
            <div><Award size={18} /><span><strong>NCHE Accredited</strong><small>Recognized academic programmes</small></span></div>
            <div><FileText size={18} /><span><strong>Instant Application PDF</strong><small>Download &amp; reprint anytime</small></span></div>
            <div><ShieldCheck size={18} /><span><strong>Verified Payments</strong><small>Mobile Money, bank &amp; card</small></span></div>
            <div><Headphones size={18} /><span><strong>Direct Staff Support</strong><small>Tracked inside your portal</small></span></div>
          </div>
        </section>

        <motion.section id="intakes" className="admissions-landing-band admissions-landing-band-muted" {...scrollReveal}>
          <div className="admissions-landing-container">
            <div className="admissions-landing-section-head">
              <div>
                <span className="admissions-landing-eyebrow"><CalendarDays size={12} /> Live Admission Windows</span>
                <h2>Open intakes, fees &amp; placements.</h2>
                <p>Live intake windows, closing dates, campus locations, available placements, and official application fees.</p>
              </div>

              <div className="admissions-landing-intake-controls">
                {campuses.length > 0 && (
                  <label className="admissions-landing-select-box">
                    <MapPin size={14} />
                    <select
                      value={campusFilter}
                      onChange={(event) => setCampusFilter(event.target.value)}
                      aria-label="Filter intakes by campus"
                    >
                      <option value="ALL">All campuses ({campuses.length})</option>
                      {campuses.map((c) => (
                        <option key={c.id} value={c.id}>{c.name}</option>
                      ))}
                    </select>
                  </label>
                )}

                <div className="admissions-landing-tabs" role="tablist" aria-label="Filter open intakes">
                  {([
                    ['all', 'All Intakes'],
                    ['undergrad', 'Undergraduate'],
                    ['diploma', 'Diploma / Flexible'],
                    ['postgrad', 'Postgraduate'],
                  ] as const).map(([key, label]) => (
                    <button
                      key={key}
                      type="button"
                      role="tab"
                      aria-selected={category === key}
                      className={category === key ? 'active' : ''}
                      onClick={() => setCategory(key)}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>
            </div>

            {catalogLoading ? (
              <div className="admissions-landing-intake-grid" aria-busy="true" aria-label="Loading open intakes">
                {Array.from({ length: 3 }, (_, idx) => (
                  <div key={idx} className="admissions-landing-intake-card">
                    <Skeleton className="skeleton-label" />
                    <Skeleton className="skeleton-value" />
                    <Skeleton className="skeleton-detail" />
                  </div>
                ))}
              </div>
            ) : visibleIntakes.length === 0 ? (
              <div className="admissions-landing-empty-card">
                <strong>No active intakes match this filter right now.</strong>
                <p>Clear your category or campus filter, or sign in to view your existing applications.</p>
                {(category !== 'all' || campusFilter !== 'ALL') && (
                  <Button type="button" size="sm" variant="outline" onClick={() => { setCategory('all'); setCampusFilter('ALL') }}>
                    Clear intake filters
                  </Button>
                )}
              </div>
            ) : (
              <div className="admissions-landing-intake-grid">
                {visibleIntakes.map((intake) => {
                  const totalSeats = intake.programmeCapacities.reduce((sum, c) => sum + (c.seatCapacity || 0), 0)
                  const progCount = intake.programmeCapacities.length || programmes.length
                  return (
                    <article key={intake.id} className="admissions-landing-intake-card">
                      <div className="admissions-landing-intake-top">
                        <span className="admissions-landing-pill primary"><CalendarDays size={12} /> Open · {formatShortDate(intake.opensOn)}</span>
                        <small><Clock size={12} /> Closes {formatShortDate(intake.closesOn)}</small>
                      </div>
                      <div>
                        <h3>{intake.name}</h3>
                        <p>
                          <Users size={13} /> {progCount} programme{progCount === 1 ? '' : 's'} · {totalSeats > 0 ? `${totalSeats.toLocaleString()} placements` : 'Open capacity'}
                          {intake.campusId ? ` · ${campusNameFor(intake.campusId)}` : ''}
                        </p>
                      </div>
                      <div className="admissions-landing-intake-meta">
                        <div>
                          <small>Application window</small>
                          <strong>{formatShortDate(intake.opensOn)} – {formatShortDate(intake.closesOn)}</strong>
                        </div>
                        <div>
                          <small>Application Fee</small>
                          <strong>{formatFee(intake.applicationFeeAmount, currency)}</strong>
                        </div>
                      </div>
                      <Button
                        type="button"
                        onClick={() => startApplicationForIntake(intake.name)}
                      >
                        Apply for {intake.name} <ArrowRight size={14} />
                      </Button>
                    </article>
                  )
                })}
              </div>
            )}
          </div>
        </motion.section>

        <motion.section id="guidelines" className="admissions-landing-container admissions-landing-section" {...scrollReveal}>
          <div className="admissions-landing-section-copy">
            <span className="admissions-landing-eyebrow"><ClipboardList size={12} /> Before You Start</span>
            <h2>Application guidelines &amp; document checklist.</h2>
            <p>Follow these four steps carefully to avoid disqualification or delays during admission screening.</p>
          </div>

          <div className="admissions-landing-guidelines-grid">
            <div className="admissions-landing-steps-grid">
              <article className="admissions-landing-step-card">
                <span className="admissions-landing-step-icon"><UserPlus size={18} /></span>
                <h3>1. Create Applicant Profile</h3>
                <p>Register with your legal name matching your national ID and academic slips, plus a personal email and phone number.</p>
              </article>
              <article className="admissions-landing-step-card">
                <span className="admissions-landing-step-icon"><Upload size={18} /></span>
                <h3>2. Upload Credentials</h3>
                <p>Scan and upload clear copies of your O&apos;Level / A&apos;Level results, national ID, and recent passport photo.</p>
              </article>
              <article className="admissions-landing-step-card">
                <span className="admissions-landing-step-icon"><CreditCard size={18} /></span>
                <h3>3. Pay Application Fee</h3>
                <p>Generate your payment invoice inside the portal and pay securely via Mobile Money, card, or bank channel.</p>
              </article>
              <article className="admissions-landing-step-card">
                <span className="admissions-landing-step-icon"><MessageSquare size={18} /></span>
                <h3>4. Track &amp; Message Staff</h3>
                <p>Download your application PDF, monitor verification status, and message Admissions Officers directly if needed.</p>
              </article>
            </div>

            <aside className="admissions-landing-checklist">
              <div className="admissions-landing-checklist-head">
                <ClipboardList size={18} />
                <h3>Required Documents Checklist</h3>
              </div>
              <ul>
                <li>
                  <CheckCircle2 size={16} />
                  <div>
                    <strong>Passport Photograph</strong>
                    <small>JPEG/PNG, plain white background, max 500KB.</small>
                  </div>
                </li>
                <li>
                  <CheckCircle2 size={16} />
                  <div>
                    <strong>O&apos;Level &amp; A&apos;Level Results</strong>
                    <small>Clear scanned PDFs or images of official result slips.</small>
                  </div>
                </li>
                <li>
                  <CheckCircle2 size={16} />
                  <div>
                    <strong>National ID / Passport</strong>
                    <small>Valid identification document matching your application details.</small>
                  </div>
                </li>
                <li>
                  <CheckCircle2 size={16} />
                  <div>
                    <strong>Previous Transcript (Direct Entry / PG)</strong>
                    <small>Certified academic transcript for diploma or degree holders.</small>
                  </div>
                </li>
              </ul>
            </aside>
          </div>
        </motion.section>

        <motion.section id="programmes" className="admissions-landing-band admissions-landing-band-muted" {...scrollReveal}>
          <div className="admissions-landing-container">
            <div className="admissions-landing-section-head">
              <div>
                <span className="admissions-landing-eyebrow"><GraduationCap size={12} /> Programmes &amp; Placements</span>
                <h2>Browse accredited programmes ({filteredProgrammes.length}).</h2>
                <p>Search and filter all study programmes, durations, and available placements for the current intakes.</p>
              </div>
            </div>

            <div className="admissions-landing-programme-filters">
              <label className="admissions-landing-search-box">
                <Search size={15} />
                <input
                  type="search"
                  value={programmeQuery}
                  onChange={(event) => setProgrammeQuery(event.target.value)}
                  placeholder="Search by programme code, title, or faculty…"
                  aria-label="Search programmes"
                />
              </label>
              <label className="admissions-landing-select-box">
                <Filter size={15} />
                <select
                  value={facultyFilter}
                  onChange={(event) => setFacultyFilter(event.target.value)}
                  aria-label="Filter programmes by faculty"
                >
                  <option value="ALL">All faculties ({faculties.length})</option>
                  {faculties.map((faculty) => (
                    <option key={faculty} value={faculty}>{faculty}</option>
                  ))}
                </select>
              </label>
            </div>

            {catalogLoading ? (
              <div className="admissions-landing-requirements-grid" aria-busy="true" aria-label="Loading programmes">
                {Array.from({ length: 4 }, (_, idx) => (
                  <div key={idx} className="admissions-landing-req-card">
                    <Skeleton className="skeleton-label" />
                    <Skeleton className="skeleton-value" />
                  </div>
                ))}
              </div>
            ) : filteredProgrammes.length > 0 ? (
              <div className="admissions-landing-programmes-scroll">
                <div className="admissions-landing-requirements-grid">
                  {filteredProgrammes.map((programme) => {
                    const placement = placementByProgrammeId.get(programme.id)
                    return (
                      <article key={programme.id} className="admissions-landing-req-card">
                        <div className="admissions-landing-req-head">
                          <span className="admissions-landing-prog-code">
                            <GraduationCap size={14} /> {programme.code}
                          </span>
                          <span className="admissions-landing-placement-pill">
                            <Users size={12} />{' '}
                            {placement && placement.seats > 0
                              ? `${placement.seats.toLocaleString()} placements`
                              : 'Placements open'}
                          </span>
                        </div>
                        <h3>{programme.name}</h3>
                        <p className="admissions-landing-req-meta">
                          <span><BookOpen size={13} /> {programme.faculty || 'Academic Faculty'}</span>
                          <span><Clock size={13} /> {programme.durationYears ? `${programme.durationYears} years` : 'Standard duration'}</span>
                        </p>
                      </article>
                    )
                  })}
                </div>
              </div>
            ) : (
              <div className="admissions-landing-empty-card">
                <strong>No programmes match your search or faculty filter.</strong>
                <p>Clear your search query or select All faculties to see every available programme.</p>
                <Button type="button" size="sm" variant="outline" onClick={() => { setProgrammeQuery(''); setFacultyFilter('ALL') }}>
                  Clear filters
                </Button>
              </div>
            )}
          </div>
        </motion.section>

        <motion.section id="support" className="admissions-landing-container admissions-landing-section" {...scrollReveal}>
          <div className="admissions-landing-timeline-card">
            <div className="admissions-landing-section-copy">
              <span className="admissions-landing-eyebrow"><Clock size={12} /> Admissions Journey</span>
              <h2>From application to matriculation.</h2>
              <p>Every stage is transparent and tracked in real time inside your applicant portal.</p>
            </div>
            <div className="admissions-landing-timeline-grid">
              <div><span>01</span><strong>Submit Online</strong><small>Create your account, choose programmes, and upload credentials.</small></div>
              <div><span>02</span><strong>Screening</strong><small>Admissions verifies your O&apos;Level, A&apos;Level, or prior transcripts.</small></div>
              <div><span>03</span><strong>Faculty Review &amp; Offer</strong><small>Receive conditional or unconditional admission &amp; download offer PDF.</small></div>
              <div><span>04</span><strong>Enrol &amp; Matriculate</strong><small>Accept your offer, clear registration fees, and receive your student ID.</small></div>
            </div>
          </div>

          <div className="admissions-landing-support-card">
            <div className="admissions-landing-support-copy">
              <span className="admissions-landing-eyebrow"><Headphones size={12} /> Applicant Helpdesk</span>
              <h2>Need help with your upload or payment? Message staff directly.</h2>
              <p>
                Admissions, Bursary, and ICT Officers monitor the portal Monday to Friday (8:00 AM – 5:00 PM).
                Every message is linked to your Application ID so you never have to queue on campus.
              </p>
              <div className="admissions-landing-support-actions">
                <Button type="button" variant="outline" size="sm" onClick={() => setVerifyOpen(true)}>
                  <ShieldCheck size={14} /> Verify an Admission Letter / Document
                </Button>
              </div>
            </div>
            <div className="admissions-landing-support-boxes">
              <div>
                <strong><BadgeCheck size={16} /> Admissions Office</strong>
                <p>Credential verification, subject combinations, and programme choice guidance.</p>
              </div>
              <div>
                <strong><Receipt size={16} /> Bursary Support</strong>
                <p>Application fee confirmation, payment reconciliation, and receipt reprints.</p>
              </div>
            </div>
          </div>

          <div className="admissions-landing-faq-block">
            <div className="admissions-landing-section-copy">
              <span className="admissions-landing-eyebrow"><HelpCircle size={12} /> Frequently Asked Questions</span>
              <h2>Quick answers for applicants.</h2>
            </div>
            <div className="admissions-landing-faq-list">
              {ADMISSIONS_FAQS.map((item, idx) => {
                const open = openFaqIndex === idx
                return (
                  <div key={item.q} className={`admissions-landing-faq-item${open ? ' is-open' : ''}`}>
                    <button
                      type="button"
                      aria-expanded={open}
                      onClick={() => setOpenFaqIndex(open ? null : idx)}
                    >
                      <span>{item.q}</span>
                      <ChevronDown size={16} />
                    </button>
                    {open && <p>{item.a}</p>}
                  </div>
                )
              })}
            </div>
          </div>
        </motion.section>

        <motion.section id="apply-cta" className="admissions-landing-cta-band" {...scrollReveal}>
          <div className="admissions-landing-container admissions-landing-cta-inner">
            <h2>Ready to submit your application?</h2>
            <p>Have your National ID, academic results, and passport photograph ready. You can save your progress and return at any time.</p>
            <div className="admissions-landing-cta-buttons">
              <Button type="button" className="admissions-landing-cta-primary" onClick={onRegister}>
                <UserPlus size={15} /> Create Account &amp; Apply
              </Button>
              <Button type="button" variant="outline" className="admissions-landing-cta-secondary" onClick={onLogin}>
                <LogIn size={15} /> Sign In to Existing Account
              </Button>
              <Button type="button" variant="ghost" className="admissions-landing-cta-secondary" onClick={onTrackApplication}>
                <FileText size={15} /> Track by Reference
              </Button>
            </div>
            {selectedIntake && <small className="admissions-landing-selected-note">Selected intake: {selectedIntake}</small>}
          </div>
        </motion.section>
      </main>

      <footer className="admissions-landing-footer">
        <div className="admissions-landing-footer-grid">
          <div>
            <div className="admissions-landing-footer-brand">
              <GraduationCap size={18} />
              <strong>{institutionName}</strong>
            </div>
            <p>Official Student Application &amp; Screening Portal.</p>
            {institution?.email && <small className="admissions-landing-footer-contact"><Mail size={12} /> {institution.email}</small>}
            {institution?.phone && <small className="admissions-landing-footer-contact"><Phone size={12} /> {institution.phone}</small>}
            {(institution?.address || institution?.location) && (
              <small className="admissions-landing-footer-contact"><MapPin size={12} /> {institution.address || institution.location}</small>
            )}
          </div>
          <div>
            <strong><CalendarDays size={13} /> Intakes</strong>
            <a href="#intakes">Open Intakes</a>
            <a href="#programmes">Programmes &amp; Placements</a>
            <a href="#guidelines">Step-by-Step Guidelines</a>
            <a href="#guidelines">Document Checklist</a>
          </div>
          <div>
            <strong><Headphones size={13} /> Portal Access</strong>
            <button type="button" onClick={onLogin}>Applicant Login</button>
            <button type="button" onClick={onRegister}>Create Applicant Account</button>
            <button type="button" onClick={onTrackApplication}>Track Existing Application</button>
            <button type="button" onClick={() => setVerifyOpen(true)}>Verify Official Document</button>
          </div>
          <div>
            <strong><ShieldCheck size={13} /> Legal &amp; Policies</strong>
            <button type="button" onClick={() => setLegalDoc('privacy')}>Privacy Policy</button>
            <button type="button" onClick={() => setLegalDoc('terms')}>Terms of Use</button>
            <button type="button" onClick={() => setLegalDoc('admissions-policy')}>Admissions &amp; Fee Policy</button>
            <button type="button" onClick={() => setLegalDoc('data-protection')}>Data Protection Notice</button>
          </div>
        </div>
        <div className="admissions-landing-footer-bottom">
          <span>© {new Date().getFullYear()} {institutionName}. Powered by TIMS.</span>
          <div className="admissions-landing-footer-legal-links">
            <a href="/legal/privacy" target="_blank" rel="noopener noreferrer">Privacy</a>
            <a href="/legal/terms" target="_blank" rel="noopener noreferrer">Terms</a>
            <a href="/legal/admissions-policy" target="_blank" rel="noopener noreferrer">Admissions Policy</a>
            <a href="/legal/data-protection" target="_blank" rel="noopener noreferrer">Data Protection</a>
          </div>
        </div>
      </footer>

      {legalDoc && <LegalDocumentModal docKey={legalDoc} onClose={() => setLegalDoc(null)} />}

      {verifyOpen && (
        <ModalShell
          title="Verify an official document"
          description="Check the authenticity of an Admission Letter, Certificate, Transcript, or Proof of Enrolment."
          icon={<ShieldCheck size={20} />}
          onClose={() => setVerifyOpen(false)}
          footer={
            <>
              <Button type="button" variant="ghost" onClick={() => setVerifyOpen(false)}>Cancel</Button>
              <Button type="submit" form="landing-verify-form">Verify document</Button>
            </>
          }
        >
          <form id="landing-verify-form" className="modal-form-grid" onSubmit={submitDocumentVerification}>
            <label>Document type
              <select value={verifyType} onChange={(e) => setVerifyType(e.target.value)}>
                <option value="ADMISSION_LETTER">Admission Letter</option>
                <option value="PROOF_OF_ENROLMENT">Proof of Enrolment</option>
                <option value="CERTIFICATE">Graduation Certificate</option>
                <option value="TRANSCRIPT">Academic Transcript</option>
              </select>
            </label>
            <label>Verification code
              <input
                value={verifyCode}
                onChange={(e) => setVerifyCode(e.target.value)}
                placeholder="Enter printed verification code"
                required
              />
            </label>
          </form>
        </ModalShell>
      )}

      {showBackToTop && (
        <button
          type="button"
          className="admissions-landing-back-to-top"
          aria-label="Back to top"
          title="Back to top"
          onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}
        >
          <ArrowUp size={18} />
          <span>Top</span>
        </button>
      )}
    </div>
  )
}
