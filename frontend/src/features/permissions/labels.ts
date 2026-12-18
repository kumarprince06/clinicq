import type { Permission } from './types'

/**
 * Words for the screen. The backend owns WHICH permissions exist; the frontend owns how they read.
 * A permission missing here still shows, with a name made from its code.
 */
const labels: Record<string, string> = {
  CLINIC_SETTINGS_READ: 'View clinic settings',
  CLINIC_SETTINGS_UPDATE: 'Edit clinic settings',
  DOCTOR_READ: 'View doctors, including inactive ones',
  DOCTOR_CREATE: 'Add doctors',
  DOCTOR_UPDATE: 'Edit doctor details',
  DOCTOR_ACTIVATE: 'Activate and deactivate doctors',
  SCHEDULE_READ: 'View weekly schedules',
  SCHEDULE_UPDATE: 'Edit weekly schedules',
  LEAVE_READ: 'View leaves',
  LEAVE_CREATE: 'Add leaves',
  LEAVE_CANCEL: 'Cancel leaves',
  SLOT_READ: "View the day's slots",
  SLOT_BLOCK: 'Block slots',
  APPOINTMENT_READ: 'View appointments',
  APPOINTMENT_CREATE: 'Book for a patient',
  APPOINTMENT_UPDATE: 'Reschedule appointments',
  APPOINTMENT_CANCEL: 'Cancel appointments',
  PATIENT_READ: "View patients' contact details",
  QUEUE_READ: 'View the live queue',
  QUEUE_CHECK_IN: 'Check patients in',
  QUEUE_WALK_IN: 'Add walk-ins',
  QUEUE_CALL_NEXT: 'Call the next patient',
  QUEUE_PRIORITY: 'Mark urgent or elderly patients',
  QUEUE_NO_SHOW: 'Mark no-shows',
  QUEUE_DOCTOR_DELAY: 'Announce a doctor delay',
  UNAVAILABILITY_CONFIRM: 'Confirm a doctor is unavailable',
  NOTIFICATION_READ: 'View message delivery',
  NOTIFICATION_SEND: 'Message patients',
  NOTIFICATION_SETTINGS_UPDATE: 'Edit reminder settings',
  WAITLIST_READ: 'View the waitlist',
  WAITLIST_UPDATE: 'Manage the waitlist',
  REPORT_READ: 'View reports',
  FAQ_READ: 'View FAQ answers',
  FAQ_UPDATE: 'Edit FAQ answers',
  STAFF_READ: 'View staff',
  STAFF_CREATE: 'Invite staff',
  STAFF_UPDATE_ROLE: "Change staff roles",
  STAFF_DELETE: 'Remove staff',
  PERMISSION_READ: 'View role permissions',
  PERMISSION_UPDATE: 'Change role permissions',
}

const groups: Record<string, string> = {
  CLINIC: 'Clinic', DOCTOR: 'Doctors', SCHEDULE: 'Weekly schedules', LEAVE: 'Leaves', SLOT: 'Slots',
  APPOINTMENT: 'Appointments', PATIENT: 'Patients', QUEUE: 'Live queue', UNAVAILABILITY: 'Doctor unavailability',
  NOTIFICATION: 'Notifications', WAITLIST: 'Waitlist', REPORT: 'Reports', FAQ: 'AI assistant',
  STAFF: 'Staff', PERMISSION: 'Permissions',
}

const humanize = (code: string) => code.charAt(0) + code.slice(1).toLowerCase().replaceAll('_', ' ')

export const permissionLabel = (p: Permission) => labels[p] ?? humanize(p)

/** The group is the first word of the code: DOCTOR_CREATE → Doctors. */
export const permissionGroup = (p: Permission) => {
  const first = p.split('_')[0]
  return groups[first] ?? humanize(first)
}