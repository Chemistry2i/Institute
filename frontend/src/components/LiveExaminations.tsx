import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiAssessmentComponent, type ApiAssessmentMark, type ApiCourseResult, type ApiOffering, type ApiResultCorrection } from '../admissions-api'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableSkeleton } from './ui'

export function LiveExaminations({ path }: { path:string }) {
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [periodId,setPeriodId]=useState('')
  const [offerings,setOfferings]=useState<ApiOffering[]>([])
  const [offeringId,setOfferingId]=useState('')
  const [components,setComponents]=useState<ApiAssessmentComponent[]>([])
  const [componentId,setComponentId]=useState('')
  const [marks,setMarks]=useState<ApiAssessmentMark[]>([])
  const [results,setResults]=useState<ApiCourseResult[]>([])
  const [corrections,setCorrections]=useState<ApiResultCorrection[]>([])
  const [transcript,setTranscript]=useState<Awaited<ReturnType<typeof admissionsApi.studentTranscript>>|null>(null)
  const [refreshKey,setRefreshKey]=useState(0)

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    void (async()=>{
      try{
        const periods=await admissionsApi.academicPeriods()
        const selectedPeriod=periods.find(row=>row.active)?.id ?? periods[0]?.id ?? ''
        setPeriodId(selectedPeriod)
        if(selectedPeriod){
          const offeringRows=await admissionsApi.teachingOfferings(selectedPeriod)
          if(!active)return
          setOfferings(offeringRows)
          const selectedOffering=offeringId || offeringRows[0]?.id || ''
          setOfferingId(selectedOffering)
          if(selectedOffering){
            const [componentRows,resultRows,correctionRows]=await Promise.all([
              admissionsApi.examinationComponents(selectedOffering),
              admissionsApi.offeringResults(selectedOffering),
              admissionsApi.resultCorrections(),
            ])
            if(!active)return
            setComponents(componentRows);setResults(resultRows);setCorrections(correctionRows)
            const selectedComponent=componentId || componentRows[0]?.id || ''
            setComponentId(selectedComponent)
            setMarks(selectedComponent ? await admissionsApi.assessmentMarks(selectedComponent) : [])
          }
        }
      }catch(reason){if(active)setError(reason instanceof Error?reason.message:'Examination data could not be loaded')}
      finally{if(active)setLoading(false)}
    })()
    return()=>{active=false}
  },[offeringId,componentId,refreshKey])

  const createComponent=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    if(!offeringId){toast.error('Select a course offering');return}
    try{
      await admissionsApi.createAssessmentComponent({offeringId,code:String(form.get('code')).trim(),name:String(form.get('name')).trim(),weight:Number(form.get('weight')),maximumScore:Number(form.get('maximumScore'))})
      toast.success('Assessment component created');setRefreshKey(v=>v+1)
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Assessment component could not be created')}
  }
  const recordMark=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    if(!componentId){toast.error('Select an assessment component');return}
    try{await admissionsApi.recordAssessmentMark(componentId,String(form.get('studentId')),Number(form.get('score')));toast.success('Mark recorded');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Mark could not be recorded')}
  }
  const submitMark=async(id:string)=>{try{await admissionsApi.submitAssessmentMark(id);toast.success('Mark submitted');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Mark could not be submitted')}}
  const calculate=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{await admissionsApi.calculateCourseResult({offeringId,studentId:String(form.get('studentId')),gradingScaleId:String(form.get('gradingScaleId'))});toast.success('Course result calculated');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Result could not be calculated')}
  }
  const moderate=async(id:string,approved:boolean)=>{try{await admissionsApi.moderateCourseResult(id,approved,'Reviewed in examination workspace');toast.success(approved?'Result moderated':'Result returned');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Moderation failed')}}
  const approve=async(id:string)=>{try{await admissionsApi.approveCourseResult(id);toast.success('Result approved');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Approval failed')}}
  const publish=async(id:string)=>{try{await admissionsApi.publishCourseResult(id);toast.success('Result published');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Publication failed')}}
  const decideCorrection=async(id:string,approved:boolean)=>{try{await admissionsApi.decideResultCorrection(id,approved);toast.success(approved?'Correction approved':'Correction rejected');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Correction decision failed')}}
  const requestCorrection=async(event:FormEvent<HTMLFormElement>)=>{event.preventDefault();const form=new FormData(event.currentTarget);try{await admissionsApi.requestResultCorrection(String(form.get('courseResultId')),String(form.get('reason')).trim(),Number(form.get('newTotal')));toast.success('Correction request submitted');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Correction request failed')}}
  const loadTranscript=async(event:FormEvent<HTMLFormElement>)=>{event.preventDefault();const form=new FormData(event.currentTarget);try{setTranscript(await admissionsApi.studentTranscript(String(form.get('studentId'))))}catch(reason){toast.error(reason instanceof Error?reason.message:'Transcript could not be loaded')}}

  if(error)return <ErrorState title="Examination data unavailable" description={error} onRetry={()=>setRefreshKey(v=>v+1)} />
  return <section className="live-academic-page">
    <header className="live-module-heading"><div><span className="eyebrow">Assessment & results</span><h1>{path.includes('marks')?'Marks entry':path.includes('moderation')?'Moderation & approvals':path.includes('publication')?'Results publication':'Assessment setup'}</h1><p>Persistent assessment plans, controlled marks, moderated approvals, publication, and corrections.</p></div></header>
    <Card className="live-form-card"><div className="live-form-grid"><label className="live-field"><span>Course offering</span><select value={offeringId} onChange={event=>{setOfferingId(event.target.value);setComponentId('')}}><option value="" disabled>Select offering</option>{offerings.map(row=><option value={row.id} key={row.id}>{row.courseUnitId}{row.cohort?` · ${row.cohort}`:''}</option>)}</select></label></div></Card>
    {loading?<TableSkeleton rows={6} columns={5} label="Loading examination records"/>:<>
      {(path.includes('assessment')||path.includes('/examinations'))&&<Card className="live-form-card"><form onSubmit={createComponent}><div className="live-form-heading"><strong>Add assessment component</strong></div><div className="live-form-grid">
        <label className="live-field"><span>Code</span><input name="code" required maxLength={24}/></label><label className="live-field"><span>Name</span><input name="name" required maxLength={150}/></label><label className="live-field"><span>Weight (%)</span><input name="weight" type="number" min="0.001" max="100" step="0.001" required/></label><label className="live-field"><span>Maximum score</span><input name="maximumScore" type="number" min="0.001" step="0.001" required/></label>
      </div><Button type="submit">Create component</Button></form></Card>}
      <Card className="live-table-card"><div className="live-form-heading"><strong>Assessment components</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Component</th><th>Weight</th><th>Maximum</th><th>Status</th><th>Action</th></tr></thead><tbody>{components.length===0?<TableEmptyRow colSpan={5} message="No assessment components configured."/>:components.map(row=><tr key={row.id}><td><strong>{row.name}</strong><small>{row.code}</small></td><td>{row.weight}%</td><td>{row.maximumScore}</td><td><Badge tone={row.status==='SUBMITTED'||row.status==='APPROVED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" variant="outline" onClick={()=>void admissionsApi.submitAssessmentComponent(row.id).then(()=>setRefreshKey(v=>v+1)).catch(reason=>toast.error(reason instanceof Error?reason.message:'Submission failed'))}>Submit</Button>}</td></tr>)}</tbody></table></div></Card>
      {(path.includes('marks')||path.includes('/examinations'))&&<><Card className="live-form-card"><form onSubmit={recordMark}><div className="live-form-heading"><strong>Record marks</strong></div><div className="live-form-grid">
        <label className="live-field"><span>Component</span><select value={componentId} onChange={event=>setComponentId(event.target.value)}><option value="" disabled>Select component</option>{components.map(row=><option value={row.id} key={row.id}>{row.code} — {row.name}</option>)}</select></label><label className="live-field"><span>Student ID</span><input name="studentId" required/></label><label className="live-field"><span>Score</span><input name="score" type="number" min="0" step="0.001" required/></label>
      </div><Button type="submit">Save mark</Button></form></Card>
      <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Score</th><th>Status</th><th>Action</th></tr></thead><tbody>{marks.length===0?<TableEmptyRow colSpan={4} message="No marks recorded."/>:marks.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.score}</td><td><Badge tone={row.status==='SUBMITTED'||row.status==='APPROVED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" variant="outline" onClick={()=>void submitMark(row.id)}>Submit</Button>}</td></tr>)}</tbody></table></div></Card></>}
      {(path.includes('moderation')||path.includes('publication')||path.includes('/examinations'))&&<><Card className="live-form-card"><form onSubmit={calculate}><div className="live-form-heading"><strong>Calculate course result</strong></div><div className="live-form-grid"><label className="live-field"><span>Student ID</span><input name="studentId" required/></label><label className="live-field"><span>Grading scale ID</span><input name="gradingScaleId" required/></label></div><Button type="submit">Calculate from submitted marks</Button></form></Card>
      <Card className="live-table-card"><div className="live-form-heading"><strong>Course results</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Total</th><th>Grade</th><th>Pass</th><th>Status</th><th>Actions</th></tr></thead><tbody>{results.length===0?<TableEmptyRow colSpan={6} message="No course results calculated."/>:results.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.totalScore}</td><td>{row.grade}</td><td><Badge tone={row.passStatus?'success':'warning'}>{row.passStatus?'Pass':'Fail'}</Badge></td><td>{row.status}</td><td>{row.status==='DRAFT'&&<><Button size="sm" onClick={()=>void moderate(row.id,true)}>Moderate</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void moderate(row.id,false)}>Reject</Button></>}{row.status==='MODERATED'&&<Button size="sm" onClick={()=>void approve(row.id)}>Approve</Button>}{row.status==='APPROVED'&&<Button size="sm" onClick={()=>void publish(row.id)}>Publish</Button>}</td></tr>)}</tbody></table></div></Card></>}
      {path.includes('publication')&&<Card className="live-table-card"><div className="live-form-heading"><strong>Pending result corrections</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Result</th><th>Change</th><th>Reason</th><th>Action</th></tr></thead><tbody>{corrections.length===0?<TableEmptyRow colSpan={4} message="No pending corrections."/>:corrections.map(row=><tr key={row.id}><td>{row.courseResultId}</td><td>{row.previousTotal} → {row.newTotal}</td><td>{row.reason}</td><td><Button size="sm" onClick={()=>void decideCorrection(row.id,true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void decideCorrection(row.id,false)}>Reject</Button></td></tr>)}</tbody></table></div></Card>}
      {path.includes('publication')&&<Card className="live-form-card"><form onSubmit={requestCorrection}><div className="live-form-heading"><strong>Request published-result correction</strong></div><div className="live-form-grid"><label className="live-field"><span>Course result ID</span><input name="courseResultId" required/></label><label className="live-field"><span>New total score</span><input name="newTotal" type="number" min="0" step="0.001" required/></label><label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label></div><Button type="submit">Submit correction request</Button></form></Card>}
      {path.includes('publication')&&<><Card className="live-form-card"><form onSubmit={loadTranscript}><div className="live-form-heading"><strong>Student transcript preview</strong></div><div className="live-form-grid"><label className="live-field"><span>Student ID</span><input name="studentId" required/></label></div><Button type="submit">Load published results</Button></form></Card>{transcript&&<Card className="live-table-card"><div className="live-form-heading"><strong>GPA: {transcript.gpa} · CGPA: {transcript.cgpa} · {transcript.progression}</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Grade</th><th>Points</th><th>Total</th></tr></thead><tbody>{transcript.publishedResults.length===0?<TableEmptyRow colSpan={4} message="No published results."/>:transcript.publishedResults.map(row=><tr key={row.id}><td>{row.offeringId}</td><td>{row.grade}</td><td>{row.gradePoints ?? '—'}</td><td>{row.totalScore}</td></tr>)}</tbody></table></div></Card>}</>}
    </>}
  </section>
}
