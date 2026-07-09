import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, isStaff, roleForCourse } from '../api'
import { useAuth } from '../AuthContext'

export default function QueuePage() {
  const { courseId } = useParams()
  const { user, loginSuccess } = useAuth()
  const [course, setCourse] = useState(null)
  const [queue, setQueue] = useState([])
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [form, setForm] = useState({ title: '', body: '', topic: '', customFieldValues: {} })
  const [answers, setAnswers] = useState({})
  const [staffEmail, setStaffEmail] = useState('')
  const [customFieldsJson, setCustomFieldsJson] = useState('')

  const role = roleForCourse(user, courseId)
  const staff = isStaff(role)

  async function load() {
    const [courseData, queuePage, me] = await Promise.all([
      api(`/courses/${courseId}`),
      api(`/courses/${courseId}/queue?page=0&size=50`),
      api('/auth/me'),
    ])
    loginSuccess(me)
    setCourse(courseData)
    setQueue(queuePage.content || [])
    if (!form.topic && courseData.topics?.length) {
      setForm((prev) => ({ ...prev, topic: courseData.topics[0] }))
    }
  }

  useEffect(() => {
    load().catch((err) => setError(err.message))
    const id = setInterval(() => {
      load().catch(() => {})
    }, 4000)
    return () => clearInterval(id)
  }, [courseId])

  function setCustomValue(name, value) {
    setForm((prev) => ({
      ...prev,
      customFieldValues: { ...prev.customFieldValues, [name]: value },
    }))
  }

  async function handleAsk(e) {
    e.preventDefault()
    setError('')
    setMessage('')
    try {
      const customFieldValues = { ...form.customFieldValues }
      for (const field of course.customFields || []) {
        if (field.type === 'NUMBER' && customFieldValues[field.name] !== undefined && customFieldValues[field.name] !== '') {
          customFieldValues[field.name] = Number(customFieldValues[field.name])
        }
      }
      await api(`/courses/${courseId}/questions`, {
        method: 'POST',
        body: JSON.stringify({
          title: form.title,
          body: form.body,
          topic: form.topic,
          customFieldValues,
        }),
      })
      setForm({
        title: '',
        body: '',
        topic: course.topics?.[0] || '',
        customFieldValues: {},
      })
      setMessage('Question added to the queue.')
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleClaim(questionId) {
    setError('')
    setMessage('')
    try {
      await api(`/questions/${questionId}/claim`, { method: 'PATCH' })
      setMessage('Claimed.')
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleResolve(questionId) {
    setError('')
    setMessage('')
    try {
      await api(`/questions/${questionId}/resolve`, {
        method: 'PATCH',
        body: JSON.stringify({ answer: answers[questionId] || '' }),
      })
      setMessage('Resolved.')
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleAddTa(e) {
    e.preventDefault()
    setError('')
    try {
      await api(`/courses/${courseId}/staff`, {
        method: 'PATCH',
        body: JSON.stringify({ email: staffEmail, action: 'ADD' }),
      })
      setStaffEmail('')
      setMessage('TA added.')
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleSaveCustomFields(e) {
    e.preventDefault()
    setError('')
    try {
      const customFields = JSON.parse(customFieldsJson || '[]')
      await api(`/courses/${courseId}/custom-fields`, {
        method: 'PATCH',
        body: JSON.stringify({ customFields }),
      })
      setMessage('Custom fields updated.')
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  if (!course) {
    return <p>Loading queue…</p>
  }

  return (
    <div>
      <p>
        <Link to="/">← Courses</Link> · <Link to={`/courses/${courseId}/faq`}>FAQ</Link>
        {role === 'INSTRUCTOR' && (
          <>
            {' '}
            · <Link to={`/courses/${courseId}/dashboard`}>Dashboard</Link>
          </>
        )}
      </p>
      <h1>
        {course.code} queue <span className="muted">({role})</span>
      </h1>
      {error && <p className="error">{error}</p>}
      {message && <p className="ok">{message}</p>}

      <form className="panel" onSubmit={handleAsk}>
        <h2>Ask a question</h2>
        <label>
          Title
          <input
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
            required
          />
        </label>
        <label>
          Body
          <textarea
            value={form.body}
            onChange={(e) => setForm({ ...form, body: e.target.value })}
            rows={4}
            required
          />
        </label>
        <label>
          Topic
          <select
            value={form.topic}
            onChange={(e) => setForm({ ...form, topic: e.target.value })}
            required
          >
            {course.topics.map((topic) => (
              <option key={topic} value={topic}>
                {topic}
              </option>
            ))}
          </select>
        </label>
        {(course.customFields || []).map((field) => (
          <label key={field.name}>
            {field.label}
            {field.required ? ' *' : ''}
            {field.type === 'SELECT' ? (
              <select
                value={form.customFieldValues[field.name] || ''}
                onChange={(e) => setCustomValue(field.name, e.target.value)}
                required={field.required}
              >
                <option value="">Select…</option>
                {field.options.map((opt) => (
                  <option key={opt} value={opt}>
                    {opt}
                  </option>
                ))}
              </select>
            ) : (
              <input
                type={field.type === 'NUMBER' ? 'number' : 'text'}
                value={form.customFieldValues[field.name] ?? ''}
                onChange={(e) => setCustomValue(field.name, e.target.value)}
                required={field.required}
              />
            )}
          </label>
        ))}
        <button type="submit">Join queue</button>
      </form>

      <section className="panel">
        <h2>Live queue</h2>
        <p className="muted">Refreshes every 4 seconds</p>
        {queue.length === 0 ? (
          <p className="muted">Queue is empty.</p>
        ) : (
          <ul className="queue-list">
            {queue.map((item) => {
              const mine = item.studentId === user.userId
              const myClaim = item.claimedBy === user.userId
              return (
                <li key={item.id} className={mine ? 'mine' : ''}>
                  <div>
                    <strong>
                      {item.status === 'QUEUED' ? `#${item.position} ` : ''}
                      {item.title}
                    </strong>
                    <div className="muted">
                      {item.topic} · {item.status}
                      {mine ? ' · you' : ''}
                    </div>
                    <p>{item.body}</p>
                    {Object.keys(item.customFieldValues || {}).length > 0 && (
                      <pre className="meta">{JSON.stringify(item.customFieldValues, null, 2)}</pre>
                    )}
                  </div>
                  {staff && item.status === 'QUEUED' && (
                    <button type="button" onClick={() => handleClaim(item.id)}>
                      Claim
                    </button>
                  )}
                  {staff && item.status === 'CLAIMED' && (myClaim || role === 'INSTRUCTOR') && (
                    <div className="resolve-box">
                      <textarea
                        placeholder="Answer"
                        value={answers[item.id] || ''}
                        onChange={(e) => setAnswers({ ...answers, [item.id]: e.target.value })}
                        rows={3}
                      />
                      <button type="button" onClick={() => handleResolve(item.id)}>
                        Resolve
                      </button>
                    </div>
                  )}
                </li>
              )
            })}
          </ul>
        )}
      </section>

      {role === 'INSTRUCTOR' && (
        <div className="two-col">
          <form className="panel" onSubmit={handleAddTa}>
            <h2>Add TA</h2>
            <label>
              TA email
              <input
                type="email"
                value={staffEmail}
                onChange={(e) => setStaffEmail(e.target.value)}
                required
              />
            </label>
            <button type="submit">Add TA</button>
          </form>
          <form className="panel" onSubmit={handleSaveCustomFields}>
            <h2>Custom fields (JSON)</h2>
            <p className="muted">
              Example: [{`{"name":"vm","label":"VM","type":"TEXT","options":[],"required":true}`}]
            </p>
            <textarea
              rows={6}
              value={
                customFieldsJson !== ''
                  ? customFieldsJson
                  : JSON.stringify(course.customFields || [], null, 2)
              }
              onChange={(e) => setCustomFieldsJson(e.target.value)}
            />
            <button type="submit">Save custom fields</button>
          </form>
        </div>
      )}
    </div>
  )
}
