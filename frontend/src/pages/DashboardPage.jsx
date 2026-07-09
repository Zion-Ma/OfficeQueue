import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api'

export default function DashboardPage() {
  const { courseId } = useParams()
  const [course, setCourse] = useState(null)
  const [dashboard, setDashboard] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([api(`/courses/${courseId}`), api(`/courses/${courseId}/dashboard`)])
      .then(([courseData, dash]) => {
        setCourse(courseData)
        setDashboard(dash)
      })
      .catch((err) => setError(err.message))
  }, [courseId])

  function formatMs(ms) {
    if (ms == null) return '—'
    const minutes = ms / 60000
    return `${minutes.toFixed(1)} min`
  }

  return (
    <div>
      <p>
        <Link to="/">← Courses</Link> · <Link to={`/courses/${courseId}/queue`}>Queue</Link>
      </p>
      <h1>{course ? `${course.code} dashboard` : 'Dashboard'}</h1>
      {error && <p className="error">{error}</p>}
      {!dashboard && !error && <p>Loading…</p>}

      {dashboard && (
        <>
          <section className="panel">
            <h2>Topic frequency (resolved)</h2>
            <table>
              <thead>
                <tr>
                  <th>Topic</th>
                  <th>Count</th>
                </tr>
              </thead>
              <tbody>
                {(dashboard.topicFrequency || []).map((row) => (
                  <tr key={row.topic}>
                    <td>{row.topic}</td>
                    <td>{row.count}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {(dashboard.topicFrequency || []).length === 0 && (
              <p className="muted">No resolved questions yet.</p>
            )}
          </section>

          <section className="panel">
            <h2>Average resolution time</h2>
            <table>
              <thead>
                <tr>
                  <th>Topic</th>
                  <th>Average</th>
                </tr>
              </thead>
              <tbody>
                {(dashboard.averageResolutionTimeMs || []).map((row) => (
                  <tr key={row.topic}>
                    <td>{row.topic}</td>
                    <td>{formatMs(row.averageMs)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>

          <section className="panel">
            <h2>Queue depth over time</h2>
            <table>
              <thead>
                <tr>
                  <th>Bucket</th>
                  <th>Depth</th>
                </tr>
              </thead>
              <tbody>
                {(dashboard.queueDepthOverTime || []).slice(-48).map((row) => (
                  <tr key={row.bucket}>
                    <td>{row.bucket}</td>
                    <td>{row.depth}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>
        </>
      )}
    </div>
  )
}
