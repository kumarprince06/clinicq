import { createBrowserRouter } from 'react-router'
import { AppShell } from '../components/layout/AppShell'
import { HomeRedirect, PublicOnly, RequireAuth, RequireClinic } from '../features/auth/guards'
import { SelectClinicPage } from '../features/auth/SelectClinicPage'
import { SignInPage } from '../features/auth/SignInPage'
import { DoctorsPage } from '../features/doctors/DoctorsPage'
import { NotFoundPage } from './NotFoundPage'
import { SignUpPage } from '../features/auth/SignUpPage'
import { DoctorDetailPage } from '../features/doctors/DoctorDetailPage'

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
            ],
          },
        ],
      },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
])