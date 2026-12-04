import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { ClipboardList, FileText, Plus } from 'lucide-react'
import { admissionsApi, type ApiAssessmentComponent, type ApiAssessmentMark, type ApiCourseResult, type ApiGradingScale, type ApiOffering, type ApiResultCorrection } from '../admissions-api'
import { EntitySearchSelect, StudentSearchSelect, type StudentSearchOption } from './EntitySearchSelect'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableSkeleton } from './ui'
import { ModalShell } from './ModuleWorkspace'

export function LiveExaminations({ path }: { path:string }) {
  const page=path.split('/').pop()
  const isSetup=page==='assessment-setup'
  const isMarksEntry=page==='marks-entry'
  const isModeration=page==='moderation'
  const isPublication=page==='publication'
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [offerings,setOfferings]=useState<ApiOffering[]>([])
  const [courses,setCourses]=useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [gradingScales,setGradingScales]=useState<ApiGradingScale[]>([])
  const [offeringId,setOfferingId]=useState('')
  const [components,setComponents]=useState<ApiAssessmentComponent[]>([])
  const [componentId,setComponentId]=useState('')
  const [marks,setMarks]=useState<ApiAssessmentMark[]>([])
  const [results,setResults]=useState<ApiCourseResult[]>([])
  const [corrections,setCorrections]=useState<ApiResultCorrection[]>([])
  const [transcript,setTranscript]=useState<Awaited<ReturnType<typeof admissionsApi.studentTranscript>>|null>(null)
  const [correctionStudent,setCorrectionStudent]=useState<StudentSearchOption|null>(null)
  const [correctionResultId,setCorrectionResultId]=useState('')
  const [refreshKey,setRefreshKey]=useState(0)
  const [moderationNote,setModerationNote]=useState('')
  const [approvalNote,setApprovalNote]=useState('')
  const [correctionDecisionNote,setCorrectionDecisionNote]=useState('')
  const [dialog,setDialog]=useState<'component'|'mark'|'calculate'|'correction'|'transcript'|null>(null)

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    void (async()=>{
      try{
        const [periods,courseRows,scaleRows]=await Promise.all([
          admissionsApi.academicPeriods(),
          admissionsApi.academicCourses(),
          isModeration ? admissionsApi.gradingScales() : Promise.resolve([]),
        ])
        const selectedPeriod=periods.find(row=>row.active)?.id ?? periods[0]?.id ?? ''
        const correctionRows=isPublication?await admissionsApi.resultCorrections():[]
        if(!active)return
        setCorrections(correctionRows)
        setCourses(courseRows)
        setGradingScales(scaleRows)
        if(selectedPeriod){
          const offeringRows=await admissionsApi.teachingOfferings(selectedPeriod)
          if(!active)return
          setOfferings(offeringRows)
          const selectedOffering=offeringRows.some(row=>row.id===offeringId)?offeringId:offeringRows[0]?.id || ''
          setOfferingId(selectedOffering)
          if(selectedOffering){
            const [componentRows,resultRows]=await Promise.all([
              admissionsApi.examinationComponents(selectedOffering),
              isModeration||isPublication ? admissionsApi.offeringResults(selectedOffering) : Promise.resolve([]),
            ])
            if(!active)return
            setComponents(componentRows);setResults(resultRows)
            const selectedComponent=componentRows.some(row=>row.id===componentId)?componentId:componentRows[0]?.id || ''
            setComponentId(selectedComponent)
            setMarks(selectedComponent&&isMarksEntry ? await admissionsApi.assessmentMarks(selectedComponent) : [])
          }
        }
      }catch(reason){if(active)setError(reason instanceof Error?reason.message:'Examination data could not be loaded')}
      finally{if(active)setLoading(false)}
    })()
    return()=>{active=false}
  },[offeringId,componentId,isMarksEntry,isModeration,isPublication,refreshKey])

  const offeringOptions=offerings.map(row=>{
    const course=courses.find(item=>item.id===row.courseUnitId)
    return {value:row.id,label:course?`${course.code} — ${course.title}`:'Course offering',detail:[row.cohort,`Capacity ${row.capacity}`].filter(Boolean).join(' · ')}
  })
  const gradingScaleOptions=gradingScales.map(row=>({value:row.id,label:`${row.code} — ${row.name}`,detail:`${row.awardLevel} · ${row.scaleType}`}))
  const correctionResultOptions=results.filter(row=>row.studentId===correctionStudent?.id&&row.status==='PUBLISHED').map(row=>({
    value:row.id,
    label:`${correctionStudent?.firstName} ${correctionStudent?.lastName} · ${row.grade}`,
    detail:`${offeringOptions.find(option=>option.value===row.offeringId)?.label ?? 'Course result'} · ${row.status}`,
  }))

  const createComponent=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    if(!offeringId){toast.error('Select a course offering');return}
    try{
      await admissionsApi.createAssessmentComponent({offeringId,code:String(form.get('code')).trim(),name:String(form.get('name')).trim(),weight:Number(form.get('weight')),maximumScore:Number(form.get('maximumScore'))})
      toast.success('Assessment component created');setDialog(null);setRefreshKey(v=>v+1)
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Assessment component could not be created')}
  }
  const recordMark=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    if(!componentId){toast.error('Select an assessment component');return}
    try{await admissionsApi.recordAssessmentMark(componentId,String(form.get('studentId')),Number(form.get('score')));toast.success('Mark recorded');setDialog(null);setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Mark could not be recorded')}
  }
  const submitMark=async(id:string)=>{try{await admissionsApi.submitAssessmentMark(id);toast.success('Mark submitted');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Mark could not be submitted')}}
  const calculate=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{await admissionsApi.calculateCourseResult({offeringId,studentId:String(form.get('studentId')),gradingScaleId:String(form.get('gradingScaleId'))});toast.success('Course result calculated');setDialog(null);setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Result could not be calculated')}
  }
  const moderate=async(id:string,approved:boolean)=>{
    if(!moderationNote.trim()){toast.error('Enter a moderation reason');return}
    try{await admissionsApi.moderateCourseResult(id,approved,moderationNote.trim());toast.success(approved?'Result moderated':'Result returned to lecturer');setModerationNote('');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Moderation failed')}
  }
  const approve=async(id:string)=>{
    if(!approvalNote.trim()){toast.error('Enter an approval reason');return}
    try{await admissionsApi.approveCourseResult(id,approvalNote.trim());toast.success('Result approved');setApprovalNote('');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Approval failed')}
  }
  const publish=async(id:string)=>{try{await admissionsApi.publishCourseResult(id);toast.success('Result published');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Publication failed')}}
  const decideCorrection=async(id:string,approved:boolean)=>{
    if(!correctionDecisionNote.trim()){toast.error('Enter a correction decision reason');return}
    try{await admissionsApi.decideResultCorrection(id,approved,correctionDecisionNote.trim());toast.success(approved?'Correction approved':'Correction rejected');setCorrectionDecisionNote('');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Correction decision failed')}
  }
  const requestCorrection=async(event:FormEvent<HTMLFormElement>)=>{event.preventDefault();const form=new FormData(event.currentTarget);try{await admissionsApi.requestResultCorrection(String(form.get('courseResultId')),String(form.get('reason')).trim(),Number(form.get('newTotal')));toast.success('Correction request submitted');setDialog(null);setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Correction request failed')}}
  const loadTranscript=async(event:FormEvent<HTMLFormElement>)=>{event.preventDefault();const form=new FormData(event.currentTarget);try{setTranscript(await admissionsApi.studentTranscript(String(form.get('studentId'))));setDialog(null)}catch(reason){toast.error(reason instanceof Error?reason.message:'Transcript could not be loaded')}}
  const workflowResults=results.filter(row=>isModeration
    ?row.status==='DRAFT'||row.status==='MODERATED'
    :row.status==='APPROVED'||row.status==='PUBLISHED')

  if(error)return <ErrorState title="Examination data unavailable" description={error} onRetry={()=>setRefreshKey(v=>v+1)} />
  return <section className="live-academic-page">
    <h2>{isSetup?'Assessment setup':isMarksEntry?'Marks entry':isModeration?'Moderation & approvals':'Results publication'}</h2>
    <Card className="live-form-card"><div className="live-form-grid"><EntitySearchSelect label="Course offering" name="offeringSelection" value={offeringId} options={offeringOptions} onChange={value=>{setOfferingId(value);setComponentId('');setCorrectionStudent(null);setCorrectionResultId('')}} required /></div></Card>
    {loading?<TableSkeleton rows={6} columns={5} label="Loading examination records"/>:<>
      {isSetup&&<>
        <Button onClick={()=>setDialog('component')}><Plus size={14}/>Add assessment component</Button>
        {dialog==='component'&&<ModalShell title="Add assessment component" description="Define a component and its contribution to the selected course offering." icon={<ClipboardList size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-assessment-component">Create component</Button></>}>
          <form id="create-assessment-component" onSubmit={createComponent}><div className="live-form-grid">
            <label className="live-field"><span>Code</span><input name="code" required maxLength={24}/></label><label className="live-field"><span>Name</span><input name="name" required maxLength={150}/></label><label className="live-field"><span>Weight (%)</span><input name="weight" type="number" min="0.001" max="100" step="0.001" required/></label><label className="live-field"><span>Maximum score</span><input name="maximumScore" type="number" min="0.001" step="0.001" required/></label>
          </div></form>
        </ModalShell>}
      </>}
      {isSetup&&<Card className="live-table-card"><div className="live-form-heading"><strong>Assessment components</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Component</th><th>Weight</th><th>Maximum</th><th>Status</th><th>Action</th></tr></thead><tbody>{components.length===0?<TableEmptyRow colSpan={5} message="No assessment components configured."/>:components.map(row=><tr key={row.id}><td><strong>{row.name}</strong><small>{row.code}</small></td><td>{row.weight}%</td><td>{row.maximumScore}</td><td><Badge tone={row.status==='SUBMITTED'||row.status==='APPROVED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" variant="outline" onClick={()=>void admissionsApi.submitAssessmentComponent(row.id).then(()=>setRefreshKey(v=>v+1)).catch(reason=>toast.error(reason instanceof Error?reason.message:'Submission failed'))}>Submit</Button>}</td></tr>)}</tbody></table></div></Card>}
      {isMarksEntry&&<>
      <Button onClick={()=>setDialog('mark')} disabled={!components.length}><Plus size={14}/>Record mark</Button>
      {dialog==='mark'&&<ModalShell title="Record assessment mark" description="Enter a student's score for an assessment component. The mark starts as a draft until submitted." icon={<ClipboardList size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="record-assessment-mark">Save mark</Button></>}>
        <form id="record-assessment-mark" onSubmit={recordMark}><div className="live-form-grid">
          <label className="live-field"><span>Component</span><select value={componentId} onChange={event=>setComponentId(event.target.value)}><option value="" disabled>Select component</option>{components.map(row=><option value={row.id} key={row.id}>{row.code} — {row.name}</option>)}</select></label><StudentSearchSelect key={`marks-${offeringId}`} label="Student" name="studentId" required/><label className="live-field"><span>Score</span><input name="score" type="number" min="0" step="0.001" required/></label>
        </div></form>
      </ModalShell>}
      <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Score</th><th>Status</th><th>Action</th></tr></thead><tbody>{marks.length===0?<TableEmptyRow colSpan={4} message="No marks recorded."/>:marks.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.score}</td><td><Badge tone={row.status==='SUBMITTED'||row.status==='APPROVED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" variant="outline" onClick={()=>void submitMark(row.id)}>Submit</Button>}</td></tr>)}</tbody></table></div></Card></>}
      {isModeration&&<>
        <Button onClick={()=>setDialog('calculate')}><Plus size={14}/>Calculate course result</Button>
        {dialog==='calculate'&&<ModalShell title="Calculate course result" description="Calculate a student's result from submitted marks using the selected grading scale." icon={<ClipboardList size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="calculate-course-result">Calculate result</Button></>}>
          <form id="calculate-course-result" onSubmit={calculate}><div className="live-form-grid"><StudentSearchSelect key={`result-${offeringId}`} label="Student" name="studentId" required/><EntitySearchSelect label="Grading scale" name="gradingScaleId" options={gradingScaleOptions} required emptyMessage="No grading scales are available."/></div></form>
        </ModalShell>}
      </>}
      {(isModeration||isPublication)&&<Card className="live-table-card"><div className="live-form-heading"><strong>{isModeration?'Moderation queue':'Results ready for publication'}</strong></div>
        {isModeration&&<label className="live-field decision-reason-form"><span>Moderation / approval reason (required)</span><textarea value={moderationNote} onChange={event=>setModerationNote(event.target.value)} maxLength={500} required placeholder="Explain moderation outcome or the next action"/></label>}
        {isModeration&&<label className="live-field decision-reason-form"><span>Approval reason (required for moderated results)</span><textarea value={approvalNote} onChange={event=>setApprovalNote(event.target.value)} maxLength={500} required placeholder="Explain why the result is approved"/></label>}
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Total</th><th>Grade</th><th>Pass</th><th>Status / review</th><th>Actions</th></tr></thead><tbody>{workflowResults.length===0?<TableEmptyRow colSpan={6} message={isModeration?'No results awaiting moderation or approval.':'No approved results are ready for publication.'}/>:workflowResults.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.totalScore}</td><td>{row.grade}</td><td><Badge tone={row.passStatus?'success':'warning'}>{row.passStatus?'Pass':'Fail'}</Badge></td><td><strong>{row.status}</strong>{row.moderatedAt&&<small>{row.moderationApproved?'Moderated':'Returned'} by {row.moderatedBy ?? 'reviewer'} · {new Date(row.moderatedAt).toLocaleString()}</small>}{row.moderationNote&&<small>{row.moderationNote}</small>}{row.approvedAt&&<small>Approved by {row.approvedBy ?? 'reviewer'} · {new Date(row.approvedAt).toLocaleString()}</small>}</td><td>{row.status==='DRAFT'&&<><Button size="sm" onClick={()=>void moderate(row.id,true)}>Moderate</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void moderate(row.id,false)}>Return</Button></>}{row.status==='MODERATED'&&<Button size="sm" onClick={()=>void approve(row.id)}>Approve</Button>}{row.status==='APPROVED'&&<Button size="sm" onClick={()=>void publish(row.id)}>Publish</Button>}</td></tr>)}</tbody></table></div></Card>}
      {isPublication&&<Card className="live-table-card"><div className="live-form-heading"><strong>Result correction decisions</strong></div><label className="live-field decision-reason-form"><span>Decision reason (required)</span><textarea value={correctionDecisionNote} onChange={event=>setCorrectionDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Result</th><th>Change</th><th>Request</th><th>Outcome / review</th><th>Action</th></tr></thead><tbody>{corrections.length===0?<TableEmptyRow colSpan={5} message="No result corrections."/>:corrections.map(row=><tr key={row.id}><td>{row.courseResultId}</td><td>{row.previousTotal} → {row.newTotal}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{row.reviewedBy ?? 'Reviewer'} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.reviewNote&&<small>{row.reviewNote}</small>}{row.status==='APPROVED'&&<small>Next: published result is updated.</small>}{row.status==='REJECTED'&&<small>Next: original published result remains unchanged.</small>}{row.status==='PENDING'&&<small>Next: awaiting your approval.</small>}</td><td>{row.status==='PENDING'&&<><Button size="sm" onClick={()=>void decideCorrection(row.id,true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void decideCorrection(row.id,false)}>Reject</Button></>}</td></tr>)}</tbody></table></div></Card>}
      {isPublication&&<>
        <div className="live-module-action-row">
          <Button variant="outline" onClick={()=>setDialog('correction')}><FileText size={14}/>Request result correction</Button>
          <Button onClick={()=>setDialog('transcript')}><FileText size={14}/>Load transcript</Button>
        </div>
        {dialog==='correction'&&<ModalShell title="Request result correction" description="Select a published result, propose the corrected score, and provide an auditable reason." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="request-result-correction">Submit request</Button></>}>
          <form id="request-result-correction" onSubmit={requestCorrection}><div className="live-form-grid"><StudentSearchSelect key={`correction-${offeringId}`} label="Student" name="correctionStudentSelection" onSelect={student=>{setCorrectionStudent(student);setCorrectionResultId('')}} required/><EntitySearchSelect label="Published result" name="courseResultId" value={correctionResultId} options={correctionResultOptions} onChange={setCorrectionResultId} required placeholder={correctionStudent?'Search this student’s published results':'Select a student first'} emptyMessage="No published results for this student in the selected offering."/><label className="live-field"><span>New total score</span><input name="newTotal" type="number" min="0" step="0.001" required/></label><label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label></div></form>
        </ModalShell>}
        {dialog==='transcript'&&<ModalShell title="Load student transcript" description="Choose a student to view published results, GPA, and progression." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="load-student-transcript">Load transcript</Button></>}>
          <form id="load-student-transcript" onSubmit={loadTranscript}><div className="live-form-grid"><StudentSearchSelect label="Student" name="studentId" required/></div></form>
        </ModalShell>}
        {transcript&&<Card className="live-table-card"><div className="live-form-heading"><strong>GPA: {transcript.gpa} · CGPA: {transcript.cgpa} · {transcript.progression}</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Grade</th><th>Points</th><th>Total</th></tr></thead><tbody>{transcript.publishedResults.length===0?<TableEmptyRow colSpan={4} message="No published results."/>:transcript.publishedResults.map(row=><tr key={row.id}><td>{offeringOptions.find(option=>option.value===row.offeringId)?.label ?? row.offeringId}</td><td>{row.grade}</td><td>{row.gradePoints ?? '—'}</td><td>{row.totalScore}</td></tr>)}</tbody></table></div></Card>}
      </>}
    </>}
  </section>
}
