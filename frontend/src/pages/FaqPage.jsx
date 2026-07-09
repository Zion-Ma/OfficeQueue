import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api'

export default function FaqPage() {
  const { courseId } = useParams()
  const [course, setCourse] = useState(null)
  const [items, setItems] = useState([])
  const [q, setQ] = useState('')
  const [topic, setTopic] = useState('')
  const [error, setError] = useState('')

  async function search(nextQ = q, nextTopic = topic) {
    const params = new URLSearchParams()
    if (nextQ) params.set('q', nextQ)
    if (nextTopic) params.set('topic', nextTopic)
    const qs = params.toString()
    const data = await api(`/courses/${courseId}/faq${qs ? `?${qs}` : ''}`)
    setItems(data)
  }

  useEffect(() => {
    Promise.all([api(`/courses/${courseId}`), api(`/courses/${courseId}/faq`)])
      .then(([courseData, faq]) => {
        setCourse(courseData)
        setItems(faq)
      })
      .catch((err) => setError(err.message))
  }, [courseId])

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    try {
      await search()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div>
      <p>
        <Link to="/">← Courses</Link> · <Link to={`/courses/${courseId}/queue`}>Queue</Link>
      </p>
      <h1>{course ? `${course.code} FAQ` : 'FAQ'}</h1>
      {error && <p className="error">{error}</p>}

      <form className="panel row-form" onSubmit={handleSubmit}>
        <label>
          Search
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="keywords" />
        </label>
        <label>
          Topic
          <select value={topic} onChange={(e) => setTopic(e.target.value)}>
            <option value="">All topics</option>
            {(course?.topics || []).map((t) => (
              <option key={t} value={t}>
                {t}
              </option>
            ))}
          </select>
        </label>
        <button type="submit">Search</button>
      </form>

      <section className="panel">
        {items.length === 0 ? (
          <p className="muted">No resolved questions match.</p>
        ) : (
          <ul className="faq-list">
            {items.map((item) => (
              <li key={item.id}>
                <strong>{item.title}</strong>
                <div className="muted">{item.topic}</div>
                <p>{item.body}</p>
                <p>
                  <strong>Answer:</strong> {item.answer}
                </p>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}
