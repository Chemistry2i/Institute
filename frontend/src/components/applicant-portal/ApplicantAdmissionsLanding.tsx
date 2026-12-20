import { useEffect, useMemo, useState, type FormEvent } from 'react'
import {
  BadgeCheck,
  CheckCircle2,
  ClipboardList,
  CreditCard,
  FileText,
  GraduationCap,
  LogIn,
  MessageSquare,
  Receipt,
  Send,
  Smartphone,
  Upload,
  UserPlus,
} from 'lucide-react'
import { admissionsApi, type ApiIntake, type ApiProgramme } from '../../admissions-api'
import heroBgImg from '../../assets/admissions-hero-bg.jpg'
import heroStudentImg from '../../assets/admissions-hero-student.jpg'
import { Button } from '../ui'

type IntakeCategory = 'all' | 'undergrad' | 'diploma' | 'postgrad'

const defaultInstitutionLogo = '/institution-logo.svg'
const institutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo

function categorizeIntake(name: string): Exclude<IntakeCategory, 'all'> {
  const lower = name.toLowerCase()
  if (lower.includes('postgrad') || lower.includes('master') || lower.includes('phd') || lower.includes('pgd')) return 'postgrad'
  if (lower.includes('diploma') || lower.includes('certificate') || lower.includes('weekend') || lower.includes('distance')) return 'diploma'
  return 'undergrad'
}

function formatFee(amount: number) {
  if (!Number.isFinite(amount) || amount <= 0) return 'No fee'
  return `UGX ${amount.toLocaleString()}`
}

function formatShortDate(isoDate: string) {
  if (!isoDate) return 'Open'
  const parsed = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(parsed.getTime())) return isoDate
  return parsed.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })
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
  const [category, setCategory] = useState<IntakeCategory>('all')
  const [heroMessage, setHeroMessage] = useState('')
  const [heroFeedback, setHeroFeedback] = useState('')
  const [selectedIntake, setSelectedIntake] = useState('')
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [intakes, setIntakes] = useState<ApiIntake[]>([])
  const [catalogLoading, setCatalogLoading] = useState(true)

  useEffect(() => {
    let active = true
    setCatalogLoading(true)
    void admissionsApi.catalog()
      .then((result) => {
        if (!active) return
        setProgrammes(result.programmes ?? [])
        setIntakes((result.intakes ?? []).filter((item) => item.active))
      })
      .catch(() => {
        if (!active) return
        setProgrammes([])
        setIntakes([])
      })
      .finally(() => {
        if (active) setCatalogLoading(false)
      })
    return () => { active = false }
  }, [])

  const visibleIntakes = useMemo(() => {
    if (category === 'all') return intakes
    return intakes.filter((item) => categorizeIntake(item.name) === category)
  }, [category, intakes])

  const facultyGroups = useMemo(() => {
    const grouped = new Map<string, ApiProgramme[]>()
    for (const p of programmes) {
      const key = p.faculty?.trim() || 'General Studies'
      const list = grouped.get(key) ?? []
      list.push(p)
      grouped.set(key, list)
    }
    return Array.from(grouped.entries()).slice(0, 6)
  }, [programmes])

  const nextClosingIntake = useMemo(() => {
    if (!intakes.length) return null
    return [...intakes].sort((a, b) => a.closesOn.localeCompare(b.closesOn))[0]
  }, [intakes])

  const handleHeroMessage = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!heroMessage.trim()) return
    setHeroFeedback(`Sent to Admissions Office: "${heroMessage.trim()}" — Sign in to continue your thread.`)
    setHeroMessage('')
  }

  const scrollToSection = (id: string) => {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' })
  }

  return (
    <div id="top" className="admissions-landing">
      <header className="admissions-landing-header">
        <div className="admissions-landing-container admissions-landing-header-inner">
          <a href="#top" className="admissions-landing-brand">
            <img
              src={institutionLogo}
              alt="Institution logo"
              className="admissions-landing-logo"
              onError={(event) => {
                if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) {
                  event.currentTarget.src = defaultInstitutionLogo
                }
              }}
            />
            <div>
              <strong>TIMS Admissions</strong>
              <small>Tertiary Institution Management System</small>
            </div>
          </a>

          <nav aria-label="Application navigation" className="admissions-landing-nav">
            <a href="#intakes">Open Intakes</a>
            <a href="#guidelines">Guidelines</a>
            <a href="#requirements">Programmes</a>
            <a href="#support">Message Staff</a>
          </nav>

          <div className="admissions-landing-header-actions">
            <Button type="button" variant="ghost" size="sm" onClick={onTrackApplication}>
              Track Application
            </Button>
            <Button type="button" variant="outline" size="sm" onClick={onLogin}>
              <LogIn size={14} /> Login
            </Button>
            <Button type="button" size="sm" onClick={onRegister}>
              <UserPlus size={14} /> Register
            </Button>
          </div>
        </div>
      </header>

      <main className="admissions-landing-main">
        <section
          className="admissions-landing-hero-band"
          style={{ backgroundImage: `url(${heroBgImg})` }}
        >
          <div className="admissions-landing-hero-scrim" aria-hidden="true" />
          <div className="admissions-landing-container admissions-landing-hero">
            <div className="admissions-landing-hero-copy">
              <span className="admissions-landing-status-pill" role="status">
                <span className="admissions-landing-status-dot" aria-hidden="true" />
                {intakes.length > 0 ? `${intakes.length} Active Intake${intakes.length === 1 ? '' : 's'} Open` : 'Admissions Portal Open'}
              </span>

              <h1>Apply for admission in minutes, right from your phone.</h1>

              <p className="admissions-landing-lead">
                Review open academic intakes, read the step-by-step application guidelines, upload your academic credentials,
                and message admissions staff directly whenever you need help.
              </p>

              <div className="admissions-landing-hero-ctas">
                <Button type="button" onClick={onRegister}>
                  <UserPlus size={15} /> Register &amp; Start Application
                </Button>
                <Button type="button" variant="outline" className="admissions-landing-hero-login-btn" onClick={onLogin}>
                  <LogIn size={15} /> Applicant Login
                </Button>
                <Button type="button" variant="ghost" className="admissions-landing-hero-ghost-btn" onClick={() => scrollToSection('guidelines')}>
                  Read Guidelines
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
                  <strong>{programmes.length}</strong>
                  <span>Accredited programmes</span>
                </div>
              </div>
            </div>

            <div className="admissions-landing-hero-visual">
              <div className="admissions-landing-photo-frame">
                <img
                  src={heroStudentImg}
                  alt="Smiling student holding her smartphone while completing her online admission application"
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
                    placeholder="Ask staff a question…"
                  />
                  <button type="submit" aria-label="Send message to admissions staff">
                    <Send size={14} />
                  </button>
                </form>
                {heroFeedback && <small className="admissions-landing-chat-feedback">{heroFeedback}</small>}
              </div>
            </div>
          </div>
        </section>

        <section id="intakes" className="admissions-landing-band admissions-landing-band-muted">
          <div className="admissions-landing-container">
            <div className="admissions-landing-section-head">
              <div>
                <span className="admissions-landing-eyebrow">Live Admission Windows</span>
                <h2>Open intakes &amp; application fees.</h2>
                <p>Live intake windows, closing dates, and official application fees configured by the institution.</p>
              </div>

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

            {catalogLoading ? (
              <p className="admissions-landing-empty">Loading open intakes from the admissions catalog…</p>
            ) : visibleIntakes.length === 0 ? (
              <div className="admissions-landing-empty-card">
                <strong>No active intakes match this filter right now.</strong>
                <p>Register or sign in to view upcoming schedules or track an existing application.</p>
              </div>
            ) : (
              <div className="admissions-landing-intake-grid">
                {visibleIntakes.map((intake) => {
                  const totalSeats = intake.programmeCapacities.reduce((sum, c) => sum + (c.seatCapacity || 0), 0)
                  const progCount = intake.programmeCapacities.length || programmes.length
                  return (
                    <article key={intake.id} className="admissions-landing-intake-card">
                      <div className="admissions-landing-intake-top">
                        <span className="admissions-landing-pill primary">Open · {formatShortDate(intake.opensOn)}</span>
                        <small>Closes {formatShortDate(intake.closesOn)}</small>
                      </div>
                      <div>
                        <h3>{intake.name}</h3>
                        <p>{progCount} programme{progCount === 1 ? '' : 's'} available{totalSeats > 0 ? ` · ${totalSeats.toLocaleString()} seats` : ''}</p>
                      </div>
                      <div className="admissions-landing-intake-meta">
                        <div>
                          <small>Application window</small>
                          <strong>{formatShortDate(intake.opensOn)} – {formatShortDate(intake.closesOn)}</strong>
                        </div>
                        <div>
                          <small>Application Fee</small>
                          <strong>{formatFee(intake.applicationFeeAmount)}</strong>
                        </div>
                      </div>
                      <Button
                        type="button"
                        onClick={() => {
                          setSelectedIntake(intake.name)
                          onRegister()
                        }}
                      >
                        Apply for {intake.name}
                      </Button>
                    </article>
                  )
                })}
              </div>
            )}
          </div>
        </section>

        <section id="guidelines" className="admissions-landing-container admissions-landing-section">
          <div className="admissions-landing-section-copy">
            <span className="admissions-landing-eyebrow">Before You Start</span>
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
        </section>

        <section id="requirements" className="admissions-landing-band admissions-landing-band-muted">
          <div className="admissions-landing-container">
            <div className="admissions-landing-section-copy">
              <span className="admissions-landing-eyebrow">Available Programmes</span>
              <h2>Faculties &amp; study programmes.</h2>
              <p>Live faculties and accredited programmes available for application in this institution.</p>
            </div>

            {facultyGroups.length > 0 ? (
              <div className="admissions-landing-requirements-grid">
                {facultyGroups.map(([faculty, list]) => (
                  <article key={faculty} className="admissions-landing-req-card">
                    <div><h3>{faculty}</h3><span>{list.length} programme{list.length === 1 ? '' : 's'}</span></div>
                    <p>{list.slice(0, 4).map((p) => `${p.code} · ${p.name}`).join(' • ')}{list.length > 4 ? ` (+${list.length - 4} more)` : ''}</p>
                  </article>
                ))}
              </div>
            ) : (
              <div className="admissions-landing-empty-card">
                <strong>Programmes are loaded directly from the institution catalog.</strong>
                <p>Click Register or Login to view available programmes during your application.</p>
              </div>
            )}
          </div>
        </section>

        <section id="support" className="admissions-landing-container admissions-landing-section">
          <div className="admissions-landing-support-card">
            <div className="admissions-landing-support-copy">
              <span className="admissions-landing-eyebrow">Applicant Helpdesk</span>
              <h2>Need help with your upload or payment? Message staff directly.</h2>
              <p>
                Admissions, Bursary, and ICT Officers monitor the portal Monday to Friday (8:00 AM – 5:00 PM).
                Every message is linked to your Application ID so you never have to queue on campus.
              </p>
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
        </section>

        <section id="apply-cta" className="admissions-landing-cta-band">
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
        </section>
      </main>

      <footer className="admissions-landing-footer">
        <div className="admissions-landing-container admissions-landing-footer-grid">
          <div>
            <div className="admissions-landing-footer-brand">
              <GraduationCap size={18} />
              <strong>TIMS Admissions</strong>
            </div>
            <p>Official Student Application &amp; Screening Portal.</p>
          </div>
          <div>
            <strong>Intakes</strong>
            <a href="#intakes">Open Intakes</a>
            <a href="#requirements">Faculties &amp; Programmes</a>
          </div>
          <div>
            <strong>Applicant Guide</strong>
            <a href="#guidelines">Step-by-Step Guidelines</a>
            <a href="#guidelines">Document Checklist</a>
          </div>
          <div>
            <strong>Portal Access</strong>
            <button type="button" onClick={onLogin}>Applicant Login</button>
            <button type="button" onClick={onRegister}>Create Applicant Account</button>
          </div>
        </div>
      </footer>
    </div>
  )
}
