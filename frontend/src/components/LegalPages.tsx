import { ArrowLeft, FileCheck2, Lock, Scale, ShieldCheck } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { ModalShell } from './ModuleWorkspace'
import { Button } from './ui'

export type LegalDocKey = 'privacy' | 'terms' | 'admissions-policy' | 'data-protection'

export type LegalDocument = {
  key: LegalDocKey
  title: string
  subtitle: string
  updatedOn: string
  sections: Array<{ heading: string; body: string }>
}

export const LEGAL_DOCUMENTS: Record<LegalDocKey, LegalDocument> = {
  privacy: {
    key: 'privacy',
    title: 'Privacy Policy',
    subtitle: 'How the institution collects, uses, and protects applicant and student information.',
    updatedOn: 'December 2026',
    sections: [
      {
        heading: '1. Information We Collect',
        body: 'When you register an applicant account or submit an admission application, TIMS collects your legal name, date of birth, contact details (email and phone number), identification references, academic history, and uploaded supporting documents.',
      },
      {
        heading: '2. How Your Data Is Used',
        body: 'Your information is used strictly for identity verification, academic eligibility screening, faculty admissions review, fee payment reconciliation, official document issuance (such as Admission Letters and Proofs of Enrolment), and statutory regulatory reporting.',
      },
      {
        heading: '3. Security & Confidentiality',
        body: 'Access to applicant records is governed by role-based permissions, encrypted transport, and audited activity logs. Sensitive welfare and health disclosures are restricted to authorized personnel only.',
      },
      {
        heading: '4. Contact & Corrections',
        body: 'You may request corrections to inaccurate personal details through your Applicant Portal or by contacting the Academic Registrar’s office.',
      },
    ],
  },
  terms: {
    key: 'terms',
    title: 'Terms of Use',
    subtitle: 'Rules governing use of the TIMS Admissions & Student Portal.',
    updatedOn: 'December 2026',
    sections: [
      {
        heading: '1. Truthful & Accurate Declarations',
        body: 'All information and academic credentials submitted through this portal must be genuine and belong to the applicant. Submitting forged or altered documents results in automatic disqualification and revocation of any offer issued.',
      },
      {
        heading: '2. Account Responsibility',
        body: 'You are responsible for safeguarding your login credentials and verification codes. Do not share your applicant account or payment references with unauthorized third parties.',
      },
      {
        heading: '3. Portal Availability & Updates',
        body: 'Intake closing dates, programme seat capacities, and fee schedules displayed on the portal reflect the institution’s live configuration and may be updated by the Academic Registrar or Senate.',
      },
    ],
  },
  'admissions-policy': {
    key: 'admissions-policy',
    title: 'Admissions & Fee Policy',
    subtitle: 'Guidelines on application screening, offers, waitlists, and application fees.',
    updatedOn: 'December 2026',
    sections: [
      {
        heading: '1. Eligibility & Cut-Off Criteria',
        body: 'Meeting minimum entry requirements does not guarantee admission where programme seat capacity is limited. Applications are reviewed in stages: Screening, Faculty Review, and Academic Approval.',
      },
      {
        heading: '2. Conditional vs. Unconditional Offers',
        body: 'Conditional offers require the applicant to satisfy stated academic or document conditions before the offer expiry date. Unconditional offers may be accepted immediately upon issuance.',
      },
      {
        heading: '3. Application & Tuition Fee Rules',
        body: 'Application fees cover administrative processing and are generally non-refundable once an application enters screening. Duplicate or verified overpayments may be reviewed for credit or refund through the Bursary.',
      },
    ],
  },
  'data-protection': {
    key: 'data-protection',
    title: 'Data Protection & Retention Notice',
    subtitle: 'Compliance with institutional data governance and statutory privacy standards.',
    updatedOn: 'December 2026',
    sections: [
      {
        heading: '1. Lawful Processing & Consent',
        body: 'By creating an applicant account and submitting an application, you consent to the processing of your academic and identity records for admissions, enrolment, and regulatory verification purposes.',
      },
      {
        heading: '2. Retention & Archival Schedules',
        body: 'Enrolled student academic records are retained permanently in accordance with higher-education regulations. Unsuccessful or abandoned application records are retained only for the configured institutional retention period before anonymization.',
      },
      {
        heading: '3. Third-Party Sharing',
        body: 'Records are never sold or shared for commercial marketing. Disclosures occur only to accredited examination bodies, national higher-education regulators, or approved payment/sponsorship partners with consent.',
      },
    ],
  },
}

const iconForDoc = (key: LegalDocKey) => {
  switch (key) {
    case 'privacy': return <ShieldCheck size={20} />
    case 'terms': return <Scale size={20} />
    case 'admissions-policy': return <FileCheck2 size={20} />
    case 'data-protection': return <Lock size={20} />
  }
}

export function LegalDocumentModal({ docKey, onClose }: { docKey: LegalDocKey; onClose: () => void }) {
  const doc = LEGAL_DOCUMENTS[docKey]
  return (
    <ModalShell
      title={doc.title}
      description={`${doc.subtitle} (Updated ${doc.updatedOn})`}
      icon={iconForDoc(docKey)}
      onClose={onClose}
      footer={<Button type="button" onClick={onClose}>Close</Button>}
    >
      <div className="legal-doc-sections">
        {doc.sections.map((section) => (
          <section key={section.heading} className="legal-doc-section">
            <h4>{section.heading}</h4>
            <p>{section.body}</p>
          </section>
        ))}
      </div>
    </ModalShell>
  )
}

export function LegalPageView() {
  const { slug } = useParams<{ slug: string }>()
  const key: LegalDocKey = slug && slug in LEGAL_DOCUMENTS ? (slug as LegalDocKey) : 'privacy'
  const doc = LEGAL_DOCUMENTS[key]

  return (
    <div className="legal-page-wrap">
      <div className="legal-page-card">
        <div className="legal-page-top">
          <Link to="/admissions/online-application" className="legal-back-link">
            <ArrowLeft size={15} /> Back to Admissions Portal
          </Link>
          <div className="legal-page-tabs" role="navigation" aria-label="Legal documents">
            {(Object.keys(LEGAL_DOCUMENTS) as LegalDocKey[]).map((k) => (
              <Link key={k} to={`/legal/${k}`} className={k === key ? 'active' : ''}>
                {LEGAL_DOCUMENTS[k].title}
              </Link>
            ))}
          </div>
        </div>
        <header className="legal-page-header">
          <span className="legal-page-icon">{iconForDoc(key)}</span>
          <div>
            <h1>{doc.title}</h1>
            <p>{doc.subtitle} · Last updated {doc.updatedOn}</p>
          </div>
        </header>
        <div className="legal-doc-sections">
          {doc.sections.map((section) => (
            <section key={section.heading} className="legal-doc-section">
              <h2>{section.heading}</h2>
              <p>{section.body}</p>
            </section>
          ))}
        </div>
      </div>
    </div>
  )
}
