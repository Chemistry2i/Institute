import { ArrowLeft, CalendarDays, FileCheck2, Lock, Scale, ShieldCheck } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { institutionDefaults } from '../../data'
import { ModalShell } from '../shared/ModuleWorkspace'
import { Button } from '../shared/ui'

export type LegalDocKey = 'privacy' | 'terms' | 'admissions-policy' | 'data-protection'

export type LegalDocument = {
  key: LegalDocKey
  title: string
  subtitle: string
  sections: Array<{ heading: string; body: string }>
}

export const LEGAL_DOCUMENTS: Record<LegalDocKey, LegalDocument> = {
  privacy: {
    key: 'privacy',
    title: 'Privacy Policy',
    subtitle: 'How the institution handles information submitted through TIMS.',
    sections: [
      {
        heading: '1. Information processed',
        body: 'Depending on how you use the portal, information may include your name, contact details, account identifiers, application and academic history, documents you submit, and records needed to verify an application or payment. The portal also processes technical information required to keep an account and session working.',
      },
      {
        heading: '2. How information is used',
        body: 'Information is used to create and maintain accounts, receive and assess applications, verify identity and supporting documents, administer admissions and enrolment, reconcile payments, provide requested services, communicate updates, and meet applicable institutional record-keeping requirements.',
      },
      {
        heading: '3. Access and disclosure',
        body: 'Access to records is limited according to institutional roles and responsibilities. Information may be shared with authorized service providers that support portal operations, such as communications or payment processing, and with examination bodies or regulators where disclosure is required or otherwise permitted. Information is not used by TIMS for third-party advertising.',
      },
      {
        heading: '4. Safeguards',
        body: 'The institution uses access controls and operational safeguards intended to protect information against unauthorized access, alteration, or disclosure. Users should protect their passwords and verification codes, sign out on shared devices, and report suspected account misuse promptly.',
      },
      {
        heading: '5. Retention',
        body: 'Information is retained in accordance with institutional record schedules and applicable requirements. Retention periods may differ for applications, financial records, and enrolled student records. Contact the institution if you need information about a particular record.',
      },
      {
        heading: '6. Requests and corrections',
        body: 'You may request access to or correction of information associated with your account through the relevant portal workflow or by contacting the institution. Requests may require identity verification and may be subject to applicable record-keeping obligations.',
      },
      {
        heading: '7. Essential browser storage',
        body: 'TIMS may use essential browser storage and authentication cookies to maintain sign-in state, protect sessions, and remember portal preferences. These technologies support core portal functions rather than advertising.',
      },
    ],
  },
  terms: {
    key: 'terms',
    title: 'Terms of Use',
    subtitle: 'Conditions for accessing and using the institution’s TIMS portals.',
    sections: [
      {
        heading: '1. Accurate information',
        body: 'Provide complete and accurate information when creating an account or submitting a form. You are responsible for ensuring that documents and declarations submitted through your account are genuine and relate to you. The institution may request clarification or supporting evidence.',
      },
      {
        heading: '2. Account security',
        body: 'Keep your password, verification codes, application references, and access links private. Notify the institution if you believe someone else has accessed your account. You are responsible for activity carried out through your account until the institution is notified of suspected misuse.',
      },
      {
        heading: '3. Appropriate use',
        body: 'Use the portal only for its intended institutional services. Do not attempt to bypass access controls, interfere with the service, upload malicious content, impersonate another person, or access records that are not assigned to you.',
      },
      {
        heading: '4. Applications and decisions',
        body: 'Submitting an application does not guarantee admission, an offer, or a particular outcome. Applications are assessed under the applicable institutional requirements and available capacity. Keep your contact details current so that you can receive requests and decisions.',
      },
      {
        heading: '5. Fees and payments',
        body: 'Review the amount, payment instructions, and any applicable fee conditions shown for the relevant service before paying. A payment is not treated as verified until it has been confirmed in the portal. Refunds or payment corrections are handled under the institution’s published fee rules.',
      },
      {
        heading: '6. Availability and updates',
        body: 'The institution may update portal content, workflows, deadlines, or service availability. The portal may occasionally be unavailable for maintenance or reasons outside the institution’s control. Important decisions and deadlines should be confirmed through official institutional communications.',
      },
      {
        heading: '7. Questions',
        body: 'If you have a question about these terms or need help using a portal, contact the institution using the published contact details or the relevant portal support channel.',
      },
    ],
  },
  'admissions-policy': {
    key: 'admissions-policy',
    title: 'Admissions & Fee Policy',
    subtitle: 'An overview of application review, admissions decisions, and application fees.',
    sections: [
      {
        heading: '1. Entry requirements',
        body: 'Applicants must meet the published entry requirements for the selected programme and intake. Meeting minimum requirements makes an application eligible for consideration but does not guarantee admission where places are limited.',
      },
      {
        heading: '2. Application review',
        body: 'Applications may be checked for completeness, payment status, identity, academic qualifications, and supporting documents. Applications can move through screening, faculty review, and approval stages. The portal displays the current recorded stage where available.',
      },
      {
        heading: '3. Application fees and payment',
        body: 'The applicable application fee and payment instructions are shown in the portal for the selected intake. Applicants should use the displayed reference and retain their receipt. Payment must be verified before an application can proceed where the intake requires a fee.',
      },
      {
        heading: '4. Decisions and offers',
        body: 'An offer may include conditions, required documents, an acceptance deadline, or other next steps. Read the offer carefully and respond through the applicant portal by the date shown. An offer is not confirmed until the required response is recorded.',
      },
      {
        heading: '5. Waitlists, appeals, and deferrals',
        body: 'Waitlist placement, an appeal, or a request to defer is not an admission guarantee. Where these options are available, submit the request through the portal and follow any stated requirements and timelines. The institution will communicate the recorded outcome.',
      },
      {
        heading: '6. Changes and withdrawal',
        body: 'Intake dates, programme availability, capacity, and fees may change. Applicants should rely on the current details shown in the portal and official notices. An applicant may request withdrawal through the portal where that function is available; fee treatment remains subject to the published fee rules.',
      },
      {
        heading: '7. Official information',
        body: 'This page summarizes admissions and fee information for portal users. If a portal display conflicts with a formal offer, fee schedule, or other official institutional notice, contact the institution for clarification before acting.',
      },
    ],
  },
  'data-protection': {
    key: 'data-protection',
    title: 'Data Protection & Retention Notice',
    subtitle: 'How institutional records are handled, protected, and retained in TIMS.',
    sections: [
      {
        heading: '1. Records covered',
        body: 'This notice covers personal, identity, academic, application, document, communication, and transaction records processed through TIMS. The information handled depends on the service you use and the information required to complete that service.',
      },
      {
        heading: '2. Processing purposes',
        body: 'Records support admissions, enrolment, student administration, identity and document verification, fee processing, communication, and institutional reporting. Where consent is required for a particular use, the institution will request it; other processing may be governed by applicable institutional duties and requirements.',
      },
      {
        heading: '3. Access and disclosure',
        body: 'Access is provided to personnel with relevant responsibilities and permissions. Information may be processed by service providers supporting the institution’s operations, or disclosed to examination bodies, regulators, or other parties where required or permitted for an institutional purpose.',
      },
      {
        heading: '4. Retention and disposal',
        body: 'The institution determines retention periods using its records schedules and applicable requirements. Some academic, financial, or administrative records may need to be retained after an application or account is closed. Records are disposed of or anonymized when retention is no longer required and the applicable process allows it.',
      },
      {
        heading: '5. Security and accountability',
        body: 'The institution applies access controls and other safeguards intended to protect records. Access and important actions may be recorded for operational accountability. Users should keep account credentials confidential and report suspected exposure or unauthorized access.',
      },
      {
        heading: '6. Individual requests',
        body: 'You may ask the institution about records associated with you, request correction of inaccurate information, or raise a concern about how information is handled. The institution may need to verify your identity and may be required to retain some records.',
      },
      {
        heading: '7. Contact and updates',
        body: 'Use the contact details published on the public portal to direct a data-protection question to the institution. This notice may be updated when portal practices, institutional requirements, or applicable obligations change.',
      },
    ],
  },
}

function legalSectionId(key: LegalDocKey, heading: string) {
  return `${key}-${heading.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`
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
      description={`${doc.subtitle} Template copy for institutional review.`}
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
    <main className="legal-page-wrap">
      <header className="legal-site-header">
        <Link to="/" className="legal-site-brand">
          <span className="legal-site-brand-mark" aria-hidden="true">{institutionDefaults.shortName.slice(0, 1)}</span>
          <span><strong>{institutionDefaults.name}</strong><small>Policies &amp; notices</small></span>
        </Link>
        <nav aria-label="Public portal navigation">
          <Link to="/applicant-portal">Applicant portal</Link>
          <Link to="/login" className="legal-sign-in-link">Sign in</Link>
        </nav>
      </header>

      <div className="legal-content-layout">
        <aside className="legal-sidebar">
          <span className="legal-sidebar-eyebrow">POLICY TEMPLATES</span>
          <h2>Documents</h2>
          <p>Review the policies and notices that apply when you use the institution’s portals.</p>
          <nav className="legal-document-nav" aria-label="Legal documents">
            {(Object.keys(LEGAL_DOCUMENTS) as LegalDocKey[]).map((documentKey) => (
              <Link key={documentKey} to={`/legal/${documentKey}`} className={documentKey === key ? 'active' : ''}>
                <span className="legal-document-nav-icon">{iconForDoc(documentKey)}</span>
                <span>{LEGAL_DOCUMENTS[documentKey].title}</span>
              </Link>
            ))}
          </nav>
          <div className="legal-sidebar-help">
            <ShieldCheck size={18} />
            <strong>Need clarification?</strong>
            <p>Contact the institution using the details published on the public portal.</p>
            <Link to="/">View public portal <ArrowLeft size={13} /></Link>
          </div>
        </aside>

        <article className="legal-page-card">
          <div className="legal-page-top">
            <Link to="/" className="legal-back-link"><ArrowLeft size={15} /> Back to public portal</Link>
            <span className="legal-page-updated"><CalendarDays size={14} /> Review date not published</span>
          </div>
          <header className="legal-page-header">
            <span className="legal-page-icon">{iconForDoc(key)}</span>
            <div>
              <span className="legal-page-kicker">INSTITUTIONAL POLICY TEMPLATE</span>
              <h1>{doc.title}</h1>
              <p>{doc.subtitle}</p>
            </div>
          </header>
          <div className="legal-policy-callout">
            <ShieldCheck size={18} />
            <p>Template copy only—not legal advice or approved institutional policy. The institution should review and complete this notice before publishing or relying on it.</p>
          </div>
          <div className="legal-reading-layout">
            <nav className="legal-table-of-contents" aria-label="On this page">
              <strong>On this page</strong>
              {doc.sections.map((section) => (
                <a key={section.heading} href={`#${legalSectionId(key, section.heading)}`}>{section.heading}</a>
              ))}
            </nav>
            <div className="legal-doc-sections">
              {doc.sections.map((section) => (
                <section key={section.heading} id={legalSectionId(key, section.heading)} className="legal-doc-section">
                  <h2>{section.heading}</h2>
                  <p>{section.body}</p>
                </section>
              ))}
            </div>
          </div>
          <div className="legal-page-document-footer">
            <span>Template for review by {institutionDefaults.name}</span>
            <Link to="/applicant-portal">Open applicant portal</Link>
          </div>
        </article>
      </div>

      <footer className="legal-page-footer">
        <span>© {new Date().getFullYear()} {institutionDefaults.name}</span>
        <span>Policies and portal information</span>
      </footer>
    </main>
  )
}
