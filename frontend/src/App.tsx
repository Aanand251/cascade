
import { useState, type FormEvent } from 'react'
import './App.css'

function App() {
  const [mode, setMode] = useState<'signin' | 'signup'>('signin')
  const [showPassword, setShowPassword] = useState(false)
  const [rememberMe, setRememberMe] = useState(false)
  const [message, setMessage] = useState('')

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setMessage('Authentication will be connected to the Cascade backend next.')
  }

  return (
      <main className="login-layout">
        <section className="login-panel">
          <header className="login-header">
            <a className="brand" href="/" aria-label="Cascade home">
              <span className="brand-mark">C</span>
              <span>Cascade</span>
            </a>
            <a className="back-link" href="/">Back to site <span>↗</span></a>
          </header>

          <div className="login-content">
            <div className="auth-tabs">
              <button
                  className={mode === 'signin' ? 'active' : ''}
                  onClick={() => { setMode('signin'); setMessage('') }}
                  type="button"
              >
                Sign in
              </button>
              <button
                  className={mode === 'signup' ? 'active' : ''}
                  onClick={() => { setMode('signup'); setMessage('') }}
                  type="button"
              >
                Create account
              </button>
            </div>

            <div className="form-heading">
              <h1>{mode === 'signin' ? 'Sign in to Cascade' : 'Create your account'}</h1>
              <p>
                {mode === 'signin'
                    ? 'Welcome back. Please enter your details.'
                    : 'Get started with your personal file space.'}
              </p>
            </div>

            <form className="login-form" onSubmit={handleSubmit}>
              <label htmlFor="email">Email address</label>
              <input
                  id="email"
                  name="email"
                  type="email"
                  placeholder="you@example.com"
                  autoComplete="email"
                  required
              />

              <div className="password-label">
                <label htmlFor="password">Password</label>
                {mode === 'signin' && (
                    <a href="#" onClick={(e) => e.preventDefault()}>Forgot password?</a>
                )}
              </div>
              <div className="password-field">
                <input
                    id="password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    placeholder="Enter your password"
                    autoComplete={mode === 'signin' ? 'current-password' : 'new-password'}
                    minLength={8}
                    required
                />
                <button
                    type="button"
                    className="password-toggle"
                    onClick={() => setShowPassword(!showPassword)}
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>

              {mode === 'signin' && (
                  <label className="remember-option">
                    <input
                        type="checkbox"
                        checked={rememberMe}
                        onChange={(e) => setRememberMe(e.target.checked)}
                    />
                    <span>Keep me signed in</span>
                  </label>
              )}

              <button className="submit-button" type="submit">
                {mode === 'signin' ? 'Sign in' : 'Create account'}
                <span>→</span>
              </button>

              {message && <p className="form-message" role="status">{message}</p>}
            </form>

            <p className="switch-mode">
              {mode === 'signin' ? "Don't have an account?" : 'Already have an account?'}
              {' '}
              <button
                  type="button"
                  onClick={() => {
                    setMode(mode === 'signin' ? 'signup' : 'signin')
                    setMessage('')
                  }}
              >
                {mode === 'signin' ? 'Create account' : 'Sign in'}
              </button>
            </p>
          </div>

          <footer className="login-footer">
            <span>© 2026 Cascade</span>
            <div>
              <a href="#" onClick={(e) => e.preventDefault()}>Privacy</a>
              <a href="#" onClick={(e) => e.preventDefault()}>Terms</a>
            </div>
          </footer>
        </section>

        <aside className="visual-panel">
          <div className="visual-grid" />
          <div className="visual-content">
            <div className="eyebrow"><span /> YOUR PERSONAL FILE SPACE</div>
            <h2>Your files.<br />Your space.<br /><span>Your control.</span></h2>
            <p className="visual-description">
              A simpler, more secure way to store, manage and access your files.
              Everything you need, all in one place.
            </p>

            <div className="preview-window">
              <div className="preview-topbar">
                <div className="preview-brand">
                  <span className="mini-brand">C</span>
                  Cascade
                </div>
                <div className="preview-dots"><i /><i /><i /></div>
              </div>
              <div className="preview-body">
                <div className="preview-sidebar">
                  <div className="preview-side-active" />
                  <div /><div /><div /><div />
                </div>
                <div className="preview-main">
                  <div className="preview-title-line" />
                  <div className="preview-subtitle-line" />
                  <div className="preview-cards">
                    <div><span /><i /></div>
                    <div><span /><i /></div>
                    <div><span /><i /></div>
                  </div>
                  <div className="preview-table">
                    <div className="preview-table-heading" />
                    <div className="preview-row"><i /><span /><b /></div>
                    <div className="preview-row"><i /><span /><b /></div>
                    <div className="preview-row"><i /><span /><b /></div>
                  </div>
                </div>
              </div>
            </div>

            <div className="feature-list">
              <div className="feature-item">
                <span className="feature-icon">↗</span>
                <div><strong>Easy file access</strong><small>Your files, always within reach.</small></div>
              </div>
              <div className="feature-item">
                <span className="feature-icon">◇</span>
                <div><strong>Secure by design</strong><small>Your data stays protected.</small></div>
              </div>
              <div className="feature-item">
                <span className="feature-icon">⌁</span>
                <div><strong>Simple organization</strong><small>Keep everything in its place.</small></div>
              </div>
            </div>
          </div>
          <div className="visual-footer">A better home for your files.</div>
        </aside>
      </main>
  )
}

export default App
