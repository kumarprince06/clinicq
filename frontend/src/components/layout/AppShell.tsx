import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../../features/auth/auth-context'
import { roleLabels } from '../../features/auth/types'
import { cn } from '../../lib/cn'
import { navIcons, navItems, type NavItem } from './nav-items'

/** The frame around every page inside a clinic: sidebar + page. */
export function AppShell() {
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <div className="min-h-screen lg:flex">
      {/* Small screens: a top bar with a menu button */}
      <header className="flex items-center justify-between bg-ink px-4 py-3 text-white lg:hidden">
        <Logo />
        <button
          type="button"
          onClick={() => setMenuOpen((open) => !open)}
          aria-expanded={menuOpen}
          aria-controls="sidebar"
          aria-label={menuOpen ? 'Close menu' : 'Open menu'}
          className="flex size-11 cursor-pointer items-center justify-center rounded-lg hover:bg-ink-2"
        >
          <Icon d={menuOpen ? 'M6 6l12 12M18 6L6 18' : 'M4 7h16M4 12h16M4 17h16'} />
        </button>
      </header>

      <Sidebar open={menuOpen} onNavigate={() => setMenuOpen(false)} />

      <main className="min-w-0 flex-1 px-5 py-8 sm:px-10">
        <Outlet />
      </main>
    </div>
  )
}

function Sidebar({ open, onNavigate }: { open: boolean; onNavigate: () => void }) {
  const { me, signOut } = useAuth()
  if (!me) return null

  const clinic = me.memberships.find((m) => m.clinicId === me.clinicId)
  const items = navItems.filter((item) => !item.roles || (me.role && item.roles.includes(me.role)))

  return (
    <aside
      id="sidebar"
      className={cn(
        'flex-col gap-6 bg-ink px-4 py-6 text-white lg:sticky lg:top-0 lg:flex lg:h-screen lg:w-68 lg:shrink-0',
        open ? 'flex' : 'hidden',
      )}
    >
      <div className="hidden px-2 lg:block">
        <Logo />
      </div>

      <ClinicCard name={clinic?.clinicName ?? 'Clinic'} canSwitch={me.memberships.length > 1} onNavigate={onNavigate} />

      <nav aria-label="Main" className="flex flex-col gap-1">
        {items.map((item) => (
          <NavEntry key={item.to} item={item} onNavigate={onNavigate} />
        ))}
      </nav>

      <div className="mt-auto flex items-center gap-3 border-t border-ink-2 pt-4">
        <span className="flex size-9 items-center justify-center rounded-full bg-primary-soft text-sm font-bold text-primary-hover">
          {me.firstName[0]}{me.lastName[0]}
        </span>
        <div className="min-w-0 flex-1">
          <p className="m-0 truncate text-sm font-semibold">{me.firstName} {me.lastName}</p>
          <p className="m-0 text-xs text-on-ink">{me.role && roleLabels[me.role]}</p>
        </div>
        <button
          type="button"
          onClick={signOut}
          aria-label="Sign out"
          className="flex size-11 cursor-pointer items-center justify-center rounded-lg text-on-ink hover:bg-ink-2 hover:text-white"
        >
          <Icon d="M15 4h3a2 2 0 012 2v12a2 2 0 01-2 2h-3M10 17l5-5-5-5M15 12H3" />
        </button>
      </div>
    </aside>
  )
}

function ClinicCard({ name, canSwitch, onNavigate }: { name: string; canSwitch: boolean; onNavigate: () => void }) {
  const content = (
    <>
      <span className="flex size-8 items-center justify-center rounded-lg bg-accent-soft font-heading text-sm font-bold text-accent-text">
        {name.slice(0, 2).toUpperCase()}
      </span>
      <span className="min-w-0 flex-1">
        <span className="block truncate text-sm font-semibold">{name}</span>
        {canSwitch && <span className="text-xs text-on-ink">Switch clinic</span>}
      </span>
    </>
  )
  const box = 'flex items-center gap-2.5 rounded-xl border border-ink-line bg-ink-2 px-3 py-2.5 text-white no-underline'

  return canSwitch ? (
    <Link to="/select-clinic" onClick={onNavigate} className={cn(box, 'hover:border-on-ink hover:text-white')}>
      {content}
    </Link>
  ) : (
    <div className={box}>{content}</div>
  )
}

function NavEntry({ item, onNavigate }: { item: NavItem; onNavigate: () => void }) {
  const base = 'flex min-h-11 items-center gap-3 rounded-[10px] px-3 text-[15px] font-medium no-underline'

  if (item.soon) {
    return (
      <span className={cn(base, 'cursor-default text-on-ink/60')} aria-disabled="true">
        <Icon d={navIcons[item.icon]} />
        {item.label}
        <span className="ml-auto rounded-full bg-ink-2 px-2 py-0.5 text-[11px] font-semibold">Soon</span>
      </span>
    )
  }

  return (
    <NavLink
      to={item.to}
      onClick={onNavigate}
      className={({ isActive }) =>
        cn(base, isActive ? 'bg-primary text-white hover:text-white' : 'text-on-ink hover:bg-ink-2 hover:text-white')
      }
    >
      <Icon d={navIcons[item.icon]} />
      {item.label}
    </NavLink>
  )
}

function Logo() {
  return (
    <span className="flex items-center gap-2.5">
      <span className="flex size-8 items-center justify-center rounded-lg bg-primary font-heading font-bold">+</span>
      <span className="font-heading text-lg font-bold">ClinicQ</span>
    </span>
  )
}

function Icon({ d }: { d: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round"
      strokeLinejoin="round" aria-hidden="true" className="size-5 shrink-0">
      <path d={d} />
    </svg>
  )
}