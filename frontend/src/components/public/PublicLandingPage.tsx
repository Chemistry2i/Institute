import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'
import { differenceInCalendarDays, format } from 'date-fns'
import { motion } from 'framer-motion'
import {
  ArrowRight,
  ArrowUp,
  Award,
  BookOpen,
  Briefcase,
  Building2,
  CalendarDays,
  ChevronDown,
  Clock,
  CreditCard,
  FileCheck2,
  Filter,
  GraduationCap,
  HelpCircle,
  LogIn,
  Mail,
  MapPin,
  Menu,
  Moon,
  Phone,
  Search,
  ShieldCheck,
  Sun,
  UserRound,
  UsersRound,
  X,
  type LucideIcon,
} from 'lucide-react'
import {
  admissionsApi,
  type ApiIntake,
  type ApiProgramme,
  type ApiPublicInstitutionProfile,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { institutionDefaults } from '../../data'
import heroBgImg from '../../assets/admissions-hero-bg.webp'
import heroStudentImg from '../../assets/admissions-hero-student.webp'
import { Button } from '../shared/ui'

const defaultInstitutionLogo = '/institution-logo.svg'
const envInstitutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo
const currentYear = new Date().getFullYear()
const RIBBON_DISMISS_KEY = 'tims-public-intake-ribbon-dismissed'

const scrollReveal = {
  initial: { opacity: 0, y: 20 },
  whileInView: { opacity: 1, y: 0 },
  viewport: { once: true, amount: 0.12 },
  transition: { duration: 0.38, ease: 'easeOut' as const },
}

const PUBLIC_FAQS = [
  {
    q: 'Which portal should I use?',
    a: 'Use the Applicant portal to explore open intakes and submit an admission application. Use Student & staff sign in for existing institutional accounts.',
  },
  {
    q: 'How do I reset a forgotten password?',
    a: 'Click Sign in and choose "Forgot password?" to receive a reset link at your registered email address.',
  },
  {
    q: 'Can employers verify my transcript or admission letter?',
    a: 'Yes — anyone can use the Verify an official document section above with the verification code printed on your document.',
  },
  {
    q: 'Where can I find job openings?',
    a: 'Open the Careers page from the navigation bar to view active academic and administrative vacancies.',
  },
]

function formatShortDate(isoDate?: string | null) {
  if (!isoDate) return null
  const parsed = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(parsed.getTime())) return null
  return format(parsed, 'd MMM yyyy')
}

function daysUntil(isoDate?: string | null) {
  if (!isoDate) return null
  const parsed = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(parsed.getTime())) return null
  return differenceInCalendarDays(parsed, new Date())
}

export function PublicLandingPage() {
  const navigate = useNavigate()
  const { mode, setMode } = useAppContext()
  const [mobileNavOpen, setMobileNavOpen] = useState(false)
  const [ribbonDismissed, setRibbonDismissed] = useState(() => {
    try {
      return sessionStorage.getItem(RIBBON_DISMISS_KEY) === '1'
    } catch {
      return false
    }
  })
  const [institution, setInstitution] = useState<ApiPublicInstitutionProfile | null>(null)
  const [activeIntakes, setActiveIntakes] = useState<ApiIntake[]>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [status, setStatus] = useState<'loading' | 'loaded' | 'unavailable'>('loading')
  const [programmeQuery, setProgrammeQuery] = useState('')
  const [facultyFilter, setFacultyFilter] = useState('ALL')
  const [verifyType, setVerifyType] = useState('ADMISSION_LETTER')
  const [verifyCode, setVerifyCode] = useState('')
  const [openFaqIndex, setOpenFaqIndex] = useState<number | null>(0)
  const [showTop, setShowTop] = useState(false)

  useEffect(() => {
    if (!mobileNavOpen) return
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setMobileNavOpen(false)
    }
    document.addEventListener('keydown', closeOnEscape)
    return () => document.removeEventListener('keydown', closeOnEscape)
  }, [mobileNavOpen])

  useEffect(() => {
    const onScroll = () => setShowTop(window.scrollY > 360)
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  useEffect(() => {
    let active = true
    void admissionsApi
      .catalog()
      .then((catalog) => {
        if (!active) return
        setInstitution(catalog.institution)
        setActiveIntakes((catalog.intakes ?? []).filter((item) => item.active))
        setProgrammes(catalog.programmes ?? [])
        setStatus('loaded')
      })
      .catch(() => {
        if (active) setStatus('unavailable')
      })
    return () => { active = false }
  }, [])

  const institutionName = institution?.name.trim() || institutionDefaults.name
  const logoSrc = institution?.logoDataUrl || envInstitutionLogo
  const campusLocation = institution?.location || institutionDefaults.location
  const campuses = institution?.campuses ?? []

  const sortedIntakes = useMemo(
    () => [...activeIntakes].sort((a, b) => a.closesOn.localeCompare(b.closesOn)),
    [activeIntakes],
  )
  const nextIntake = sortedIntakes[0] ?? null
  const nextClosing = formatShortDate(nextIntake?.closesOn)
  const daysLeft = daysUntil(nextIntake?.closesOn)

  const faculties = useMemo(
    () => Array.from(new Set(programmes.map((p) => p.faculty?.trim()).filter(Boolean))).sort(),
    [programmes],
  )

  const filteredProgrammes = useMemo(() => {
    const q = programmeQuery.trim().toLowerCase()
    return programmes.filter((p) => {
      if (facultyFilter !== 'ALL' && (p.faculty?.trim() || '') !== facultyFilter) return false
      if (!q) return true
      return (
        p.name.toLowerCase().includes(q) ||
        p.code.toLowerCase().includes(q) ||
        (p.faculty ?? '').toLowerCase().includes(q)
      )
    })
  }, [programmes, programmeQuery, facultyFilter])

  const contactItems: Array<{ label: string; href: string | null; icon: LucideIcon }> = [
    institution?.email ? { label: institution.email, href: `mailto:${institution.email}`, icon: Mail } : null,
    institution?.phone ? { label: institution.phone, href: `tel:${institution.phone.replace(/[^\d+]/g, '')}`, icon: Phone } : null,
    institution?.address || institution?.location
      ? { label: institution.address || institution.location || '', href: null, icon: Building2 }
      : null,
  ].filter((item): item is { label: string; href: string | null; icon: LucideIcon } => item !== null)

  const keyDates = useMemo(() => {
    const items: Array<{ label: string; title: string; dateText: string; note: string }> = []
    if (nextIntake) {
      items.push({
        label: 'INTAKE DEADLINE',
        title: nextIntake.name,
        dateText: nextClosing ? `Closes ${nextClosing}` : 'Open now',
        note: daysLeft !== null && daysLeft >= 0
          ? `${daysLeft === 0 ? 'Closes today' : `${daysLeft} day${daysLeft === 1 ? '' : 's'} remaining`} to submit online.`
          : 'Submit your application before the deadline.',
      })
    }
    if (sortedIntakes[1]) {
      items.push({
        label: 'UPCOMING WINDOW',
        title: sortedIntakes[1].name,
        dateText: formatShortDate(sortedIntakes[1].closesOn)
          ? `Closes ${formatShortDate(sortedIntakes[1].closesOn)}`
          : 'Open window',
        note: 'Applications currently accepted in the portal.',
      })
    } else {
      items.push({
        label: 'ACADEMIC CALENDAR',
        title: 'Semester registration',
        dateText: 'Published in portal',
        note: 'Sign in as a student to check exact registration dates.',
      })
    }
    items.push({
      label: 'GRADUATION & ALUMNI',
      title: 'Ceremony & clearance',
      dateText: 'Year-round tracking',
      note: 'Monitor clearance status and download verified credentials.',
    })
    return items
  }, [nextIntake, nextClosing, daysLeft, sortedIntakes])

  const dismissRibbon = () => {
    setRibbonDismissed(true)
    try {
      sessionStorage.setItem(RIBBON_DISMISS_KEY, '1')
    } catch {
      // ignore storage errors
    }
  }

  const handleVerifySubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const code = verifyCode.trim()
    if (!code) return
    navigate(`/verify/${encodeURIComponent(verifyType)}/${encodeURIComponent(code)}`)
  }

  const showRibbon = !ribbonDismissed && nextIntake && (daysLeft === null || daysLeft >= 0)

  return (
    <div id="top" className="admissions-landing">
      {/* Dismissible Announcement / Intake Deadline Ribbon */}
      {showRibbon && (
        <div
          role="region"
          aria-label="Admissions deadline announcement"
          style={{
            background: 'var(--primary, #174A84)',
            color: '#fff',
            fontSize: 13,
            padding: '8px 16px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: 12,
            position: 'relative',
          }}
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', justifyContent: 'center' }}>
            <CalendarDays size={14} aria-hidden="true" />
            <strong>{nextIntake.name}</strong>
            <span>
              {daysLeft !== null && daysLeft >= 0
                ? daysLeft === 0
                  ? 'closes today!'
                  : `closes in ${daysLeft} day${daysLeft === 1 ? '' : 's'}${nextClosing ? ` (${nextClosing})` : ''}`
                : nextClosing
                  ? `closes ${nextClosing}`
                  : 'is now open'}
            </span>
            <button
              type="button"
              onClick={() => navigate('/applicant-portal')}
              style={{
                background: 'rgba(255,255,255,0.18)',
                color: '#fff',
                border: '1px solid rgba(255,255,255,0.35)',
                borderRadius: 999,
                padding: '2px 10px',
                fontSize: 12,
                fontWeight: 600,
                cursor: 'pointer',
              }}
            >
              Apply now →
            </button>
          </span>
          <button
            type="button"
            aria-label="Dismiss announcement"
            onClick={dismissRibbon}
            style={{
              background: 'transparent',
              border: 'none',
              color: '#fff',
              cursor: 'pointer',
              position: 'absolute',
              right: 12,
              display: 'inline-flex',
              padding: 4,
            }}
          >
            <X size={15} />
          </button>
        </div>
      )}

      {/* Header — matches Admissions Landing Page exactly */}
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
              <small>Official Digital Portal</small>
            </div>
          </a>

          <nav aria-label="Public navigation" className="admissions-landing-nav">
            <a href="#portals">Portals</a>
            <a href="#programmes">Programmes</a>
            <a href="#key-dates">Key dates</a>
            <a href="#verify">Verify</a>
            <NavLink to="/careers">Careers</NavLink>
          </nav>

          <div className="admissions-landing-header-actions">
            <button
              type="button"
              className="theme-toggle"
              aria-label={mode === 'light' ? 'Switch to dark mode' : 'Switch to light mode'}
              title={mode === 'light' ? 'Dark mode' : 'Light mode'}
              onClick={() => setMode(mode === 'light' ? 'dark' : 'light')}
            >
              {mode === 'light' ? <Moon size={16} /> : <Sun size={16} />}
            </button>
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="admissions-landing-auth-desktop"
              onClick={() => navigate('/applicant-portal')}
            >
              Apply online
            </Button>
            <Button
              type="button"
              size="sm"
              className="admissions-landing-auth-desktop"
              onClick={() => navigate('/login')}
            >
              <LogIn size={14} /> Sign in
            </Button>
            <button
              type="button"
              className="admissions-landing-mobile-menu-btn"
              aria-label={mobileNavOpen ? 'Close menu' : 'Open menu'}
              aria-expanded={mobileNavOpen}
              onClick={() => setMobileNavOpen((cur) => !cur)}
            >
              {mobileNavOpen ? <X size={18} /> : <Menu size={18} />}
            </button>
          </div>
        </div>

        {mobileNavOpen && (
          <nav className="admissions-landing-mobile-drawer" aria-label="Mobile navigation">
            <a href="#portals" onClick={() => setMobileNavOpen(false)}><UsersRound size={15} /> Portals</a>
            <a href="#programmes" onClick={() => setMobileNavOpen(false)}><BookOpen size={15} /> Programmes</a>
            <a href="#key-dates" onClick={() => setMobileNavOpen(false)}><CalendarDays size={15} /> Key dates</a>
            <a href="#verify" onClick={() => setMobileNavOpen(false)}><ShieldCheck size={15} /> Verify document</a>
            <NavLink to="/careers" onClick={() => setMobileNavOpen(false)}><Briefcase size={15} /> Careers</NavLink>
            <button type="button" onClick={() => { setMobileNavOpen(false); navigate('/applicant-portal') }}>
              <GraduationCap size={15} /> Apply online
            </button>
            <button type="button" onClick={() => { setMobileNavOpen(false); navigate('/login') }}>
              <LogIn size={15} /> Sign in
            </button>
          </nav>
        )}
      </header>

      <main className="admissions-landing-main">
        {/* Full-bleed Hero — identical styling to Admissions Landing Page */}
        <section
          className="admissions-landing-hero-band"
          style={{ backgroundImage: `url(${heroBgImg})` }}
        >
          <div className="admissions-landing-hero-scrim" aria-hidden="true" />
          <div className="admissions-landing-container admissions-landing-hero">
            <motion.div
              className="admissions-landing-hero-copy"
              initial={{ opacity: 0, y: 18 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.42, ease: 'easeOut' }}
            >
              <span className="admissions-landing-status-pill" role="status">
                <span className="admissions-landing-status-dot" aria-hidden="true" />
                {status === 'loading'
                  ? 'Loading live intake status…'
                  : activeIntakes.length > 0
                    ? `${activeIntakes.length} Active Intake${activeIntakes.length === 1 ? '' : 's'} Open`
                    : `${institutionName} Digital Portal`}
              </span>

              <h1>Your gateway to {institutionName}.</h1>

              <p className="admissions-landing-lead">
                Apply to study, access your student or staff workspace, explore open vacancies, or verify official
                institutional documents — all from one secure portal.
              </p>

              <div className="admissions-landing-hero-ctas">
                <Button type="button" onClick={() => navigate('/applicant-portal')}>
                  Apply online <ArrowRight size={15} />
                </Button>
                <Button
                  type="button"
                  variant="outline"
                  className="admissions-landing-hero-login-btn"
                  onClick={() => navigate('/login')}
                >
                  <LogIn size={15} /> Student &amp; staff sign in
                </Button>
              </div>

              <div className="admissions-landing-facts">
                <div>
                  <strong>{status === 'loaded' ? activeIntakes.length : '—'}</strong>
                  <span>Open intakes</span>
                </div>
                <div>
                  <strong>{status === 'loaded' ? programmes.length : '—'}</strong>
                  <span>Study programmes</span>
                </div>
                <div>
                  <strong>{campuses.length > 0 ? campuses.length : campusLocation}</strong>
                  <span>{campuses.length > 0 ? (campuses.length === 1 ? 'Campus' : 'Campuses') : 'Location'}</span>
                </div>
              </div>
            </motion.div>

            <motion.div
              className="admissions-landing-hero-visual"
              initial={{ opacity: 0, y: 22 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.5, delay: 0.08, ease: 'easeOut' }}
            >
              <div className="admissions-landing-photo-frame">
                <img
                  src={heroStudentImg}
                  alt={`Student using online services at ${institutionName}`}
                  width={864}
                  height={1152}
                />
              </div>
            </motion.div>
          </div>
        </section>

        {/* Interactive Trust Strip */}
        <section className="admissions-landing-trust-bar" aria-label="Portal highlights">
          <div className="admissions-landing-container admissions-landing-trust-grid">
            <div><Award size={18} /><span><strong>NCHE Accredited</strong><small>Recognized academic programmes</small></span></div>
            <div><FileCheck2 size={18} /><span><strong>Verified Official Transcripts</strong><small>Instant public code checks</small></span></div>
            <div><CreditCard size={18} /><span><strong>Online Payments</strong><small>Mobile Money, bank &amp; card</small></span></div>
            <div><Clock size={18} /><span><strong>24/7 Self-Service</strong><small>Apply &amp; track anytime</small></span></div>
          </div>
        </section>

        {/* Choose a Portal — 4 columns on desktop */}
        <motion.section id="portals" className="admissions-landing-container admissions-landing-section" {...scrollReveal}>
          <div className="admissions-landing-section-copy">
            <span className="admissions-landing-eyebrow"><UsersRound size={12} /> Quick Access</span>
            <h2>Choose your portal.</h2>
            <p>Go straight to the workspace or public service you need.</p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(230px, 1fr))',
              gap: 16,
            }}
          >
            <article className="admissions-landing-step-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <span className="admissions-landing-step-icon"><UserRound size={18} /></span>
              <h3>Applicant portal</h3>
              <p>Browse open intakes, submit an online application, pay your fee, and track offers.</p>
              <Button type="button" size="sm" style={{ marginTop: 'auto', alignSelf: 'flex-start' }} onClick={() => navigate('/applicant-portal')}>
                Open portal <ArrowRight size={14} />
              </Button>
            </article>

            <article className="admissions-landing-step-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <span className="admissions-landing-step-icon"><UsersRound size={18} /></span>
              <h3>Institutional workspace</h3>
              <p>Sign in for student registrations, results, finance statements, library, and staff tools.</p>
              <Button type="button" size="sm" variant="outline" style={{ marginTop: 'auto', alignSelf: 'flex-start' }} onClick={() => navigate('/login')}>
                Sign in <ArrowRight size={14} />
              </Button>
            </article>

            <article className="admissions-landing-step-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <span className="admissions-landing-step-icon"><Briefcase size={18} /></span>
              <h3>Careers &amp; vacancies</h3>
              <p>Explore current academic and administrative openings and apply online.</p>
              <Button type="button" size="sm" variant="outline" style={{ marginTop: 'auto', alignSelf: 'flex-start' }} onClick={() => navigate('/careers')}>
                View vacancies <ArrowRight size={14} />
              </Button>
            </article>

            <article className="admissions-landing-step-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <span className="admissions-landing-step-icon"><ShieldCheck size={18} /></span>
              <h3>Document verification</h3>
              <p>Confirm authenticity of admission letters, transcripts, and graduation certificates.</p>
              <a
                href="#verify"
                style={{ marginTop: 'auto', display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600, fontSize: 13.5, color: 'var(--primary)' }}
              >
                Verify now <ArrowRight size={14} />
              </a>
            </article>
          </div>
        </motion.section>

        {/* Searchable Accredited Programmes Preview */}
        <motion.section id="programmes" className="admissions-landing-band admissions-landing-band-muted" {...scrollReveal}>
          <div className="admissions-landing-container">
            <div className="admissions-landing-section-head">
              <div>
                <span className="admissions-landing-eyebrow"><GraduationCap size={12} /> Live Catalogue</span>
                <h2>Accredited programmes ({filteredProgrammes.length}).</h2>
                <p>Search by keyword, code, or faculty directly from the homepage.</p>
              </div>
            </div>

            <div className="admissions-landing-programme-filters">
              <label className="admissions-landing-search-box">
                <Search size={15} />
                <input
                  type="search"
                  value={programmeQuery}
                  onChange={(event) => setProgrammeQuery(event.target.value)}
                  placeholder="Search by programme name, code, or faculty…"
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

            {status === 'loading' ? (
              <p className="admissions-landing-empty-card">Loading published programmes…</p>
            ) : filteredProgrammes.length > 0 ? (
              <div className="admissions-landing-requirements-grid">
                {filteredProgrammes.slice(0, 6).map((programme) => (
                  <article key={programme.id} className="admissions-landing-req-card">
                    <div className="admissions-landing-req-head">
                      <span className="admissions-landing-prog-code">
                        <GraduationCap size={14} /> {programme.code}
                      </span>
                      <span className="admissions-landing-placement-pill">
                        <Clock size={12} /> {programme.durationYears ? `${programme.durationYears} yrs` : 'Accredited'}
                      </span>
                    </div>
                    <h3>{programme.name}</h3>
                    <p className="admissions-landing-req-meta">
                      <span><BookOpen size={13} /> {programme.faculty || 'Academic Faculty'}</span>
                    </p>
                  </article>
                ))}
              </div>
            ) : (
              <div className="admissions-landing-empty-card">
                <strong>No programmes match your search.</strong>
                <p>Try clearing your filter or browsing all published programmes in the applicant portal.</p>
                {(programmeQuery || facultyFilter !== 'ALL') && (
                  <Button type="button" size="sm" variant="outline" onClick={() => { setProgrammeQuery(''); setFacultyFilter('ALL') }}>
                    Clear filters
                  </Button>
                )}
              </div>
            )}

            <div style={{ marginTop: 18 }}>
              <Button type="button" variant="outline" size="sm" onClick={() => navigate('/applicant-portal')}>
                View full programme catalogue <ArrowRight size={14} />
              </Button>
            </div>
          </div>
        </motion.section>

        {/* Key Dates & Campus Updates Row */}
        <motion.section id="key-dates" className="admissions-landing-container admissions-landing-section" {...scrollReveal}>
          <div className="admissions-landing-section-copy">
            <span className="admissions-landing-eyebrow"><CalendarDays size={12} /> Academic Calendar</span>
            <h2>Key dates &amp; campus updates.</h2>
            <p>Stay ahead of upcoming intake deadlines, registration windows, and graduation milestones.</p>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 16 }}>
            {keyDates.map((item) => (
              <article key={item.title} className="admissions-landing-intake-card">
                <div className="admissions-landing-intake-top">
                  <span className="admissions-landing-pill primary">{item.label}</span>
                  <small>{item.dateText}</small>
                </div>
                <h3>{item.title}</h3>
                <p>{item.note}</p>
              </article>
            ))}
          </div>
        </motion.section>

        {/* Inline Public Document Verification */}
        <motion.section id="verify" className="admissions-landing-container admissions-landing-section" {...scrollReveal}>
          <div className="admissions-landing-support-card">
            <div className="admissions-landing-support-copy">
              <span className="admissions-landing-eyebrow"><ShieldCheck size={12} /> Public Verification</span>
              <h2>Verify an official document instantly.</h2>
              <p>Enter the verification code printed on an issued admission letter, proof of enrolment, transcript, or certificate.</p>
            </div>
            <form onSubmit={handleVerifySubmit} style={{ display: 'flex', flexDirection: 'column', gap: 10, minWidth: 260 }}>
              <select
                aria-label="Document type"
                value={verifyType}
                onChange={(event) => setVerifyType(event.target.value)}
                style={{ padding: '10px 12px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }}
              >
                <option value="ADMISSION_LETTER">Admission Letter</option>
                <option value="PROOF_OF_ENROLMENT">Proof of Enrolment</option>
                <option value="CERTIFICATE">Graduation Certificate</option>
                <option value="TRANSCRIPT">Academic Transcript</option>
              </select>
              <input
                type="text"
                value={verifyCode}
                onChange={(event) => setVerifyCode(event.target.value)}
                placeholder="Enter verification code"
                aria-label="Verification code"
                required
                style={{ padding: '10px 12px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }}
              />
              <Button type="submit">
                <ShieldCheck size={14} /> Verify document
              </Button>
            </form>
          </div>
        </motion.section>

        {/* FAQs */}
        <motion.section id="help" className="admissions-landing-band admissions-landing-band-muted" {...scrollReveal}>
          <div className="admissions-landing-container">
            <div className="admissions-landing-faq-block" style={{ marginTop: 0 }}>
              <div className="admissions-landing-section-copy">
                <span className="admissions-landing-eyebrow"><HelpCircle size={12} /> Help &amp; Guidance</span>
                <h2>Quick answers.</h2>
              </div>
              <div className="admissions-landing-faq-list">
                {PUBLIC_FAQS.map((item, idx) => {
                  const open = openFaqIndex === idx
                  return (
                    <div key={item.q} className={`admissions-landing-faq-item${open ? ' is-open' : ''}`}>
                      <button type="button" aria-expanded={open} onClick={() => setOpenFaqIndex(open ? null : idx)}>
                        <span>{item.q}</span>
                        <ChevronDown size={16} />
                      </button>
                      {open && <p>{item.a}</p>}
                    </div>
                  )
                })}
              </div>
            </div>
          </div>
        </motion.section>
      </main>

      {/* Footer — matches Admissions Landing Page exactly */}
      <footer className="admissions-landing-footer">
        <div className="admissions-landing-footer-grid">
          <div>
            <div className="admissions-landing-footer-brand">
              <GraduationCap size={18} />
              <strong>{institutionName}</strong>
            </div>
            <p>Official digital access to admissions, academics, finance, careers, and document verification.</p>
            {contactItems.map(({ label, href, icon: ContactIcon }) => (
              <small key={label} className="admissions-landing-footer-contact">
                <ContactIcon size={12} /> {href ? <a href={href} style={{ color: 'inherit' }}>{label}</a> : label}
              </small>
            ))}
          </div>
          <div>
            <strong><UsersRound size={13} /> Portals</strong>
            <button type="button" onClick={() => navigate('/applicant-portal')}>Applicant Portal</button>
            <button type="button" onClick={() => navigate('/login')}>Student &amp; Staff Sign In</button>
            <button type="button" onClick={() => navigate('/careers')}>Careers &amp; Vacancies</button>
            <a href="#verify">Verify Document</a>
          </div>
          <div>
            <strong><BookOpen size={13} /> Explore</strong>
            <a href="#programmes">Accredited Programmes</a>
            <a href="#key-dates">Key Dates</a>
            {campuses.length > 0 && <a href="#top">{campuses.length} Campus{campuses.length === 1 ? '' : 'es'}</a>}
            <a href="#help">Help &amp; FAQs</a>
          </div>
          <div>
            <strong><ShieldCheck size={13} /> Legal &amp; Policies</strong>
            <NavLink to="/legal/privacy">Privacy Policy</NavLink>
            <NavLink to="/legal/terms">Terms of Use</NavLink>
            <NavLink to="/legal/admissions-policy">Admissions Policy</NavLink>
            <NavLink to="/legal/data-protection">Data Protection</NavLink>
          </div>
        </div>
        <div className="admissions-landing-footer-bottom">
          <span>© {currentYear} {institutionName}. Powered by TIMS.</span>
          <div className="admissions-landing-footer-legal-links">
            <a href="/legal/privacy">Privacy</a>
            <a href="/legal/terms">Terms</a>
            <a href="/legal/admissions-policy">Admissions Policy</a>
            <a href="/legal/data-protection">Data Protection</a>
          </div>
        </div>
      </footer>

      {showTop && (
        <button
          type="button"
          className="admissions-landing-back-to-top"
          aria-label="Back to top"
          onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}
        >
          <ArrowUp size={18} />
          <span>Top</span>
        </button>
      )}
    </div>
  )
}
