import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { useAuth } from '../AuthContext'

export default function CourseListPage() {
  const { user, loginSuccess } = useAuth()
  const [courses, setCourses] = useState([])
  const [error, setError] = useState('')
  const [createForm, setCreateForm] = useState({
    code: '',
    name: '',
    term: '',
    topics: '',
  })
  const [joinCode, setJoinCode] = useState('')

  async function refreshUserAndCourses() {
    const me = await api('/auth/me')
    loginSuccess(me)
    const list = await api('/courses')
    setCourses(list)
  }

  useEffect(() => {
    refreshUserAndCourses().catch((err) => setError(err.message))
  }, [])

  async function handleCreate(e) {
    e.preventDefault()
    setError('')
    try {
      const topics = createForm.topics
        .split(',')
        .map((t) => t.trim())
        .filter(Boolean)
      await api('/courses', {
        method: 'POST',
        body: JSON.stringify({
          code: createForm.code,
          name: createForm.name,
          term: createForm.term,
          topics,
        }),
      })
      setCreateForm({ code: '', name: '', term: '', topics: '' })
      await refreshUserAndCourses()
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleJoin(e) {
    e.preventDefault()
    setError('')
    try {
      await api('/courses/join', {
        method: 'POST',
        body: JSON.stringify({ code: joinCode }),
      })
      setJoinCode('')
      await refreshUserAndCourses()
    } catch (err) {
      setError(err.message)
    }
  }

  function roleLabel(courseId) {
    return user?.enrollments?.find((e) => e.courseId === courseId)?.role || 'STUDENT'
  }

  return (
    <div>
      <h1>Your courses</h1>
      {error && <p className="error">{error}</p>}

      <section className="panel">
        <h2>Enrolled</h2>
        {courses.length === 0 ? (
          <p className="muted">No courses yet. Create one or join by code.</p>
        ) : (
          <ul className="course-list">
            {courses.map((course) => (
              <li key={course.id}>
                <div>
                  <strong>
                    {course.code} — {course.name}
                  </strong>
                  <div className="muted">
                    {course.term} · {roleLabel(course.id)}
                  </div>
                </div>
                <div className="row-actions">
                  <Link to={`/courses/${course.id}/queue`}>Queue</Link>
                  <Link to={`/courses/${course.id}/faq`}>FAQ</Link>
                  {roleLabel(course.id) === 'INSTRUCTOR' && (
                    <Link to={`/courses/${course.id}/dashboard`}>Dashboard</Link>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      <div className="two-col">
        <form className="panel" onSubmit={handleCreate}>
          <h2>Create course</h2>
          <label>
            Code
            <input
              value={createForm.code}
              onChange={(e) => setCreateForm({ ...createForm, code: e.target.value })}
              required
            />
          </label>
          <label>
            Name
            <input
              value={createForm.name}
              onChange={(e) => setCreateForm({ ...createForm, name: e.target.value })}
              required
            />
          </label>
          <label>
            Term
            <input
              value={createForm.term}
              onChange={(e) => setCreateForm({ ...createForm, term: e.target.value })}
              required
            />
          </label>
          <label>
            Topics (comma-separated)
            <input
              value={createForm.topics}
              onChange={(e) => setCreateForm({ ...createForm, topics: e.target.value })}
              placeholder="Pointers, Memory, Threads"
              required
            />
          </label>
          <button type="submit">Create</button>
        </form>

        <form className="panel" onSubmit={handleJoin}>
          <h2>Join by code</h2>
          <label>
            Course code
            <input value={joinCode} onChange={(e) => setJoinCode(e.target.value)} required />
          </label>
          <button type="submit">Join as student</button>
        </form>
      </div>
    </div>
  )
}
