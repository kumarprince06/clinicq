import { createBrowserRouter, Navigate } from 'react-router'
import { AppShell } from '../components/layout/AppShell'
import { AcceptInvitePage } from '../features/auth/AcceptInvitePage'
import { HomeRedirect, PublicOnly, RequireAuth, RequireClinic } from '../features/auth/guards'
import { SelectClinicPage } from '../features/auth/SelectClinicPage'
import { SignInPage } from '../features/auth/SignInPage'
import { SignUpPage } from '../features/auth/SignUpPage'
import { DoctorDetailPage } from '../features/doctors/DoctorDetailPage'
import { DoctorsPage } from '../features/doctors/DoctorsPage'
import { StaffPage } from '../features/staff/StaffPage'
import { NotFoundPage } from './NotFoundPage'
import { RolePermissionsPage } from '../features/permissions/RolePermissionsPage'

export const router = createBrowserRouter([
  {
    element: <PublicOnly />,
    children: [
      { path: '/signin', element: <SignInPage /> },
      { path: '/signup', element: <SignUpPage /> },
    ],
  },
  {
    element: <RequireAuth />,
    children: [
      { path: '/', element: <HomeRedirect /> },
      { path: '/select-clinic', element: <SelectClinicPage /> },
      {
        element: <RequireClinic />,
        children: [
          {
            element: <AppShell />,
            children: [
              { path: '/doctors', element: <DoctorsPage /> },
              { path: '/doctors/:doctorId', element: <DoctorDetailPage /> },
              { path: '/staff', element: <StaffPage /> },
              { path: '/role-permissions', element: <RolePermissionsPage /> },
            ],
          },
        ],
      },
    ],
  },
  // Opened from the invitation email; works whether or not someone is signed in on this browser
  { path: '/accept-invite', element: <AcceptInvitePage /> },
  // The backend's "you were added to a clinic" email links to /login
  { path: '/login', element: <Navigate to="/signin" replace /> },
  { path: '*', element: <NotFoundPage /> },
])