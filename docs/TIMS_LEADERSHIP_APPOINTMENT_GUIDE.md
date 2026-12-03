---
title: "TIMS Leadership Appointment and Registration Guide"
date: "2026-12-03"
toc: true
---

# TIMS Leadership Appointment and Registration Guide

## Purpose

This guide explains how TIMS records appointments for a Dean of Faculty or School, a Head of Department (HOD), and a Dean of Students. It outlines common responsibilities, suitable organizational scope, and the steps an institution's authorized staff administrator should follow.

These are common role descriptions, not universal legal definitions. The institution's statutes, policies, and approved organization chart determine the final title, authority, reporting line, and approval responsibilities.

## Institutions do not all use the same structure

Tertiary institutions may organize academic and student services differently. Uganda's National Council for Higher Education lists universities, other degree-awarding institutions, other tertiary institutions, and campuses. TIMS therefore treats these leadership appointments as optional and lets the institution associate them with the units and campuses it has configured, rather than requiring every institution to create the same hierarchy.

Reference: [National Council for Higher Education — Institutions](https://unche.or.ug/institutions/)

An institution that does not use a Dean or HOD title should not create a placeholder appointment. It can continue to use its own titles and organizational structure.

## Common responsibilities and suitable scope

| Appointment | Common responsibilities | Appointment scope in TIMS |
|---|---|---|
| Dean of Faculty / School | Coordinates academic quality and delivery across the assigned faculty or school; reviews departmental plans, progression, staffing needs, and performance; escalates or approves matters only where institutional policy delegates that authority | One active Faculty or School academic unit |
| Head of Department | Coordinates the department's teaching plan, course delivery, staff workload, assessment readiness, student progression follow-up, and departmental reporting | One active Department academic unit |
| Dean of Students | Coordinates student services, engagement, support, referrals, and student-affairs processes; works with specialist officers on welfare and conduct cases | Whole institution or one active campus, selected for each appointment |

These descriptions do not grant the office-holder automatic authority to approve marks, change student records, view confidential welfare case files, or approve financial transactions. Those powers must be assigned separately under the institution's policy.

## How to register an appointment

An authorized staff administrator should:

1. **Confirm the appointment.** Verify that the institution has approved the office-holder, title, reporting line, start date, and any acting arrangement.
2. **Open the staff profile.** Select the person's existing staff record. If the person is not yet in TIMS, create their staff profile first with the institution's employee number and contact details.
3. **Open “Leadership appointments.”** Choose the appointment type:
   - Dean of Faculty / School
   - Head of Department
   - Dean of Students
4. **Select the correct scope.**
   - For a Dean, select an active Faculty or School.
   - For an HOD, select an active Department.
   - For a Dean of Students, select “Whole institution” or a specific active campus.
5. **Record the appointment details.** Enter the effective start date, whether it is acting, the reason for the appointment, and an optional letter or meeting-minute reference.
6. **Save and verify.** Confirm the appointment appears in the person's history with the selected scope and dates.
7. **Assign system access separately, if required.** Use the institution's access-administration process to grant only the permissions needed for the person's duties. The appointment record itself does not change permissions.
8. **Record the end of the appointment.** When the appointment ends, enter its effective end date and reason. TIMS retains the historical record and records who and when the end was entered.

An appointment can be recorded as acting and can have an end date. Institutions may record successive appointments for the same person; completed records remain in the history rather than being deleted.

## What the current TIMS implementation records

The staff profile supports:

- The appointment title and whether the appointment is acting.
- The Faculty, School, Department, campus, or institution-wide scope appropriate to that title.
- Effective start and end dates.
- An appointment reason and optional reference to an appointment letter or meeting minutes.
- The administrator who recorded or ended the appointment and the corresponding timestamps.
- The end reason and retained appointment history.

The backend checks that the referenced staff member, academic unit, and campus belong to the current institution. It also checks that a Dean is assigned to a Faculty or School and an HOD to a Department.

## Important distinction: appointment versus system permission

An appointment records **who holds an institutional office and where that office applies**. A permission role determines **which actions a person can perform in TIMS**. These are deliberately separate.

Recording a Dean or HOD appointment does not automatically grant access to student, academic, finance, or welfare records. It also does not currently filter the existing application screens or APIs to the selected Faculty, School, Department, or campus. Administrators must assign access separately, and the institution must review the permissions and scope before the office-holder uses the account.

Do not grant an institution-wide permission simply because a person holds a leadership title. If the institution requires Dean- or HOD-specific screens, approvals, or unit-limited record access, those authorization rules must be designed, approved, and tested as a separate follow-up feature.

## Suggested institutional registration checklist

- Confirm the position exists in the approved organization chart.
- Confirm the appointment holder's identity and staff profile.
- Confirm the appointment scope is the correct active unit or campus.
- Record the appointment start date, acting status, reason, and reference.
- Review the person's existing system permissions; add or remove permissions through the approved access process, not through the appointment form.
- Record the appointment end promptly and separately review whether any system permissions should also be revoked or changed.
- Have a second authorized person review sensitive permission changes where institutional policy requires it.
- Retain appointment letters and supporting records according to the institution's records policy.

## Follow-up decisions for institutional leadership

Before using these appointments to drive additional workflows, the institution should approve:

1. Reporting lines and whether faculty, school, or campus leadership positions are required.
2. Which decisions each office may recommend, make, or approve.
3. Whether deputies, co-holders, and acting appointments are permitted and how overlaps are handled.
4. Which system permissions each appointment may receive and who approves them.
5. Whether future dashboards and approvals should be limited to the assigned organizational scope.
6. How confidential student welfare, conduct, health, and safeguarding information will remain protected.

