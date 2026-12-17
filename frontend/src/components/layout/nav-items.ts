import type { Role } from '../../features/auth/types'

export type NavItem = {
    label: string
    to: string
    icon: keyof typeof navIcons
    /** Only these roles see the item. Absent = everyone in the clinic. */
    roles?: Role[]
    /** Shown but not clickable until the screen exists. */
    soon?: boolean
}

export const navIcons = {
    doctors: 'M12 12a4 4 0 100-8 4 4 0 000 8zM4 21c1.5-4 4.5-6 8-6s6.5 2 8 6',
    queue: 'M3 5h18v16H3zM3 10h18M8 3v4M16 3v4',
    staff: 'M9 11.5a3.5 3.5 0 100-7 3.5 3.5 0 000 7zM2.5 20c1-3.5 3.5-5 6.5-5s5.5 1.5 6.5 5M17 11.5a2.5 2.5 0 100-5M15.5 15c2.5 0 4.5 1.5 5.5 4',
    lock: 'M5 11h14v10H5zM8 11V8a4 4 0 018 0v3',
    settings: 'M12 15a3 3 0 100-6 3 3 0 000 6zM12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1',
} as const

export const navItems: NavItem[] = [
    { label: 'Doctors', to: '/doctors', icon: 'doctors' },
    { label: "Today's queue", to: '/queue', icon: 'queue', soon: true },
    { label: 'Staff', to: '/staff', icon: 'staff', roles: ['CLINIC_ADMIN'], soon: true },
    { label: 'Role permissions', to: '/role-permissions', icon: 'lock', roles: ['CLINIC_ADMIN'], soon: true },
    { label: 'Clinic settings', to: '/settings', icon: 'settings', roles: ['CLINIC_ADMIN'], soon: true },
]