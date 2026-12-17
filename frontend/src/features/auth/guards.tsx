import { Navigate, Outlet } from 'react-router'
import { PageLoader } from '../../components/ui/PageLoader'
import { useAuth } from './auth-context'

/** Pages for signed-out people only (sign in). Signed-in people go home. */
export function PublicOnly() {
  const { status } = useAuth()
  if (status === 'loading') return <PageLoader />
  return status === 'signedIn' ? <Navigate to="/" replace /> : <Outlet />
}

/** Any signed-in person. */
export function RequireAuth() {
  const { status } = useAuth()
  if (status === 'loading') return <PageLoader />
  return status === 'signedIn' ? <Outlet /> : <Navigate to="/signin" replace />
}

/** Signed in AND working inside a clinic (clinic token). */
export function RequireClinic() {
  const { me } = useAuth()
  return me?.clinicId ? <Outlet /> : <Navigate to="/select-clinic" replace />
}

/** "/" sends people to the right first page. */
export function HomeRedirect() {
  const { me } = useAuth()
  return <Navigate to={me?.clinicId ? '/doctors' : '/select-clinic'} replace />
}