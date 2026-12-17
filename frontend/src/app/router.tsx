import { createBrowserRouter } from 'react-router'
import { HomeRedirect, PublicOnly, RequireAuth, RequireClinic } from '../features/auth/guards'
import { SelectClinicPage } from '../features/auth/SelectClinicPage'
import { SignInPage } from '../features/auth/SignInPage'
import { DoctorsPage } from '../features/doctors/DoctorsPage'
import { NotFoundPage } from './NotFoundPage'

export const router = createBrowserRouter([
    {
        element: <PublicOnly />,
        children: [{ path: '/signin', element: <SignInPage /> }],
    },
    {
        element: <RequireAuth />,
        children: [
            { path: '/', element: <HomeRedirect /> },
            { path: '/select-clinic', element: <SelectClinicPage /> },
            {
                element: <RequireClinic />,
                children: [{ path: '/doctors', element: <DoctorsPage /> }],
            },
        ],
    },
    { path: '*', element: <NotFoundPage /> },
])