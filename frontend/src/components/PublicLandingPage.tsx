import { useEffect, useState, type FormEvent } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'
import { format } from 'date-fns'
import {
  ArrowRight,
  ArrowUp,
  BadgeCheck,
  BookOpen,
  Briefcase,
  Building2,
  CalendarDays,
  ChevronDown,
  FileCheck2,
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
} from '../admissions-api'
import { institutionDefaults } from '../data'
import { useAppContext } from '../app-context'
import publicLandingBackground from '../assets/admissions-hero-bg.webp'
import publicLandingStudent from '../assets/admissions-hero-student.webp'
import { Button } from './ui'

const defaultInstitutionLogo = '/institution-logo.svg'
const envInstitutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo
const currentYear = new Date().getFullYear()

function formatShortDate(isoDate?: string | null) {
  if (!isoDate) return null
  const parsed = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(parsed.getTime())) return null
  return format(parsed, 'd MMM yyyy')
}

function intakeCountLabel(activeCount: number) {
  return `${activeCount} open intake${activeCount === 1 ? '' : 's'}`
}

export function PublicLandingPage() {
  const navigate = useNavigate()
  const { mode, setMode } = useAppContext()
  const [mobileNavOpen, setMobileNavOpen] = useState(false)
  const [ribbonDismissed, setRibbonDismissed] = useState(false)
  const [programmeQuery, setProgrammeQuery] = useState('')
  const [institution, setInstitution] = useState<ApiPublicInstitutionProfile | null>(null)
  const [activeIntakes, setActiveIntakes] = useState<ApiIntake[]>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [status, setStatus] = useState<'loading' | 'loaded' | 'unavailable'>('loading')
  const [verifyType, setVerifyType] = useState('ADMISSION_LETTER')
  const [verifyCode, setVerifyCode] = useState('')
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
    const onScroll = () => setShowTop(window.scrollY > 400)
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

  const sortedIntakes = [...activeIntakes].sort((a, b) => a.closesOn.localeCompare(b.closesOn))
  const nextIntake = sortedIntakes[0] ?? null
  const nextClosing = formatShortDate(nextIntake?.closesOn)
  const daysUntilClosing = nextIntake?.closesOn
    ? Math.max(0, Math.ceil((new Date(`${nextIntake.closesOn}T00:00:00`).getTime() - Date.now()) / 86400000))
    : 0
  const ribbonLabel = daysUntilClosing > 0
    ? `${nextIntake?.name ?? 'Next intake'} closes in ${daysUntilClosing} day${daysUntilClosing === 1 ? '' : 's'}`
    : `${nextIntake?.name ?? 'Next intake'} closes ${nextClosing ?? 'soon'}`
  const filteredProgrammes = programmes.filter((programme) => {
    if (!programmeQuery.trim()) return true
    const query = programmeQuery.trim().toLowerCase()
    return `${programme.name} ${programme.code} ${programme.faculty ?? ''}`.toLowerCase().includes(query)
  })

  const contactItems: Array<{ label: string; href: string | null; icon: LucideIcon }> = [
    institution?.email ? { label: institution.email, href: `mailto:${institution.email}`, icon: Mail } : null,
    institution?.phone ? { label: institution.phone, href: `tel:${institution.phone.replace(/[^\d+]/g, '')}`, icon: Phone } : null,
    institution?.address || institution?.location
      ? { label: institution.address || institution.location || '', href: null, icon: Building2 }
      : null,
  ].filter((item): item is { label: string; href: string | null; icon: LucideIcon } => item !== null)

  const handleVerifySubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const code = verifyCode.trim()
    if (!code) return
    navigate(`/verify/${encodeURIComponent(verifyType)}/${encodeURIComponent(code)}`)
  }

  return (
    <main className="public-landing-page">
      {/* Header */}
      <header className="admissions-landing-header" id="top">
        <div className="admissions-landing-container admissions-landing-header-inner">
          <a href="#top" className="admissions-landing-brand" aria-label={`${institutionName} home`}>
            <img
              className="admissions-landing-logo"
              src={logoSrc}
              alt={institutionName}
              onError={(event) => {
                const fallback = new URL(defaultInstitutionLogo, window.location.origin).href
                if (event.currentTarget.src !== fallback) event.currentTarget.src = defaultInstitutionLogo
              }}
            />
            <span>
              <strong>{institutionName}</strong>
              <small>Official Digital Portal</small>
            </span>
          </a>

          <nav
            id="public-landing-primary-nav"
            className={`admissions-landing-nav${mobileNavOpen ? ' is-open' : ''}`}
            aria-label="Primary navigation"
          >
            <a href="#portals" onClick={() => setMobileNavOpen(false)}>Portals</a>
            <a href="#admissions" onClick={() => setMobileNavOpen(false)}>Admissions</a>
            <a href="#verify" onClick={() => setMobileNavOpen(false)}>Verify</a>
            <NavLink to="/careers" onClick={() => setMobileNavOpen(false)}>Careers</NavLink>
            <a href="#help" onClick={() => setMobileNavOpen(false)}>Help</a>
          </nav>

          <div className="admissions-landing-header-actions">
            <button
              type="button"
              className="public-landing-theme-toggle"
              aria-label={mode === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
              title={mode === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
              onClick={() => setMode(mode === 'dark' ? 'light' : 'dark')}
            >
              {mode === 'dark' ? <Sun size={17} /> : <Moon size={17} />}
            </button>
            <button
              type="button"
              className="admissions-landing-mobile-menu-btn"
              aria-label={mobileNavOpen ? 'Close navigation menu' : 'Open navigation menu'}
              aria-expanded={mobileNavOpen}
              aria-controls="public-landing-primary-nav"
              onClick={() => setMobileNavOpen((open) => !open)}
            >
              {mobileNavOpen ? <X size={18} /> : <Menu size={18} />}
            </button>
            <Button type="button" size="sm" onClick={() => navigate('/login')}>
              Sign in <ArrowRight size={14} />
            </Button>
          </div>
        </div>
      </header>

      {nextIntake && !ribbonDismissed && (
        <div className="public-landing-ribbon" role="status">
          <span className="public-landing-ribbon-dot" aria-hidden="true" />
          <strong>{ribbonLabel}</strong>
          <span>{nextClosing ? ` · closes ${nextClosing}` : ' · deadline TBD'}</span>
          <a href="/applicant-portal">Apply now <ArrowRight size={14} /></a>
          <button
            type="button"
            aria-label="Dismiss announcement"
            onClick={() => setRibbonDismissed(true)}
          >
            <X size={16} />
          </button>
        </div>
      )}

      {/* Hero */}
      <section
        className="admissions-landing-hero-band"
        aria-labelledby="public-landing-hero-title"
        style={{ backgroundImage: `linear-gradient(105deg, rgba(8, 24, 42, .82) 0%, rgba(8, 24, 42, .55) 55%, rgba(8, 24, 42, .25) 100%), url(${publicLandingBackground})` }}
      >
        <div className="admissions-landing-hero-scrim" aria-hidden="true" />
        <div className="admissions-landing-container admissions-landing-hero">
          <div className="admissions-landing-hero-copy">
            <div className={`admissions-landing-status-pill public-landing-live-pill public-landing-live-pill-${status}`} role="status" aria-live="polite">
              <span className="admissions-landing-status-dot" aria-hidden="true" />
              {status === 'loading'
                ? 'Loading live intake status…'
                : status === 'unavailable'
                  ? 'Admissions portal online'
                  : activeIntakes.length > 0
                    ? `${activeIntakes.length} open intake${activeIntakes.length === 1 ? '' : 's'}${nextClosing ? ` · next deadline ${nextClosing}` : ''}`
                    : 'Admissions updates available inside the portal'}
            </div>

            <h1 id="public-landing-hero-title">
              Your gateway to {institutionName}.
            </h1>
            <p className="admissions-landing-lead">
              Apply to study, manage your student or staff account, explore open vacancies, or verify official institutional documents — all in one place.
            </p>

            <div className="admissions-landing-hero-ctas">
              <Button type="button" onClick={() => navigate('/applicant-portal')}>
                Apply online <ArrowRight size={15} />
              </Button>
              <Button type="button" variant="outline" className="admissions-landing-hero-login-btn" onClick={() => navigate('/login')}>
                Student &amp; staff sign in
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
          </div>

          <div className="admissions-landing-hero-visual">
            <div className="admissions-landing-photo-frame">
              <img src={publicLandingStudent} alt={`Student using online services at ${institutionName}`} />
            </div>
            <div className="public-landing-hero-media-caption">
              <span>{institutionName}</span>
              <small>{campusLocation}</small>
            </div>
          </div>
        </div>
      </section>

      <section className="public-landing-trust-strip" aria-label="Institutional trust and accreditation">
        <span><BadgeCheck size={17} /> NCHE accredited</span>
        <span><FileCheck2 size={17} /> Verified official transcripts</span>
        <span><BadgeCheck size={17} /> Online payments</span>
        <span><ShieldCheck size={17} /> 24/7 self-service</span>
        <span><Building2 size={17} /> Multiple campuses</span>
      </section>

      {/* Choose a Portal */}
      <section className="public-landing-portals-section" id="portals" aria-labelledby="public-landing-portals-title">
        <div className="public-landing-section-heading">
          <span className="public-landing-section-eyebrow">QUICK ACCESS</span>
          <h2 id="public-landing-portals-title">Choose your portal</h2>
          <p>Go straight to the service designed for you.</p>
        </div>

        <div className="public-landing-portal-grid">
          <article className="public-landing-portal-card">
            <span className="public-landing-portal-icon"><UserRound size={21} /></span>
            <div className="public-landing-portal-kicker">PROSPECTIVE STUDENTS</div>
            <h3>Applicant portal</h3>
            <p>Browse intakes, submit an online application, pay your fee, and track admission offers.</p>
            <Button type="button" onClick={() => navigate('/applicant-portal')}>
              Open portal <ArrowRight size={14} />
            </Button>
          </article>

          <article className="public-landing-portal-card">
            <span className="public-landing-portal-icon"><UsersRound size={21} /></span>
            <div className="public-landing-portal-kicker">STUDENTS, FACULTY &amp; STAFF</div>
            <h3>Institutional workspace</h3>
            <p>Access registrations, results, fee statements, library loans, and campus operations.</p>
            <Button type="button" variant="outline" onClick={() => navigate('/login')}>
              Sign in <ArrowRight size={14} />
            </Button>
          </article>

          <article className="public-landing-portal-card">
            <span className="public-landing-portal-icon"><Briefcase size={21} /></span>
            <div className="public-landing-portal-kicker">JOIN OUR TEAM</div>
            <h3>Careers &amp; vacancies</h3>
            <p>View current academic and administrative job openings and submit your application.</p>
            <Button type="button" variant="outline" onClick={() => navigate('/careers')}>
              View vacancies <ArrowRight size={14} />
            </Button>
          </article>

          <article className="public-landing-portal-card">
            <span className="public-landing-portal-icon"><FileCheck2 size={21} /></span>
            <div className="public-landing-portal-kicker">EMPLOYERS &amp; PARTNERS</div>
            <h3>Document verification</h3>
            <p>Confirm the authenticity of admission letters, transcripts, and graduation certificates.</p>
            <a className="public-landing-portal-link" href="#verify" style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600, marginTop: 'auto' }}>
              Verify a document <ArrowRight size={14} />
            </a>
          </article>
        </div>
      </section>

      {/* Live Admissions Snapshot */}
      <section className="public-landing-discover-section" id="admissions" aria-labelledby="public-landing-discover-title">
        <div className="public-landing-section-heading">
          <span className="public-landing-section-eyebrow">LIVE CATALOGUE</span>
          <h2 id="public-landing-discover-title">Current intakes &amp; study programmes</h2>
          <p>Published directly from {institutionName}’s admissions calendar.</p>
        </div>

        <div className="public-landing-discover-grid">
          <article className="public-landing-discover-card">
            <div className="public-landing-discover-card-heading">
              <span><CalendarDays size={18} /></span>
              <div>
                <h3>Open intakes</h3>
                <p>{status === 'loaded' ? `${activeIntakes.length} currently open` : 'Checking calendar…'}</p>
              </div>
            </div>
            {status === 'loading' ? (
              <p className="public-landing-discover-empty">Loading published intakes…</p>
            ) : status === 'unavailable' ? (
              <p className="public-landing-discover-empty">Intake details are temporarily unavailable. Visit the applicant portal for updates.</p>
            ) : sortedIntakes.length > 0 ? (
              <div className="public-landing-discover-list">
                {sortedIntakes.slice(0, 4).map((intake) => {
                  const closing = formatShortDate(intake.closesOn)
                  return (
                    <div key={intake.id}>
                      <strong>{intake.name}</strong>
                      <span>{closing ? `Closes ${closing}` : 'Closing date TBA'}</span>
                    </div>
                  )
                })}
              </div>
            ) : (
              <p className="public-landing-discover-empty">No active intakes are open right now. Check back soon for upcoming windows.</p>
            )}
            <NavLink to="/applicant-portal">Apply in applicant portal <ArrowRight size={14} /></NavLink>
          </article>

          <article className="public-landing-discover-card">
            <div className="public-landing-discover-card-heading">
              <span><BookOpen size={18} /></span>
              <div>
                <h3>Accredited programmes</h3>
                <p>{status === 'loaded' ? `${programmes.length} available` : 'Published catalogue'}</p>
              </div>
            </div>
            <div className="public-landing-programme-search">
              <Search size={15} aria-hidden="true" />
              <input
                type="search"
                value={programmeQuery}
                onChange={(event) => setProgrammeQuery(event.target.value)}
                placeholder="Search programme or faculty…"
                aria-label="Search programmes or faculties"
              />
            </div>
            <div className="public-landing-faculty-filters">
              {Array.from(new Set(programmes.map((programme) => programme.faculty).filter(Boolean))).slice(0, 6).map((faculty) => (
                <button
                  key={faculty}
                  type="button"
                  className={programmeQuery.trim() && programmeQuery.trim().toLowerCase() === faculty.toLowerCase() ? 'is-active' : undefined}
                  onClick={() => setProgrammeQuery((current) => current.toLowerCase() === faculty.toLowerCase() ? '' : faculty as string)}
                >
                  {faculty}
                </button>
              ))}
            </div>
            {status === 'loading' ? (
              <p className="public-landing-discover-empty">Loading programmes…</p>
            ) : status === 'unavailable' ? (
              <p className="public-landing-discover-empty">Programme details are temporarily unavailable. Visit the applicant portal for updates.</p>
            ) : filteredProgrammes.length > 0 ? (
              <div className="public-landing-discover-list">
                {filteredProgrammes.slice(0, 6).map((programme) => (
                  <div key={programme.id}>
                    <strong>{programme.name}</strong>
                    <span>{programme.code}{programme.faculty ? ` · ${programme.faculty}` : ''}</span>
                  </div>
                ))}
              </div>
            ) : (
              <p className="public-landing-discover-empty">No programmes match your search.</p>
            )}
            <NavLink to="/applicant-portal">Browse full catalogue <ArrowRight size={14} /></NavLink>
          </article>
        </div>
      </section>

      {/* Inline Official Document Verification */}
      <section className="public-landing-trust-section" id="verify" aria-labelledby="public-landing-verify-title">
        <div className="public-landing-trust-icon"><ShieldCheck size={24} /></div>
        <div className="public-landing-trust-copy">
          <span className="public-landing-section-eyebrow">PUBLIC VERIFICATION</span>
          <h2 id="public-landing-verify-title">Verify an official document</h2>
          <p>Enter the verification code printed on an issued letter, transcript, or certificate to confirm its authenticity.</p>
        </div>
        <form
          onSubmit={handleVerifySubmit}
          style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', minWidth: 280 }}
        >
          <select
            aria-label="Document type"
            value={verifyType}
            onChange={(event) => setVerifyType(event.target.value)}
            style={{ padding: '9px 12px', borderRadius: 8, border: '1px solid #cbd5e1', background: '#fff', color: '#0f172a', fontSize: 13 }}
          >
            <option value="ADMISSION_LETTER">Admission Letter</option>
            <option value="PROOF_OF_ENROLMENT">Proof of Enrolment</option>
            <option value="CERTIFICATE">Certificate</option>
            <option value="TRANSCRIPT">Transcript</option>
          </select>
          <input
            type="text"
            value={verifyCode}
            onChange={(event) => setVerifyCode(event.target.value)}
            placeholder="Verification code"
            aria-label="Verification code"
            required
            style={{ padding: '9px 12px', borderRadius: 8, border: '1px solid #cbd5e1', background: '#fff', color: '#0f172a', fontSize: 13, minWidth: 180 }}
          />
          <Button type="submit" size="sm">Verify</Button>
        </form>
      </section>

      {/* Campuses (only shown when published) */}
      {campuses.length > 0 && (
        <section className="public-landing-services" id="campuses" aria-labelledby="public-landing-campuses-title">
          <div className="public-landing-section-heading">
            <span className="public-landing-section-eyebrow">LOCATIONS</span>
            <h2 id="public-landing-campuses-title">Our campuses</h2>
          </div>
          <div className="public-landing-service-grid">
            {campuses.map((campus) => (
              <article className="public-landing-service-card" key={campus.id}>
                <span><MapPin size={20} /></span>
                <h3>{campus.name}</h3>
                <p>{campus.location || `Campus code: ${campus.code}`}</p>
              </article>
            ))}
          </div>
        </section>
      )}

      {/* FAQs */}
      <section className="public-landing-faq-section" id="help" aria-labelledby="public-landing-faq-title">
        <div className="public-landing-section-heading">
          <span className="public-landing-section-eyebrow">HELP &amp; GUIDANCE</span>
          <h2 id="public-landing-faq-title">Quick answers</h2>
        </div>
        <div className="public-landing-faq-list">
          <details open>
            <summary>Which portal should I use?<ChevronDown size={15} aria-hidden="true" /></summary>
            <p>Use the <strong>Applicant portal</strong> to browse intakes and submit an admission application. Use <strong>Student &amp; staff sign in</strong> for existing institutional accounts.</p>
          </details>
          <details>
            <summary>How do I reset a forgotten password?<ChevronDown size={15} aria-hidden="true" /></summary>
            <p>Click <strong>Sign in</strong> and choose “Forgot password?” to receive a reset link at your registered email address.</p>
          </details>
          <details>
            <summary>Can employers verify my transcript or admission letter?<ChevronDown size={15} aria-hidden="true" /></summary>
            <p>Yes — anyone can use the <strong>Verify an official document</strong> section above with the verification code printed on your document.</p>
          </details>
          <details>
            <summary>Where can I find job openings?<ChevronDown size={15} aria-hidden="true" /></summary>
            <p>Open the <strong>Careers</strong> page from the navigation menu to view active academic and administrative vacancies.</p>
          </details>
        </div>
      </section>

      {/* Campus news & key dates */}
      <section className="public-landing-news-section" aria-labelledby="public-landing-news-title">
        <div className="public-landing-section-heading">
          <span className="public-landing-section-eyebrow">CALENDAR &amp; NEWS</span>
          <h2 id="public-landing-news-title">Key dates</h2>
          <p>Upcoming deadlines and campus milestones.</p>
        </div>
        <div className="public-landing-news-grid">
          <article className="public-landing-news-card">
            <span><CalendarDays size={20} /></span>
            <div>
              <small>Intake</small>
              <strong>{nextClosing ? `Applications close ${nextClosing}` : 'Applications opening soon'}</strong>
              <p>Submit your online application before the published deadline.</p>
            </div>
          </article>
          <article className="public-landing-news-card">
            <span><BookOpen size={20} /></span>
            <div>
              <small>Academic</small>
              <strong>Semester opening</strong>
              <p>Central registration and orientation are announced on the applicant portal.</p>
            </div>
          </article>
          <article className="public-landing-news-card">
            <span><MapPin size={20} /></span>
            <div>
              <small>Campus</small>
              <strong>Welcome events</strong>
              <p>Orientation and welcome activities for new students at each campus.</p>
            </div>
          </article>
        </div>
      </section>

      {/* Footer */}
      <footer className="public-landing-site-footer" id="contact">
        <div className="public-landing-footer-grid">
          <div className="public-landing-footer-brand">
            <div className="public-landing-brand">
              <img
                src={logoSrc}
                alt=""
                onError={(event) => {
                  const fallback = new URL(defaultInstitutionLogo, window.location.origin).href
                  if (event.currentTarget.src !== fallback) event.currentTarget.src = defaultInstitutionLogo
                }}
              />
              <span>
                <strong>{institutionName}</strong>
                <small>Official Digital Portal</small>
              </span>
            </div>
            <p>Digital access to admissions, academics, finance, careers, and official document verification.</p>
          </div>

          <div className="public-landing-footer-column">
            <strong>Portals</strong>
            <NavLink to="/applicant-portal">Applicant portal</NavLink>
            <NavLink to="/login">Student &amp; staff sign in</NavLink>
            <NavLink to="/careers">Careers &amp; vacancies</NavLink>
            <a href="#verify">Verify a document</a>
          </div>

          <div className="public-landing-footer-column">
            <strong>Information</strong>
            <a href="#admissions">Open intakes</a>
            <a href="#admissions">Study programmes</a>
            {campuses.length > 0 && <a href="#campuses">Campuses</a>}
            <a href="#help">Help &amp; FAQs</a>
          </div>

          <address className="public-landing-footer-column public-landing-footer-contact">
            <strong>Contact</strong>
            {contactItems.length > 0 ? (
              contactItems.map(({ label, href, icon: ContactIcon }) => (
                <div className="public-landing-contact-item" key={label}>
                  <span><ContactIcon size={15} /></span>
                  {href ? <a href={href}>{label}</a> : <p>{label}</p>}
                </div>
              ))
            ) : (
              <p className="public-landing-contact-empty">
                {status === 'loading'
                  ? 'Loading contact details…'
                  : 'Contact details are available through the institution offices.'}
              </p>
            )}
          </address>
        </div>

        <div className="public-landing-footer-bottom">
          <span>© {currentYear} {institutionName}</span>
          <nav aria-label="Legal information">
            <NavLink to="/legal/privacy">Privacy</NavLink>
            <NavLink to="/legal/terms">Terms</NavLink>
            <NavLink to="/legal/admissions-policy">Admissions policy</NavLink>
            <NavLink to="/legal/data-protection">Data protection</NavLink>
          </nav>
          <span>Powered by TIMS</span>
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
    </main>
  )
}
