import { useState, type FormEvent } from 'react'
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
import { Button } from '../ui'

type IntakeCategory = 'all' | 'undergrad' | 'poly' | 'postgrad'

type IntakeCard = {
  id: string
  category: Exclude<IntakeCategory, 'all'>
  badge: string
  badgeTone: 'primary' | 'warning'
  closes: string
  title: string
  subtitle: string
  leftLabel: string
  leftValue: string
  rightLabel: string
  rightValue: string
  ctaLabel: string
}

const INTAKE_CARDS: IntakeCard[] = [
  {
    id: 'utme',
    category: 'undergrad',
    badge: 'Open · Full-Time',
    badgeTone: 'primary',
    closes: 'Closes 31 Aug',
    title: 'UTME Undergraduate (100L)',
    subtitle: '48 Degree Programmes across 7 Faculties',
    leftLabel: 'Min. UTME Score',
    leftValue: '180+',
    rightLabel: 'Screening Fee',
    rightValue: 'UGX 50,000',
    ctaLabel: 'Apply for 100L Intake',
  },
  {
    id: 'direct-entry',
    category: 'undergrad',
    badge: 'Open · Direct Entry',
    badgeTone: 'primary',
    closes: 'Closes 15 Sep',
    title: 'Direct Entry (200L)',
    subtitle: "For Diploma, NCE, IJMB & A'Level Holders",
    leftLabel: 'Min. Grade',
    leftValue: 'Upper Credit',
    rightLabel: 'Screening Fee',
    rightValue: 'UGX 50,000',
    ctaLabel: 'Apply for Direct Entry',
  },
  {
    id: 'nd-hnd',
    category: 'poly',
    badge: 'Closing Soon',
    badgeTone: 'warning',
    closes: 'Closes 20 Aug',
    title: 'Diploma & Certificate',
    subtitle: 'Full-Time & Part-Time Technical Tracks',
    leftLabel: 'Requirement',
    leftValue: '5 Credits + IT',
    rightLabel: 'Form Fee',
    rightValue: 'UGX 35,000',
    ctaLabel: 'Apply for Diploma',
  },
  {
    id: 'postgrad',
    category: 'postgrad',
    badge: 'Open · Postgraduate',
    badgeTone: 'primary',
    closes: 'Closes 30 Sep',
    title: 'PGD, M.Sc. & Ph.D. Intake',
    subtitle: 'School of Postgraduate Studies',
    leftLabel: 'Min. Degree',
    leftValue: '2nd Class Lower',
    rightLabel: 'Application Fee',
    rightValue: 'UGX 80,000',
    ctaLabel: 'Apply for Postgraduate',
  },
  {
    id: 'foundation',
    category: 'undergrad',
    badge: 'Open · Foundation',
    badgeTone: 'primary',
    closes: 'Closes 10 Oct',
    title: 'Higher Education & Pre-Degree',
    subtitle: '1-Year Pathway into Degree Programmes',
    leftLabel: 'Requirement',
    leftValue: "5 O'Level Credits",
    rightLabel: 'Form Fee',
    rightValue: 'UGX 35,000',
    ctaLabel: 'Apply for Foundation',
  },
  {
    id: 'distance',
    category: 'poly',
    badge: 'Open · Flexible',
    badgeTone: 'primary',
    closes: 'Closes 30 Oct',
    title: 'Distance Learning & Weekend',
    subtitle: 'For Working Professionals',
    leftLabel: 'Requirement',
    leftValue: '5 Credits + CV',
    rightLabel: 'Form Fee',
    rightValue: 'UGX 50,000',
    ctaLabel: 'Apply for Weekend',
  },
]

const defaultInstitutionLogo = '/institution-logo.svg'
const institutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo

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

  const visibleIntakes = category === 'all'
    ? INTAKE_CARDS
    : INTAKE_CARDS.filter((item) => item.category === category)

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
              <small>2026/2027 Student Portal</small>
            </div>
          </a>

          <nav aria-label="Application navigation" className="admissions-landing-nav">
            <a href="#intakes">Open Intakes</a>
            <a href="#guidelines">Guidelines</a>
            <a href="#requirements">Requirements</a>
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
        <section className="admissions-landing-container admissions-landing-hero">
          <div className="admissions-landing-hero-copy">
            <span className="admissions-landing-status-pill" role="status">
              <span className="admissions-landing-status-dot" aria-hidden="true" />
              2026/2027 Admissions Now Open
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
              <Button type="button" variant="outline" onClick={onLogin}>
                <LogIn size={15} /> Applicant Login
              </Button>
              <Button type="button" variant="ghost" onClick={() => scrollToSection('guidelines')}>
                Read Guidelines
              </Button>
            </div>

            <div className="admissions-landing-facts">
              <div>
                <strong>31 Aug</strong>
                <span>Undergraduate deadline</span>
              </div>
              <div>
                <strong>4 Steps</strong>
                <span>100% online submission</span>
              </div>
              <div>
                <strong>~18 min</strong>
                <span>Staff reply turnaround</span>
              </div>
            </div>
          </div>

          <div className="admissions-landing-hero-visual">
            <div className="admissions-landing-photo-frame">
              <img
                src="https://lh3.googleusercontent.com/aida/ALJJyrDbxaRl3U36PZTp2qIOtyQSEEr8zTnFU63ElqpExiNSxFXAnwQ_dicdm7OFu3u_0JBJVj53Go5p9Tl7vQ1f_YkgWpxJhPym4_X2C-ufQnDenFCiufpoJfvdCkg6Py1oLywyLpHoUT95cfol4tPmgYeEtu0-mEOtxHj0yGrtkldhjiVaxHdq0sf5MTvj8N7mgcnHsp5K8OD1E119GEl95igILHCninFHMe9C1x2nmrwMfHlhpt6h5WI9G_tdGII"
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
                  <strong>B.Sc. Computer Science</strong>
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
        </section>

        <section id="intakes" className="admissions-landing-band admissions-landing-band-muted">
          <div className="admissions-landing-container">
            <div className="admissions-landing-section-head">
              <div>
                <span className="admissions-landing-eyebrow">Current Admission Windows</span>
                <h2>Open intakes for 2026/2027.</h2>
                <p>Select your programme category below to check deadlines, screening fees, and start your application.</p>
              </div>

              <div className="admissions-landing-tabs" role="tablist" aria-label="Filter open intakes">
                {([
                  ['all', 'All Intakes'],
                  ['undergrad', 'Undergraduate'],
                  ['poly', 'Diploma / Flexible'],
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

            <div className="admissions-landing-intake-grid">
              {visibleIntakes.map((intake) => (
                <article key={intake.id} className="admissions-landing-intake-card">
                  <div className="admissions-landing-intake-top">
                    <span className={`admissions-landing-pill ${intake.badgeTone}`}>{intake.badge}</span>
                    <small>{intake.closes}</small>
                  </div>
                  <div>
                    <h3>{intake.title}</h3>
                    <p>{intake.subtitle}</p>
                  </div>
                  <div className="admissions-landing-intake-meta">
                    <div>
                      <small>{intake.leftLabel}</small>
                      <strong>{intake.leftValue}</strong>
                    </div>
                    <div>
                      <small>{intake.rightLabel}</small>
                      <strong>{intake.rightValue}</strong>
                    </div>
                  </div>
                  <Button
                    type="button"
                    onClick={() => {
                      setSelectedIntake(intake.title)
                      onRegister()
                    }}
                  >
                    {intake.ctaLabel}
                  </Button>
                </article>
              ))}
            </div>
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
              <span className="admissions-landing-eyebrow">Eligibility Guide</span>
              <h2>Entry requirements by faculty.</h2>
              <p>Confirm your academic subject combinations before submitting your form.</p>
            </div>

            <div className="admissions-landing-requirements-grid">
              <article className="admissions-landing-req-card">
                <div><h3>Computing &amp; Sciences</h3><span>2+ Principal Passes</span></div>
                <p><strong>Core Subjects:</strong> Mathematics, Physics, and Chemistry or Computer Studies.</p>
                <p><strong>O&apos;Level:</strong> At least 5 passes including English Language and Mathematics.</p>
              </article>
              <article className="admissions-landing-req-card">
                <div><h3>Engineering &amp; Built Environment</h3><span>2+ Principal Passes</span></div>
                <p><strong>Core Subjects:</strong> Mathematics and Physics (plus Chemistry where applicable).</p>
                <p><strong>O&apos;Level:</strong> At least 5 passes including English, Mathematics, and Physics.</p>
              </article>
              <article className="admissions-landing-req-card">
                <div><h3>Health &amp; Nursing Sciences</h3><span>2+ Principal Passes</span></div>
                <p><strong>Core Subjects:</strong> Biology and Chemistry (plus Physics or Agriculture).</p>
                <p><strong>O&apos;Level:</strong> At least 5 credits in English, Mathematics, Biology, Chemistry, and Physics.</p>
              </article>
              <article className="admissions-landing-req-card">
                <div><h3>Management &amp; Social Sciences</h3><span>2+ Principal Passes</span></div>
                <p><strong>Core Subjects:</strong> Economics, Entrepreneurship, History, or Literature.</p>
                <p><strong>O&apos;Level:</strong> At least 5 passes including English Language and Mathematics.</p>
              </article>
            </div>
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
            <h2>Ready to submit your 2026/2027 application?</h2>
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
            <p>Official Student Application &amp; Screening Portal for the 2026/2027 Academic Session.</p>
          </div>
          <div>
            <strong>Intakes</strong>
            <a href="#intakes">Undergraduate Programmes</a>
            <a href="#intakes">Direct Entry</a>
            <a href="#intakes">Postgraduate &amp; Diploma</a>
          </div>
          <div>
            <strong>Applicant Guide</strong>
            <a href="#guidelines">Step-by-Step Guidelines</a>
            <a href="#guidelines">Document Checklist</a>
            <a href="#requirements">Faculty Entry Requirements</a>
          </div>
          <div>
            <strong>Helpdesk</strong>
            <span>Mon–Fri, 8:00 AM – 5:00 PM</span>
            <button type="button" onClick={onLogin}>Applicant Sign In</button>
            <button type="button" onClick={onRegister}>Create Applicant Account</button>
          </div>
        </div>
      </footer>
    </div>
  )
}
